import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MantineProvider } from '@mantine/core';
import { Notifications, notifications } from '@mantine/notifications';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { AppRoutes, createQueryClient } from '../App';
import { navigation } from '../api/client';

// 내 정보 (40-my-info-screens)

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

function bodyOf(fetchMock: ReturnType<typeof vi.fn>, url: string, method: string) {
  const call = fetchMock.mock.calls.find(([u, init]) => u === url && (init?.method ?? 'GET') === method);
  return call ? JSON.parse(call[1].body as string) : undefined;
}

describe('내 정보 화면', () => {
  let fetchMock: ReturnType<typeof vi.fn>;
  let resetRequired: boolean;
  let profileStatus: number;
  let passwordStatus: number;
  let grade: number;
  let groups: { groupIdx: number; name: string; info: string | null; memberCount: number }[];

  beforeEach(() => {
    document.cookie = 'XSRF-TOKEN=abc';
    resetRequired = false;
    profileStatus = 200;
    passwordStatus = 200;
    grade = 1;
    groups = [];
    vi.spyOn(navigation, 'assign').mockImplementation(() => undefined);
    fetchMock = vi.fn((url: string, init: RequestInit = {}) => {
      const method = init.method ?? 'GET';
      if (url === '/api/me') {
        return respond({ data: { userIdx: 2, userId: 'user@taswiki.local', nick: '사용자', grade, admin: false, passwordChangeRequired: resetRequired } });
      }
      if (url === '/api/me/profile' && method === 'GET') {
        return respond({ data: { userIdx: 2, userId: 'user@taswiki.local', name: '홍길동', nick: '사용자', site: '', photoUrl: null } });
      }
      if (url === '/api/me/profile' && method === 'PUT') {
        return profileStatus === 200
          ? respond({ data: { message: '저장했습니다.' } })
          : respond({ error: { code: 'CONFLICT', message: '다른 회원이 쓰고 있는 닉네임입니다.' } }, 409);
      }
      if (url === '/api/me/password' && method === 'POST') {
        return passwordStatus === 200
          ? respond({ data: { message: '비밀번호를 바꿨습니다.' } })
          : respond({ error: { code: 'BAD_REQUEST', message: '현재 비밀번호가 올바르지 않습니다.' } }, 400);
      }
      if (url === '/api/me/away' && method === 'POST') return respond({ data: { message: '탈퇴 처리했습니다.' } });
      if (url === '/api/me/space-joins') {
        return respond({
          data: {
            requests: [{ joinIdx: 11, spaceIdx: 4, spaceName: '신청한 공간', status: 'REQUEST', createdAt: '2026-11-24 10:00:00' }],
            invites: [
              { joinIdx: 12, spaceIdx: 5, spaceName: '<b>초대 공간</b>', status: 'REQUEST', inviterNick: '관리자', createdAt: '2026-11-25 10:00:00' },
              { joinIdx: 13, spaceIdx: 6, spaceName: '끝난 초대', status: 'APPROVE', inviterNick: '관리자', createdAt: '2026-11-20 10:00:00' },
            ],
          },
        });
      }
      if (url.startsWith('/api/space-joins/') && method === 'PUT') return respond({ data: { rtnResult: 2 } });
      if (url === '/api/me/friends') {
        return respond({
          data: {
            mine: [{ userIdx: 5, nick: '친구', addedAt: '2026-11-20 10:00:00' }],
            toMe: [
              { userIdx: 5, nick: '친구', addedAt: '2026-11-21 10:00:00', mutual: true },
              { userIdx: 6, nick: '', addedAt: '2026-11-22 10:00:00', mutual: false },
              { userIdx: 7, nick: '팬', addedAt: '2026-11-23 10:00:00', mutual: false },
            ],
          },
        });
      }
      if (url === '/api/friends' && method === 'POST') return respond({ data: { message: '관심인맥으로 추가했습니다.' } });
      if (url.startsWith('/api/friends/') && method === 'DELETE') return respond({ data: 1 });
      // 내 그룹(82, R-083)
      if (url === '/api/me/groups') return respond({ data: groups });
      if (url === '/api/me/groups/4/users' && method === 'GET') {
        return respond({
          data: [
            { userIdx: 2, nick: '사용자', name: null, addedAt: '2026-12-09 17:48:08', manager: true },
            { userIdx: 9, nick: '<b>개발자</b>', name: '김개발', addedAt: '2026-12-09 17:48:08', manager: false },
          ],
        });
      }
      if (url === '/api/me/groups/4/users' && method === 'POST') return respond({ data: { added: 1 } });
      if (url.startsWith('/api/me/groups/4/users?') && method === 'DELETE') return respond({ data: { message: '뺐습니다.' } });
      if (url.startsWith('/api/space-members/users')) return respond({ data: [{ userIdx: 12, nick: '튼튼이', name: null }] });
      return respond({ error: { code: 'NOT_FOUND', message: '없음' } }, 404);
    });
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => {
    cleanup();
    notifications.clean();
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('프로필: 저장된 값을 채우고 PUT(회원 번호 없음), 409는 알림', async () => {
    const user = userEvent.setup();
    renderAt('/my/profile');
    const nick = (await screen.findByRole('textbox', { name: /닉네임/ })) as HTMLInputElement;
    expect(nick.value).toBe('사용자');
    expect((screen.getByRole('textbox', { name: '아이디' }) as HTMLInputElement).readOnly).toBe(true);
    await user.clear(nick);
    await user.type(nick, '새닉');
    await user.type(screen.getByRole('textbox', { name: '사이트' }), 'https://a.test');
    await user.click(screen.getByRole('button', { name: '저장' }));
    await waitFor(() => expect(bodyOf(fetchMock, '/api/me/profile', 'PUT')).toEqual({ name: '홍길동', nick: '새닉', site: 'https://a.test' }));

    profileStatus = 409;
    await user.click(screen.getByRole('button', { name: '저장' }));
    expect(await screen.findByText('다른 회원이 쓰고 있는 닉네임입니다.')).toBeTruthy();
  });

  it('프로필: 탈퇴는 비밀번호 확인 뒤 첫 화면으로', async () => {
    const user = userEvent.setup();
    renderAt('/my/profile');
    await user.click(await screen.findByRole('button', { name: '회원 탈퇴' }));
    await user.type(await screen.findByLabelText('비밀번호 확인'), 'taswiki1234');
    await user.click(screen.getByRole('button', { name: '탈퇴' }));
    await waitFor(() => expect(navigation.assign).toHaveBeenCalledWith('/'));
    expect(bodyOf(fetchMock, '/api/me/away', 'POST')).toEqual({ password: 'taswiki1234' });
  });

  it('비밀번호: 확인 칸이 다르면 막고, 400은 안내, 강제 변경 중이면 바꾼 뒤 대시보드로', async () => {
    const user = userEvent.setup();
    resetRequired = true;
    renderAt('/my/password');
    expect(await screen.findByText('비밀번호를 바꿔야 합니다')).toBeTruthy();
    expect(screen.queryByRole('navigation', { name: '내 정보 메뉴' })).toBeNull();
    await user.type(screen.getByLabelText(/^현재 비밀번호/), 'temp1234');
    await user.type(screen.getByLabelText(/^새 비밀번호$|^새 비밀번호 \*/), 'newpass99');
    await user.type(screen.getByLabelText(/새 비밀번호 확인/), 'different');
    expect(await screen.findByText('새 비밀번호와 다릅니다.')).toBeTruthy();
    expect((screen.getByRole('button', { name: '변경' }) as HTMLButtonElement).disabled).toBe(true);

    await user.clear(screen.getByLabelText(/새 비밀번호 확인/));
    await user.type(screen.getByLabelText(/새 비밀번호 확인/), 'newpass99');
    passwordStatus = 400;
    await user.click(screen.getByRole('button', { name: '변경' }));
    expect(await screen.findByText('현재 비밀번호가 올바르지 않습니다.')).toBeTruthy();

    passwordStatus = 200;
    await user.click(screen.getByRole('button', { name: '변경' }));
    await waitFor(() => expect(navigation.assign).toHaveBeenCalledWith('/app/dashboard'));
    expect(bodyOf(fetchMock, '/api/me/password', 'POST')).toEqual({ currentPassword: 'temp1234', newPassword: 'newpass99' });
  });

  it('공간 가입·초대: 대기 중인 초대 수락, 신청 취소(기존 API), 이름은 글자로', async () => {
    const user = userEvent.setup();
    renderAt('/my/spaces');
    const invites = await screen.findByRole('region', { name: '받은 초대' });
    expect(within(invites).getByText('<b>초대 공간</b>')).toBeTruthy();
    expect(within(invites).getAllByRole('button', { name: /초대 수락/ }).length).toBe(1); // 끝난 초대는 버튼 없음
    expect(within(invites).getByRole('link', { name: '끝난 초대' }).getAttribute('href')).toBe('/spaces/6');
    await user.click(within(invites).getByRole('button', { name: '<b>초대 공간</b> 초대 수락' }));
    await waitFor(() => expect(bodyOf(fetchMock, '/api/space-joins/12', 'PUT')).toEqual({ spaceIdx: 5, status: 'APPROVE' }));

    await user.click(within(screen.getByRole('region', { name: '내 가입 신청' })).getByRole('button', { name: '신청한 공간 신청 취소' }));
    await waitFor(() => expect(bodyOf(fetchMock, '/api/space-joins/11', 'PUT')).toEqual({ spaceIdx: 4, status: 'CANCEL' }));
  });

  it('내 인맥: 삭제(DELETE), 나를 추가한 인맥 중 서로 인맥이 아니면 나도 추가, 탈퇴 회원 표시', async () => {
    const user = userEvent.setup();
    renderAt('/my/friends');
    const mine = await screen.findByRole('region', { name: '내가 추가한 인맥' });
    await user.click(within(mine).getByRole('button', { name: '친구 인맥 삭제' }));
    await waitFor(() => expect(fetchMock.mock.calls.some(([u, i]) => u === '/api/friends/5' && i?.method === 'DELETE')).toBe(true));

    const toMe = screen.getByRole('region', { name: '나를 추가한 인맥' });
    expect(within(toMe).getByText('서로 인맥')).toBeTruthy();
    expect(within(toMe).getByText('탈퇴한 회원')).toBeTruthy();
    await user.click(within(toMe).getByRole('button', { name: '팬 인맥 추가' }));
    await waitFor(() => expect(bodyOf(fetchMock, '/api/friends', 'POST')).toEqual({ targetUserIdx: 7 }));
  });

  it('내 그룹: 등급 1에게는 메뉴가 없다(82)', async () => {
    renderAt('/my/profile');
    const nav = await screen.findByRole('navigation', { name: '내 정보 메뉴' });
    expect(within(nav).queryByRole('link', { name: '내 그룹' })).toBeNull();
  });

  it('내 그룹: 관리하는 그룹이 없으면 안내만(82)', async () => {
    grade = 3;
    renderAt('/my/groups');
    expect(await screen.findByText('관리하는 그룹이 없습니다.')).toBeTruthy();
    const nav = screen.getByRole('navigation', { name: '내 정보 메뉴' });
    expect(within(nav).getByRole('link', { name: '내 그룹' }).getAttribute('href')).toBe('/my/groups');
    expect(screen.queryByRole('button', { name: '고른 회원 넣기' })).toBeNull();
  });

  it('내 그룹: 그룹 관리자는 회원을 찾아 넣고, 고른 회원을 빼며, 본인은 고를 수 없다(82, R-083)', async () => {
    const user = userEvent.setup();
    grade = 3;
    groups = [{ groupIdx: 4, name: '[시험] 개발팀', info: '개발 그룹', memberCount: 2 }];
    renderAt('/my/groups');
    const panel = await screen.findByRole('region', { name: '[시험] 개발팀 그룹' });
    const table = await within(panel).findByRole('table', { name: '[시험] 개발팀 회원 목록' });
    expect(within(table).getByText('<b>개발자</b>')).toBeTruthy();
    expect(document.querySelector('main b')).toBeNull();
    expect(within(table).getByText('그룹 관리자')).toBeTruthy();
    expect(within(table).queryByLabelText('사용자 고르기')).toBeNull();

    await user.type(within(panel).getByLabelText('회원 찾기'), '튼튼');
    await user.click(within(panel).getByRole('button', { name: '찾기' }));
    await user.click(await within(panel).findByRole('button', { name: /튼튼이/ }));
    await user.click(within(panel).getByRole('button', { name: '고른 회원 넣기' }));
    await waitFor(() => expect(bodyOf(fetchMock, '/api/me/groups/4/users', 'POST')).toEqual({ userIdxs: [12] }));
    const post = fetchMock.mock.calls.find(([u, i]) => u === '/api/me/groups/4/users' && i?.method === 'POST');
    expect((post![1].headers as Record<string, string>)['X-XSRF-TOKEN']).toBe('abc');
    expect(await screen.findByText('1명을 넣었습니다.')).toBeTruthy();

    await user.click(within(table).getByLabelText('<b>개발자</b> 고르기'));
    await user.click(within(panel).getByRole('button', { name: '고른 회원 빼기' }));
    await waitFor(() =>
      expect(fetchMock.mock.calls.some(([u, i]) => u === '/api/me/groups/4/users?userIdxs=9' && i?.method === 'DELETE')).toBe(true),
    );
  });
});
