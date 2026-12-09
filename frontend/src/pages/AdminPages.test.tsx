import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MantineProvider } from '@mantine/core';
import { Notifications } from '@mantine/notifications';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { AppRoutes, createQueryClient } from '../App';

// 관리자 첫 화면·콘텐츠 (42-admin-content-screens)

function respond(body: unknown, status = 200) {
  return Promise.resolve(new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } }));
}

function renderAt(path: string) {
  return render(
    <MantineProvider env="test">
      <Notifications />
      <QueryClientProvider client={createQueryClient()}>
        <MemoryRouter initialEntries={[path]}>
          <AppRoutes />
        </MemoryRouter>
      </QueryClientProvider>
    </MantineProvider>,
  );
}

const wiki = (wikiIdx: number, title: string, protect = '0') => ({
  wikiIdx,
  spaceIdx: 1,
  spaceName: '공간1',
  title,
  authorNick: '작성자',
  protect,
  viewCount: 3,
  agree: 0,
  revision: 1,
  createdAt: '2026-11-25 10:00:00',
  updatedAt: null,
});

describe('관리자 화면', () => {
  let fetchMock: ReturnType<typeof vi.fn>;
  let admin: boolean;

  const calls = (pred: (url: string, method: string) => boolean) =>
    fetchMock.mock.calls.filter(([u, init]) => pred(u as string, (init?.method as string) ?? 'GET'));

  beforeEach(() => {
    document.cookie = 'XSRF-TOKEN=abc';
    admin = true;
    fetchMock = vi.fn((url: string, init: RequestInit = {}) => {
      const method = init.method ?? 'GET';
      if (url === '/api/me') return respond({ data: { userIdx: 1, userId: 'admin', nick: '관리자', grade: 9, admin, passwordChangeRequired: false } });
      if (url === '/api/admin/overview') {
        return respond({
          data: {
            counts: { users: 3, spaces: 2, wikis: 5, tags: 4, groups: 1 },
            visits: { total: 120, today: 7 },
            recentSpaces: [{ spaceIdx: 2, name: '<b>새 공간</b>', adminNick: '관리자', createdAt: '2026-11-25 10:00:00' }],
            recentWikis: [wiki(9, '최근 위키', '3')],
          },
        });
      }
      if (url === '/api/admin/spaces?scope=all') return respond({ data: [{ spaceIdx: 1, name: '공간1' }] });
      if (url.startsWith('/api/admin/spaces?') || url === '/api/admin/spaces') {
        return respond({ data: [{ spaceIdx: 2, name: '공간2', adminIdx: 1, adminNick: '관리자', viewPrivacy: 'ALLGROUP', editPrivacy: 'USER', exposed: 'Y', createdAt: '2026-11-20 10:00:00', updatedAt: null }] });
      }
      if (url === '/api/admin/spaces/2' && method === 'GET') {
        return respond({ data: { spaceIdx: 2, name: '공간2', description: '설명', adminIdx: 1, adminNick: '관리자', viewPrivacy: 'ALLGROUP', editPrivacy: 'USER', exposed: 'Y', createdAt: null, updatedAt: null, wikis: [wiki(4, '공간 위키')] } });
      }
      if (url === '/api/admin/spaces/2' && (method === 'PUT' || method === 'DELETE')) return respond({ data: { message: 'ok' } });
      if (url === '/api/admin/wikis?deleted=true') return respond({ data: [{ ...wiki(6, '지운 위키', '9'), deletedByNick: '글쓴이', deletedAt: '2026-11-26 09:00:00' }] });
      if (url.startsWith('/api/admin/wikis') && method === 'GET') return respond({ data: [wiki(4, '위키넷'), wiki(5, '위키다섯')] });
      if (url.startsWith('/api/admin/wikis') && (method === 'PUT' || method === 'DELETE')) return respond({ data: { message: 'ok' } });
      if (url.startsWith('/api/admin/keywords?page=')) {
        const page = Number(url.split('=')[1]);
        return respond({ data: { items: [{ tagIdx: 10 + page, tag: `태그${page}`, wikiIdx: 4, wikiTitle: '위키넷', revision: 1, createdAt: null }], hasMore: page === 0 } });
      }
      if (url.startsWith('/api/admin/keywords/') && method === 'DELETE') return respond({ data: { message: 'ok' } });
      if (url.startsWith('/api/admin/posts/')) return respond({ data: { postIdx: 7, title: '공지', text: '<script>x</script> 본문' } });
      if (url.startsWith('/api/admin/posts')) return respond({ data: [{ postIdx: 7, spaceIdx: 1, spaceName: '공간1', title: '공지', authorName: '관리자', views: 1, comments: 0, createdAt: null }] });
      return respond({ error: { code: 'NOT_FOUND', message: url } }, 404);
    });
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
  });

  it('관리자가 아니면 안내만 보이고 관리자 API를 부르지 않는다', async () => {
    admin = false;
    renderAt('/admin');
    expect(await screen.findByText('관리자만 볼 수 있습니다')).toBeTruthy();
    expect(calls((u) => u.startsWith('/api/admin')).length).toBe(0);
  });

  it('첫 화면: 수·방문·최근 공간(이름은 글자로)·위키', async () => {
    renderAt('/admin');
    expect(await screen.findByText('120 / 7')).toBeTruthy();
    expect(screen.getByText('<b>새 공간</b>')).toBeTruthy();
    expect(screen.getByRole('link', { name: '최근 위키' }).getAttribute('href')).toBe('/wikis/9');
    expect(screen.getByText('신고')).toBeTruthy();
    // 45·46: 회원·그룹·메뉴·접근 제어 모두 React 화면
    expect(screen.getByRole('link', { name: '회원' }).getAttribute('href')).toBe('/admin/users');
    expect(screen.getByRole('link', { name: '그룹' }).getAttribute('href')).toBe('/admin/groups');
    expect(screen.getByRole('link', { name: '접근 제어' }).getAttribute('href')).toBe('/admin/access');
    expect(screen.getByRole('link', { name: '메뉴' }).getAttribute('href')).toBe('/admin/menus');
  });

  it('공간: 찾기, 관리 창에서 이름을 바꿔 저장, 삭제 확인', async () => {
    const user = userEvent.setup();
    renderAt('/admin/spaces');
    await user.type(await screen.findByLabelText('공간 이름'), '공간');
    await user.click(screen.getByRole('button', { name: '찾기' }));
    await waitFor(() => expect(calls((u) => u === '/api/admin/spaces?q=%EA%B3%B5%EA%B0%84').length).toBe(1));
    await user.click(await screen.findByRole('button', { name: '공간2 관리' }));
    const dialog = await screen.findByRole('dialog');
    const name = within(dialog).getByLabelText(/^공간 이름/);
    await user.clear(name);
    await user.type(name, '바뀐 공간');
    await user.click(within(dialog).getByRole('button', { name: '저장' }));
    await waitFor(() => expect(calls((u, m) => u === '/api/admin/spaces/2' && m === 'PUT').length).toBe(1));
    const put = calls((u, m) => u === '/api/admin/spaces/2' && m === 'PUT')[0];
    expect(JSON.parse(put[1].body as string)).toEqual({ name: '바뀐 공간', description: '설명', exposed: 'Y', adminIdx: 1 });
    await user.click(within(dialog).getByRole('button', { name: '공간 삭제' }));
    const confirm = (await screen.findAllByRole('dialog')).find((d) => d.textContent?.includes('모두 지웁니다'))!;
    await user.click(within(confirm).getByRole('button', { name: '지우기' }));
    await waitFor(() => expect(calls((u, m) => u === '/api/admin/spaces/2' && m === 'DELETE').length).toBe(1));
  });

  it('위키: 상태 필터 검색, 상태 바꾸기, 고른 위키 삭제', async () => {
    const user = userEvent.setup();
    renderAt('/admin/wikis');
    await screen.findByText('위키넷');
    await user.selectOptions(screen.getByLabelText('상태'), '3');
    await user.click(screen.getByRole('button', { name: '찾기' }));
    await waitFor(() => expect(calls((u) => u === '/api/admin/wikis?protect=3').length).toBe(1));
    // 보호(잠금, 코드 2)는 R-077에서 뺐다
    expect(within(screen.getByLabelText('위키넷 상태')).queryByRole('option', { name: '보호' })).toBeNull();
    await user.selectOptions(screen.getByLabelText('위키넷 상태'), '7');
    await waitFor(() => expect(calls((u, m) => u === '/api/admin/wikis/4/status' && m === 'PUT').length).toBe(1));
    expect(JSON.parse(calls((u, m) => u === '/api/admin/wikis/4/status' && m === 'PUT')[0][1].body as string)).toEqual({ status: '7' });
    const del = screen.getByRole('button', { name: '선택 위키 삭제' }) as HTMLButtonElement;
    expect(del.disabled).toBe(true);
    await user.click(screen.getByLabelText('위키넷 고르기'));
    await user.click(screen.getByLabelText('위키다섯 고르기'));
    await user.click(del);
    await user.click(within(await screen.findByRole('dialog')).getByRole('button', { name: '지우기' }));
    await waitFor(() => expect(calls((u, m) => u === '/api/admin/wikis?idxs=4,5' && m === 'DELETE').length).toBe(1));
    // 43: 삭제된 위키(삭제 이력)
    await user.selectOptions(screen.getByLabelText('상태'), '');
    await user.click(screen.getByLabelText('삭제된 위키'));
    await user.click(screen.getByRole('button', { name: '찾기' }));
    const table = await screen.findByRole('table', { name: '삭제된 위키' });
    expect(within(table).getByText('글쓴이')).toBeTruthy();
    expect(within(table).getByText('2026-11-26 09:00:00')).toBeTruthy();
    expect(screen.queryByRole('button', { name: '선택 위키 삭제' })).toBeNull();
  });

  it('키워드: 더 보기, 삭제', async () => {
    const user = userEvent.setup();
    renderAt('/admin/keywords');
    await screen.findByText('태그0');
    await user.click(screen.getByRole('button', { name: '더 보기' }));
    await screen.findByText('태그1');
    expect(screen.queryByRole('button', { name: '더 보기' })).toBeNull();
    await user.click(screen.getByRole('button', { name: '태그1 삭제' }));
    await user.click(within(await screen.findByRole('dialog')).getByRole('button', { name: '지우기' }));
    await waitFor(() => expect(calls((u, m) => u === '/api/admin/keywords/11' && m === 'DELETE').length).toBe(1));
  });

  it('게시판: 공간 골라 찾기, 본문은 글자로', async () => {
    const user = userEvent.setup();
    renderAt('/admin/posts');
    await screen.findByRole('option', { name: '공간1' });
    await user.selectOptions(screen.getByLabelText('공간'), '1');
    await user.click(screen.getByRole('button', { name: '찾기' }));
    await waitFor(() => expect(calls((u) => u === '/api/admin/posts?spaceIdx=1').length).toBe(1));
    await user.click(await screen.findByRole('button', { name: '공지' }));
    const text = await screen.findByTestId('admin-post-text');
    expect(text.textContent).toBe('<script>x</script> 본문');
    expect(text.querySelector('script')).toBeNull();
  });
});
