import { useEffect, useRef, useState } from 'react';
import { Link, useParams } from 'react-router';
import {
  Anchor,
  Badge,
  Button,
  Divider,
  Grid,
  Group,
  Loader,
  Modal,
  Paper,
  Stack,
  Text,
  Textarea,
  Title,
} from '@mantine/core';
import { notifications } from '@mantine/notifications';
import { ApiError, navigation } from '../api/client';
import { useMe } from '../api/me';
import {
  type Comment,
  type Wiki,
  addFriend,
  agreeWiki,
  deleteWiki,
  deleteWikiFile,
  favoriteWiki,
  recordView,
  reportWiki,
  lockWiki,
  useCommentMutations,
  useComments,
  useWiki,
  useWikiFiles,
  wikiKeys,
} from '../api/wiki';
import { QueryError } from '../components/QueryError';
import { useQueryClient } from '@tanstack/react-query';
import { MarkdownView, scrollToHeading } from '../markdown/MarkdownView';
import { downloadWikiHtml } from '../markdown/exportHtml';

// 위키 보기 (R-016 8단계, 31. 전에는 JSP /wiki/{번호}). 옛 형식(GLIDER) 문서는 JSP 보기로 보낸다.
// 본문은 서버가 새니타이즈한 html만 MarkdownView로 넣는다. 그 밖의 값(제목·태그·댓글)은 React가 글자로 출력한다.
// 32: 하위 글 쓰기, 리비전 기록(React), 인쇄·PDF(브라우저 인쇄), HTML 저장(화면에 그린 본문), 전체 화면, 첨부 목록.

function errorMessage(error: unknown) {
  return error instanceof ApiError ? error.message : '다시 시도하세요.';
}

export function WikiViewPage() {
  const { wikiIdx } = useParams();
  const idx = Number(wikiIdx);
  const wiki = useWiki(idx);
  const counted = useRef(false);

  useEffect(() => {
    if (wiki.data?.format === 'GLIDER') {
      navigation.assign(`/wiki/${idx}`);
    } else if (wiki.data?.format === 'MARKDOWN' && !counted.current) {
      counted.current = true;
      void recordView(idx).catch(() => undefined);
    }
  }, [wiki.data, idx]);

  if (wiki.isPending) return <Loader aria-label="불러오는 중" />;
  if (wiki.isError) return <QueryError error={wiki.error} onRetry={() => void wiki.refetch()} />;
  if (wiki.data.format !== 'MARKDOWN') return <Loader aria-label="기존 화면으로 이동하는 중" />;
  return <WikiArticle wiki={wiki.data} onChanged={() => void wiki.refetch()} />;
}

function WikiArticle({ wiki, onChanged }: { wiki: Wiki; onChanged: () => void }) {
  const me = useMe();
  const bodyRef = useRef<HTMLDivElement>(null);
  const articleRef = useRef<HTMLDivElement>(null);
  const [confirm, setConfirm] = useState<'delete' | 'report' | null>(null);
  const [exporting, setExporting] = useState(false);
  const headings = wiki.headings ?? [];

  /** 화면에 그린 본문(Mermaid SVG 포함)으로 HTML 파일을 만든다(32, 사용자 결정: 그림으로) */
  const exportHtml = async () => {
    if (!bodyRef.current) return;
    setExporting(true);
    try {
      await downloadWikiHtml(bodyRef.current, wiki.title, `${wiki.spaceName ?? ''} · 리비전 ${wiki.revision} · ${wiki.updatedAt ?? ''}`);
    } catch (error) {
      notifications.show({ color: 'red', title: 'HTML로 저장하지 못했습니다', message: errorMessage(error) });
    } finally {
      setExporting(false);
    }
  };

  const act = async (run: () => Promise<string>, refresh = false) => {
    try {
      notifications.show({ color: 'teal', message: await run() });
      if (refresh) onChanged();
    } catch (error) {
      notifications.show({ color: 'red', title: '처리하지 못했습니다', message: errorMessage(error) });
    }
  };

  const agree = () =>
    act(async () => {
      const r = await agreeWiki(wiki.wikiIdx);
      if (r === -1) return '이미 공감한 문서입니다.';
      if (r === -3) return '자기 문서에는 공감할 수 없습니다.';
      if (r < 0) throw new ApiError(500, 'INTERNAL_ERROR', '공감하지 못했습니다.');
      return '공감했습니다.';
    }, true);

  const runConfirmed = async () => {
    const kind = confirm;
    setConfirm(null);
    if (kind === 'report') {
      await act(async () => (await reportWiki(wiki.wikiIdx)).message);
    } else if (kind === 'delete') {
      try {
        const r = await deleteWiki(wiki.wikiIdx, wiki.revision);
        if (r && r.flag && r.flag !== 'success') throw new ApiError(500, 'INTERNAL_ERROR', r.msg ?? '지우지 못했습니다.');
        navigation.assign(`/app/spaces/${wiki.spaceIdx}`);
      } catch (error) {
        notifications.show({ color: 'red', title: '지우지 못했습니다', message: errorMessage(error) });
      }
    }
  };

  return (
    <Stack gap="md">
      <Stack gap={4}>
        <Group gap="xs">
          <Anchor component={Link} to={`/spaces/${wiki.spaceIdx}`} size="sm">
            {wiki.spaceName ?? `공간 ${wiki.spaceIdx}`}
          </Anchor>
          {wiki.locked && (
            <Badge color="gray" variant="light">
              잠김
            </Badge>
          )}
        </Group>
        <Title order={1}>{wiki.title}</Title>
        <Text size="sm" c="dimmed">
          {wiki.authorNick ?? '알 수 없음'} · 수정 {wiki.updatedAt ?? '-'} · 리비전 {wiki.revision} · 조회 {wiki.viewCount} · 공감{' '}
          {wiki.agreeCount}
        </Text>
        {wiki.tags.length > 0 && (
          <Group gap={6} aria-label="태그">
            {wiki.tags.map((tag) => (
              <Badge key={tag} component="a" href={`/space/tag/${encodeURIComponent(tag)}`} variant="light" style={{ cursor: 'pointer' }}>
                {tag}
              </Badge>
            ))}
          </Group>
        )}
      </Stack>

      <Group gap="xs" className="no-print" aria-label="문서 동작">
        {wiki.canEdit && (
          <Button component={Link} to={`/wikis/${wiki.wikiIdx}/edit`} size="xs">
            수정
          </Button>
        )}
        <Button size="xs" variant="default" onClick={() => void agree()}>
          공감
        </Button>
        <Button
          size="xs"
          variant="default"
          onClick={() =>
            void act(async () => ((await favoriteWiki(wiki.wikiIdx)).added ? '즐겨찾기에 넣었습니다.' : '이미 즐겨찾기에 있습니다.'))
          }
        >
          즐겨찾기
        </Button>
        {wiki.authorIdx !== null && me.data && wiki.authorIdx !== me.data.userIdx && (
          <Button size="xs" variant="default" onClick={() => void act(async () => (await addFriend(wiki.authorIdx!)).message)}>
            관심인맥 추가
          </Button>
        )}
        <Button size="xs" variant="default" onClick={() => setConfirm('report')}>
          신고
        </Button>
        {wiki.canEdit && (
          <Button component={Link} to={`/spaces/${wiki.spaceIdx}/wikis/new?parent=${wiki.wikiIdx}`} size="xs" variant="default">
            하위 글 쓰기
          </Button>
        )}
        <Button size="xs" variant="default" component={Link} to={`/wikis/${wiki.wikiIdx}/revisions`}>
          리비전 기록
        </Button>
        <Button size="xs" variant="default" title="브라우저 인쇄에서 'PDF로 저장'을 고르면 PDF가 됩니다" onClick={() => window.print()}>
          인쇄·PDF
        </Button>
        <Button size="xs" variant="default" loading={exporting} onClick={() => void exportHtml()}>
          HTML 저장
        </Button>
        <Button size="xs" variant="default" onClick={() => void articleRef.current?.requestFullscreen?.()}>
          전체 화면
        </Button>
        {wiki.canManage && (
          <>
            {!wiki.locked && (
              // 잠금 API는 잠그기만 한다(푸는 기능은 옛 화면에도 없음)
              <Button size="xs" variant="default" onClick={() => void act(async () => (await lockWiki(wiki.wikiIdx)).message, true)}>
                잠금
              </Button>
            )}
            <Button size="xs" color="red" variant="light" onClick={() => setConfirm('delete')}>
              삭제
            </Button>
          </>
        )}
      </Group>

      <Grid gap="lg">
        <Grid.Col span={{ base: 12, md: headings.length > 1 ? 9 : 12 }}>
          <div ref={articleRef} className="wiki-fullscreen">
            <div ref={bodyRef}>
              <MarkdownView html={wiki.html ?? ''} />
            </div>
          </div>
        </Grid.Col>
        {headings.length > 1 && (
          <Grid.Col span={{ base: 12, md: 3 }} className="no-print" order={{ base: -1, md: 1 }}>
            <Paper withBorder p="sm" component="nav" aria-label="목차">
              <Text fw={700} size="sm" mb={4}>
                목차
              </Text>
              <Stack gap={2}>
                {headings.map((h, i) => (
                  <Anchor
                    key={`${h.id}-${i}`}
                    size="sm"
                    href={`#${h.id}`}
                    pl={(h.level - 1) * 12}
                    onClick={(e) => {
                      e.preventDefault();
                      scrollToHeading(bodyRef.current, h.id);
                    }}
                  >
                    {h.text}
                  </Anchor>
                ))}
              </Stack>
            </Paper>
          </Grid.Col>
        )}
      </Grid>

      <Attachments wikiIdx={wiki.wikiIdx} canEdit={wiki.canEdit} />
      <Divider className="no-print" />
      <Comments wikiIdx={wiki.wikiIdx} />

      <Modal
        opened={confirm !== null}
        onClose={() => setConfirm(null)}
        title={confirm === 'delete' ? '위키 삭제' : '위키 신고'}
      >
        <Stack>
          <Text size="sm">{confirm === 'delete' ? `"${wiki.title}"을(를) 지울까요?` : '이 문서를 신고할까요?'}</Text>
          <Group justify="flex-end">
            <Button variant="default" onClick={() => setConfirm(null)}>
              취소
            </Button>
            <Button color={confirm === 'delete' ? 'red' : undefined} onClick={() => void runConfirmed()}>
              {confirm === 'delete' ? '지우기' : '신고'}
            </Button>
          </Group>
        </Stack>
      </Modal>
    </Stack>
  );
}

function formatSize(size: number | null) {
  if (size === null) return '';
  if (size < 1024) return `${size}B`;
  if (size < 1024 * 1024) return `${Math.round(size / 1024)}KB`;
  return `${(size / 1024 / 1024).toFixed(1)}MB`;
}

/** 첨부 목록(32). 내려받기는 /api/files/{저장 이름}(서버가 조회 권한 검사), 수정 권한이면 지우기 */
function Attachments({ wikiIdx, canEdit }: { wikiIdx: number; canEdit: boolean }) {
  const queryClient = useQueryClient();
  const files = useWikiFiles(wikiIdx);
  const [deleting, setDeleting] = useState<{ fileIdx: number; name: string } | null>(null);
  if (files.isError) return <QueryError error={files.error} onRetry={() => void files.refetch()} />;
  if (!files.data || files.data.length === 0) return null;
  return (
    <Stack gap={4} className="no-print" component="section" aria-label="첨부">
      <Text fw={700} size="sm">
        첨부 {files.data.length}
      </Text>
      {files.data.map((f) => (
        <Group key={f.fileIdx} gap="xs">
          <Anchor size="sm" href={f.url} {...(f.image ? { target: '_blank', rel: 'noopener' } : { download: f.name })}>
            {f.name}
          </Anchor>
          <Text span size="xs" c="dimmed">
            {formatSize(f.size)}
          </Text>
          {canEdit && (
            <Button size="compact-xs" variant="subtle" color="red" onClick={() => setDeleting({ fileIdx: f.fileIdx, name: f.name })}>
              지우기
            </Button>
          )}
        </Group>
      ))}
      <Modal opened={deleting !== null} onClose={() => setDeleting(null)} title="첨부 지우기">
        <Stack>
          <Text size="sm">"{deleting?.name}"을(를) 지울까요? 본문에 넣은 주소는 열리지 않게 됩니다.</Text>
          <Group justify="flex-end">
            <Button variant="default" onClick={() => setDeleting(null)}>
              취소
            </Button>
            <Button
              color="red"
              onClick={() => {
                const target = deleting;
                setDeleting(null);
                if (!target) return;
                deleteWikiFile(wikiIdx, target.fileIdx)
                  .then(() => queryClient.invalidateQueries({ queryKey: wikiKeys.files(wikiIdx) }))
                  .catch((error: unknown) =>
                    notifications.show({ color: 'red', title: '지우지 못했습니다', message: errorMessage(error) }),
                  );
              }}
            >
              지우기
            </Button>
          </Group>
        </Stack>
      </Modal>
    </Stack>
  );
}

function Comments({ wikiIdx }: { wikiIdx: number }) {
  const comments = useComments(wikiIdx);
  const { create, update, remove } = useCommentMutations(wikiIdx);
  const [text, setText] = useState('');
  const [editing, setEditing] = useState<{ idx: number; text: string } | null>(null);
  const [deleting, setDeleting] = useState<Comment | null>(null);

  const fail = (error: unknown) => notifications.show({ color: 'red', title: '처리하지 못했습니다', message: errorMessage(error) });

  return (
    <Stack gap="sm" className="no-print" component="section" aria-label="댓글">
      <Title order={3}>댓글 {comments.data ? comments.data.length : ''}</Title>
      {comments.isError && <QueryError error={comments.error} onRetry={() => void comments.refetch()} />}
      {comments.data?.map((c) => (
        <Paper key={c.commentIdx} withBorder p="sm" aria-label={`댓글 ${c.authorNick ?? ''}`}>
          <Group justify="space-between" mb={4}>
            <Text size="sm" fw={600}>
              {c.authorNick ?? '알 수 없음'}{' '}
              <Text span size="xs" c="dimmed">
                {c.createdAt}
              </Text>
            </Text>
            {c.canEdit && editing?.idx !== c.commentIdx && (
              <Group gap={4}>
                <Button size="compact-xs" variant="subtle" onClick={() => setEditing({ idx: c.commentIdx, text: c.text })}>
                  수정
                </Button>
                <Button size="compact-xs" variant="subtle" color="red" onClick={() => setDeleting(c)}>
                  삭제
                </Button>
              </Group>
            )}
          </Group>
          {editing?.idx === c.commentIdx ? (
            <Stack gap={4}>
              <Textarea
                aria-label="댓글 수정"
                autosize
                minRows={2}
                maxLength={1000}
                value={editing.text}
                onChange={(e) => setEditing({ idx: c.commentIdx, text: e.currentTarget.value })}
              />
              <Group gap={4} justify="flex-end">
                <Button size="xs" variant="default" onClick={() => setEditing(null)}>
                  취소
                </Button>
                <Button
                  size="xs"
                  loading={update.isPending}
                  onClick={() =>
                    update.mutate({ commentIdx: c.commentIdx, text: editing.text }, { onSuccess: () => setEditing(null), onError: fail })
                  }
                >
                  저장
                </Button>
              </Group>
            </Stack>
          ) : (
            <Text size="sm" style={{ whiteSpace: 'pre-wrap' }}>
              {c.text}
            </Text>
          )}
        </Paper>
      ))}
      <Textarea
        aria-label="댓글 쓰기"
        placeholder="댓글을 쓰세요"
        autosize
        minRows={2}
        maxLength={1000}
        value={text}
        onChange={(e) => setText(e.currentTarget.value)}
      />
      <Group justify="flex-end">
        <Button
          size="xs"
          disabled={text.trim().length === 0}
          loading={create.isPending}
          onClick={() => create.mutate(text, { onSuccess: () => setText(''), onError: fail })}
        >
          댓글 등록
        </Button>
      </Group>
      <Modal opened={deleting !== null} onClose={() => setDeleting(null)} title="댓글 삭제">
        <Stack>
          <Text size="sm">이 댓글을 지울까요?</Text>
          <Group justify="flex-end">
            <Button variant="default" onClick={() => setDeleting(null)}>
              취소
            </Button>
            <Button
              color="red"
              onClick={() => {
                const target = deleting;
                setDeleting(null);
                if (target) remove.mutate(target.commentIdx, { onError: fail });
              }}
            >
              지우기
            </Button>
          </Group>
        </Stack>
      </Modal>
    </Stack>
  );
}
