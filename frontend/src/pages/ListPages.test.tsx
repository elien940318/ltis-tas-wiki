import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MantineProvider } from '@mantine/core';
import { Notifications, notifications } from '@mantine/notifications';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { AppRoutes, createQueryClient } from '../App';
import type { WikiListItem } from '../api/lists';

// 내 위키·검색·키워드·템플릿 화면 (34-wiki-list-screens)
// CodeMirror는 jsdom에서 입력을 흉내 내기 어려워 글상자로 바꾼다(WikiPages.test와 같음)
vi.mock('../markdown/MarkdownEditor', () => ({
  MarkdownEditor: ({ value, onChange }: { value: string; onChange: (v: string) => void }) => (
    <textarea aria-label="본문(마크다운)" value={value} onChange={(e) => onChange(e.currentTarget.value)} />
  ),
}));

const me = { userIdx: 2, userId: 'user@taswiki.local', nick: '사용자', grade: 1, admin: false, passwordChangeRequired: false };

function item(over: Partial<WikiListItem>): WikiListItem {
  return {
    wikiIdx: 1,
    spaceIdx: 1,
    spaceName: '공간',
    title: '제목',
    format: 'MARKDOWN',
    revision: 1,
    authorNick: '사용자',
    viewCount: 3,
    agreeCount: 0,
    createdAt: '2026-11-25 10:00:00',
    updatedAt: '2026-11-25 11:00:00',
    ...over,
  };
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

describe('위키 목록 화면', () => {
  let fetchMock: ReturnType<typeof vi.fn>;
  let templates: { templateIdx: number; name: string; authorIdx: number; authorNick: string; createdAt: string; canDelete: boolean; canEdit: boolean }[];

  beforeEach(() => {
    window.localStorage.clear(); // 고른 개수(56)가 테스트 사이에 남지 않게
    document.cookie = 'XSRF-TOKEN=abc';
    templates = [
      { templateIdx: 5, name: '회의록', authorIdx: 2, authorNick: '사용자', createdAt: '2026-11-25 09:00:00', canDelete: true, canEdit: true },
      { templateIdx: 6, name: '남의 템플릿', authorIdx: 1, authorNick: '관리자', createdAt: '2026-11-25 09:30:00', canDelete: false, canEdit: false },
    ];
    fetchMock = vi.fn((url: string, init: RequestInit = {}) => {
      const method = init.method ?? 'GET';
      if (url === '/api/me') return respond({ data: me });
      if (url === '/api/me/wikis') {
        return respond({
          data: [
            item({ wikiIdx: 21, spaceIdx: 1, spaceName: '<b>개발</b>', title: '<i>설계</i>', revision: 3 }),
            item({ wikiIdx: 22, spaceIdx: 1, spaceName: '<b>개발</b>', title: '옛 문서', format: 'GLIDER' }),
            item({ wikiIdx: 30, spaceIdx: 2, spaceName: '운영', title: '배포 절차' }),
          ],
        });
      }
      if (url.startsWith('/api/search/wikis?q=')) {
        const q = decodeURIComponent(url.slice('/api/search/wikis?q='.length));
        return respond({ data: { query: q, items: [item({ wikiIdx: 40, title: `${q} 결과` })], truncated: q === '많음' } });
      }
      if (url === '/api/tags') return respond({ data: [{ tag: 'c++/stl', wikiCount: 2 }, { tag: '배포', wikiCount: 1 }] });
      if (url.startsWith('/api/tags/wikis?tag=')) {
        const tag = decodeURIComponent(url.slice('/api/tags/wikis?tag='.length));
        return respond({ data: { query: tag, items: [item({ wikiIdx: 50, title: `${tag} 문서` })], truncated: false } });
      }
      if (url === '/api/markdown/templates' && method === 'GET') return respond({ data: templates });
      if (url === '/api/markdown/templates' && method === 'POST') return respond({ data: { templateIdx: 9 } });
      if (url === '/api/markdown/templates/5' && method === 'GET') {
        return respond({ data: { templateIdx: 5, name: '회의록', markdown: '## 참석자', authorIdx: 2, canEdit: true, canDelete: true } });
      }
      if (url === '/api/markdown/templates/6' && method === 'GET') {
        return respond({ data: { templateIdx: 6, name: '남의 템플릿', markdown: '## 남의 것', authorIdx: 1, canEdit: false, canDelete: false } });
      }
      if (url === '/api/markdown/templates/5' && method === 'PUT') return respond({ data: { templateIdx: 5 } });
      if (url === '/api/markdown/templates/5' && method === 'DELETE') {
        templates = templates.filter((t) => t.templateIdx !== 5);
        return respond({ data: null });
      }
      if (url === '/api/markdown/render') return respond({ data: { html: '<h2 id="참석자">참석자</h2>', headings: [], mermaidCount: 0 } });
      return respond({ error: { code: 'NOT_FOUND', message: '없음' } }, 404);
    });
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => {
    cleanup();
    notifications.clean();
    vi.unstubAllGlobals();
  });

  it('내 위키: 공간별로 묶고, 제목·공간 이름은 글자로, 위키는 화면 안 보기로 연다', async () => {
    renderAt('/my/wikis');
    const dev = await screen.findByRole('region', { name: '공간 <b>개발</b>' });
    expect(within(dev).getByRole('link', { name: '<i>설계</i>' }).getAttribute('href')).toBe('/wikis/21');
    expect(within(dev).getByText('옛 형식')).toBeTruthy();
    expect(within(dev).getByRole('link', { name: '<b>개발</b>' }).getAttribute('href')).toBe('/spaces/1');
    expect(within(dev).getByText(/rev\.3/)).toBeTruthy();
    expect(screen.getByRole('region', { name: '공간 운영' })).toBeTruthy();
    expect(document.querySelector('main i, main b')).toBeNull();
  });

  it('내 위키: 20건씩 나누고, 한 번에 볼 개수를 바꾸면 첫 페이지부터 그 개수로, 다시 열어도 기억한다(56)', async () => {
    const many = Array.from({ length: 45 }, (_, i) => item({ wikiIdx: 100 + i, title: `문서 ${i + 1}` }));
    const base = fetchMock.getMockImplementation() as (url: string, init?: RequestInit) => Promise<Response>;
    fetchMock.mockImplementation((url: string, init?: RequestInit) => (url === '/api/me/wikis' ? respond({ data: many }) : base(url, init)));
    const user = userEvent.setup();
    const view = renderAt('/my/wikis');
    expect(await screen.findByRole('link', { name: '문서 1' })).toBeTruthy();
    expect(screen.getByRole('link', { name: '문서 20' })).toBeTruthy();
    expect(screen.queryByRole('link', { name: '문서 21' })).toBeNull();
    expect(screen.getByText('45건')).toBeTruthy(); // 건수는 전체

    await user.click(screen.getByRole('button', { name: '3페이지' }));
    expect(await screen.findByRole('link', { name: '문서 41' })).toBeTruthy();
    expect(screen.queryByRole('link', { name: '문서 1' })).toBeNull();

    const select = screen.getByRole('combobox', { name: '한 번에 볼 개수' });
    expect((select as HTMLSelectElement).value).toBe('20');
    await user.selectOptions(select, '50');
    expect(await screen.findByRole('link', { name: '문서 1' })).toBeTruthy();
    expect(screen.getByRole('link', { name: '문서 45' })).toBeTruthy();
    expect(screen.queryByRole('button', { name: '2페이지' })).toBeNull();
    expect(window.localStorage.getItem('taswiki.pageSize')).toBe('50');

    view.unmount();
    renderAt('/my/wikis');
    expect(await screen.findByRole('link', { name: '문서 45' })).toBeTruthy();
  });

  it('내 위키: 10건 이하면 페이지 번호·개수 선택이 없다', async () => {
    renderAt('/my/wikis');
    await screen.findByRole('region', { name: '공간 운영' });
    expect(screen.queryByRole('combobox', { name: '한 번에 볼 개수' })).toBeNull();
    expect(document.querySelector('[aria-label="내 위키 페이지"]')).toBeNull();
  });

  it('검색: 주소의 검색어로 찾고, 헤더 검색창은 검색 화면으로 보낸다', async () => {
    const user = userEvent.setup();
    renderAt('/search?q=회의 록');
    expect((await screen.findByRole('link', { name: '회의 록 결과' })).getAttribute('href')).toBe('/wikis/40');
    expect(fetchMock).toHaveBeenCalledWith('/api/search/wikis?q=%ED%9A%8C%EC%9D%98%20%EB%A1%9D', expect.anything());
    expect(screen.getByText(/검색 결과 1건/)).toBeTruthy();

    await user.type(screen.getByRole('textbox', { name: '검색어 입력' }), '많음{Enter}');
    expect(await screen.findByRole('link', { name: '많음 결과' })).toBeTruthy();
    expect(screen.getByText(/더 있습니다/)).toBeTruthy();
    expect((screen.getByRole('textbox', { name: '검색어' }) as HTMLInputElement).value).toBe('많음');
  });

  it('검색: 검색어가 없으면 부르지 않는다', async () => {
    renderAt('/search');
    expect(await screen.findByText('검색어를 입력하세요.')).toBeTruthy();
    expect(fetchMock.mock.calls.some(([url]) => String(url).startsWith('/api/search'))).toBe(false);
  });

  it('키워드: 문서 수와 함께 보여 주고, 고르면 그 키워드의 위키를 읽는다(특수 문자 인코딩)', async () => {
    const user = userEvent.setup();
    renderAt('/tags');
    await user.click(await screen.findByText('c++/stl (2)'));
    expect((await screen.findByRole('link', { name: 'c++/stl 문서' })).getAttribute('href')).toBe('/wikis/50');
    expect(fetchMock).toHaveBeenCalledWith('/api/tags/wikis?tag=c%2B%2B%2Fstl', expect.anything());
  });

  it('템플릿: 목록에서 지울 수 있는 것만 삭제 버튼, 지우면 목록을 다시 읽는다', async () => {
    const user = userEvent.setup();
    renderAt('/templates');
    expect((await screen.findByRole('link', { name: '회의록' })).getAttribute('href')).toBe('/templates/5');
    expect(screen.queryByRole('button', { name: '남의 템플릿 삭제' })).toBeNull();
    // 고치기도 작성자·관리자만(81, R-082)
    expect(screen.getByRole('link', { name: '회의록 수정' }).getAttribute('href')).toBe('/templates/5/edit');
    expect(screen.queryByRole('link', { name: '남의 템플릿 수정' })).toBeNull();

    await user.click(screen.getByRole('button', { name: '회의록 삭제' }));
    await user.click(await screen.findByRole('button', { name: '지우기' }));
    await waitFor(() => expect(screen.queryByRole('link', { name: '회의록' })).toBeNull());
    const del = fetchMock.mock.calls.find(([url, init]) => url === '/api/markdown/templates/5' && init?.method === 'DELETE');
    expect((del![1].headers as Record<string, string>)['X-XSRF-TOKEN']).toBe('abc');
  });

  it('템플릿 보기: 본문은 서버가 그린 html로', async () => {
    renderAt('/templates/5');
    expect(await screen.findByRole('heading', { name: '회의록', level: 2 })).toBeTruthy();
    const body = await screen.findByLabelText('템플릿 본문');
    expect(within(body).getByRole('heading', { name: '참석자' })).toBeTruthy();
    const render = fetchMock.mock.calls.find(([url]) => url === '/api/markdown/render');
    expect(JSON.parse(render![1].body as string)).toEqual({ markdown: '## 참석자' });
    expect(screen.getByRole('link', { name: '수정' }).getAttribute('href')).toBe('/templates/5/edit');
    expect(screen.getByRole('button', { name: '삭제' })).toBeTruthy();
  });

  it('템플릿 보기: 고칠 수 없으면 수정·삭제 단추가 없다(81)', async () => {
    renderAt('/templates/6');
    expect(await screen.findByRole('heading', { name: '남의 템플릿', level: 2 })).toBeTruthy();
    expect(screen.queryByRole('link', { name: '수정' })).toBeNull();
    expect(screen.queryByRole('button', { name: '삭제' })).toBeNull();
  });

  it('템플릿 수정: 저장된 이름·원문으로 시작해 PUT으로 저장하고 보기로 간다(81, R-082)', async () => {
    const user = userEvent.setup();
    renderAt('/templates/5/edit');
    expect(await screen.findByRole('heading', { name: '템플릿 수정', level: 2 })).toBeTruthy();
    const nameInput = screen.getByRole('textbox', { name: /템플릿 이름/ }) as HTMLInputElement;
    expect(nameInput.value).toBe('회의록');
    expect(screen.getByRole('textbox', { name: '본문(마크다운)' }).textContent).toContain('## 참석자');
    expect(screen.getByRole('link', { name: '취소' }).getAttribute('href')).toBe('/templates/5');
    await user.clear(nameInput);
    await user.type(nameInput, '주간 회의록');
    await user.click(screen.getByRole('button', { name: '저장' }));
    await waitFor(() =>
      expect(fetchMock.mock.calls.some(([url, init]) => url === '/api/markdown/templates/5' && init?.method === 'PUT')).toBe(true),
    );
    const put = fetchMock.mock.calls.find(([url, init]) => url === '/api/markdown/templates/5' && init?.method === 'PUT');
    expect(JSON.parse(put![1].body as string)).toEqual({ name: '주간 회의록', markdown: '## 참석자' });
    expect((put![1].headers as Record<string, string>)['X-XSRF-TOKEN']).toBe('abc');
    expect(await screen.findByLabelText('템플릿 본문')).toBeTruthy();
  });

  it('템플릿 수정: 고칠 권한이 없으면 안내만 보이고 저장 단추가 없다(81)', async () => {
    renderAt('/templates/6/edit');
    expect(await screen.findByText('이 템플릿을 고칠 권한이 없습니다')).toBeTruthy();
    expect(screen.queryByRole('button', { name: '저장' })).toBeNull();
    expect(screen.getByRole('link', { name: '템플릿 보기로' }).getAttribute('href')).toBe('/templates/6');
  });

  it('새 템플릿: 이름과 원문을 저장하고 보기로 간다', async () => {
    const user = userEvent.setup();
    renderAt('/templates/new');
    const save = await screen.findByRole('button', { name: '저장' });
    expect((save as HTMLButtonElement).disabled).toBe(true);
    await user.type(screen.getByRole('textbox', { name: /템플릿 이름/ }), '주간 보고');
    await user.type(screen.getByRole('textbox', { name: '본문(마크다운)' }), '## 이번 주');
    await user.click(save);
    await waitFor(() =>
      expect(fetchMock.mock.calls.some(([url, init]) => url === '/api/markdown/templates' && init?.method === 'POST')).toBe(true),
    );
    const post = fetchMock.mock.calls.find(([url, init]) => url === '/api/markdown/templates' && init?.method === 'POST');
    expect(JSON.parse(post![1].body as string)).toEqual({ name: '주간 보고', markdown: '## 이번 주' });
    await waitFor(() => expect(fetchMock).toHaveBeenCalledWith('/api/markdown/templates/9', expect.anything()));
  });
});
