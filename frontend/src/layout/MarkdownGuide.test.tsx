import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router';
import { App, createQueryClient } from '../App';

// 87 (R-090): 헤더 "마크다운 활용"과 오른쪽 안내 창(모달 아님)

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

const guide = () => screen.queryByRole('complementary', { name: '마크다운 활용 안내' });

describe('마크다운 활용 안내', () => {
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

  it('헤더 윗줄의 사용자 메뉴 왼쪽 도구 단추로 열고 닫으며, 제목 h1~h6·기본 문법·이 위키 전용 문법을 보여 준다', async () => {
    const user = userEvent.setup();
    renderAt('/nope');
    // 101(R-101): 검색창 → 마크다운 활용 → (어둡게 보기 스위치) → 사용자 메뉴 순서
    const nav = within(await screen.findByRole('banner'));
    await nav.findByTestId('me-nick');
    const buttons = nav.getAllByRole('button').map((b) => b.getAttribute('aria-label'));
    expect(buttons.slice(-3)).toEqual(['검색', '마크다운 활용', '회원 님 메뉴']);

    const toggle = nav.getByRole('button', { name: '마크다운 활용' });
    expect(toggle.getAttribute('aria-expanded')).toBe('false');
    expect(guide()).toBeNull();

    await user.click(toggle);
    const panel = guide()!;
    expect(panel).toBeTruthy();
    expect(toggle.getAttribute('aria-expanded')).toBe('true');
    expect(toggle.getAttribute('aria-controls')).toBe(panel.id);
    // 모달이 아니다
    expect(screen.queryByRole('dialog')).toBeNull();
    expect(panel.getAttribute('aria-modal')).toBeNull();

    const p = within(panel);
    for (let level = 1; level <= 6; level++) expect(p.getByText(`${'#'.repeat(level)} 제목${level}`)).toBeTruthy();
    for (const src of ['**굵게**', '~~취소선~~', '<u>밑줄</u>', '- [ ] 할 일\n- [x] 끝난 일', '[네이버](https://www.naver.com)']) {
      expect(p.getByText((_, el) => el?.tagName === 'PRE' && el.textContent === src)).toBeTruthy();
    }
    expect(p.getByRole('region', { name: '기본 문법' })).toBeTruthy();
    const wiki = within(p.getByRole('region', { name: '이 위키 전용' }));
    expect(wiki.getByText((_, el) => el?.tagName === 'PRE' && !!el.textContent?.startsWith('> [!NOTE]'))).toBeTruthy();
    expect(wiki.getByText((_, el) => el?.tagName === 'PRE' && !!el.textContent?.startsWith('```mermaid'))).toBeTruthy();
    expect(wiki.getByText((_, el) => el?.tagName === 'PRE' && !!el.textContent?.startsWith('<details><summary>'))).toBeTruthy();
    expect(wiki.getByText((_, el) => el?.tagName === 'PRE' && !!el.textContent?.includes('[^1]: 각주 내용'))).toBeTruthy();
    for (const type of ['NOTE', 'TIP', 'IMPORTANT', 'WARNING', 'CAUTION']) expect(wiki.getByText(type)).toBeTruthy();

    await user.click(toggle);
    expect(guide()).toBeNull();
    expect(toggle.getAttribute('aria-expanded')).toBe('false');
  });

  it('연 채로 뒤의 입력란에 쓸 수 있고, 창 안의 Esc와 닫기 단추로 닫힌다', async () => {
    const user = userEvent.setup();
    renderAt('/nope');
    const nav = within(await screen.findByRole('banner'));
    await nav.findByTestId('me-nick');
    const toggle = nav.getByRole('button', { name: '마크다운 활용' });

    await user.click(toggle);
    const search = screen.getByLabelText('검색어 입력');
    await user.type(search, '부과');
    expect((search as HTMLInputElement).value).toBe('부과');
    expect(guide()).toBeTruthy();

    // 창 밖의 Esc로는 닫히지 않는다(편집기 등 다른 화면의 Esc와 겹치지 않게)
    await user.keyboard('{Escape}');
    expect(guide()).toBeTruthy();

    await user.click(within(guide()!).getByRole('button', { name: '이 위키 전용' }));
    await user.keyboard('{Escape}');
    expect(guide()).toBeNull();

    await user.click(toggle);
    await user.click(within(guide()!).getByRole('button', { name: '마크다운 활용 안내 닫기' }));
    expect(guide()).toBeNull();
  });
});
