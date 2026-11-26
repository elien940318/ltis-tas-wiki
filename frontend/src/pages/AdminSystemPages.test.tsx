import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MantineProvider } from '@mantine/core';
import { Notifications } from '@mantine/notifications';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { AppRoutes, createQueryClient } from '../App';
import { menuTarget } from '../api/menus';

// 헤더 메뉴·메뉴 관리·접근 제어 (46-admin-system-screens)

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

const headerMenus = [
  { menuIdx: 1, name: '대시보드', url: '/app/dashboard', children: [] },
  {
    menuIdx: 2,
    name: '공간',
    url: null,
    children: [
      { menuIdx: 3, name: '전체 공간', url: '/app/spaces' },
      { menuIdx: 4, name: '옛 화면', url: '/user/old' },
      { menuIdx: 5, name: '<b>막힌 주소</b>', url: null },
    ],
  },
];

const adminMenus = [
  { menuIdx: 1, name: '대시보드', url: '/app/dashboard', safeUrl: true, orderIdx: 1, accessLevel: 1, useYn: 'Y', children: [] },
  {
    menuIdx: 2,
    name: '공간',
    url: '',
    safeUrl: true,
    orderIdx: 2,
    accessLevel: 0,
    useYn: 'Y',
    children: [
      { menuIdx: 3, name: '전체 공간', url: '/app/spaces', safeUrl: true, orderIdx: 1, accessLevel: 1, useYn: 'N' },
      { menuIdx: 6, name: '옛 스크립트', url: 'javascript:alert(1)', safeUrl: false, orderIdx: 2, accessLevel: 1, useYn: 'Y' },
    ],
  },
];

describe('헤더 메뉴·관리자 시스템 화면', () => {
  let fetchMock: ReturnType<typeof vi.fn>;

  const calls = (pred: (url: string, method: string) => boolean) =>
    fetchMock.mock.calls.filter(([u, init]) => pred(u as string, (init?.method as string) ?? 'GET'));
  const body = (pred: (url: string, method: string) => boolean) => JSON.parse(calls(pred)[0][1].body as string);

  beforeEach(() => {
    document.cookie = 'XSRF-TOKEN=abc';
    fetchMock = vi.fn((url: string, init: RequestInit = {}) => {
      const method = init.method ?? 'GET';
      if (url === '/api/me') return respond({ data: { userIdx: 1, userId: 'admin', nick: '관리자', grade: 9, admin: true, passwordChangeRequired: false } });
      if (url === '/api/menus') return respond({ data: headerMenus });
      if (url === '/api/admin/menus' && method === 'GET') return respond({ data: adminMenus });
      if (url === '/api/admin/menus' && method === 'POST') return respond({ data: { menuIdx: 9 } });
      if (url.startsWith('/api/admin/menus/')) return respond({ data: { message: 'ok' } });
      if (url === '/api/admin/access' && method === 'GET') {
        return respond({ data: { currentIp: '10.0.0.1', items: [{ accessIdx: 7, ip: '10.0.0.5', createdByNick: '관리자', createdAt: '2026-11-26 10:00:00' }] } });
      }
      if (url.startsWith('/api/admin/access')) return respond({ data: { message: 'ok' } });
      return respond({ error: { code: 'NOT_FOUND', message: url } }, 404);
    });
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
  });

  it('메뉴 주소: 화면 안 이동·일반 링크·막을 주소', () => {
    expect(menuTarget('/app/spaces?scope=owned')).toEqual({ to: '/spaces?scope=owned' });
    expect(menuTarget('/app')).toEqual({ to: '/' });
    expect(menuTarget('/space/1')).toEqual({ href: '/space/1' });
    expect(menuTarget('javascript:alert(1)')).toBeNull();
    expect(menuTarget('//example.invalid')).toBeNull();
    expect(menuTarget('/a b')).toBeNull();
    expect(menuTarget(null)).toBeNull();
  });

  it('헤더: 메뉴 데이터로 그리고 하위 메뉴는 펼침, 주소 없는 메뉴는 링크가 아니다', async () => {
    const user = userEvent.setup();
    renderAt('/admin/access');
    const nav = await screen.findByRole('navigation', { name: '주 메뉴' });
    expect((await within(nav).findByRole('link', { name: '대시보드' })).getAttribute('href')).toBe('/dashboard');
    // 50: 관리자 링크는 헤더 둘째 줄(사용자 메뉴)에. 로고는 대시보드
    expect(within(screen.getByRole('navigation', { name: '사용자 메뉴' })).getByRole('link', { name: '관리자' })).toBeTruthy();
    expect(within(nav).queryByRole('link', { name: '관리자' })).toBeNull();
    expect(screen.getByRole('link', { name: 'TAS Wiki' }).getAttribute('href')).toBe('/dashboard');
    await user.click(within(nav).getByRole('button', { name: '공간' }));
    const menu = await screen.findByRole('menu');
    expect(within(menu).getByRole('menuitem', { name: '전체 공간' }).getAttribute('href')).toBe('/spaces');
    expect(within(menu).getByRole('menuitem', { name: '옛 화면' }).getAttribute('href')).toBe('/user/old');
    const blocked = within(menu).getByRole('menuitem', { name: '<b>막힌 주소</b>' }); // 이름은 글자로
    expect(blocked.getAttribute('href')).toBeNull();
  });

  it('비밀번호 변경이 필요한 회원은 헤더 메뉴를 부르지 않는다(변경 화면 반복 이동 방지)', async () => {
    fetchMock.mockImplementation((url: string) => {
      if (url === '/api/me') return respond({ data: { userIdx: 5, userId: 'u5', nick: '회원', grade: 1, admin: false, passwordChangeRequired: true } });
      return respond({ error: { code: 'PASSWORD_CHANGE_REQUIRED', message: '비밀번호를 바꾸세요.' } }, 403);
    });
    renderAt('/my/password');
    expect(await screen.findByText('비밀번호를 바꿔야 합니다')).toBeTruthy();
    expect(calls((u) => u === '/api/menus').length).toBe(0);
  });

  it('메뉴 관리: 목록(숨김·안전하지 않은 주소 표시), 하위 메뉴 만들기 본문, 고치기, 지우기 확인', async () => {
    const user = userEvent.setup();
    renderAt('/admin/menus');
    const table = await screen.findByRole('table', { name: '헤더 메뉴 목록' });
    expect(within(table).getByText('숨김')).toBeTruthy();
    expect(within(table).getByText('링크로 쓰지 않는 주소')).toBeTruthy();

    await user.click(within(table).getByRole('button', { name: '공간 하위 메뉴 만들기' }));
    let dialog = await screen.findByRole('dialog', { name: '메뉴 만들기' });
    expect(within(dialog).getByText('상위 메뉴: 공간')).toBeTruthy();
    await user.type(within(dialog).getByLabelText(/^메뉴 이름/), '키워드');
    expect((within(dialog).getByRole('button', { name: '저장' }) as HTMLButtonElement).disabled).toBe(true); // 하위 메뉴는 주소 필요
    await user.type(within(dialog).getByLabelText(/^주소/), '/app/tags');
    await user.click(within(dialog).getByRole('button', { name: '저장' }));
    await waitFor(() => expect(calls((u, m) => u === '/api/admin/menus' && m === 'POST').length).toBe(1));
    expect(body((u, m) => u === '/api/admin/menus' && m === 'POST')).toEqual({ name: '키워드', url: '/app/tags', orderIdx: 1, accessLevel: 1, useYn: 'Y', parentIdx: 2 });
    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());

    await user.click(within(table).getByRole('button', { name: '전체 공간 고치기' }));
    dialog = await screen.findByRole('dialog', { name: '메뉴 고치기' });
    await user.selectOptions(within(dialog).getByLabelText('헤더에 보이기'), 'Y');
    await user.click(within(dialog).getByRole('button', { name: '저장' }));
    await waitFor(() => expect(calls((u, m) => u === '/api/admin/menus/3' && m === 'PUT').length).toBe(1));
    expect(body((u, m) => u === '/api/admin/menus/3' && m === 'PUT')).toEqual({ name: '전체 공간', url: '/app/spaces', orderIdx: 1, accessLevel: 1, useYn: 'Y' });
    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());

    await user.click(within(table).getByRole('button', { name: '대시보드 지우기' }));
    const confirm = await screen.findByRole('dialog', { name: '메뉴 삭제' });
    await user.click(within(confirm).getByRole('button', { name: '지우기' }));
    await waitFor(() => expect(calls((u, m) => u === '/api/admin/menus/1' && m === 'DELETE').length).toBe(1));
  });

  it('접근 제어: 내 주소 안내, 막기 본문, 풀기 확인', async () => {
    const user = userEvent.setup();
    renderAt('/admin/access');
    expect(await screen.findByText('10.0.0.1')).toBeTruthy();
    await user.type(screen.getByLabelText('IP 주소'), ' 10.0.0.9 ');
    await user.click(screen.getByRole('button', { name: '막기' }));
    await waitFor(() => expect(calls((u, m) => u === '/api/admin/access' && m === 'POST').length).toBe(1));
    expect(body((u, m) => u === '/api/admin/access' && m === 'POST')).toEqual({ ip: '10.0.0.9' });
    await user.click(screen.getByRole('button', { name: '10.0.0.5 풀기' }));
    const confirm = await screen.findByRole('dialog', { name: '차단 풀기' });
    await user.click(within(confirm).getByRole('button', { name: '풀기' }));
    await waitFor(() => expect(calls((u, m) => u === '/api/admin/access/7' && m === 'DELETE').length).toBe(1));
  });
});
