import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MantineProvider } from '@mantine/core';
import { Notifications, notifications } from '@mantine/notifications';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { AppRoutes, createQueryClient } from '../App';
import { navigation } from '../api/client';
import type { Wiki } from '../api/wiki';

// CodeMirror는 jsdom에서 입력을 흉내 내기 어렵다. 화면 흐름(저장 요청·충돌 안내)은 글상자로 바꿔 시험하고,
// 실제 편집기 입력은 브라우저 도구(99_toolchain/browser markdown 단계)로 본다.
vi.mock('../markdown/MarkdownEditor', () => ({
  MarkdownEditor: ({
    value,
    onChange,
    onFiles,
    onCursor,
  }: {
    value: string;
    onChange: (v: string) => void;
    onFiles?: (files: File[]) => Promise<string>;
    onCursor?: (cursor: { line: number; ratio: number }) => void;
  }) => (
    <div>
      <textarea aria-label="본문(마크다운)" value={value} onChange={(e) => onChange(e.currentTarget.value)} />
      {onCursor && (
        <button type="button" onClick={() => onCursor({ line: 50, ratio: 0 })}>
          커서 이동(시험)
        </button>
      )}
      {onFiles && (
        <button
          type="button"
          onClick={() =>
            void onFiles([new File(['png'], '그림.png', { type: 'image/png' })]).then((text) => onChange(value + text))
          }
        >
          첨부(시험)
        </button>
      )}
    </div>
  ),
}));

const SAVE = '20261125123456789.png';

const revisions = [
  { revision: 3, title: '설계', format: 'MARKDOWN', editorIdx: 1, editorNick: '관리자', savedAt: '2026-11-25 10:00:00', reason: null, current: true },
  { revision: 2, title: '설계', format: 'MARKDOWN', editorIdx: 2, editorNick: '사용자', savedAt: '2026-11-25 09:30:00', reason: '오타', current: false },
  { revision: 1, title: '설계', format: 'GLIDER', editorIdx: 1, editorNick: '관리자', savedAt: '2026-11-25 09:00:00', reason: null, current: false },
];

const me = { userIdx: 2, userId: 'user@taswiki.local', nick: '사용자', grade: 1, admin: false, passwordChangeRequired: false };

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

function wiki(over: Partial<Wiki> = {}): Wiki {
  return {
    wikiIdx: 7,
    spaceIdx: 1,
    spaceName: '기본공간',
    title: '<b>설계</b> 문서',
    format: 'MARKDOWN',
    revision: 3,
    authorIdx: 1,
    authorNick: '관리자',
    createdAt: '2026-11-25 09:00:00',
    updatedAt: '2026-11-25 10:00:00',
    viewCount: 4,
    agreeCount: 1,
    canEdit: true,
    canDelete: false,
    childCount: 0,
    canMove: false,
    tags: ['설계'],
    markdown: '# 개요\n\n<script>alert(1)</script>',
    html: '<h1 id="개요">개요</h1><p>본문 문단</p><h2 id="다음">다음</h2>',
    headings: [
      { level: 1, text: '개요', id: '개요' },
      { level: 2, text: '다음', id: '다음' },
    ],
    mermaidCount: 0,
    ...over,
  };
}

describe('위키 화면', () => {
  let fetchMock: ReturnType<typeof vi.fn>;
  let current: Wiki;
  let calls: { url: string; method: string; body: unknown }[];
  let putStatus: number;
  let files: unknown[];

  beforeEach(() => {
    document.cookie = 'XSRF-TOKEN=abc';
    current = wiki();
    calls = [];
    putStatus = 200;
    files = [];
    fetchMock = vi.fn((url: string, init: RequestInit) => {
      const method = init?.method ?? 'GET';
      const body = init?.body instanceof FormData ? 'FORM' : init?.body ? JSON.parse(init.body as string) : undefined;
      calls.push({ url, method, body });
      if (url === '/api/me') return respond({ data: me });
      if (url === '/api/wikis/7' && method === 'GET') return respond({ data: current });
      if (url === '/api/wikis/7/views') return respond({ data: null });
      if (url === '/api/wikis/7/comments' && method === 'GET')
        return respond({
          data: [{ commentIdx: 1, text: '<i>첫 댓글</i>', authorIdx: 2, authorNick: '사용자', createdAt: '2026-11-25 11:00:00', canEdit: true }],
        });
      if (url === '/api/markdown/render') return respond({ data: { html: `<p>미리보기:${body.markdown}</p>`, headings: [], mermaidCount: 0 } });
      if (url === '/api/wikis/7' && method === 'PUT') {
        if (putStatus === 409) return respond({ error: { code: 'CONFLICT', message: '다른 사용자가 먼저 저장했습니다(지금 리비전 4).' } }, 409);
        return respond({ data: { wikiIdx: 7, revision: 4 } });
      }
      if (url === '/api/spaces/1/wikis' && method === 'POST') return respond({ data: { wikiIdx: 8, revision: 1 } });
      if (url === '/api/wikis/7?revision=3' && method === 'DELETE') return respond({ data: { flag: 'success', msg: '처리 되었습니다.' } });
      if (url === '/api/wikis/7/files') return respond({ data: files });
      if (url === '/api/uploads' && method === 'POST')
        return respond({ data: { name: '그림.png', saveName: SAVE, size: 3, image: true, url: `/api/files/${SAVE}` } });
      if (url === '/api/markdown/templates' && method === 'GET')
        return respond({ data: [{ templateIdx: 5, name: '회의록', authorIdx: 2, authorNick: '사용자', canDelete: true }] });
      if (url === '/api/markdown/templates/5') return respond({ data: { templateIdx: 5, name: '회의록', markdown: '## 참석자\n' } });
      if (url === '/api/wikis/7/revisions') return respond({ data: revisions });
      if (url === '/api/wikis/7/revisions/3')
        return respond({ data: { wikiIdx: 7, revision: 3, title: '설계', format: 'MARKDOWN', markdown: '가\n나\n다', html: '<p>r3</p>' } });
      if (url === '/api/wikis/7/revisions/2')
        return respond({ data: { wikiIdx: 7, revision: 2, title: '설계', format: 'MARKDOWN', markdown: '가\n다', html: '<p>r2</p>' } });
      if (url === '/api/wikis/7/revisions/2/restore') return respond({ data: { wikiIdx: 7, revision: 4 } });
      if (url === '/api/wikis/7/move/spaces')
        return respond({
          data: [
            { spaceIdx: 1, name: '기본공간', current: true },
            { spaceIdx: 2, name: '운영', current: false },
          ],
        });
      if (url === '/api/wikis/7/move/parents?spaceIdx=1') return respond({ data: [{ wikiIdx: 3, title: '상위 문서', level: 0 }] });
      if (url === '/api/wikis/7/move/parents?spaceIdx=2')
        return respond({
          data: [
            { wikiIdx: 9, title: '운영 문서', level: 0 },
            { wikiIdx: 10, title: '운영 하위', level: 1 },
          ],
        });
      if (url === '/api/wikis/7/move' && method === 'POST') {
        if (body.parentIdx === null) return respond({ error: { code: 'BAD_REQUEST', message: '지금과 같은 위치입니다.' } }, 400);
        return respond({ data: { wikiIdx: 7, spaceIdx: 2, parentIdx: 9, moved: 3 } });
      }
      if (url === '/api/tags')
        return respond({
          data: [
            { tag: '설계', wikiCount: 3 },
            { tag: 'SR', wikiCount: 152 },
            { tag: '체납', wikiCount: 4 },
          ],
        });
      return respond({ error: { code: 'NOT_FOUND', message: '없음' } }, 404);
    });
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => {
    cleanup();
    window.localStorage.clear(); // 64: 임시 저장본이 다음 시험에 남지 않게
    notifications.clean();
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('보기: 제목·태그·댓글은 글자로, 본문은 서버 html로, 목차와 조회수 기록', async () => {
    const user = userEvent.setup();
    renderAt('/wikis/7');
    expect(await screen.findByRole('heading', { level: 1, name: '<b>설계</b> 문서' })).toBeTruthy();
    expect(screen.getByText('본문 문단')).toBeTruthy();
    expect(within(screen.getByRole('navigation', { name: '목차' })).getByText('다음')).toBeTruthy();
    expect(screen.getByRole('link', { name: '설계' }).getAttribute('href')).toBe('/space/tag/%EC%84%A4%EA%B3%84');
    expect(await screen.findByText('<i>첫 댓글</i>')).toBeTruthy();
    expect(screen.getByRole('link', { name: '수정' }).getAttribute('href')).toBe('/wikis/7/edit');
    // 101(R-101): 주 동작 말고는 ⋯ 메뉴 안에 있다
    await user.click(within(screen.getByLabelText('문서 동작')).getByRole('button', { name: '문서 동작 더 보기' }));
    expect(await screen.findByRole('menuitem', { name: '신고' })).toBeTruthy();
    expect(screen.queryByRole('menuitem', { name: '삭제' })).toBeNull();
    expect(document.querySelector('script')).toBeNull();
    await waitFor(() => expect(calls.some((c) => c.url === '/api/wikis/7/views' && c.method === 'POST')).toBe(true));
  });

  it('삭제(43, R-051): 지울 수 있으면 버튼, 하위 글이 있으면 확인 창에 알리고 확인해야 지운다', async () => {
    const user = userEvent.setup();
    const assign = vi.spyOn(navigation, 'assign').mockImplementation(() => undefined);
    renderAt('/wikis/7');
    await screen.findByRole('heading', { name: '<b>설계</b> 문서' });
    await user.click(screen.getByRole('button', { name: '문서 동작 더 보기' }));
    await screen.findByRole('menuitem', { name: '신고' });
    expect(screen.queryByRole('menuitem', { name: '삭제' })).toBeNull(); // canDelete false
    expect(screen.queryByRole('button', { name: '잠금' })).toBeNull(); // 잠금 기능은 R-077에서 지웠다
    cleanup();
    current = wiki({ canDelete: true, childCount: 2 });
    renderAt('/wikis/7');
    await user.click(await screen.findByRole('button', { name: '문서 동작 더 보기' }));
    await user.click(await screen.findByRole('menuitem', { name: '삭제' }));
    const dialog = await screen.findByRole('dialog');
    expect(within(dialog).getByText('하위 글이 2개 있습니다')).toBeTruthy();
    expect(calls.some((c) => c.method === 'DELETE')).toBe(false);
    await user.click(within(dialog).getByRole('button', { name: '지우기' }));
    await waitFor(() => expect(assign).toHaveBeenCalledWith('/app/spaces/1'));
    expect(calls.filter((c) => c.method === 'DELETE').map((c) => c.url)).toEqual(['/api/wikis/7?revision=3']);
  });

  it('이동(65, R-066): 옮길 수 있으면 버튼, 공간·부모를 골라 하위 글과 함께 옮기고, 서버 거부는 창에 보인다', async () => {
    const user = userEvent.setup();
    renderAt('/wikis/7');
    await screen.findByRole('heading', { name: '<b>설계</b> 문서' });
    await user.click(screen.getByRole('button', { name: '문서 동작 더 보기' }));
    await screen.findByRole('menuitem', { name: '신고' });
    expect(screen.queryByRole('menuitem', { name: '이동' })).toBeNull(); // canMove false
    cleanup();
    current = wiki({ canMove: true, childCount: 2 });
    renderAt('/wikis/7');
    await user.click(await screen.findByRole('button', { name: '문서 동작 더 보기' }));
    await user.click(await screen.findByRole('menuitem', { name: '이동' }));
    const dialog = await screen.findByRole('dialog', { name: '위키 이동' });
    expect(within(dialog).getByText('하위 글 2개도 함께 옮겨집니다')).toBeTruthy();
    // 처음은 지금 공간, 부모는 맨 위. 그대로 옮기면 서버가 400으로 거부하고 창에 보인다
    await waitFor(() => expect(calls.some((c) => c.url === '/api/wikis/7/move/parents?spaceIdx=1')).toBe(true));
    await user.click(within(dialog).getByRole('button', { name: '옮기기' }));
    expect(await within(dialog).findByText('지금과 같은 위치입니다.')).toBeTruthy();
    // 다른 공간을 고르면 그 공간의 문서가 부모 후보가 된다
    await user.click(within(dialog).getAllByLabelText('공간')[0]);
    await user.click(await screen.findByRole('option', { name: '운영' }));
    await waitFor(() => expect(calls.some((c) => c.url === '/api/wikis/7/move/parents?spaceIdx=2')).toBe(true));
    await user.click(within(dialog).getAllByLabelText('부모 문서')[0]);
    await user.click(await screen.findByRole('option', { name: '운영 문서' }));
    await user.click(within(dialog).getByRole('button', { name: '옮기기' }));
    expect(await screen.findByText('하위 글 2개와 함께 옮겼습니다.')).toBeTruthy();
    expect(calls.filter((c) => c.url === '/api/wikis/7/move').map((c) => c.body)).toEqual([
      { spaceIdx: 1, parentIdx: null },
      { spaceIdx: 2, parentIdx: 9 },
    ]);
  });

  it('보기: 옛 형식 문서는 변환 안내와 원문(글자)을 보여 준다(47)', async () => {
    const user = userEvent.setup();
    current = wiki({ format: 'GLIDER', html: undefined, markdown: undefined, source: '[b]굵게[/b] <script>alert(1)</script>' });
    renderAt('/wikis/7');
    expect(await screen.findByText('변환이 필요한 문서입니다')).toBeTruthy();
    const source = screen.getByLabelText('옛 형식 원문');
    expect(source.textContent).toBe('[b]굵게[/b] <script>alert(1)</script>');
    expect(document.querySelector('script')).toBeNull();
    await user.click(screen.getByRole('button', { name: '문서 동작 더 보기' }));
    await screen.findByRole('menuitem', { name: '인쇄·PDF' });
    expect(screen.queryByRole('menuitem', { name: 'HTML 저장' })).toBeNull();
    expect(screen.getByRole('link', { name: '수정' })).toBeTruthy();
    await waitFor(() => expect(calls.some((c) => c.url === '/api/wikis/7/views')).toBe(true));
  });

  it('수정: 옛 형식 문서는 원문을 편집기에 넣고 마크다운으로 저장한다는 안내(47)', async () => {
    current = wiki({ format: 'GLIDER', html: undefined, markdown: undefined, source: '[b]굵게[/b]' });
    renderAt('/wikis/7/edit');
    expect(await screen.findByText('옛 형식 문서를 마크다운으로 바꿉니다')).toBeTruthy();
    const box = await screen.findByRole('textbox', { name: '본문(마크다운)' });
    expect((box as HTMLTextAreaElement).value).toBe('[b]굵게[/b]');
  });

  it('수정: 원문을 고쳐 baseRevision과 함께 저장하고 보기로 간다', async () => {
    const user = userEvent.setup();
    renderAt('/wikis/7/edit');
    const box = await screen.findByRole('textbox', { name: '본문(마크다운)' });
    expect((box as HTMLTextAreaElement).value).toBe('# 개요\n\n<script>alert(1)</script>');
    await user.clear(box);
    await user.type(box, '새 본문');
    await user.type(screen.getByRole('textbox', { name: '수정 사유' }), '오타');
    await waitFor(() => expect(screen.getByText('미리보기:새 본문')).toBeTruthy(), { timeout: 3000 });
    await user.click(screen.getByRole('button', { name: '저장' }));
    await waitFor(() => expect(calls.some((c) => c.url === '/api/wikis/7' && c.method === 'PUT')).toBe(true));
    const put = calls.find((c) => c.method === 'PUT')!;
    expect(put.body).toEqual({ title: '<b>설계</b> 문서', markdown: '새 본문', tags: ['설계'], editReason: '오타', baseRevision: 3, uploads: [] });
    expect(await screen.findByRole('heading', { level: 1, name: '<b>설계</b> 문서' })).toBeTruthy();
  });

  it('수정(넓은 화면): 보기 방식 분할·편집만·미리보기만, 미리보기는 편집기와 같은 높이, 고른 방식을 기억한다(58)', async () => {
    window.localStorage.clear();
    const original = window.matchMedia;
    window.matchMedia = vi.fn().mockImplementation((query: string) => ({
      matches: query.includes('min-width'),
      media: query,
      onchange: null,
      addListener: vi.fn(),
      removeListener: vi.fn(),
      addEventListener: vi.fn(),
      removeEventListener: vi.fn(),
      dispatchEvent: vi.fn(),
    }));
    const pane = (name: string) => document.querySelector(`[data-pane="${name}"]`) as HTMLElement;
    const hidden = (name: string) => pane(name).style.display === 'none';
    const renders = () => calls.filter((c) => c.url === '/api/markdown/render').length;
    try {
      const user = userEvent.setup();
      const view = renderAt('/wikis/7/edit');
      const box = await screen.findByRole('textbox', { name: '본문(마크다운)' });
      await screen.findByRole('radio', { name: '분할 보기' });
      expect((screen.getByRole('radio', { name: '분할 보기' }) as HTMLInputElement).checked).toBe(true);
      expect(hidden('editor') || hidden('preview')).toBe(false);
      expect(screen.getByLabelText('미리보기 영역').style.flex).toBe('1 1 0px'); // 분할: 편집기 칸 높이에 맞춤(내부 스크롤)
      await waitFor(() => expect(renders()).toBeGreaterThan(0));

      await user.click(screen.getByRole('radio', { name: '편집만' }));
      expect(hidden('preview')).toBe(true);
      expect(hidden('editor')).toBe(false);
      expect(window.localStorage.getItem('taswiki.editorView')).toBe('edit');
      const before = renders();
      await user.type(box, ' 추가');
      await new Promise((r) => setTimeout(r, 800));
      expect(renders()).toBe(before); // 편집만 볼 때는 미리보기를 요청하지 않는다

      await user.click(screen.getByRole('radio', { name: '미리보기만' }));
      expect(hidden('editor')).toBe(true);
      expect(hidden('preview')).toBe(false);
      expect(screen.getByLabelText('미리보기 영역').style.height).toBe('60vh'); // 혼자 보일 때는 고정 높이
      await waitFor(() => expect(screen.getByText(/미리보기:.* 추가/)).toBeTruthy());
      expect((screen.getByRole('textbox', { name: '본문(마크다운)', hidden: true }) as HTMLTextAreaElement).value).toContain(' 추가'); // 숨겨도 내용이 남음

      view.unmount();
      renderAt('/wikis/7/edit');
      await screen.findByRole('radio', { name: '미리보기만' });
      expect((screen.getByRole('radio', { name: '미리보기만' }) as HTMLInputElement).checked).toBe(true);
      expect(hidden('editor')).toBe(true);
    } finally {
      window.matchMedia = original;
      window.localStorage.clear();
    }
  });

  it('수정(넓은 화면): 분할 보기에서만 미리보기가 편집기 커서를 따라 스크롤한다(63)', async () => {
    window.localStorage.clear();
    const original = window.matchMedia;
    window.matchMedia = vi.fn().mockImplementation((query: string) => ({
      matches: query.includes('min-width'),
      media: query,
      onchange: null,
      addListener: vi.fn(),
      removeListener: vi.fn(),
      addEventListener: vi.fn(),
      removeEventListener: vi.fn(),
      dispatchEvent: vi.fn(),
    }));
    try {
      const user = userEvent.setup();
      renderAt('/wikis/7/edit');
      await screen.findByRole('radio', { name: '분할 보기' });
      await screen.findByText(/미리보기:/);
      const pane = screen.getByLabelText('미리보기 영역');
      // jsdom에는 화면 배치가 없어 내용 높이·칸 높이를 정해 준다
      Object.defineProperty(pane, 'scrollHeight', { value: 1000 });
      Object.defineProperty(pane, 'clientHeight', { value: 200 });
      const scrollTo = vi.fn();
      pane.scrollTo = scrollTo as typeof pane.scrollTo;

      await user.click(screen.getByRole('button', { name: '커서 이동(시험)' }));
      expect(scrollTo).toHaveBeenCalledWith({ top: 800, behavior: 'smooth' }); // 문서 끝 줄 → 내용 끝(칸 높이만큼 뺌)

      scrollTo.mockClear();
      await user.click(screen.getByRole('radio', { name: '편집만' }));
      await user.click(screen.getByRole('button', { name: '커서 이동(시험)' }));
      expect(scrollTo).not.toHaveBeenCalled(); // 편집만이면 따라가지 않는다
    } finally {
      window.matchMedia = original;
      window.localStorage.clear();
    }
  });

  it('수정: 다른 사람이 먼저 저장했으면(409) 안내하고 쓴 내용은 남긴다', async () => {
    putStatus = 409;
    const user = userEvent.setup();
    renderAt('/wikis/7/edit');
    const box = await screen.findByRole('textbox', { name: '본문(마크다운)' });
    await user.type(box, ' 추가');
    await user.click(screen.getByRole('button', { name: '저장' }));
    const dialog = await screen.findByRole('dialog', { name: '다른 사용자가 먼저 저장했습니다' });
    expect(within(dialog).getByText('다른 사용자가 먼저 저장했습니다(지금 리비전 4).')).toBeTruthy();
    await user.click(within(dialog).getByRole('button', { name: '계속 편집' }));
    expect((screen.getByRole('textbox', { name: '본문(마크다운)' }) as HTMLTextAreaElement).value).toContain(' 추가');
  });

  it('작성: 공간에 새 문서를 만들고 보기로 간다', async () => {
    current = wiki({ wikiIdx: 8, title: '새 문서', tags: [] });
    const user = userEvent.setup();
    renderAt('/spaces/1/wikis/new');
    await user.type(await screen.findByRole('textbox', { name: '제목' }), '새 문서');
    await user.type(screen.getByRole('textbox', { name: '본문(마크다운)' }), '내용');
    await user.click(screen.getByRole('button', { name: '저장' }));
    await waitFor(() => expect(calls.some((c) => c.url === '/api/spaces/1/wikis')).toBe(true));
    expect(calls.find((c) => c.url === '/api/spaces/1/wikis')!.body).toEqual({ title: '새 문서', markdown: '내용', tags: [], uploads: [] });
  });

  it('임시 저장(64, R-062): 쓰다가 나간 뒤 다시 열면 안내, 불러오기로 되살리고 저장하면 지운다', async () => {
    const user = userEvent.setup();
    const KEY = 'taswiki.draft.2.wiki-7';
    renderAt('/wikis/7/edit');
    const box = await screen.findByRole('textbox', { name: '본문(마크다운)' });
    await user.clear(box);
    await user.type(box, '쓰던 본문');
    await waitFor(() => expect(screen.getByTestId('draft-saved')).toBeTruthy(), { timeout: 3000 });
    expect(JSON.parse(window.localStorage.getItem(KEY)!)).toMatchObject({ markdown: '쓰던 본문', baseRevision: 3, tags: ['설계'] });
    cleanup(); // 저장하지 않고 나감

    renderAt('/wikis/7/edit');
    const notice = await screen.findByRole('status', { name: /임시 저장본/ });
    expect(within(notice).queryByText(/다른 사람이 문서를 고쳤습니다/)).toBeNull(); // 같은 리비전
    expect((screen.getByRole('textbox', { name: '본문(마크다운)' }) as HTMLTextAreaElement).value).toBe('# 개요\n\n<script>alert(1)</script>');
    await user.click(within(notice).getByRole('button', { name: '불러오기' }));
    expect((screen.getByRole('textbox', { name: '본문(마크다운)' }) as HTMLTextAreaElement).value).toBe('쓰던 본문');
    expect(screen.queryByRole('status', { name: /임시 저장본/ })).toBeNull();
    await user.click(screen.getByRole('button', { name: '저장' }));
    await waitFor(() => expect(calls.some((c) => c.url === '/api/wikis/7' && c.method === 'PUT')).toBe(true));
    expect(calls.find((c) => c.method === 'PUT')!.body).toMatchObject({ markdown: '쓰던 본문', baseRevision: 3 });
    await screen.findByRole('heading', { level: 1, name: '<b>설계</b> 문서' });
    expect(window.localStorage.getItem(KEY)).toBeNull();
  });

  it('임시 저장(64): 그 뒤 리비전이 바뀌었으면 덮어쓰기를 경고하고, 버리기를 누르면 지운다. 다른 회원 것은 보이지 않는다', async () => {
    const user = userEvent.setup();
    const draft = { title: '옛 제목', markdown: '옛 본문', tags: [], uploads: [], baseRevision: 2, savedAt: Date.now() };
    window.localStorage.setItem('taswiki.draft.2.wiki-7', JSON.stringify(draft));
    window.localStorage.setItem('taswiki.draft.9.wiki-7', JSON.stringify({ ...draft, baseRevision: 3 }));
    renderAt('/wikis/7/edit');
    const notice = await screen.findByRole('status', { name: /임시 저장본/ });
    expect(within(notice).getByText(/다른 사람이 문서를 고쳤습니다\(리비전 2 → 3\)/)).toBeTruthy();
    await user.click(within(notice).getByRole('button', { name: '버리기' }));
    expect(screen.queryByRole('status', { name: /임시 저장본/ })).toBeNull();
    expect(window.localStorage.getItem('taswiki.draft.2.wiki-7')).toBeNull();
    expect(window.localStorage.getItem('taswiki.draft.9.wiki-7')).not.toBeNull(); // 다른 회원(9번)의 것은 건드리지 않음
    expect((screen.getByRole('textbox', { name: '본문(마크다운)' }) as HTMLTextAreaElement).value).toBe('# 개요\n\n<script>alert(1)</script>');
  });

  it('임시 저장(64): 새 글은 공간별로 두고, 취소하면 지운다', async () => {
    const user = userEvent.setup();
    renderAt('/spaces/1/wikis/new');
    await user.type(await screen.findByRole('textbox', { name: '본문(마크다운)' }), '새 글 메모');
    await waitFor(() => expect(window.localStorage.getItem('taswiki.draft.2.new-1-0')).not.toBeNull(), { timeout: 3000 });
    await user.click(screen.getByRole('button', { name: '취소' }));
    expect(window.localStorage.getItem('taswiki.draft.2.new-1-0')).toBeNull();
  });

  it('태그 자동완성(64, R-064): 기존 태그를 문서 수와 함께 제안하고, 대소문자만 다르면 기존 표기로 넣는다', async () => {
    current = wiki({ wikiIdx: 8, title: '새 문서', tags: [] });
    const user = userEvent.setup();
    renderAt('/spaces/1/wikis/new');
    await user.type(await screen.findByRole('textbox', { name: '제목' }), '새 문서');
    const tagBox = screen.getByPlaceholderText(/입력 뒤 Enter/);
    await user.type(tagBox, 'sr{Enter}');
    await user.type(tagBox, '체');
    const option = await screen.findByRole('option', { name: /체납/ });
    expect(option.textContent).toContain('4건');
    await user.click(option);
    await user.click(screen.getByRole('button', { name: '저장' }));
    await waitFor(() => expect(calls.some((c) => c.url === '/api/spaces/1/wikis')).toBe(true));
    expect((calls.find((c) => c.url === '/api/spaces/1/wikis')!.body as { tags: string[] }).tags).toEqual(['SR', '체납']);
  });

  it('첨부: 올린 파일을 본문에 넣고, 저장할 때 본문에 남은 첨부만 보낸다', async () => {
    const user = userEvent.setup();
    renderAt('/wikis/7/edit');
    const box = await screen.findByRole('textbox', { name: '본문(마크다운)' });
    await user.click(screen.getByRole('button', { name: '첨부(시험)' }));
    await waitFor(() => expect((box as HTMLTextAreaElement).value).toContain(`![그림.png](/api/files/${SAVE})`));
    expect(calls.find((c) => c.url === '/api/uploads')!.body).toBe('FORM');
    await user.click(screen.getByRole('button', { name: '저장' }));
    await waitFor(() => expect(calls.some((c) => c.method === 'PUT')).toBe(true));
    expect((calls.find((c) => c.method === 'PUT')!.body as { uploads: string[] }).uploads).toEqual([SAVE]);
  });

  it('하위 글: 부모 제목을 보여 주고 parentIdx로 저장한다', async () => {
    const user = userEvent.setup();
    renderAt('/spaces/1/wikis/new?parent=7');
    expect(await screen.findByRole('heading', { name: '하위 글 쓰기' })).toBeTruthy();
    expect(within(screen.getByLabelText('부모 위키')).getByRole('link', { name: '<b>설계</b> 문서' })).toBeTruthy();
    await user.type(screen.getByRole('textbox', { name: '제목' }), '하위');
    await user.click(screen.getByRole('button', { name: '저장' }));
    await waitFor(() => expect(calls.some((c) => c.url === '/api/spaces/1/wikis')).toBe(true));
    expect((calls.find((c) => c.url === '/api/spaces/1/wikis')!.body as { parentIdx: number }).parentIdx).toBe(7);
  });

  it('템플릿: 빈 본문에는 고른 템플릿을 바로 넣는다', async () => {
    const user = userEvent.setup();
    renderAt('/spaces/1/wikis/new');
    await user.click(await screen.findByRole('button', { name: '템플릿' }));
    const dialog = await screen.findByRole('dialog', { name: '템플릿' });
    await user.click(within(within(dialog).getByLabelText('템플릿 회의록')).getByRole('button', { name: '넣기' }));
    await waitFor(() =>
      expect((screen.getByRole('textbox', { name: '본문(마크다운)' }) as HTMLTextAreaElement).value).toBe('## 참석자\n'),
    );
  });

  it('보기: 하위 글·리비전 링크와 첨부 목록', async () => {
    files = [{ fileIdx: 9, name: '자료.zip', saveName: '20261125000000001.zip', type: 'zip', size: 2048, image: false, url: '/api/files/20261125000000001.zip' }];
    const user = userEvent.setup();
    renderAt('/wikis/7');
    const actions = await screen.findByLabelText('문서 동작');
    await user.click(within(actions).getByRole('button', { name: '문서 동작 더 보기' }));
    expect((await screen.findByRole('menuitem', { name: '하위 글 쓰기' })).getAttribute('href')).toBe('/spaces/1/wikis/new?parent=7');
    expect(screen.getByRole('menuitem', { name: '리비전 기록' }).getAttribute('href')).toBe('/wikis/7/revisions');
    const attach = await screen.findByLabelText('첨부');
    expect(within(attach).getByRole('link', { name: '자료.zip' }).getAttribute('download')).toBe('자료.zip');
  });

  it('리비전: 앞·뒤 리비전 원문을 줄 단위로 비교하고 되돌린다', async () => {
    const user = userEvent.setup();
    renderAt('/wikis/7/revisions');
    const compare = await screen.findByLabelText('리비전 비교');
    expect(within(compare).getByText(/추가 1줄, 삭제 0줄/)).toBeTruthy();
    expect(within(compare).getByLabelText('추가한 줄').textContent).toContain('나');
    // 옛 형식 리비전은 보기·되돌리기가 없다
    const rows = within(screen.getByRole('table', { name: '리비전 목록' })).getAllByRole('row');
    expect(within(rows[3]).queryByRole('button', { name: '되돌리기' })).toBeNull();
    await user.click(within(rows[2]).getByRole('button', { name: '되돌리기' }));
    await user.click(within(await screen.findByRole('dialog', { name: '리비전 되돌리기' })).getByRole('button', { name: '되돌리기' }));
    await waitFor(() => expect(calls.some((c) => c.url === '/api/wikis/7/revisions/2/restore')).toBe(true));
    expect(calls.find((c) => c.url === '/api/wikis/7/revisions/2/restore')!.body).toEqual({ baseRevision: 3 });
  });
});
