import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MantineProvider } from '@mantine/core';
import { Notifications } from '@mantine/notifications';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { AppRoutes, createQueryClient } from '../App';

// 관리자 회원·그룹 (45-admin-member-screens)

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

const member = (userIdx: number, nick: string, extra: Record<string, unknown> = {}) => ({
  userIdx,
  userId: `u${userIdx}@x.test`,
  nick,
  name: '이름',
  grade: 1,
  point: 5,
  techYn: 'N',
  authYn: 'Y',
  away: 'N',
  joinedAt: '2026-11-20 10:00:00',
  visitedAt: null,
  ...extra,
});

const groups = [
  { groupIdx: 1, name: '기본그룹', type: '1', info: '기본', ownerIdx: 1, ownerNick: '관리자', required: 1, memberCount: 3, createdAt: null },
  { groupIdx: 2, name: '<i>총무팀</i>', type: '0', info: null, ownerIdx: 3, ownerNick: '팀장', required: 0, memberCount: 1, createdAt: null },
];

describe('관리자 회원·그룹 화면', () => {
  let fetchMock: ReturnType<typeof vi.fn>;

  const calls = (pred: (url: string, method: string) => boolean) =>
    fetchMock.mock.calls.filter(([u, init]) => pred(u as string, (init?.method as string) ?? 'GET'));
  const body = (pred: (url: string, method: string) => boolean) => JSON.parse(calls(pred)[0][1].body as string);

  beforeEach(() => {
    document.cookie = 'XSRF-TOKEN=abc';
    fetchMock = vi.fn((url: string, init: RequestInit = {}) => {
      const method = init.method ?? 'GET';
      if (url === '/api/me') return respond({ data: { userIdx: 1, userId: 'admin', nick: '관리자', grade: 9, admin: true, passwordChangeRequired: false } });
      if (url === '/api/admin/groups' && method === 'GET') return respond({ data: groups });
      if (url === '/api/admin/groups' && method === 'POST') return respond({ data: { groupIdx: 3 } });
      if (url === '/api/admin/groups/managers') return respond({ data: [{ userIdx: 3, userId: 'boss', nick: '팀장', name: null }] });
      if (url === '/api/admin/groups/2/users' && method === 'GET') return respond({ data: [{ userIdx: 5, userId: 'm5', nick: '회원5', name: null, addedAt: null }] });
      if (url === '/api/admin/groups/2/users' && method === 'POST') return respond({ data: { added: 1 } });
      if (url.startsWith('/api/admin/groups/2')) return respond({ data: { message: 'ok' } });
      if (url.startsWith('/api/space-members/users')) return respond({ data: [{ userIdx: 7, nick: '새회원', name: null }] });
      if (url.startsWith('/api/admin/users?') || url === '/api/admin/users') {
        return respond({ data: [member(1, '관리자', { grade: 9 }), member(2, '<b>회원</b>'), member(4, '대기', { authYn: 'N' })] });
      }
      if (url === '/api/admin/users/2' && method === 'GET') return respond({ data: { ...member(2, '<b>회원</b>'), email: 'm@x.test', groups: [{ groupIdx: 1, name: '기본그룹' }] } });
      if (url === '/api/admin/users/4' && method === 'GET') return respond({ data: { ...member(4, '대기', { authYn: 'N' }), email: null, groups: [] } });
      if (url === '/api/admin/users/1' && method === 'GET') return respond({ data: { ...member(1, '관리자', { grade: 9 }), email: null, groups: [] } });
      if (url === '/api/admin/users/2/password-reset') return respond({ data: { tempPassword: 'Tmp-1234abcd' } });
      if (url.startsWith('/api/admin/users/')) return respond({ data: { message: 'ok' } });
      return respond({ error: { code: 'NOT_FOUND', message: url } }, 404);
    });
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
  });

  it('회원: 조건으로 찾고, 관리 창에서 등급을 저장하고, 비밀번호를 초기화한다', async () => {
    const user = userEvent.setup();
    renderAt('/admin/users');
    expect(await screen.findByText('<b>회원</b>')).toBeTruthy(); // 이름은 글자로
    await user.type(screen.getByLabelText('아이디·닉네임·이름'), 'kim');
    await user.selectOptions(screen.getByLabelText('상태'), 'pending');
    await user.click(screen.getByRole('button', { name: '찾기' }));
    await waitFor(() => expect(calls((u) => u === '/api/admin/users?q=kim&status=pending').length).toBe(1));

    await user.click(screen.getByRole('button', { name: 'u2@x.test' }));
    const dialog = await screen.findByRole('dialog', { name: '회원 관리' });
    expect(within(dialog).getByText('기본그룹')).toBeTruthy();
    await user.selectOptions(within(dialog).getByLabelText('등급'), '3');
    await user.click(within(dialog).getByRole('button', { name: '저장' }));
    await waitFor(() => expect(calls((u, m) => u === '/api/admin/users/2' && m === 'PUT').length).toBe(1));
    expect(body((u, m) => u === '/api/admin/users/2' && m === 'PUT')).toEqual({ grade: 3, techYn: 'N', point: 5 });

    expect(within(dialog).queryByRole('button', { name: '승인' })).toBeNull();
    await user.click(within(dialog).getByRole('button', { name: '비밀번호 초기화' }));
    await user.click(await screen.findByRole('button', { name: '초기화' }));
    expect(await screen.findByText('Tmp-1234abcd')).toBeTruthy();
    expect(calls((u, m) => u === '/api/admin/users/2/password-reset' && m === 'POST').length).toBe(1);
  });

  it('회원: 승인 대기 회원은 승인 버튼, 자기 등급은 바꿀 수 없다', async () => {
    const user = userEvent.setup();
    renderAt('/admin/users');
    await user.click(await screen.findByRole('button', { name: 'u4@x.test' }));
    let dialog = await screen.findByRole('dialog', { name: '회원 관리' });
    expect(within(dialog).queryByRole('button', { name: '비밀번호 초기화' })).toBeNull();
    await user.click(await within(dialog).findByRole('button', { name: '승인' }));
    await waitFor(() => expect(calls((u, m) => u === '/api/admin/users/4/approve' && m === 'POST').length).toBe(1));
    await user.keyboard('{Escape}');
    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());

    await user.click(screen.getByRole('button', { name: 'u1@x.test' }));
    dialog = await screen.findByRole('dialog', { name: '회원 관리' });
    expect((await within(dialog).findByLabelText('등급') as HTMLSelectElement).disabled).toBe(true);
  });

  it('그룹: 만들기, 회원 넣기·빼기, 기본 그룹은 지우기 없음, 지우기 확인', async () => {
    const user = userEvent.setup();
    renderAt('/admin/groups');
    const table = await screen.findByRole('table', { name: '그룹 목록' });
    expect(within(table).getByText('<i>총무팀</i>')).toBeTruthy();
    const rows = within(table).getAllByRole('row');
    expect(within(rows[1]).queryByRole('button', { name: '지우기' })).toBeNull(); // 기본 그룹
    expect(within(rows[2]).getByRole('button', { name: '지우기' })).toBeTruthy();

    await user.click(screen.getByRole('button', { name: '그룹 만들기' }));
    const dialog = await screen.findByRole('dialog');
    await user.type(within(dialog).getByLabelText(/^그룹 이름/), '개발팀');
    await user.selectOptions(within(dialog).getByLabelText('그룹 형태'), '0');
    await within(dialog).findByRole('option', { name: '팀장 (boss)' });
    await user.selectOptions(within(dialog).getByLabelText(/그룹 관리자/), '3');
    await user.click(within(dialog).getByRole('button', { name: '만들기' }));
    await waitFor(() => expect(calls((u, m) => u === '/api/admin/groups' && m === 'POST').length).toBe(1));
    expect(body((u, m) => u === '/api/admin/groups' && m === 'POST')).toEqual({ name: '개발팀', type: '0', info: '', ownerIdx: 3 });
    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());

    await user.click(within(table).getByRole('button', { name: '<i>총무팀</i>' }));
    const members = await screen.findByRole('region', { name: '<i>총무팀</i> 회원' });
    expect(await within(members).findByText('회원5')).toBeTruthy();
    await user.type(within(members).getByLabelText('회원 찾기'), '새');
    await user.click(within(members).getByRole('button', { name: '찾기' }));
    await user.click(await within(members).findByRole('button', { name: /새회원/ }));
    await user.click(within(members).getByRole('button', { name: '고른 회원 넣기' }));
    await waitFor(() => expect(calls((u, m) => u === '/api/admin/groups/2/users' && m === 'POST').length).toBe(1));
    expect(body((u, m) => u === '/api/admin/groups/2/users' && m === 'POST')).toEqual({ userIdxs: [7] });

    await user.click(within(members).getByLabelText('회원5 고르기'));
    await user.click(within(members).getByRole('button', { name: '고른 회원 빼기' }));
    await waitFor(() => expect(calls((u, m) => u === '/api/admin/groups/2/users?userIdxs=5' && m === 'DELETE').length).toBe(1));

    await user.click(within(rows[2]).getByRole('button', { name: '지우기' }));
    const confirm = await screen.findByRole('dialog', { name: '그룹 삭제' });
    await user.click(within(confirm).getByRole('button', { name: '지우기' }));
    await waitFor(() => expect(calls((u, m) => u === '/api/admin/groups/2' && m === 'DELETE').length).toBe(1));
  });
});
