import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MantineProvider } from '@mantine/core';
import { Notifications, notifications } from '@mantine/notifications';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { AppRoutes, createQueryClient } from '../App';
import type { Favorites } from '../api/me';

const me = { userIdx: 2, userId: 'user@taswiki.local', nick: '사용자', grade: 1, admin: false, passwordChangeRequired: false };

function respond(body: unknown, status = 200) {
  return Promise.resolve(new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } }));
}

function renderPage() {
  return render(
    <MantineProvider env="test">
      <Notifications />
      <QueryClientProvider client={createQueryClient()}>
        <MemoryRouter initialEntries={['/favorites']}>
          <AppRoutes />
        </MemoryRouter>
      </QueryClientProvider>
    </MantineProvider>,
  );
}

describe('내 즐겨찾기 화면', () => {
  let favorites: Favorites;
  let fetchMock: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    favorites = {
      spaces: [{ spaceIdx: 1, name: '<b>공간</b>', addedAt: '2026-11-24 10:00:00' }],
      wikis: [{ wikiIdx: 21, spaceIdx: 1, title: '첫 위키', addedAt: '2026-11-24 11:00:00' }],
    };
    document.cookie = 'XSRF-TOKEN=abc';
    fetchMock = vi.fn((url: string, init: RequestInit) => {
      if (url === '/api/me') return respond({ data: me });
      if (url === '/api/me/favorites') return respond({ data: favorites });
      if (url === '/api/favorites/WIKI/21' && init.method === 'DELETE') {
        favorites = { ...favorites, wikis: [] };
        return respond({ data: 1 });
      }
      return respond({ error: { code: 'NOT_FOUND', message: '없음' } }, 404);
    });
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => {
    cleanup();
    // 알림 저장소는 전역이라 앞 테스트의 알림(role=alert)이 남지 않게 비운다
    notifications.clean();
    vi.unstubAllGlobals();
  });

  it('공간·위키 즐겨찾기를 기존 화면 링크로 보여 준다(이름은 글자 그대로)', async () => {
    renderPage();

    const space = await screen.findByRole('link', { name: '<b>공간</b>' });
    expect(space.getAttribute('href')).toBe('/app/spaces/1');
    expect(screen.getByRole('link', { name: '첫 위키' }).getAttribute('href')).toBe('/app/wikis/21'); // 47: 옛 형식 문서도 React 보기
    expect(await screen.findByTestId('me-nick')).toHaveProperty('textContent', '사용자');
    expect(screen.queryByRole('link', { name: '관리자' })).toBeNull();
  });

  it('목록이 비면 안내 문장', async () => {
    favorites = { spaces: [], wikis: [] };
    renderPage();

    expect(await screen.findByText('즐겨찾기한 공간 목록이 없습니다.')).toBeTruthy();
    expect(screen.getByText('즐겨찾기한 위키 목록이 없습니다.')).toBeTruthy();
  });

  it('삭제는 확인 뒤 CSRF 헤더와 함께 DELETE하고 목록을 다시 읽는다', async () => {
    const user = userEvent.setup();
    renderPage();

    const wikiSection = await screen.findByRole('region', { name: '위키 목록' });
    await within(wikiSection).findByRole('link', { name: '첫 위키' });
    await user.click(within(wikiSection).getByRole('button', { name: '삭제' }));
    await user.click(await screen.findByRole('button', { name: '지우기' }));

    await waitFor(() => expect(screen.getByText('즐겨찾기한 위키 목록이 없습니다.')).toBeTruthy());
    const del = fetchMock.mock.calls.find(([, init]) => init?.method === 'DELETE');
    expect(del?.[0]).toBe('/api/favorites/WIKI/21');
    expect((del?.[1].headers as Record<string, string>)['X-XSRF-TOKEN']).toBe('abc');
    expect(fetchMock.mock.calls.filter(([url]) => url === '/api/me/favorites').length).toBe(2);
  });

  it('조회가 실패하면 오류 안내와 다시 시도', async () => {
    fetchMock.mockImplementation((url: string) =>
      url === '/api/me'
        ? respond({ data: me })
        : respond({ error: { code: 'INTERNAL_ERROR', message: '서버 오류입니다.' } }, 500),
    );
    renderPage();

    // 500은 한 번 더 시도한 뒤(약 1초) 오류 안내를 보여 준다
    const message = await screen.findByText('서버 오류입니다.', {}, { timeout: 4000 });
    const alert = message.closest('[role="alert"]') as HTMLElement;
    expect(alert).not.toBeNull();
    expect(within(alert).getByRole('button', { name: '다시 시도' })).toBeTruthy();
  });
});
