import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MantineProvider } from '@mantine/core';
import { Notifications, notifications } from '@mantine/notifications';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { AppRoutes, createQueryClient } from '../App';
import { DEFAULT_SPACE_LOGO, type SpaceDetail, type SpaceListItem, type WikiTreeNode } from '../api/spaces';

// 공간 목록·메인·정보 (35-space-view-screens)

const me = { userIdx: 2, userId: 'user@taswiki.local', nick: '사용자', grade: 1, admin: false, passwordChangeRequired: false };

function spaceItem(over: Partial<SpaceListItem>): SpaceListItem {
  return {
    spaceIdx: 1,
    name: '공간',
    viewPrivacy: 'ALLGROUP',
    editPrivacy: 'ALLGROUP',
    adminNick: '관리자',
    createdAt: '2026-11-25 10:00:00',
    wikiCount: 3,
    favorited: false,
    ...over,
  };
}

function detail(over: Partial<SpaceDetail>): SpaceDetail {
  return {
    spaceIdx: 7,
    name: '<b>개발</b>',
    description: '첫 줄\n<i>둘째 줄</i>',
    exposed: true,
    viewPrivacy: 'GROUP',
    editPrivacy: 'USER',
    adminIdx: 1,
    adminNick: '관리자',
    logoUrl: null,
    viewMembers: [{ type: 'GROUP', name: '개발팀' }],
    editMembers: [{ type: 'USER', name: '홍길동' }],
    favorited: false,
    canEdit: true,
    canManage: false,
    joinStatus: 'MEMBER',
    canRequestJoin: false,
    ...over,
  };
}

function node(wikiIdx: number, title: string, children: WikiTreeNode[] = []): WikiTreeNode {
  return { wikiIdx, title, format: 'MARKDOWN', authorNick: '사용자', updatedAt: '2026-11-25 11:00:00', commentCount: 0, children };
}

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

describe('공간 화면', () => {
  let fetchMock: ReturnType<typeof vi.fn>;
  let favorited: boolean;
  let space: SpaceDetail;

  beforeEach(() => {
    window.localStorage.clear(); // 고른 개수(56)가 테스트 사이에 남지 않게
    document.cookie = 'XSRF-TOKEN=abc';
    favorited = false;
    space = detail({});
    fetchMock = vi.fn((url: string, init: RequestInit = {}) => {
      const method = init.method ?? 'GET';
      if (url === '/api/me') return respond({ data: me });
      if (url === '/api/spaces?scope=all') {
        return respond({ data: [spaceItem({ spaceIdx: 1, name: '<b>기본</b>', favorited }), spaceItem({ spaceIdx: 2, name: '비공개', viewPrivacy: 'USER' })] });
      }
      if (url === '/api/spaces?scope=owned') return respond({ data: [] });
      if (url === '/api/spaces?scope=joined') return respond({ data: [spaceItem({ spaceIdx: 3, name: '가입한 공간' })] });
      if (url === '/api/spaces/1/favorite' && method === 'POST') {
        favorited = true;
        return respond({ data: { added: true } });
      }
      if (url === '/api/spaces/7' && method === 'GET') return respond({ data: space });
      if (url === '/api/spaces/9' && method === 'GET') return respond({ error: { code: 'FORBIDDEN', message: '권한이 없습니다.' } }, 403);
      if (url === '/api/spaces/9/join-requests' && method === 'POST') {
        return respond({ data: { message: '가입 신청했습니다. 공간 관리자가 승인하면 볼 수 있습니다.' } });
      }
      if (url === '/api/spaces/7/join-requests' && method === 'POST') {
        return respond({ error: { code: 'CONFLICT', message: '이미 가입 신청한 공간입니다.' } }, 409);
      }
      if (url.startsWith('/api/spaces/7/wiki-tree?page=')) {
        const q = new URLSearchParams(url.split('?')[1]);
        const page = Number(q.get('page'));
        const size = Number(q.get('size'));
        const items =
          page === 1
            ? [node(10, '<i>설계</i>', [node(11, '하위 문서', [node(12, '손자 문서')])]), node(20, '회의록')]
            : [node(30, '둘째 페이지 문서')];
        return respond({ data: { page, pageSize: size, totalRoots: 25, totalPages: Math.ceil(25 / size), items } });
      }
      return respond({ error: { code: 'NOT_FOUND', message: '없음' } }, 404);
    });
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => {
    cleanup();
    notifications.clean();
    vi.unstubAllGlobals();
  });

  it('목록: 탭으로 범위를 바꾸고, 이름은 글자로, 공간 메인은 화면 안으로 연다', async () => {
    const user = userEvent.setup();
    renderAt('/spaces');
    const link = await screen.findByRole('link', { name: '<b>기본</b>' });
    expect(link.getAttribute('href')).toBe('/spaces/1');
    expect(screen.getByText('구성원 공개')).toBeTruthy();
    expect(screen.queryByRole('link', { name: '공간 만들기' })).toBeNull(); // 등급 1(만들기는 등급 3 이상, 36)
    expect(document.querySelector('main b')).toBeNull();

    await user.click(screen.getByRole('tab', { name: '가입한 공간' }));
    expect(await screen.findByRole('link', { name: '가입한 공간' })).toBeTruthy();
    await user.click(screen.getByRole('tab', { name: '개설한 공간' }));
    expect(await screen.findByText('개설한 공간이 없습니다.')).toBeTruthy();
  });

  it('목록: 즐겨찾기 별을 누르면 추가 API를 부르고 목록을 다시 읽는다', async () => {
    const user = userEvent.setup();
    renderAt('/spaces');
    await user.click(await screen.findByRole('button', { name: '<b>기본</b> 즐겨찾기 추가' }));
    expect(fetchMock).toHaveBeenCalledWith('/api/spaces/1/favorite', expect.objectContaining({ method: 'POST' }));
    expect(await screen.findByRole('button', { name: '<b>기본</b> 즐겨찾기 해제' })).toBeTruthy();
  });

  it('메인: 이름·설명은 글자로(줄바꿈 유지), 위키 트리는 하위 문서까지, 동작 버튼은 권한대로', async () => {
    const user = userEvent.setup();
    renderAt('/spaces/7');
    expect(await screen.findByRole('heading', { name: '<b>개발</b>' })).toBeTruthy();
    expect(screen.getByTestId('space-description').textContent).toBe('첫 줄\n<i>둘째 줄</i>');
    const tree = await screen.findByRole('list', { name: '위키 트리' });
    expect(within(tree).getByRole('link', { name: '<i>설계</i>' }).getAttribute('href')).toBe('/wikis/10');
    // 하위 문서는 처음에 접혀 있고 단추로 한 단계씩 펼친다(80, R-081)
    expect(within(tree).queryByRole('link', { name: '하위 문서' })).toBeNull();
    expect(within(tree).getByText('하위 1건')).toBeTruthy();
    const expand = within(tree).getByRole('button', { name: '<i>설계</i> 하위 문서 펼치기' });
    expect(expand.getAttribute('aria-expanded')).toBe('false');
    expect(within(tree).queryByRole('button', { name: /회의록 하위 문서/ })).toBeNull();
    await user.click(expand);
    expect(within(tree).getByRole('link', { name: '하위 문서' }).getAttribute('href')).toBe('/wikis/11');
    expect(within(tree).queryByRole('link', { name: '손자 문서' })).toBeNull();
    const collapse = within(tree).getByRole('button', { name: '<i>설계</i> 하위 문서 접기' });
    expect(collapse.getAttribute('aria-expanded')).toBe('true');
    await user.click(within(tree).getByRole('button', { name: '하위 문서 하위 문서 펼치기' }));
    expect(within(tree).getByRole('link', { name: '손자 문서' }).getAttribute('href')).toBe('/wikis/12');
    await user.click(collapse);
    expect(within(tree).queryByRole('link', { name: '하위 문서' })).toBeNull();
    expect(within(tree).queryByRole('link', { name: '손자 문서' })).toBeNull();
    expect(document.querySelector('main i, main b')).toBeNull();
    expect(screen.getByRole('link', { name: '새 위키' }).getAttribute('href')).toBe('/spaces/7/wikis/new');
    expect(screen.getByRole('link', { name: '게시판' }).getAttribute('href')).toBe('/spaces/7/board');
    expect(screen.queryByRole('link', { name: '공간 설정' })).toBeNull();
    expect(screen.queryByRole('button', { name: '가입 신청' })).toBeNull();
    expect((screen.getByRole('img', { name: '<b>개발</b> 로고' }) as HTMLImageElement).getAttribute('src')).toBe(
      DEFAULT_SPACE_LOGO,
    );
  });

  it('메인: 맨 위 문서 20개 단위(처음 값, 57)로 페이지를 넘긴다', async () => {
    const user = userEvent.setup();
    renderAt('/spaces/7');
    await screen.findByRole('link', { name: '회의록' });
    expect(screen.getByText(/맨 위 문서 25건/)).toBeTruthy();
    await user.click(screen.getByRole('button', { name: '2페이지' }));
    expect(await screen.findByRole('link', { name: '둘째 페이지 문서' })).toBeTruthy();
    expect(fetchMock).toHaveBeenCalledWith('/api/spaces/7/wiki-tree?page=2&size=20', expect.anything());
  });

  it('메인: 위키 목록의 한 번에 볼 개수를 바꾸면 첫 페이지부터 그 개수로 읽는다(56)', async () => {
    const user = userEvent.setup();
    renderAt('/spaces/7');
    await screen.findByRole('link', { name: '회의록' });
    await user.click(screen.getByRole('button', { name: '2페이지' }));
    await screen.findByRole('link', { name: '둘째 페이지 문서' });
    await user.selectOptions(screen.getByRole('combobox', { name: '한 번에 볼 개수' }), '50');
    expect(await screen.findByRole('link', { name: '회의록' })).toBeTruthy();
    expect(fetchMock).toHaveBeenCalledWith('/api/spaces/7/wiki-tree?page=1&size=50', expect.anything());
    expect(screen.queryByRole('button', { name: '2페이지' })).toBeNull();
    expect(window.localStorage.getItem('taswiki.pageSize')).toBe('50');
  });

  it('메인: 다른 목록에서 마지막으로 고른 개수(브라우저 저장)로 위키 트리를 읽는다(57)', async () => {
    window.localStorage.setItem('taswiki.pageSize', '10');
    renderAt('/spaces/7');
    await screen.findByRole('link', { name: '회의록' });
    expect(fetchMock).toHaveBeenCalledWith('/api/spaces/7/wiki-tree?page=1&size=10', expect.anything());
    expect(screen.getByRole('button', { name: '3페이지' })).toBeTruthy();
  });

  it('메인: 관리자에게는 공간 설정·가입 관리, 신청할 수 있으면 가입 신청 버튼(실패하면 알림)', async () => {
    const user = userEvent.setup();
    space = detail({ canManage: true, canEdit: false, joinStatus: 'NONE', canRequestJoin: true });
    renderAt('/spaces/7');
    expect((await screen.findByRole('link', { name: '공간 설정' })).getAttribute('href')).toBe('/spaces/7/settings');
    expect(screen.getByRole('link', { name: '가입 관리' }).getAttribute('href')).toBe('/spaces/7/members');
    expect(screen.queryByRole('link', { name: '새 위키' })).toBeNull();
    await user.click(screen.getByRole('button', { name: '가입 신청' }));
    expect(await screen.findByText('이미 가입 신청한 공간입니다.')).toBeTruthy();
  });

  it('메인: 신청 대기 중이면 상태만 보여 준다', async () => {
    space = detail({ joinStatus: 'REQUESTED' });
    renderAt('/spaces/7');
    expect(await screen.findByText('가입 신청 대기 중')).toBeTruthy();
    expect(screen.queryByRole('button', { name: '가입 신청' })).toBeNull();
  });

  it('볼 권한이 없으면(403) 가입 신청을 보낼 수 있다', async () => {
    const user = userEvent.setup();
    renderAt('/spaces/9');
    expect(await screen.findByText('이 공간을 볼 권한이 없습니다')).toBeTruthy();
    await user.click(screen.getByRole('button', { name: '가입 신청' }));
    expect(await screen.findByText('가입 신청을 보냈습니다.')).toBeTruthy();
    expect(fetchMock).toHaveBeenCalledWith('/api/spaces/9/join-requests', expect.objectContaining({ method: 'POST' }));
    expect(fetchMock).not.toHaveBeenCalledWith(expect.stringContaining('/api/spaces/9/wiki-tree'), expect.anything());
    // 403이었던 정보는 다시 읽지 않는다(다시 읽으면 '불러오는 중'으로 돌아가 안내가 사라진다)
    await new Promise((r) => setTimeout(r, 50));
    expect(fetchMock.mock.calls.filter(([url]) => url === '/api/spaces/9')).toHaveLength(1);
    expect(screen.getByText('가입 신청을 보냈습니다.')).toBeTruthy();
  });

  it('정보: 관리자, 볼 수 있는·수정할 수 있는 그룹·회원', async () => {
    renderAt('/spaces/7/info');
    expect(await screen.findByText('개발팀', { exact: false })).toBeTruthy();
    const view = screen.getByLabelText('조회 권한');
    expect(within(view).getByText(/그룹 개발팀/)).toBeTruthy();
    const edit = screen.getByLabelText('수정 권한');
    expect(within(edit).getByText(/회원 홍길동/)).toBeTruthy();
    expect(screen.getByText('그룹 공개')).toBeTruthy();
    expect(screen.getByRole('link', { name: '공간 메인으로' }).getAttribute('href')).toBe('/spaces/7');
    await waitFor(() => expect(document.querySelector('main b')).toBeNull());
  });
});
