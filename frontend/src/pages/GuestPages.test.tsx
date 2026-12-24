import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MantineProvider } from '@mantine/core';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { AppRoutes, createQueryClient } from '../App';
import { loginForm } from '../api/account';

// 로그인 전 화면 (41-login-join-screens)

function respond(body: unknown, status = 200) {
  return Promise.resolve(new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } }));
}

function renderAt(path: string) {
  return render(
    <MantineProvider env="test">
      <QueryClientProvider client={createQueryClient()}>
        <MemoryRouter initialEntries={[path]}>
          <AppRoutes />
        </MemoryRouter>
      </QueryClientProvider>
    </MantineProvider>,
  );
}

describe('로그인 전 화면', () => {
  let fetchMock: ReturnType<typeof vi.fn>;
  let submitted: { form: HTMLFormElement; csrf: string; fields: Record<string, string> } | null;
  let joinStatus: number;

  beforeEach(() => {
    document.cookie = 'XSRF-TOKEN=tok123';
    window.localStorage.clear();
    submitted = null;
    joinStatus = 200;
    // 실제 화면 이동 대신 보낼 폼 값을 기록한다(토큰 채우기는 loginForm.submit 안에서 하므로 같은 일을 흉내 낸다)
    vi.spyOn(loginForm, 'submit').mockImplementation((form: HTMLFormElement) => {
      const fields: Record<string, string> = {};
      new FormData(form).forEach((v, k) => (fields[k] = String(v)));
      submitted = { form, csrf: fields._csrf, fields };
    });
    fetchMock = vi.fn((url: string, init: RequestInit = {}) => {
      const method = init.method ?? 'GET';
      if (url === '/api/account/home') return respond({ data: { totalVisits: 120, todayVisits: 3, wikiCount: 15, tagCount: 7 } });
      if (url === '/api/account/find-id' && method === 'POST') {
        const body = JSON.parse(init.body as string);
        return body.password === 'right'
          ? respond({ data: { maskedId: 'u***@taswiki.local' } })
          : respond({ error: { code: 'NOT_FOUND', message: '입력한 정보에 맞는 아이디가 없습니다.' } }, 404);
      }
      if (url === '/api/account/join' && method === 'POST') {
        return joinStatus === 200
          ? respond({ data: { message: '가입했습니다.' } })
          : respond({ error: { code: 'CONFLICT', message: '이미 쓰고 있는 아이디입니다.' } }, 409);
      }
      return respond({ error: { code: 'NOT_FOUND', message: url } }, 404);
    });
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
  });

  it('로그인은 서버 폼 처리로 보내고 /api/me를 부르지 않는다. 아이디 저장', async () => {
    const user = userEvent.setup();
    renderAt('/login');
    expect(await screen.findByText('120 / 3')).toBeTruthy();
    expect(screen.getByText('15')).toBeTruthy();
    // 85 (R-088): 로그인 전 헤더 로고도 운영 서비스와 같은 이름
    expect(screen.getByRole('link', { name: '지방세Wiki' }).getAttribute('href')).toBe('/');
    // 86 (R-089): 서비스 이름. 101(R-101)부터 왼쪽 브랜드 판의 로고(h1)가 이름을 보인다
    expect(screen.getByRole('heading', { level: 1, name: '지방세Wiki' })).toBeTruthy();
    expect(screen.getByRole('heading', { level: 2, name: '로그인' })).toBeTruthy();

    await user.click(screen.getByRole('button', { name: '로그인' }));
    expect(screen.getByRole('alert').textContent).toContain('아이디를 입력하세요.');
    expect(submitted).toBeNull();

    await user.type(screen.getByLabelText('아이디'), 'user@taswiki.local');
    await user.type(screen.getByLabelText('비밀번호'), 'taswiki1234');
    await user.click(screen.getByLabelText('아이디 저장'));
    await user.click(screen.getByLabelText('자동 로그인'));
    await user.click(screen.getByRole('button', { name: '로그인' }));

    expect(submitted).not.toBeNull();
    expect(submitted!.form.getAttribute('action')).toBe('/user/login');
    expect(submitted!.form.getAttribute('method')).toBe('post');
    expect(submitted!.fields.j_username).toBe('user@taswiki.local');
    expect(submitted!.fields.j_password).toBe('taswiki1234');
    expect(submitted!.fields._spring_security_remember_me).toBe('true');
    expect(submitted!.fields['spring-security-fail-redirect']).toBe('/app/login');
    expect(window.localStorage.getItem('taswiki.savedUserId')).toBe('user@taswiki.local');
    expect(fetchMock.mock.calls.some(([u]) => u === '/api/me')).toBe(false);
  });

  it('토큰은 쿠키에서 채운다', () => {
    const form = document.createElement('form');
    form.innerHTML = '<input name="_csrf" value="">';
    vi.mocked(loginForm.submit).mockRestore();
    const native = vi.spyOn(HTMLFormElement.prototype, 'submit').mockImplementation(() => undefined);
    loginForm.submit(form);
    expect((form.elements.namedItem('_csrf') as HTMLInputElement).value).toBe('tok123');
    expect(native).toHaveBeenCalled();
  });

  it('저장한 아이디를 채우고, 실패 이유를 안내한다', async () => {
    window.localStorage.setItem('taswiki.savedUserId', 'saved@taswiki.local');
    renderAt('/login?error=disabled');
    expect((screen.getByLabelText('아이디') as HTMLInputElement).value).toBe('saved@taswiki.local');
    expect((screen.getByLabelText('아이디 저장') as HTMLInputElement).checked).toBe(true);
    expect(screen.getByRole('alert').textContent).toContain('관리자 승인을 기다리는 계정');
    cleanup();
    renderAt('/login?error=bad');
    expect(screen.getByRole('alert').textContent).toContain('아이디 또는 비밀번호가 올바르지 않습니다.');
  });

  it('안내 자리는 안내가 없어도 늘 있어 아래 요소가 밀리지 않고, 입력을 고치면 입력 안내는 지운다(60)', async () => {
    const user = userEvent.setup();
    renderAt('/login');
    const msg = screen.getByRole('alert');
    expect(msg.className).toBe('tw-login-msg');
    expect(msg.textContent).toBe('');
    await user.click(screen.getByRole('button', { name: '로그인' }));
    expect(screen.getByRole('alert').textContent).toBe('아이디를 입력하세요.');
    expect(screen.getByRole('alert')).toBe(msg); // 같은 자리에 글자만 바뀐다
    await user.type(screen.getByLabelText('아이디'), 'a');
    expect(screen.getByRole('alert').textContent).toBe('');
  });

  it('아이디 찾기: 맞으면 가린 아이디, 아니면 안내', async () => {
    const user = userEvent.setup();
    renderAt('/login');
    // 50: 옛 화면처럼 "로그인이 안되나요?"가 아이디 찾기 창을 연다
    await user.click(screen.getByRole('button', { name: '로그인이 안되나요?' }));
    const dialog = await screen.findByRole('dialog');
    await user.type(within(dialog).getByLabelText(/닉네임/), '사용자');
    const pw = dialog.querySelector('input[type=password]') as HTMLInputElement;
    await user.type(pw, 'wrong');
    await user.click(screen.getByRole('button', { name: '찾기' }));
    expect((await screen.findByText('입력한 정보에 맞는 아이디가 없습니다.'))).toBeTruthy();
    await user.clear(pw);
    await user.type(pw, 'right');
    await user.click(screen.getByRole('button', { name: '찾기' }));
    expect(await screen.findByText('가입한 아이디는 u***@taswiki.local 입니다.')).toBeTruthy();
  });

  it('가입: 확인 칸 불일치는 막고, 409는 안내하고, 성공하면 승인 대기 안내', async () => {
    const user = userEvent.setup();
    renderAt('/join');
    await user.type(screen.getByLabelText(/^아이디/), 'newuser');
    await user.type(screen.getByLabelText(/^이름/), '새 회원');
    await user.type(screen.getByLabelText(/^닉네임/), '새닉');
    await user.type(screen.getByLabelText(/^비밀번호$|^비밀번호 \*/, { selector: 'input' }), 'taswiki1234');
    const check = screen.getByLabelText(/^비밀번호 확인/, { selector: 'input' });
    await user.type(check, 'taswiki12');
    expect(screen.getByText('비밀번호와 다릅니다.')).toBeTruthy();
    expect((screen.getByRole('button', { name: '가입' }) as HTMLButtonElement).disabled).toBe(true);
    await user.type(check, '34');

    joinStatus = 409;
    await user.click(screen.getByRole('button', { name: '가입' }));
    expect((await screen.findByRole('alert')).textContent).toContain('이미 쓰고 있는 아이디입니다.');

    joinStatus = 200;
    await user.click(screen.getByRole('button', { name: '가입' }));
    await waitFor(() => expect(screen.getByRole('status').textContent).toContain('관리자가 승인하면'));
    const call = fetchMock.mock.calls.filter(([u]) => u === '/api/account/join').pop()!;
    expect(JSON.parse(call[1].body as string)).toEqual({ userId: 'newuser', name: '새 회원', nick: '새닉', password: 'taswiki1234' });
    expect(call[1].headers['X-XSRF-TOKEN']).toBe('tok123');
  });

  it('개발용 시험 계정(R-076): 서버가 보내지 않으면 그리지 않는다', async () => {
    renderAt('/login');
    expect(await screen.findByText('120 / 3')).toBeTruthy();
    expect(screen.queryByRole('region', { name: '개발용 시험 계정' })).toBeNull();
  });

  it('개발용 시험 계정(R-076): 목록을 글자로 보여 주고, 누르면 로그인 칸에 채운다', async () => {
    fetchMock.mockImplementation((url: string) =>
      url === '/api/account/home'
        ? respond({
            data: {
              totalVisits: 1, todayVisits: 1, wikiCount: 1, tagCount: 1,
              devAccounts: [
                { userId: 'admin@taswiki.local', password: 'taswiki1234', role: '관리자' },
                { userId: 't09.reset@taswiki.local', password: '', role: '<b>초기화</b>' },
              ],
            },
          })
        : respond({ error: { code: 'NOT_FOUND', message: url } }, 404),
    );
    const user = userEvent.setup();
    renderAt('/login');
    const region = await screen.findByRole('region', { name: '개발용 시험 계정' });
    expect(within(region).getByText('<b>초기화</b>')).toBeTruthy();
    expect(region.querySelector('b')).toBeNull();
    await user.click(within(region).getByRole('button', { name: 'admin@taswiki.local' }));
    expect((screen.getByLabelText('아이디') as HTMLInputElement).value).toBe('admin@taswiki.local');
    expect((screen.getByLabelText('비밀번호') as HTMLInputElement).value).toBe('taswiki1234');
    await user.click(screen.getByRole('button', { name: '로그인' }));
    expect(submitted!.fields.j_username).toBe('admin@taswiki.local');
  });
});
