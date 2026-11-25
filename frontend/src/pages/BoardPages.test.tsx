import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MantineProvider } from '@mantine/core';
import { Notifications, notifications } from '@mantine/notifications';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter, useLocation } from 'react-router';
import { AppRoutes, createQueryClient } from '../App';
import type { Post, PostListItem } from '../api/board';
import type { Comment } from '../api/comments';

// 공간 게시판 (38-space-board-screens)

function respond(body: unknown, status = 200) {
  return Promise.resolve(new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } }));
}

function Where() {
  const l = useLocation();
  return <div data-testid="where">{l.pathname + l.search}</div>;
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

function calls(fetchMock: ReturnType<typeof vi.fn>, url: string, method: string) {
  return fetchMock.mock.calls.filter(([u, init]) => u === url && (init?.method ?? 'GET') === method);
}

function bodyOf(fetchMock: ReturnType<typeof vi.fn>, url: string, method: string) {
  const call = calls(fetchMock, url, method)[0];
  return call ? JSON.parse(call[1].body as string) : undefined;
}

describe('공간 게시판 화면', () => {
  let fetchMock: ReturnType<typeof vi.fn>;
  let post: Post;
  let comments: Comment[];
  let items: PostListItem[];

  beforeEach(() => {
    document.cookie = 'XSRF-TOKEN=abc';
    items = [
      { postIdx: 31, title: '<b>공지</b>', authorIdx: 2, authorNick: '사용자', createdAt: '2026-11-25 10:00:00', hitCount: 4, commentCount: 2 },
      { postIdx: 30, title: '두 번째', authorIdx: 5, authorNick: '다른 회원', createdAt: '2026-11-24 09:00:00', hitCount: 0, commentCount: 0 },
    ];
    post = {
      postIdx: 31,
      spaceIdx: 7,
      title: '<b>공지</b>',
      text: '첫 줄\n<script>alert(1)</script>',
      authorIdx: 2,
      authorNick: '사용자',
      createdAt: '2026-11-25 10:00:00',
      updatedAt: null,
      hitCount: 4,
      canEdit: true,
    };
    comments = [
      { commentIdx: 1, text: '내 댓글', authorIdx: 2, authorNick: '사용자', createdAt: '2026-11-25 11:00:00', canEdit: true },
      { commentIdx: 2, text: '남의 댓글', authorIdx: 5, authorNick: '다른 회원', createdAt: '2026-11-25 12:00:00', canEdit: false },
    ];
    fetchMock = vi.fn((url: string, init: RequestInit = {}) => {
      const method = init.method ?? 'GET';
      if (url === '/api/me') return respond({ data: { userIdx: 2, userId: 'u', nick: '사용자', grade: 1, admin: false, passwordChangeRequired: false } });
      if (url === '/api/spaces/7') return respond({ data: { spaceIdx: 7, name: '개발' } });
      if (url === '/api/spaces/9') return respond({ error: { code: 'FORBIDDEN', message: '권한이 없습니다.' } }, 403);
      if (url.startsWith('/api/spaces/7/posts?page=')) {
        const page = Number(url.split('=')[1]);
        return respond({ data: { page, pageSize: 10, total: 12, totalPages: 2, items: page === 1 ? items : [] } });
      }
      if (url.startsWith('/api/spaces/9/posts?page=')) return respond({ error: { code: 'FORBIDDEN', message: '권한이 없습니다.' } }, 403);
      if (url === '/api/spaces/7/posts' && method === 'POST') return respond({ data: { postIdx: 40 } });
      if (url === '/api/spaces/7/posts/40') return respond({ data: { ...post, postIdx: 40, title: '새 글' } });
      if (url === '/api/spaces/7/posts/31' && method === 'GET') return respond({ data: post });
      if (url === '/api/spaces/7/posts/31' && method === 'PUT') return respond({ data: null });
      if (url === '/api/spaces/7/posts/31' && method === 'DELETE') return respond({ data: null });
      if (url.endsWith('/views') && method === 'POST') return respond({ data: null });
      if (url === '/api/spaces/7/posts/31/comments' && method === 'GET') return respond({ data: comments });
      if (url === '/api/spaces/7/posts/31/comments' && method === 'POST') return respond({ data: null });
      if (url.endsWith('/comments') && method === 'GET') return respond({ data: [] });
      return respond({ error: { code: 'NOT_FOUND', message: '없음' } }, 404);
    });
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => {
    cleanup();
    notifications.clean();
    vi.unstubAllGlobals();
  });

  it('목록: 제목은 글자로, 댓글 수·쪽 넘김', async () => {
    const user = userEvent.setup();
    renderAt('/spaces/7/board');
    const table = await screen.findByRole('table', { name: '게시글 목록' });
    const first = within(table).getByRole('link', { name: '<b>공지</b>' }); // 태그가 아니라 글자
    expect(first.getAttribute('href')).toBe('/spaces/7/board/31');
    expect(within(table).getByLabelText('댓글 2개')).toBeTruthy();
    expect(screen.getByText('개발')).toBeTruthy();
    expect(screen.getByRole('link', { name: '글쓰기' }).getAttribute('href')).toBe('/spaces/7/board/new');

    await user.click(screen.getByRole('button', { name: '2' }));
    await waitFor(() => expect(screen.getByTestId('where').textContent).toBe('/spaces/7/board?page=2'));
    expect(calls(fetchMock, '/api/spaces/7/posts?page=2', 'GET').length).toBe(1);
  });

  it('목록: 볼 권한이 없으면 403 안내, 글쓰기 없음', async () => {
    renderAt('/spaces/9/board');
    expect(await screen.findByRole('alert')).toBeTruthy();
    expect(screen.getByText('권한이 없습니다.')).toBeTruthy();
    expect(screen.queryByRole('link', { name: '글쓰기' })).toBeNull();
  });

  it('보기: 본문은 글자로, 조회수 기록은 한 번, 댓글 수정 버튼은 canEdit만', async () => {
    renderAt('/spaces/7/board/31');
    const article = await screen.findByRole('article', { name: '게시글' });
    expect(within(article).getByText(/<script>alert\(1\)<\/script>/)).toBeTruthy();
    expect(document.querySelector('script')).toBeNull();
    await waitFor(() => expect(calls(fetchMock, '/api/spaces/7/posts/31/views', 'POST').length).toBe(1));
    expect(within(article).getByRole('link', { name: '수정' }).getAttribute('href')).toBe('/spaces/7/board/31/edit');

    const mine = await screen.findByLabelText('댓글 사용자');
    expect(within(mine).getByRole('button', { name: '수정' })).toBeTruthy();
    expect(within(screen.getByLabelText('댓글 다른 회원')).queryByRole('button', { name: '수정' })).toBeNull();
  });

  it('보기: 남의 글이면 수정·삭제 없음', async () => {
    post = { ...post, canEdit: false };
    renderAt('/spaces/7/board/31');
    const article = await screen.findByRole('article', { name: '게시글' });
    expect(within(article).queryByRole('link', { name: '수정' })).toBeNull();
    expect(within(article).queryByRole('button', { name: '삭제' })).toBeNull();
  });

  it('보기: 댓글을 쓰고, 글을 지우면 목록으로', async () => {
    const user = userEvent.setup();
    renderAt('/spaces/7/board/31');
    await user.type(await screen.findByRole('textbox', { name: '댓글 쓰기' }), '좋아요');
    await user.click(screen.getByRole('button', { name: '댓글 등록' }));
    await waitFor(() => expect(bodyOf(fetchMock, '/api/spaces/7/posts/31/comments', 'POST')).toEqual({ text: '좋아요' }));

    const article = screen.getByRole('article', { name: '게시글' });
    await user.click(within(article).getByRole('button', { name: '삭제' }));
    await user.click(await screen.findByRole('button', { name: '지우기' }));
    await waitFor(() => expect(screen.getByTestId('where').textContent).toBe('/spaces/7/board'));
    expect(calls(fetchMock, '/api/spaces/7/posts/31', 'DELETE').length).toBe(1);
  });

  it('쓰기: 제목·본문을 보내고 새 글로 간다', async () => {
    const user = userEvent.setup();
    renderAt('/spaces/7/board/new');
    const save = await screen.findByRole('button', { name: '저장' });
    expect((save as HTMLButtonElement).disabled).toBe(true);
    await user.type(screen.getByRole('textbox', { name: /제목/ }), '새 글');
    await user.type(screen.getByRole('textbox', { name: /본문/ }), '한 줄{Enter}두 줄');
    await user.click(save);
    await waitFor(() => expect(screen.getByTestId('where').textContent).toBe('/spaces/7/board/40'));
    expect(bodyOf(fetchMock, '/api/spaces/7/posts', 'POST')).toEqual({ title: '새 글', text: '한 줄\n두 줄' });
  });

  it('수정: 저장된 값을 채우고 PUT, 고칠 수 없으면 안내만', async () => {
    const user = userEvent.setup();
    const view = renderAt('/spaces/7/board/31/edit');
    const title = (await screen.findByRole('textbox', { name: /제목/ })) as HTMLInputElement;
    expect(title.value).toBe('<b>공지</b>');
    await user.clear(title);
    await user.type(title, '고친 제목');
    await user.click(screen.getByRole('button', { name: '저장' }));
    await waitFor(() => expect(screen.getByTestId('where').textContent).toBe('/spaces/7/board/31'));
    expect(bodyOf(fetchMock, '/api/spaces/7/posts/31', 'PUT')).toEqual({ title: '고친 제목', text: post.text });
    view.unmount();

    post = { ...post, canEdit: false };
    renderAt('/spaces/7/board/31/edit');
    expect(await screen.findByText('고칠 수 없습니다')).toBeTruthy();
    expect(screen.queryByRole('button', { name: '저장' })).toBeNull();
  });
});
