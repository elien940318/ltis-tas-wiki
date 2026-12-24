import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MantineProvider } from '@mantine/core';
import { Notifications, notifications } from '@mantine/notifications';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter, useLocation } from 'react-router';
import { AppRoutes, createQueryClient } from '../App';
import { buildMenuTree, initialExpandDepth } from '../components/SemuMenuTree';
import type { SemuMenu } from '../api/semuMenus';

// 대시보드 (39-dashboard-screen)

function respond(body: unknown, status = 200) {
  return Promise.resolve(new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } }));
}

function Where() {
  return <div data-testid="where">{useLocation().pathname}</div>;
}

function renderAt(path: string) {
  return render(
    <MantineProvider env="test">
      <Notifications />
      <QueryClientProvider client={createQueryClient()}>
        <MemoryRouter initialEntries={[path]}>
          <AppRoutes />
          <Where />
        </MemoryRouter>
      </QueryClientProvider>
    </MantineProvider>,
  );
}

const wiki = (i: number, extra: object = {}) => ({
  wikiIdx: i,
  title: `위키 ${i}`,
  spaceIdx: 1,
  viewPrivacy: 'ALLGROUP',
  authorIdx: 5,
  authorNick: '다른 회원',
  createdAt: '2026-11-25 10:00:00',
  favorited: false,
  ...extra,
});

// 메뉴별 위키 트리(96-semu-menu-tree, R-096): 맨 위 → 부서 → 화면 메뉴 2개(하나만 위키 연결)
const semuMenus = [
  { menuId: 'R', parentId: null, name: '예시 업무', menuNo: null, level: '1', seq: 1, wikiIdx: null },
  { menuId: 'C1', parentId: 'R', name: '물건관리', menuNo: null, level: '2', seq: 1, wikiIdx: null },
  { menuId: 'L1', parentId: 'C1', name: '토지물건관리', menuNo: '1001', level: '3', seq: 1, wikiIdx: 30 },
  { menuId: 'L2', parentId: 'C1', name: '건물물건관리', menuNo: '1002', level: '3', seq: 2, wikiIdx: null },
];

// 메뉴가 많으면 처음 펼치는 깊이를 줄인다(97, R-097): 맨 위 10 → 각 10 → 각 10(1,110개)
describe('메뉴 트리 처음 펼침 깊이', () => {
  const many: SemuMenu[] = [];
  for (let a = 0; a < 10; a++) {
    many.push({ menuId: `A${a}`, parentId: null, name: null, menuNo: null, level: '1', seq: null, wikiIdx: null });
    for (let b = 0; b < 10; b++) {
      many.push({ menuId: `A${a}${b}`, parentId: `A${a}`, name: null, menuNo: null, level: '2', seq: null, wikiIdx: null });
      for (let c = 0; c < 10; c++) {
        many.push({ menuId: `A${a}${b}${c}`, parentId: `A${a}${b}`, name: null, menuNo: null, level: '3', seq: null, wikiIdx: null });
      }
    }
  }

  it('적으면 최대 깊이까지, 많으면 한도 안에서 멈춘다', () => {
    expect(initialExpandDepth(buildMenuTree(semuMenus), 2, 200)).toBe(2);
    expect(initialExpandDepth(buildMenuTree(many), 2, 200)).toBe(1);
    expect(initialExpandDepth(buildMenuTree(many), 2, 5)).toBe(0);
    expect(initialExpandDepth(buildMenuTree(many), 2, 2000)).toBe(2);
  });
});

describe('대시보드', () => {
  let fetchMock: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    document.cookie = 'XSRF-TOKEN=abc';
    window.localStorage.clear();
    fetchMock = vi.fn((url: string, init: RequestInit = {}) => {
      const method = init.method ?? 'GET';
      if (url === '/api/me') return respond({ data: { userIdx: 2, userId: 'u', nick: '사용자', grade: 1, admin: false, passwordChangeRequired: false } });
      if (url === '/api/dashboard') {
        return respond({
          data: {
            spaceCount: 3,
            wikiCount: 12,
            ranking: {
              agree: [{ wikiIdx: 9, title: '공감 많은 글', count: 4 }],
              favorite: [],
              point: [{ userIdx: 2, nick: '사용자', point: 30 }],
            },
          },
        });
      }
      if (url === '/api/dashboard/recent-wikis?page=1') {
        return respond({ data: { page: 1, hasMore: true, items: [wiki(1, { title: '<b>굵게</b>' }), wiki(2, { favorited: true, authorIdx: 2, authorNick: '사용자' })] } });
      }
      if (url === '/api/dashboard/recent-wikis?page=2') return respond({ data: { page: 2, hasMore: false, items: [wiki(3)] } });
      if (url === '/api/dashboard/all-wikis?page=1') return respond({ data: { page: 1, hasMore: false, items: [] } });
      if (url === '/api/dashboard/spaces?page=1') {
        return respond({ data: { page: 1, hasMore: false, items: [{ spaceIdx: 4, name: '개발', viewPrivacy: 'USER', creatorIdx: 5, creatorNick: '다른 회원', createdAt: '2026-11-24 09:00:00', favorited: false }] } });
      }
      if (url === '/api/dashboard/notices?page=1') {
        return respond({ data: { page: 1, hasMore: false, items: [{ postIdx: 31, spaceIdx: 4, spaceName: '개발', title: '공지 글', authorNick: 'a', createdAt: '2026-11-25 08:00:00' }] } });
      }
      if (url === '/api/dashboard/updates?page=1') {
        return respond({
          data: { page: 1, hasMore: false, items: [{ wikiIdx: 7, title: '고친 글', authorIdx: 5, authorNick: '다른 회원', profileImage: null, updatedAt: '2026-11-25 11:00:00', excerpt: '<script>요약</script>' }] },
        });
      }
      if (url === '/api/tags') return respond({ data: [{ tag: '설계', wikiCount: 2 }] });
      if (url === '/api/semu-menus') return respond({ data: semuMenus });
      if (url.startsWith('/api/semu-menus/') && method === 'PUT') {
        return respond({ data: JSON.parse(init.body as string) as { wikiIdx: number | null } });
      }
      if (url === '/api/wikis/1/favorite' && method === 'POST') return respond({ data: { added: true } });
      if (url === '/api/friends' && method === 'POST') return respond({ data: { message: '인맥으로 추가했습니다.' } });
      return respond({ error: { code: 'NOT_FOUND', message: '없음' } }, 404);
    });
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => {
    cleanup();
    notifications.clean();
    vi.unstubAllGlobals();
  });

  it('첫 화면(/)은 대시보드, 상자와 수·랭킹·키워드', async () => {
    renderAt('/');
    await waitFor(() => expect(screen.getByTestId('where').textContent).toBe('/dashboard'));
    const recent = await screen.findByRole('region', { name: '최근 위키 목록' });
    expect(await within(recent).findByRole('link', { name: '<b>굵게</b>' })).toBeTruthy(); // 글자로
    expect(within(recent).getByRole('link', { name: '<b>굵게</b>' }).getAttribute('href')).toBe('/wikis/1');
    expect(await screen.findByText('총 공간 3개, 위키 12개')).toBeTruthy();
    expect(within(screen.getByRole('region', { name: '최근 생성된 공간' })).getByText('구성원 공개')).toBeTruthy();
    const notice = await screen.findByRole('link', { name: '공지 글' });
    expect(notice.getAttribute('href')).toBe('/spaces/4/board/31');
    expect(await screen.findByText('<script>요약</script>')).toBeTruthy();
    expect(document.querySelector('script')).toBeNull();
    expect(screen.getByRole('region', { name: '베스트 공감 Top 5' })).toBeTruthy();
    expect(screen.getByText('베스트 즐겨찾기 내역이 없습니다.')).toBeTruthy();
    expect(within(screen.getByRole('region', { name: '전체 위키' })).getByText('등록된 위키 목록이 없습니다.')).toBeTruthy();
    const tag = await screen.findByRole('link', { name: '설계 2' });
    expect(tag.getAttribute('href')).toBe('/tags?tag=%EC%84%A4%EA%B3%84');
  });

  it('더 보기로 다음 5건을 이어 붙이고 접기', async () => {
    const user = userEvent.setup();
    renderAt('/dashboard');
    const recent = await screen.findByRole('region', { name: '최근 위키 목록' });
    await within(recent).findByRole('link', { name: '위키 2' });
    await user.click(within(recent).getByRole('button', { name: '더 보기' }));
    await within(recent).findByRole('link', { name: '위키 3' });
    expect(within(recent).queryByRole('button', { name: '더 보기' })).toBeNull();
    await user.click(within(recent).getByRole('button', { name: '접기' }));
    await waitFor(() => expect(within(recent).queryByRole('link', { name: '위키 3' })).toBeNull());
    expect(within(recent).getByRole('button', { name: '더 보기' })).toBeTruthy();
  });

  it('위키 즐겨찾기 별(POST), 회원 이름의 인맥 추가(POST), 자기 이름은 메뉴 없음', async () => {
    const user = userEvent.setup();
    renderAt('/dashboard');
    const recent = await screen.findByRole('region', { name: '최근 위키 목록' });
    await user.click(await within(recent).findByRole('button', { name: '<b>굵게</b> 즐겨찾기 추가' }));
    await waitFor(() => expect(fetchMock.mock.calls.some(([u, i]) => u === '/api/wikis/1/favorite' && i?.method === 'POST')).toBe(true));
    expect(within(recent).getByRole('button', { name: '위키 2 즐겨찾기 해제' })).toBeTruthy();

    await user.click(within(recent).getAllByRole('button', { name: '다른 회원 메뉴' })[0]);
    await user.click(await screen.findByRole('menuitem', { name: '인맥 추가' }));
    await screen.findByText('인맥으로 추가했습니다.');
    const call = fetchMock.mock.calls.find(([u]) => u === '/api/friends');
    expect(JSON.parse(call![1].body as string)).toEqual({ targetUserIdx: 5 });
    expect(within(recent).queryByRole('button', { name: '사용자 메뉴' })).toBeNull();
  });
  it('메뉴별 위키: 최근 생성된 공간 아래, 2단계까지 펼친 트리, 더블클릭하면 연결 위키로', async () => {
    const user = userEvent.setup();
    renderAt('/dashboard');
    const box = await screen.findByRole('region', { name: '메뉴별 위키' });
    const regions = screen.getAllByRole('region').map((r) => r.getAttribute('aria-label'));
    expect(regions.indexOf('메뉴별 위키')).toBe(regions.indexOf('최근 생성된 공간') + 1);
    const leaf = await within(box).findByText('[1001]토지물건관리');
    expect(within(box).getByText('(위키 30)')).toBeTruthy();
    expect(within(box).getByText('[1002]건물물건관리')).toBeTruthy();
    await user.dblClick(leaf);
    await waitFor(() => expect(screen.getByTestId('where').textContent).toBe('/wikis/30'));
  });

  it('메뉴별 위키: 마우스를 올리면 전체 이름(97, R-097)', async () => {
    renderAt('/dashboard');
    const box = await screen.findByRole('region', { name: '메뉴별 위키' });
    const linked = await within(box).findByText('[1001]토지물건관리');
    expect(linked.closest('[title]')?.getAttribute('title')).toBe('[1001]토지물건관리 (위키 30)\n더블클릭하면 위키로 이동');
    expect(within(box).getByText('[1002]건물물건관리').closest('[title]')?.getAttribute('title')).toBe('[1002]건물물건관리');
  });

  it('메뉴별 위키: 연결이 없는 메뉴를 더블클릭하면 안내만', async () => {
    const user = userEvent.setup();
    renderAt('/dashboard');
    const box = await screen.findByRole('region', { name: '메뉴별 위키' });
    await user.dblClick(await within(box).findByText('[1002]건물물건관리'));
    expect(await screen.findByText('연결된 위키가 없습니다')).toBeTruthy();
    expect(screen.getByTestId('where').textContent).toBe('/dashboard');
  });

  it('메뉴별 위키: 메뉴를 고르고 위키 번호를 저장(PUT, CSRF 헤더)', async () => {
    const user = userEvent.setup();
    renderAt('/dashboard');
    const box = await screen.findByRole('region', { name: '메뉴별 위키' });
    await user.click(await within(box).findByText('[1002]건물물건관리'));
    expect((within(box).getByLabelText('선택메뉴명') as HTMLInputElement).value).toBe('[1002]건물물건관리');
    expect((within(box).getByLabelText('메뉴ID') as HTMLInputElement).value).toBe('L2');
    const input = within(box).getByLabelText('위키번호');
    await user.type(input, '12a');
    expect(within(box).getByText('숫자만')).toBeTruthy();
    expect(within(box).getByRole('button', { name: '저장' }).hasAttribute('disabled')).toBe(true);
    await user.clear(input);
    await user.type(input, '31');
    await user.click(within(box).getByRole('button', { name: '저장' }));
    expect(await screen.findByText('저장했습니다')).toBeTruthy();
    const call = fetchMock.mock.calls.find(([u, i]) => u === '/api/semu-menus/L2/wiki' && (i as RequestInit | undefined)?.method === 'PUT');
    expect(JSON.parse(call![1].body as string)).toEqual({ wikiIdx: 31 });
    expect(new Headers(call![1].headers).get('X-XSRF-TOKEN')).toBe('abc');
  });

  it('메뉴별 위키: 상자를 접고 펼치며 브라우저에 기억', async () => {
    const user = userEvent.setup();
    renderAt('/dashboard');
    const box = await screen.findByRole('region', { name: '메뉴별 위키' });
    await within(box).findByText('[1001]토지물건관리');
    await user.click(within(box).getByRole('button', { name: '접기' }));
    expect(within(box).getByRole('button', { name: '펼치기' }).getAttribute('aria-expanded')).toBe('false');
    expect(window.localStorage.getItem('taswiki.semuTree.open')).toBe('false');
    expect(within(box).queryByRole('button', { name: '모두 펼치기' })).toBeNull();
    await user.click(within(box).getByRole('button', { name: '펼치기' }));
    expect(window.localStorage.getItem('taswiki.semuTree.open')).toBe('true');
  });
});
