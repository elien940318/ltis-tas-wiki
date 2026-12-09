import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router';
import { App, createQueryClient, isGuestPath } from '../App';

// 70 (R-071): 다크 모드. App 전체(색 모드 저장·로그인 화면 고정·인쇄 처리)를 그린다

const me = { userIdx: 2, userId: 'user@taswiki.local', nick: '회원', grade: 1, admin: false, passwordChangeRequired: false };

function respond(body: unknown, status = 200) {
  return Promise.resolve(new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } }));
}

function renderAt(path: string) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <App queryClient={createQueryClient()} />
    </MemoryRouter>,
  );
}

const scheme = () => document.documentElement.getAttribute('data-mantine-color-scheme');

describe('다크 모드', () => {
  beforeEach(() => {
    window.localStorage.clear();
    document.cookie = 'XSRF-TOKEN=abc';
    vi.stubGlobal(
      'fetch',
      vi.fn((url: string) => {
        if (url === '/api/me') return respond({ data: me });
        if (url === '/api/menus') return respond({ data: [] });
        return respond({ error: { code: 'NOT_FOUND', message: '없음' } }, 404);
      }),
    );
  });

  afterEach(() => {
    cleanup();
    vi.unstubAllGlobals();
  });

  it('처음은 PC 설정(테스트는 밝게)을 따르고, 헤더 버튼으로 어둡게·밝게 바꾸며 이 브라우저에 저장한다', async () => {
    const user = userEvent.setup();
    renderAt('/nope');
    const toDark = await screen.findByRole('button', { name: '어둡게 보기' });
    expect(scheme()).toBe('light');
    await user.click(toDark);
    await waitFor(() => expect(scheme()).toBe('dark'));
    expect(window.localStorage.getItem('taswiki-color-scheme')).toBe('dark');
    expect(screen.getByRole('button', { name: '밝게 보기' })).toBeTruthy();

    cleanup();
    renderAt('/nope'); // 다시 열어도 유지
    expect(await screen.findByRole('button', { name: '밝게 보기' })).toBeTruthy();
    expect(scheme()).toBe('dark');
    await user.click(screen.getByRole('button', { name: '밝게 보기' }));
    await waitFor(() => expect(scheme()).toBe('light'));
    expect(window.localStorage.getItem('taswiki-color-scheme')).toBe('light');
  });

  it('로그인·가입 화면은 어둡게 저장해 두어도 밝게 보인다', async () => {
    window.localStorage.setItem('taswiki-color-scheme', 'dark');
    renderAt('/login');
    await waitFor(() => expect(scheme()).toBe('light'));
    expect(isGuestPath('/login')).toBe(true);
    expect(isGuestPath('/join/')).toBe(true);
    expect(isGuestPath('/dashboard')).toBe(false);
    expect(isGuestPath('/joinus')).toBe(false);
  });

  it('인쇄하는 동안만 밝게, 끝나면 원래대로(저장한 선택은 그대로)', async () => {
    window.localStorage.setItem('taswiki-color-scheme', 'dark');
    renderAt('/nope');
    await screen.findByRole('button', { name: '밝게 보기' });
    expect(scheme()).toBe('dark');
    window.dispatchEvent(new Event('beforeprint'));
    expect(scheme()).toBe('light');
    window.dispatchEvent(new Event('afterprint'));
    expect(scheme()).toBe('dark');
    expect(window.localStorage.getItem('taswiki-color-scheme')).toBe('dark');
  });
});
