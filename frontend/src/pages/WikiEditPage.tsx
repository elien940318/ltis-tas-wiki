import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router';
import {
  Alert,
  Anchor,
  Button,
  Group,
  Loader,
  Modal,
  Paper,
  SimpleGrid,
  Stack,
  Tabs,
  TagsInput,
  Text,
  TextInput,
  Title,
} from '@mantine/core';
import { useDebouncedValue, useMediaQuery } from '@mantine/hooks';
import { notifications } from '@mantine/notifications';
import { useQueryClient } from '@tanstack/react-query';
import { ApiError, navigation } from '../api/client';
import { createWiki, updateWiki, useRenderPreview, useWiki, wikiKeys } from '../api/wiki';
import { QueryError } from '../components/QueryError';
import { MarkdownEditor } from '../markdown/MarkdownEditor';
import { MarkdownView } from '../markdown/MarkdownView';

// 위키 작성·수정 (R-016 8단계, 31). 원문 편집기 + 서버 렌더링 미리보기(보기 화면과 같은 결과).
// 수정은 편집을 시작한 리비전(baseRevision)으로 저장하고, 다른 사람이 먼저 저장했으면 서버가 409를 준다.

const TITLE_MAX = 200;
const TAG_MAX = 20;
const REASON_MAX = 100;

export function WikiNewPage() {
  const { spaceIdx } = useParams();
  const space = Number(spaceIdx);
  if (!Number.isInteger(space) || space <= 0) {
    return <QueryError error={new ApiError(404, 'NOT_FOUND', '공간 번호가 올바르지 않습니다.')} />;
  }
  return <WikiForm mode="new" spaceIdx={space} initial={{ title: '', markdown: '', tags: [] }} />;
}

export function WikiEditPage() {
  const { wikiIdx } = useParams();
  const idx = Number(wikiIdx);
  const wiki = useWiki(idx);

  useEffect(() => {
    // 옛 형식 문서는 옛 편집기로(변환 전까지)
    if (wiki.data?.format === 'GLIDER') navigation.assign(`/wiki/edit/${idx}`);
  }, [wiki.data, idx]);

  if (wiki.isPending) return <Loader aria-label="불러오는 중" />;
  if (wiki.isError) return <QueryError error={wiki.error} onRetry={() => void wiki.refetch()} />;
  if (wiki.data.format !== 'MARKDOWN') return <Loader aria-label="옛 편집기로 이동하는 중" />;
  if (!wiki.data.canEdit) {
    return (
      <Alert color="yellow" title="수정할 수 없습니다" role="alert">
        {wiki.data.locked ? '잠긴 문서입니다.' : '이 공간의 수정 권한이 없습니다.'}{' '}
        <Anchor href={`/app/wikis/${idx}`}>보기로 돌아가기</Anchor>
      </Alert>
    );
  }
  return (
    <WikiForm
      key={`${idx}-${wiki.data.revision}`}
      mode="edit"
      spaceIdx={wiki.data.spaceIdx}
      wikiIdx={idx}
      baseRevision={wiki.data.revision}
      spaceName={wiki.data.spaceName}
      initial={{ title: wiki.data.title, markdown: wiki.data.markdown ?? '', tags: wiki.data.tags }}
    />
  );
}

interface FormProps {
  mode: 'new' | 'edit';
  spaceIdx: number;
  wikiIdx?: number;
  baseRevision?: number;
  spaceName?: string | null;
  initial: { title: string; markdown: string; tags: string[] };
}

function WikiForm({ mode, spaceIdx, wikiIdx, baseRevision, spaceName, initial }: FormProps) {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const wide = useMediaQuery('(min-width: 62em)');
  const [title, setTitle] = useState(initial.title);
  const [markdown, setMarkdown] = useState(initial.markdown);
  const [tags, setTags] = useState<string[]>(initial.tags);
  const [editReason, setEditReason] = useState('');
  const [saving, setSaving] = useState(false);
  const [conflict, setConflict] = useState<string | null>(null);
  const [debounced] = useDebouncedValue(markdown, 500);
  const preview = useRenderPreview(debounced);

  const dirty = title !== initial.title || markdown !== initial.markdown || tags.join('\n') !== initial.tags.join('\n');

  useEffect(() => {
    if (!dirty) return;
    const warn = (event: BeforeUnloadEvent) => {
      event.preventDefault();
    };
    window.addEventListener('beforeunload', warn);
    return () => window.removeEventListener('beforeunload', warn);
  }, [dirty]);

  const save = async () => {
    if (title.trim().length === 0) {
      notifications.show({ color: 'red', message: '제목을 입력하세요.' });
      return;
    }
    setSaving(true);
    try {
      const input = { title, markdown, tags, editReason: editReason || undefined, baseRevision };
      const result = mode === 'new' ? await createWiki(spaceIdx, input) : await updateWiki(wikiIdx!, input);
      await queryClient.invalidateQueries({ queryKey: wikiKeys.wiki(result.wikiIdx) });
      notifications.show({ color: 'teal', message: '저장했습니다.' });
      navigate(`/wikis/${result.wikiIdx}`);
    } catch (error) {
      if (error instanceof ApiError && error.status === 409) {
        setConflict(error.message);
      } else {
        notifications.show({
          color: 'red',
          title: '저장하지 못했습니다',
          message: error instanceof ApiError ? error.message : '다시 시도하세요.',
        });
      }
    } finally {
      setSaving(false);
    }
  };

  const editor = <MarkdownEditor value={markdown} onChange={setMarkdown} />;
  const previewPane = (
    <Paper withBorder p="md" mih="60vh" aria-label="미리보기 영역">
      {preview.isError ? (
        <QueryError error={preview.error} />
      ) : preview.data ? (
        <MarkdownView html={preview.data.html} label="미리보기" />
      ) : (
        <Loader size="sm" aria-label="미리보기를 만드는 중" />
      )}
    </Paper>
  );

  return (
    <Stack gap="sm">
      <Group justify="space-between">
        <Title order={2}>{mode === 'new' ? '새 위키' : '위키 수정'}</Title>
        {spaceName && <Text c="dimmed">{spaceName}</Text>}
      </Group>
      <TextInput
        label="제목"
        required
        value={title}
        maxLength={TITLE_MAX}
        onChange={(e) => setTitle(e.currentTarget.value)}
      />
      <TagsInput label="태그" value={tags} onChange={setTags} maxTags={TAG_MAX} clearable placeholder="입력 뒤 Enter" />
      {wide ? (
        <SimpleGrid cols={2}>
          {editor}
          {previewPane}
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
      <Group justify="flex-end">
        <Button
          variant="default"
          onClick={() => (mode === 'edit' ? navigate(`/wikis/${wikiIdx}`) : navigation.assign(`/space/main/${spaceIdx}`))}
        >
          취소
        </Button>
        <Button onClick={() => void save()} loading={saving}>
          저장
        </Button>
      </Group>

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
