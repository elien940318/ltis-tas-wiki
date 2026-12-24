import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate, useParams, useSearchParams } from 'react-router';
import {
  Alert,
  Anchor,
  Box,
  Button,
  Group,
  Kbd,
  Loader,
  Modal,
  Paper,
  SegmentedControl,
  SimpleGrid,
  Stack,
  Tabs,
  TagsInput,
  Text,
  TextInput,
  Title,
} from '@mantine/core';
import { useDebouncedValue, useHotkeys, useMediaQuery } from '@mantine/hooks';
import { IconArrowsMaximize, IconDeviceFloppy, IconTemplate } from '../icons';
import { notifications } from '@mantine/notifications';
import { useQueryClient } from '@tanstack/react-query';
import { ApiError } from '../api/client';
import {
  createTemplate,
  createWiki,
  deleteTemplate,
  getTemplate,
  updateWiki,
  uploadFile,
  useRenderPreview,
  useTemplates,
  useWiki,
  wikiKeys,
} from '../api/wiki';
import { useTags } from '../api/lists';
import { useMe } from '../api/me';
import { QueryError } from '../components/QueryError';
import { type EditorCursor, MarkdownEditor } from '../markdown/MarkdownEditor';
import { MarkdownView } from '../markdown/MarkdownView';
import { attachmentMarkdown } from '../markdown/markdownCommands';
import { followTop, previewAnchors, sourceAnchors } from '../markdown/previewFollow';
import { type WikiDraft, draftKey, readDraft, removeDraft, writeDraft } from '../markdown/wikiDraft';

// 위키 작성·수정 (R-016 8단계, 31). 원문 편집기 + 서버 렌더링 미리보기(보기 화면과 같은 결과).
// 수정은 편집을 시작한 리비전(baseRevision)으로 저장하고, 다른 사람이 먼저 저장했으면 서버가 409를 준다.
// 32: 첨부(올린 파일은 저장할 때 이 위키에 붙는다), 템플릿, 하위 글(?parent=), 전체 화면.
// 58: 넓은 화면의 보기 방식(분할·편집만·미리보기만, 브라우저에 기억). 미리보기는 편집기와 같은 높이에 고정하고 안에서 스크롤한다.
// 63: 분할 보기에서는 미리보기가 편집기 커서 쪽으로 따라간다(markdown/previewFollow.ts). 미리보기를 직접 스크롤하면 멈춘다.
// 64: 바뀐 내용을 이 브라우저에 임시 저장하고 다시 열면 불러오기·버리기를 묻는다(R-062, markdown/wikiDraft.ts).
//     태그 칸은 기존 태그를 문서 수와 함께 제안하고, 대소문자만 다르면 기존 표기로 넣는다(R-064).

const TITLE_MAX = 200;
const TAG_MAX = 20;
const REASON_MAX = 100;
const TEMPLATE_NAME_MAX = 100;
/** 입력을 멈추고 이만큼 지나면 임시 저장한다(64) */
const DRAFT_DELAY_MS = 1000;
const TAG_SUGGEST_LIMIT = 10;

function formatTime(ms: number) {
  const d = new Date(ms);
  const two = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${two(d.getMonth() + 1)}-${two(d.getDate())} ${two(d.getHours())}:${two(d.getMinutes())}`;
}

type Content = { title: string; markdown: string; tags: string[] };
const sameContent = (a: Content, b: Content) => a.title === b.title && a.markdown === b.markdown && a.tags.join('\n') === b.tags.join('\n');

function errorMessage(error: unknown) {
  return error instanceof ApiError ? error.message : '다시 시도하세요.';
}

/** 넓은 화면의 보기 방식 (58). 좁은 화면은 편집·미리보기 탭 */
type EditorView = 'split' | 'edit' | 'preview';
export const EDITOR_VIEW_STORAGE_KEY = 'taswiki.editorView';
const VIEW_OPTIONS: { value: EditorView; label: string }[] = [
  { value: 'split', label: '분할 보기' },
  { value: 'edit', label: '편집만' },
  { value: 'preview', label: '미리보기만' },
];

function readEditorView(): EditorView {
  try {
    const saved = window.localStorage.getItem(EDITOR_VIEW_STORAGE_KEY);
    return saved === 'edit' || saved === 'preview' ? saved : 'split';
  } catch {
    return 'split';
  }
}

function useEditorView(): [EditorView, (view: EditorView) => void] {
  const [view, setView] = useState<EditorView>(readEditorView);
  const change = (next: EditorView) => {
    setView(next);
    try {
      window.localStorage.setItem(EDITOR_VIEW_STORAGE_KEY, next);
    } catch {
      // 기억하지 못해도 이번 화면에서는 고른 방식으로 보인다
    }
  };
  return [view, change];
}

export function WikiNewPage() {
  const { spaceIdx } = useParams();
  const [search] = useSearchParams();
  const space = Number(spaceIdx);
  const parentParam = search.get('parent');
  const parent = parentParam === null ? undefined : Number(parentParam);
  if (!Number.isInteger(space) || space <= 0 || (parent !== undefined && (!Number.isInteger(parent) || parent <= 0))) {
    return <QueryError error={new ApiError(404, 'NOT_FOUND', '공간·부모 위키 번호가 올바르지 않습니다.')} />;
  }
  return parent === undefined ? (
    <WikiForm mode="new" spaceIdx={space} initial={{ title: '', markdown: '', tags: [] }} />
  ) : (
    <ChildWikiNew spaceIdx={space} parentIdx={parent} />
  );
}

/** 하위 글 작성: 부모를 읽어 제목을 보여 준다(같은 공간인지는 서버가 저장할 때 다시 본다) */
function ChildWikiNew({ spaceIdx, parentIdx }: { spaceIdx: number; parentIdx: number }) {
  const parent = useWiki(parentIdx);
  if (parent.isPending) return <Loader aria-label="불러오는 중" />;
  if (parent.isError) return <QueryError error={parent.error} onRetry={() => void parent.refetch()} />;
  if (parent.data.spaceIdx !== spaceIdx) {
    return <QueryError error={new ApiError(404, 'NOT_FOUND', '이 공간의 위키가 아닙니다.')} />;
  }
  return (
    <WikiForm
      mode="new"
      spaceIdx={spaceIdx}
      spaceName={parent.data.spaceName}
      parent={{ wikiIdx: parentIdx, title: parent.data.title }}
      initial={{ title: '', markdown: '', tags: [] }}
    />
  );
}

export function WikiEditPage() {
  const { wikiIdx } = useParams();
  const idx = Number(wikiIdx);
  const wiki = useWiki(idx);

  if (wiki.isPending) return <Loader aria-label="불러오는 중" />;
  if (wiki.isError) return <QueryError error={wiki.error} onRetry={() => void wiki.refetch()} />;
  if (!wiki.data.canEdit) {
    return (
      <Alert color="yellow" title="수정할 수 없습니다" role="alert">
        이 공간의 수정 권한이 없습니다.{' '}
        <Anchor href={`/app/wikis/${idx}`}>보기로 돌아가기</Anchor>
      </Alert>
    );
  }
  // 47: 옛 형식(GLIDER) 문서는 원문을 편집기에 넣는다. 저장하면 마크다운 문서가 된다(사용자 결정)
  const glider = wiki.data.format === 'GLIDER';
  const form = (
    <WikiForm
      key={`${idx}-${wiki.data.revision}`}
      mode="edit"
      spaceIdx={wiki.data.spaceIdx}
      wikiIdx={idx}
      baseRevision={wiki.data.revision}
      spaceName={wiki.data.spaceName}
      initial={{ title: wiki.data.title, markdown: (glider ? wiki.data.source : wiki.data.markdown) ?? '', tags: wiki.data.tags }}
    />
  );
  if (!glider) return form;
  return (
    <Stack>
      <Alert color="yellow" title="옛 형식 문서를 마크다운으로 바꿉니다" role="status">
        원문을 그대로 편집기에 넣었습니다. 저장하면 마크다운 문서가 되고, 옛 본은 리비전 기록에 남습니다. 옛 태그 서식은 깨질 수 있으니 확인한 뒤
        저장하세요.
      </Alert>
      {form}
    </Stack>
  );
}

interface FormProps {
  mode: 'new' | 'edit';
  spaceIdx: number;
  wikiIdx?: number;
  baseRevision?: number;
  spaceName?: string | null;
  parent?: { wikiIdx: number; title: string };
  initial: { title: string; markdown: string; tags: string[] };
}

function WikiForm({ mode, spaceIdx, wikiIdx, baseRevision, spaceName, parent, initial }: FormProps) {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const wide = useMediaQuery('(min-width: 62em)');
  const [title, setTitle] = useState(initial.title);
  const [markdown, setMarkdown] = useState(initial.markdown);
  const [tags, setTags] = useState<string[]>(initial.tags);
  const [editReason, setEditReason] = useState('');
  const [saving, setSaving] = useState(false);
  const [conflict, setConflict] = useState<string | null>(null);
  const [full, setFull] = useState(false);
  const [templatesOpen, setTemplatesOpen] = useState(false);
  const [view, setView] = useEditorView();
  // 이번 화면에서 올린 임시 첨부의 저장 이름. 저장할 때 본문에 남아 있는 것만 보낸다
  const uploads = useRef<string[]>([]);
  const [debounced] = useDebouncedValue(markdown, 500);
  // 편집만 볼 때는 미리보기를 서버에 요청하지 않는다(58)
  const showEditor = !wide || view !== 'preview';
  const showPreview = !wide || view !== 'edit';
  const preview = useRenderPreview(debounced, showPreview);
  const split = wide && showEditor && showPreview;

  // 63: 분할 보기에서 미리보기가 편집기 커서를 따라간다
  const previewRef = useRef<HTMLDivElement>(null);
  const cursor = useRef<EditorCursor | null>(null);
  const following = useRef(false);
  const splitRef = useRef(split);
  splitRef.current = split;
  // 지금 보이는 미리보기를 만든 원문(입력 중에는 이전 미리보기가 보인다)
  const renderedSource = useRef(initial.markdown);
  useEffect(() => {
    if (preview.data && !preview.isPlaceholderData) renderedSource.current = debounced;
  }, [preview.data, preview.isPlaceholderData, debounced]);

  const followCursor = useCallback(() => {
    const scroller = previewRef.current;
    const at = cursor.current;
    if (!splitRef.current || !following.current || !scroller || !at) return;
    const top = followTop(sourceAnchors(renderedSource.current), previewAnchors(scroller), at.line, at.ratio, scroller.clientHeight);
    if (Math.abs(scroller.scrollTop - top) > 2) scroller.scrollTo({ top, behavior: 'smooth' });
  }, []);

  const onCursor = useCallback(
    (at: EditorCursor) => {
      cursor.current = at;
      following.current = true;
      followCursor();
    },
    [followCursor],
  );

  // 미리보기가 새로 그려지거나 다이어그램이 그려져 높이가 바뀌면 마지막 커서 위치로 다시 맞춘다
  const previewHtml = preview.data?.html;
  useEffect(() => {
    const content = previewRef.current?.firstElementChild;
    if (!split || !content) return;
    const observer = new ResizeObserver(() => followCursor());
    observer.observe(content);
    return () => observer.disconnect();
  }, [split, previewHtml, followCursor]);

  // 미리보기를 직접 스크롤하면(휠·터치·스크롤 막대) 따라가기를 멈춘다. 편집기에서 커서를 움직이면 다시 따라간다
  const stopFollowing = () => {
    following.current = false;
  };

  const dirty = !sameContent({ title, markdown, tags }, initial);

  // 64(R-064): 기존 태그 제안(볼 수 있는 공간의 지금 문서 기준, 문서 수가 많은 순)
  const tagList = useTags();
  const tagOptions = useMemo(
    () => [...(tagList.data ?? [])].sort((a, b) => b.wikiCount - a.wikiCount || a.tag.localeCompare(b.tag)),
    [tagList.data],
  );
  const tagCounts = useMemo(() => new Map(tagOptions.map((t) => [t.tag, t.wikiCount])), [tagOptions]);
  /** 대소문자만 다른 태그는 기존 표기로 바꾸고, 그렇게 겹친 태그는 하나만 남긴다 */
  const changeTags = (next: string[]) => {
    const known = new Map(tagOptions.map((t) => [t.tag.toLowerCase(), t.tag]));
    const out: string[] = [];
    for (const tag of next) {
      const value = known.get(tag.toLowerCase()) ?? tag;
      if (!out.some((o) => o.toLowerCase() === value.toLowerCase())) out.push(value);
    }
    setTags(out);
  };

  // 64(R-062): 임시 저장. 회원 번호를 알아야 키를 만든다
  const userIdx = useMe().data?.userIdx;
  const parentIdx = parent?.wikiIdx;
  const key = useMemo(() => {
    if (userIdx === undefined) return null;
    return draftKey(userIdx, mode === 'edit' ? { kind: 'edit', wikiIdx: wikiIdx! } : { kind: 'new', spaceIdx, parentIdx });
  }, [userIdx, mode, wikiIdx, spaceIdx, parentIdx]);
  const initialRef = useRef(initial);
  // 열 때 찾은 임시 저장본. 불러오기·버리기를 고르기 전에는 임시 저장을 멈춘다(처음 내용이 옛 임시 저장본을 덮지 않게)
  const [pendingDraft, setPendingDraft] = useState<WikiDraft | null>(null);
  const [draftChecked, setDraftChecked] = useState(false);
  const [draftSavedAt, setDraftSavedAt] = useState<number | null>(null);
  const finished = useRef(false); // 저장·취소 뒤에는 다시 쓰지 않는다
  useEffect(() => {
    if (!key || draftChecked) return;
    const found = readDraft(key);
    if (found && sameContent(found, initialRef.current)) removeDraft(key);
    else if (found) setPendingDraft(found);
    setDraftChecked(true);
  }, [key, draftChecked]);

  // 지금 내용을 임시 저장한다(처음 내용과 같으면 지움). 입력을 멈춘 뒤·화면을 떠날 때·창을 닫을 때 부른다
  const persist = useRef<() => void>(() => {});
  persist.current = () => {
    if (!key || !draftChecked || pendingDraft || finished.current) return;
    if (!dirty) {
      removeDraft(key);
      return;
    }
    const used = uploads.current.filter((name, i, all) => all.indexOf(name) === i && markdown.includes(name));
    const savedAt = Date.now();
    if (writeDraft(key, { title, markdown, tags, uploads: used, baseRevision, savedAt })) setDraftSavedAt(savedAt);
  };
  useEffect(() => {
    if (!key || !draftChecked || pendingDraft) return;
    const timer = window.setTimeout(() => persist.current(), DRAFT_DELAY_MS);
    return () => window.clearTimeout(timer);
  }, [key, draftChecked, pendingDraft, title, markdown, tags]);
  useEffect(() => {
    const flush = () => persist.current();
    window.addEventListener('pagehide', flush);
    return () => {
      window.removeEventListener('pagehide', flush);
      flush(); // 화면 안 이동(메뉴·링크)으로 떠날 때 마지막 입력까지 남긴다
    };
  }, []);

  const restoreDraft = () => {
    if (!pendingDraft) return;
    setTitle(pendingDraft.title);
    setMarkdown(pendingDraft.markdown);
    setTags(pendingDraft.tags);
    uploads.current = [...pendingDraft.uploads];
    setPendingDraft(null);
  };
  const discardDraft = () => {
    if (key) removeDraft(key);
    setPendingDraft(null);
  };
  /** 취소: 쓴 내용을 버리겠다는 뜻이라 임시 저장본도 지운다 */
  const leave = (to: string) => {
    finished.current = true;
    if (key) removeDraft(key);
    navigate(to);
  };

  useEffect(() => {
    if (!dirty) return;
    const warn = (event: BeforeUnloadEvent) => {
      event.preventDefault();
    };
    window.addEventListener('beforeunload', warn);
    return () => window.removeEventListener('beforeunload', warn);
  }, [dirty]);

  useEffect(() => {
    if (!full) return;
    const onKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setFull(false);
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [full]);

  /** 파일을 하나씩 올리고 본문에 넣을 문법을 돌려준다. 실패한 파일은 알리고 건너뛴다 */
  const onFiles = async (files: File[]) => {
    const parts: string[] = [];
    for (const file of files) {
      try {
        const up = await uploadFile(file);
        uploads.current.push(up.saveName);
        parts.push(attachmentMarkdown(up.name, up.url, up.image));
      } catch (error) {
        notifications.show({ color: 'red', title: `${file.name}을(를) 올리지 못했습니다`, message: errorMessage(error) });
      }
    }
    if (parts.length > 0) notifications.show({ color: 'teal', message: `${parts.length}개를 올렸습니다. 저장하면 문서에 붙습니다.` });
    return parts.join('\n');
  };

  const save = async () => {
    if (title.trim().length === 0) {
      notifications.show({ color: 'red', message: '제목을 입력하세요.' });
      return;
    }
    setSaving(true);
    try {
      const input = {
        title,
        markdown,
        tags,
        editReason: editReason || undefined,
        baseRevision,
        parentIdx: parent?.wikiIdx,
        uploads: uploads.current.filter((name, i, all) => all.indexOf(name) === i && markdown.includes(name)),
      };
      const result = mode === 'new' ? await createWiki(spaceIdx, input) : await updateWiki(wikiIdx!, input);
      finished.current = true;
      if (key) removeDraft(key);
      await queryClient.invalidateQueries({ queryKey: ['wiki', result.wikiIdx] });
      notifications.show({ color: 'teal', message: '저장했습니다.' });
      navigate(`/wikis/${result.wikiIdx}`);
    } catch (error) {
      if (error instanceof ApiError && error.status === 409) {
        setConflict(error.message);
      } else {
        notifications.show({ color: 'red', title: '저장하지 못했습니다', message: errorMessage(error) });
      }
    } finally {
      setSaving(false);
    }
  };

  // 58: 미리보기도 편집기와 같은 높이에 고정한다(전에는 최소 높이만 있어 다이어그램이 길면 화면이 한없이 길어졌다)
  const paneHeight = full ? 'calc(100vh - 140px)' : '60vh';
  const editor = (
    <MarkdownEditor value={markdown} onChange={setMarkdown} height={paneHeight} onFiles={onFiles} onCursor={onCursor} />
  );
  // 분할 보기에서는 편집기 칸(도구 모음 + 글 상자) 높이에 맞춰 늘어나고, 혼자 보일 때는 편집기 글 상자와 같은 높이다
  const previewPane = (
    <Paper
      ref={previewRef}
      withBorder
      p="md"
      h={split ? undefined : paneHeight}
      style={split ? { flex: '1 1 0', minHeight: 0, overflow: 'auto' } : { overflow: 'auto' }}
      aria-label="미리보기 영역"
      onWheel={stopFollowing}
      onTouchStart={stopFollowing}
      onPointerDown={stopFollowing}
    >
      {preview.isError ? (
        <QueryError error={preview.error} />
      ) : preview.data ? (
        <MarkdownView html={preview.data.html} label="미리보기" />
      ) : (
        <Loader size="sm" aria-label="미리보기를 만드는 중" />
      )}
    </Paper>
  );

  // 101(R-101): Ctrl+S(맥은 ⌘+S)로 저장. 입력란·편집기(contentEditable) 안에서도 동작한다
  useHotkeys([['mod+S', () => { if (!saving) void save(); }, { preventDefault: true }]], [], true);

  // 숨긴 칸도 지우지 않는다(편집기의 되돌리기 기록·커서가 남는다)
  const workArea = wide ? (
    <SimpleGrid cols={split ? 2 : 1}>
      <Box data-pane="editor" style={showEditor ? undefined : { display: 'none' }}>
        {editor}
      </Box>
      <Box data-pane="preview" style={showPreview ? { display: 'flex', flexDirection: 'column' } : { display: 'none' }}>
        {previewPane}
      </Box>
    </SimpleGrid>
  ) : (
    <Tabs defaultValue="edit" keepMounted>
      <Tabs.List>
        <Tabs.Tab value="edit">편집</Tabs.Tab>
        <Tabs.Tab value="preview">미리보기</Tabs.Tab>
      </Tabs.List>
      <Tabs.Panel value="edit" pt="xs">
        {editor}
      </Tabs.Panel>
      <Tabs.Panel value="preview" pt="xs">
        {previewPane}
      </Tabs.Panel>
    </Tabs>
  );

  const viewSwitch = wide ? (
    <SegmentedControl size="xs" aria-label="보기 방식" value={view} onChange={(v) => setView(v as EditorView)} data={VIEW_OPTIONS} />
  ) : null;

  return (
    <Stack gap="sm">
      {/* 101(R-101 D안): 화면 위에 붙는 동작 막대. 저장·취소는 여기 하나 */}
      <div className="tw-actionbar">
        <Title order={2} fz={17}>
          {mode === 'edit' ? '위키 수정' : parent ? '하위 글 쓰기' : '새 위키'}
        </Title>
        {spaceName && (
          <Text size="sm" c="dimmed" truncate>
            {spaceName}
          </Text>
        )}
        <div style={{ flex: 1 }} />
        {draftSavedAt !== null && dirty && (
          <Text size="xs" c="dimmed" aria-live="polite" data-testid="draft-saved">
            이 브라우저에 임시 저장함 {formatTime(draftSavedAt).slice(11)}
          </Text>
        )}
        <Button
          size="xs"
          variant="default"
          onClick={() => leave(mode === 'edit' ? `/wikis/${wikiIdx}` : parent ? `/wikis/${parent.wikiIdx}` : `/spaces/${spaceIdx}`)}
        >
          취소
        </Button>
        <Button size="xs" leftSection={<IconDeviceFloppy size={15} stroke={1.7} />} onClick={() => void save()} loading={saving} title="Ctrl+S">
          저장
        </Button>
        <Kbd size="xs" visibleFrom="sm" aria-hidden>
          Ctrl+S
        </Kbd>
      </div>
      {parent && (
        <Text size="sm" aria-label="부모 위키">
          부모 위키:{' '}
          <Anchor href={`/app/wikis/${parent.wikiIdx}`} target="_blank" rel="noopener">
            {parent.title}
          </Anchor>
        </Text>
      )}
      {pendingDraft && (
        <Alert color="blue" title="저장하지 않은 임시 저장본이 있습니다" role="status">
          <Stack gap={6}>
            <Text size="sm">
              {formatTime(pendingDraft.savedAt)}에 이 브라우저에 임시 저장한 내용입니다. 불러오면 지금 화면의 제목·본문·태그를 바꿉니다.
            </Text>
            {mode === 'edit' && pendingDraft.baseRevision !== undefined && pendingDraft.baseRevision !== baseRevision && (
              <Text size="sm" c="red">
                임시 저장한 뒤 다른 사람이 문서를 고쳤습니다(리비전 {pendingDraft.baseRevision} → {baseRevision}). 불러와 저장하면 그 변경을
                덮어쓸 수 있으니 리비전 기록과 비교한 뒤 저장하세요.
              </Text>
            )}
            <Group gap="xs">
              <Button size="xs" onClick={restoreDraft}>
                불러오기
              </Button>
              <Button size="xs" variant="default" onClick={discardDraft}>
                버리기
              </Button>
            </Group>
          </Stack>
        </Alert>
      )}
      <TextInput label="제목" required value={title} maxLength={TITLE_MAX} onChange={(e) => setTitle(e.currentTarget.value)} />
      <TagsInput
        label="태그"
        value={tags}
        onChange={changeTags}
        data={tagOptions.map((t) => t.tag)}
        limit={TAG_SUGGEST_LIMIT}
        renderOption={({ option }) => (
          <Group justify="space-between" w="100%" wrap="nowrap">
            <span>{option.value}</span>
            <Text size="xs" c="dimmed">
              {tagCounts.get(option.value) ?? 0}건
            </Text>
          </Group>
        )}
        maxTags={TAG_MAX}
        clearable
        placeholder="입력 뒤 Enter (기존 태그를 제안합니다)"
      />
      <Group gap="xs" justify="flex-end">
        {!full && viewSwitch}
        <Button size="xs" variant="default" leftSection={<IconTemplate size={15} stroke={1.7} />} onClick={() => setTemplatesOpen(true)}>
          템플릿
        </Button>
        <Button size="xs" variant="default" leftSection={<IconArrowsMaximize size={15} stroke={1.7} />} onClick={() => setFull(true)}>
          전체 화면
        </Button>
      </Group>
      {full ? (
        <Box
          role="dialog"
          aria-label="전체 화면 편집"
          pos="fixed"
          inset={0}
          p="sm"
          bg="var(--mantine-color-body)"
          style={{ zIndex: 300, overflow: 'auto' }}
        >
          <Group justify="space-between" mb={6}>
            <Text fw={700} truncate>
              {title || '(제목 없음)'}
            </Text>
            <Group gap="xs">
              {viewSwitch}
              <Button size="xs" onClick={() => void save()} loading={saving}>
                저장
              </Button>
              <Button size="xs" variant="default" onClick={() => setFull(false)}>
                전체 화면 닫기 (Esc)
              </Button>
            </Group>
          </Group>
          {workArea}
        </Box>
      ) : (
        workArea
      )}
      {mode === 'edit' && (
        <TextInput
          label="수정 사유"
          value={editReason}
          maxLength={REASON_MAX}
          placeholder="비우면 '닉네임님이 수정'"
          onChange={(e) => setEditReason(e.currentTarget.value)}
        />
      )}

      <TemplatesModal
        opened={templatesOpen}
        onClose={() => setTemplatesOpen(false)}
        markdown={markdown}
        onApply={(text) => {
          setMarkdown(text);
          setTemplatesOpen(false);
        }}
      />

      <Modal opened={conflict !== null} onClose={() => setConflict(null)} title="다른 사용자가 먼저 저장했습니다">
        <Stack>
          <Text size="sm">{conflict}</Text>
          <Text size="sm">
            지금 쓴 내용은 이 화면에 남아 있습니다. 최신 문서를 새 창에서 확인하고, 필요한 부분을 옮긴 뒤 다시 편집을 시작하세요.
          </Text>
          <Group justify="flex-end">
            <Button variant="default" component="a" href={`/app/wikis/${wikiIdx}`} target="_blank" rel="noopener">
              최신 문서 열기
            </Button>
            <Button onClick={() => setConflict(null)}>계속 편집</Button>
          </Group>
        </Stack>
      </Modal>
    </Stack>
  );
}

/** 템플릿 고르기(본문을 바꾼다)·지금 본문을 템플릿으로 저장·자기 템플릿 지우기 (32) */
function TemplatesModal({
  opened,
  onClose,
  markdown,
  onApply,
}: {
  opened: boolean;
  onClose: () => void;
  markdown: string;
  onApply: (text: string) => void;
}) {
  const queryClient = useQueryClient();
  const templates = useTemplates(opened);
  const [name, setName] = useState('');
  const [busy, setBusy] = useState(false);
  const [pending, setPending] = useState<{ name: string; markdown: string } | null>(null);
  const refresh = () => queryClient.invalidateQueries({ queryKey: wikiKeys.templates });

  const pick = async (templateIdx: number) => {
    try {
      const t = await getTemplate(templateIdx);
      if (markdown.trim().length > 0) setPending({ name: t.name, markdown: t.markdown });
      else onApply(t.markdown);
    } catch (error) {
      notifications.show({ color: 'red', title: '템플릿을 읽지 못했습니다', message: errorMessage(error) });
    }
  };

  const saveAsTemplate = async () => {
    setBusy(true);
    try {
      await createTemplate(name, markdown);
      setName('');
      await refresh();
      notifications.show({ color: 'teal', message: '템플릿으로 저장했습니다.' });
    } catch (error) {
      notifications.show({ color: 'red', title: '템플릿을 저장하지 못했습니다', message: errorMessage(error) });
    } finally {
      setBusy(false);
    }
  };

  const remove = async (templateIdx: number) => {
    try {
      await deleteTemplate(templateIdx);
      await refresh();
    } catch (error) {
      notifications.show({ color: 'red', title: '지우지 못했습니다', message: errorMessage(error) });
    }
  };

  return (
    <Modal opened={opened} onClose={onClose} title="템플릿" size="lg">
      <Stack>
        {templates.isPending && <Loader size="sm" aria-label="템플릿을 불러오는 중" />}
        {templates.isError && <QueryError error={templates.error} onRetry={() => void templates.refetch()} />}
        {templates.data?.length === 0 && <Text size="sm">마크다운 템플릿이 아직 없습니다.</Text>}
        {templates.data?.map((t) => (
          <Group key={t.templateIdx} justify="space-between" wrap="nowrap" aria-label={`템플릿 ${t.name}`}>
            <Text size="sm" truncate>
              {t.name}{' '}
              <Text span size="xs" c="dimmed">
                {t.authorNick ?? ''}
              </Text>
            </Text>
            <Group gap={4} wrap="nowrap">
              <Button size="compact-xs" onClick={() => void pick(t.templateIdx)}>
                넣기
              </Button>
              {t.canDelete && (
                <Button size="compact-xs" variant="subtle" color="red" onClick={() => void remove(t.templateIdx)}>
                  지우기
                </Button>
              )}
            </Group>
          </Group>
        ))}
        <Group align="flex-end" wrap="nowrap">
          <TextInput
            style={{ flex: 1 }}
            label="지금 본문을 템플릿으로 저장"
            placeholder="템플릿 이름"
            value={name}
            maxLength={TEMPLATE_NAME_MAX}
            onChange={(e) => setName(e.currentTarget.value)}
          />
          <Button disabled={name.trim().length === 0 || markdown.trim().length === 0} loading={busy} onClick={() => void saveAsTemplate()}>
            템플릿으로 저장
          </Button>
        </Group>
      </Stack>
      <Modal opened={pending !== null} onClose={() => setPending(null)} title="본문을 바꿀까요?">
        <Stack>
          <Text size="sm">지금 쓴 본문을 템플릿 "{pending?.name}"(으)로 바꿉니다.</Text>
          <Group justify="flex-end">
            <Button variant="default" onClick={() => setPending(null)}>
              취소
            </Button>
            <Button
              onClick={() => {
                const p = pending;
                setPending(null);
                if (p) onApply(p.markdown);
              }}
            >
              바꾸기
            </Button>
          </Group>
        </Stack>
      </Modal>
    </Modal>
  );
}
