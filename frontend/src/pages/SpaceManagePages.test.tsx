import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MantineProvider } from '@mantine/core';
import { Notifications, notifications } from '@mantine/notifications';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter, useLocation } from 'react-router';
import { AppRoutes, createQueryClient } from '../App';
import type { SpaceSettings } from '../api/spaceSettings';

// 공간 만들기·설정·가입 관리 (36-space-manage-screens)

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

function bodyOf(fetchMock: ReturnType<typeof vi.fn>, url: string, method: string) {
  const call = fetchMock.mock.calls.find(([u, init]) => u === url && (init?.method ?? 'GET') === method);
  return call ? JSON.parse(call[1].body as string) : undefined;
}

describe('공간 관리 화면', () => {
  let fetchMock: ReturnType<typeof vi.fn>;
  let grade: number;
  let settings: SpaceSettings;
  let requests: { joinIdx: number; userIdx: number; nick: string; requestedAt: string }[];

  beforeEach(() => {
    document.cookie = 'XSRF-TOKEN=abc';
    grade = 3;
    requests = [{ joinIdx: 41, userIdx: 5, nick: '<b>신청자</b>', requestedAt: '2026-11-25 10:00:00' }];
    settings = {
      spaceIdx: 7,
      name: '개발',
      description: '설명',
      exposed: true,
      viewPrivacy: 'GROUP',
      editPrivacy: 'USER',
      adminIdx: 2,
      adminNick: '사용자',
      viewGroups: [{ groupIdx: 1, name: '기본그룹' }],
      viewUsers: [{ userIdx: 5, nick: '가입한 회원', name: null }],
      editGroups: [],
      editUsers: [{ userIdx: 6, nick: '편집자', name: '홍길동' }],
      logoUrl: null,
    };
    fetchMock = vi.fn((url: string, init: RequestInit = {}) => {
      const method = init.method ?? 'GET';
      if (url === '/api/me') return respond({ data: { userIdx: 2, userId: 'u', nick: '사용자', grade, admin: false, passwordChangeRequired: false } });
      if (url === '/api/space-members/groups') return respond({ data: [{ groupIdx: 1, name: '기본그룹' }, { groupIdx: 2, name: '개발팀' }] });
      if (url.startsWith('/api/space-members/users?q=')) {
        return respond({ data: [{ userIdx: 2, nick: '사용자', name: null }, { userIdx: 8, nick: '새 회원', name: '김철수' }] });
      }
      if (url === '/api/spaces' && method === 'POST') return respond({ data: { spaceIdx: 12 } });
      if (url === '/api/spaces/12/settings') return respond({ data: { ...settings, spaceIdx: 12, name: '새 공간', viewPrivacy: 'ALLGROUP', viewGroups: [], viewUsers: [] } });
      if (url === '/api/spaces/7/settings') return respond({ data: settings });
      if (url === '/api/spaces/7' && method === 'PUT') return respond({ error: { code: 'CONFLICT', message: '같은 이름의 공간이 있습니다.' } }, 409);
      if (url === '/api/spaces/7/logo' && method === 'POST') return respond({ data: { logoUrl: '/resource/real/space/7/a.png' } });
      if (url === '/api/spaces/7' && method === 'GET') {
        return respond({ data: { spaceIdx: 7, name: '개발', viewPrivacy: 'GROUP', editPrivacy: 'USER', adminIdx: 2 } });
      }
      if (url === '/api/spaces/7/joins') {
        return respond({ data: { requests, invites: [{ joinIdx: 50, userIdx: 9, nick: '초대한 회원', invitedAt: '2026-11-24 09:00:00', status: 'REJECT' }] } });
      }
      if (url === '/api/spaces/7/joins/41' && method === 'PUT') {
        requests = [];
        return respond({ data: { message: '승인했습니다.' } });
      }
      if (url === '/api/spaces/7/invites' && method === 'POST') return respond({ data: { invited: [8], skipped: [] } });
      return respond({ error: { code: 'NOT_FOUND', message: '없음' } }, 404);
    });
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => {
    cleanup();
    notifications.clean();
    vi.unstubAllGlobals();
  });

  it('만들기: 이름과 그룹 공개(그룹·회원)를 보내고 설정 화면으로 간다', async () => {
    const user = userEvent.setup();
    renderAt('/spaces/new');
    await user.type(await screen.findByRole('textbox', { name: '공간 이름' }), '  새 공간 ');
    const view = screen.getByRole('region', { name: '위키를 볼 수 있는 사람' });
    await user.click(within(view).getByRole('radio', { name: '그룹 지정' }));
    await user.click(within(view).getAllByLabelText('조회 그룹')[0]);
    await user.click(await screen.findByRole('option', { name: '개발팀' }));
    await user.type(within(view).getByRole('textbox', { name: /그룹 밖 조회 회원/ }), '새{Enter}');
    await user.click(await within(view).findByRole('button', { name: '새 회원 더하기' }));
    expect(within(view).queryByRole('button', { name: '사용자 더하기' })).toBeTruthy(); // 검색 결과
    await user.click(screen.getByRole('button', { name: '만들기' }));

    await waitFor(() => expect(screen.getByTestId('where').textContent).toBe('/spaces/12/settings'));
    expect(bodyOf(fetchMock, '/api/spaces', 'POST')).toEqual({
      name: '새 공간',
      description: '',
      exposed: true,
      viewPrivacy: 'GROUP',
      editPrivacy: 'ALLGROUP',
      viewGroups: [2],
      viewUsers: [8],
      editGroups: [],
      editUsers: [],
    });
  });

  it('만들기: 등급 3 미만이면 안내만', async () => {
    grade = 1;
    renderAt('/spaces/new');
    expect(await screen.findByText('공간을 만들 수 없습니다')).toBeTruthy();
    expect(screen.queryByRole('button', { name: '만들기' })).toBeNull();
  });

  it('설정: 저장된 값을 채우고, 409는 알림으로', async () => {
    const user = userEvent.setup();
    renderAt('/spaces/7/settings');
    expect(((await screen.findByRole('textbox', { name: '공간 이름' })) as HTMLInputElement).value).toBe('개발');
    const view = screen.getByRole('region', { name: '위키를 볼 수 있는 사람' });
    expect(within(view).getByText('가입한 회원')).toBeTruthy();
    const edit = screen.getByRole('region', { name: '위키를 만들고 고칠 수 있는 사람' });
    expect(within(edit).queryByLabelText('수정 그룹')).toBeNull(); // 구성원 지정이라 그룹 칸 없음
    await user.click(within(view).getByRole('button', { name: '가입한 회원 빼기' }));
    await user.click(screen.getByRole('button', { name: '저장' }));
    expect(await screen.findByText('같은 이름의 공간이 있습니다.')).toBeTruthy();
    const body = bodyOf(fetchMock, '/api/spaces/7', 'PUT');
    expect(body.viewGroups).toEqual([1]);
    expect(body.viewUsers).toEqual([]);
    expect(body.editUsers).toEqual([6]);
  });

  it('설정: 로고를 multipart로 올린다(토큰은 헤더)', async () => {
    const user = userEvent.setup();
    renderAt('/spaces/7/settings');
    await screen.findByRole('region', { name: '로고' });
    const input = document.querySelector('input[type=file]') as HTMLInputElement;
    await user.upload(input, new File(['x'], 'logo.png', { type: 'image/png' }));
    expect(await screen.findByText('로고를 바꿨습니다.')).toBeTruthy();
    const call = fetchMock.mock.calls.find(([u]) => u === '/api/spaces/7/logo');
    expect(call![1].body).toBeInstanceOf(FormData);
    expect((call![1].headers as Record<string, string>)['X-XSRF-TOKEN']).toBe('abc');
  });

  it('가입 관리: 신청을 승인하고, 회원을 찾아 초대하고, 보낸 초대 상태를 보여 준다', async () => {
    const user = userEvent.setup();
    renderAt('/spaces/7/members');
    const reqs = await screen.findByRole('region', { name: '가입 신청' });
    expect(within(reqs).getByText('<b>신청자</b>')).toBeTruthy();
    expect(document.querySelector('main b')).toBeNull();
    await user.click(within(reqs).getByRole('button', { name: '<b>신청자</b> 승인' }));
    expect(await screen.findByText(/가입 신청을 승인했습니다/)).toBeTruthy();
    expect(bodyOf(fetchMock, '/api/spaces/7/joins/41', 'PUT')).toEqual({ action: 'approve' });
    expect(await within(reqs).findByText('대기 중인 가입 신청이 없습니다.')).toBeTruthy();

    const inv = screen.getByRole('region', { name: '초대' });
    await user.type(within(inv).getByRole('textbox', { name: '초대할 회원' }), '새{Enter}');
    expect(within(inv).queryByRole('button', { name: '사용자 더하기' })).toBeNull(); // 관리자 자신은 뺀다
    await user.click(await within(inv).findByRole('button', { name: '새 회원 더하기' }));
    await user.click(within(inv).getByRole('button', { name: '초대하기' }));
    expect(await screen.findByText('1명을 초대했습니다.')).toBeTruthy();
    expect(bodyOf(fetchMock, '/api/spaces/7/invites', 'POST')).toEqual({ userIdxs: [8] });

    const sent = screen.getByRole('region', { name: '보낸 초대' });
    expect(within(sent).getByText('거절')).toBeTruthy();
  });
});
