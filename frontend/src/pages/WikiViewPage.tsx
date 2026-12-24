// 위키 보기 (R-016 8단계, 31. 전에는 JSP /wiki/{번호}).
// 47: 옛 형식(GLIDER) 문서는 "변환이 필요한 문서" 안내와 원문(글자)을 보여 준다. 수정하면 마크다운 문서가 된다(사용자 결정).
// 본문은 서버가 새니타이즈한 html만 MarkdownView로 넣는다. 그 밖의 값(제목·태그·댓글)은 React가 글자로 출력한다.
// 32: 하위 글 쓰기, 리비전 기록(React), 인쇄·PDF(브라우저 인쇄), HTML 저장(화면에 그린 본문), 전체 화면, 첨부 목록.
// 101(R-101 D안): 주 동작(공감·즐겨찾기·수정)만 버튼으로 두고 나머지는 ⋯ 메뉴("문서 동작 더 보기")에 같은 이름으로 넣는다.
import { useEffect, useRef, useState } from 'react';
import { Link, useParams } from 'react-router';
import {
  ActionIcon,
  Alert,
  Anchor,
  Badge,
  Button,
  Code,
  Divider,
  Grid,
  Group,
  Loader,
  Menu,
  Modal,
  Paper,
  Stack,
  Text,
  Title,
} from '@mantine/core';
import {
  IconArrowsMaximize,
  IconArrowsMove,
  IconCalendar,
  IconChevronRight,
  IconDots,
  IconEye,
  IconFileCode,
  IconFilePlus,
  IconFlag,
  IconHeart,
  IconHistory,
  IconPencil,
  IconPrinter,
  IconStar,
  IconTrash,
  IconUser,
  IconUserPlus,
} from '../icons';
import { notifications } from '@mantine/notifications';
import { ApiError, navigation } from '../api/client';
import { useMe } from '../api/me';
import {
  type Wiki,
  addFriend,
  agreeWiki,
  deleteWiki,
  deleteWikiFile,
  favoriteWiki,
  recordView,
  reportWiki,
  useCommentMutations,
  useComments,
  useWiki,
  useWikiFiles,
  wikiKeys,
} from '../api/wiki';
import { CommentThread } from '../components/CommentThread';
import { WikiMoveDialog } from '../components/WikiMoveDialog';
import { QueryError } from '../components/QueryError';
import { useQueryClient } from '@tanstack/react-query';
import { MarkdownView, scrollToHeading } from '../markdown/MarkdownView';
import { downloadWikiHtml } from '../markdown/exportHtml';

function errorMessage(error: unknown) {
  return error instanceof ApiError ? error.message : '다시 시도하세요.';
}

export function WikiViewPage() {
  const { wikiIdx } = useParams();
  const idx = Number(wikiIdx);
  const wiki = useWiki(idx);
  const counted = useRef(false);

  useEffect(() => {
    if (wiki.data && !counted.current) {
      counted.current = true;
      void recordView(idx).catch(() => undefined);
    }
  }, [wiki.data, idx]);

  if (wiki.isPending) return <Loader aria-label="불러오는 중" />;
  if (wiki.isError) return <QueryError error={wiki.error} onRetry={() => void wiki.refetch()} />;
  return <WikiArticle wiki={wiki.data} onChanged={() => void wiki.refetch()} />;
}

function WikiArticle({ wiki, onChanged }: { wiki: Wiki; onChanged: () => void }) {
  const me = useMe();
  const bodyRef = useRef<HTMLDivElement>(null);
  const articleRef = useRef<HTMLDivElement>(null);
  const [confirm, setConfirm] = useState<'delete' | 'report' | null>(null);
  const [exporting, setExporting] = useState(false);
  const [moving, setMoving] = useState(false);
  const headings = wiki.headings ?? [];
  const glider = wiki.format === 'GLIDER';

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
      <div className="tw-ph" style={{ alignItems: 'flex-start' }}>
        <Stack gap={6} style={{ minWidth: 0, flex: 1 }}>
          <div className="tw-ph-crumb">
            <Link to={`/spaces/${wiki.spaceIdx}`}>{wiki.spaceName ?? `공간 ${wiki.spaceIdx}`}</Link>
            <IconChevronRight size={13} stroke={1.8} aria-hidden />
            <span>위키</span>
          </div>
          <Title order={1} fz={26} style={{ letterSpacing: '-0.5px', lineHeight: 1.3 }}>
            {wiki.title}
          </Title>
          <Group gap={14} className="tw-meta" fz="sm" c="dimmed">
            <span>
              <IconUser size={14} stroke={1.7} aria-hidden /> {wiki.authorNick ?? '알 수 없음'}
            </span>
            <span>
              <IconCalendar size={14} stroke={1.7} aria-hidden /> 수정 {wiki.updatedAt ?? '-'}
            </span>
            <span>
              <IconHistory size={14} stroke={1.7} aria-hidden /> 리비전 {wiki.revision}
            </span>
            <span>
              <IconEye size={14} stroke={1.7} aria-hidden /> 조회 {wiki.viewCount}
            </span>
            <span>
              <IconHeart size={14} stroke={1.7} aria-hidden /> 공감 {wiki.agreeCount}
            </span>
          </Group>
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
        <Group gap={6} className="no-print" aria-label="문서 동작" wrap="nowrap">
          <Button size="xs" variant="default" leftSection={<IconHeart size={15} stroke={1.7} />} onClick={() => void agree()}>
            공감
          </Button>
          <Button
            size="xs"
            variant="default"
            leftSection={<IconStar size={15} stroke={1.7} />}
            onClick={() =>
              void act(async () => ((await favoriteWiki(wiki.wikiIdx)).added ? '즐겨찾기에 넣었습니다.' : '이미 즐겨찾기에 있습니다.'))
            }
          >
            즐겨찾기
          </Button>
          {wiki.canEdit && (
            <Button component={Link} to={`/wikis/${wiki.wikiIdx}/edit`} size="xs" leftSection={<IconPencil size={15} stroke={1.7} />}>
              수정
            </Button>
          )}
          <Menu position="bottom-end" width={200}>
            <Menu.Target>
              <ActionIcon variant="default" size={30} aria-label="문서 동작 더 보기">
                <IconDots size={16} stroke={1.8} />
              </ActionIcon>
            </Menu.Target>
            <Menu.Dropdown>
              {wiki.canEdit && (
                <Menu.Item component={Link} to={`/spaces/${wiki.spaceIdx}/wikis/new?parent=${wiki.wikiIdx}`} leftSection={<IconFilePlus size={15} stroke={1.7} />}>
                  하위 글 쓰기
                </Menu.Item>
              )}
              <Menu.Item component={Link} to={`/wikis/${wiki.wikiIdx}/revisions`} leftSection={<IconHistory size={15} stroke={1.7} />}>
                리비전 기록
              </Menu.Item>
              <Menu.Divider />
              <Menu.Item
                title="브라우저 인쇄에서 'PDF로 저장'을 고르면 PDF가 됩니다"
                leftSection={<IconPrinter size={15} stroke={1.7} />}
                onClick={() => window.print()}
              >
                인쇄·PDF
              </Menu.Item>
              {!glider && (
                <>
                  <Menu.Item leftSection={<IconFileCode size={15} stroke={1.7} />} disabled={exporting} onClick={() => void exportHtml()}>
                    HTML 저장
                  </Menu.Item>
                  <Menu.Item leftSection={<IconArrowsMaximize size={15} stroke={1.7} />} onClick={() => void articleRef.current?.requestFullscreen?.()}>
                    전체 화면
                  </Menu.Item>
                </>
              )}
              <Menu.Divider />
              {wiki.authorIdx !== null && me.data && wiki.authorIdx !== me.data.userIdx && (
                <Menu.Item leftSection={<IconUserPlus size={15} stroke={1.7} />} onClick={() => void act(async () => (await addFriend(wiki.authorIdx!)).message)}>
                  관심인맥 추가
                </Menu.Item>
              )}
              <Menu.Item leftSection={<IconFlag size={15} stroke={1.7} />} onClick={() => setConfirm('report')}>
                신고
              </Menu.Item>
              {(wiki.canMove || wiki.canDelete) && <Menu.Divider />}
              {/* 65(R-066): 처음 쓴 사람·등급 9 + 공간 수정 권한. 옮길 공간 권한은 서버가 검사 */}
              {wiki.canMove && (
                <Menu.Item leftSection={<IconArrowsMove size={15} stroke={1.7} />} onClick={() => setMoving(true)}>
                  이동
                </Menu.Item>
              )}
              {/* 43(R-051): 처음 쓴 사람도 지울 수 있다(공간 수정 권한 필요) */}
              {wiki.canDelete && (
                <Menu.Item color="red" leftSection={<IconTrash size={15} stroke={1.7} />} onClick={() => setConfirm('delete')}>
                  삭제
                </Menu.Item>
              )}
            </Menu.Dropdown>
          </Menu>
        </Group>
      </div>

      <Grid gap="lg">
        <Grid.Col span={{ base: 12, md: headings.length > 1 ? 9 : 12 }}>
          <div ref={articleRef} className="wiki-fullscreen">
            <div ref={bodyRef}>{glider ? <GliderSource wiki={wiki} /> : <MarkdownView html={wiki.html ?? ''} />}</div>
          </div>
        </Grid.Col>
        {headings.length > 1 && (
          <Grid.Col span={{ base: 12, md: 3 }} className="no-print" order={{ base: -1, md: 1 }}>
            <Paper withBorder p="sm" component="nav" aria-label="목차" className="tw-toc">
              <Text fw={700} size="xs" c="dimmed" tt="uppercase" mb={6}>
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

      <WikiMoveDialog wiki={wiki} opened={moving} onClose={() => setMoving(false)} onMoved={onChanged} />
      <Attachments wikiIdx={wiki.wikiIdx} canEdit={wiki.canEdit} />
      <Divider className="no-print" />
      <Comments wikiIdx={wiki.wikiIdx} />

      <Modal
        opened={confirm !== null}
        onClose={() => setConfirm(null)}
        title={confirm === 'delete' ? '위키 삭제' : '위키 신고'}
      >
        <Stack>
          {confirm === 'delete' && wiki.childCount > 0 && (
            // 43(R-051 사용자 결정): 하위 글이 있으면 알리고 확인한 뒤 지운다. 하위 글은 지우지 않는다
            <Alert color="yellow" title={`하위 글이 ${wiki.childCount}개 있습니다`} role="alert">
              이 문서를 지워도 하위 글은 지워지지 않고 한 단계 위로 올라갑니다.
            </Alert>
          )}
          <Text size="sm">{confirm === 'delete' ? `"${wiki.title}" 문서를 지울까요?` : '이 문서를 신고할까요?'}</Text>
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
  return <CommentThread className="no-print" comments={useComments(wikiIdx)} actions={useCommentMutations(wikiIdx)} />;
}

/** 옛 형식(GLIDER) 문서: 변환 안내와 원문(글자로만, 47). 옛 태그 파서는 지웠다 */
function GliderSource({ wiki }: { wiki: Wiki }) {
  return (
    <Stack gap="sm">
      <Alert color="yellow" title="변환이 필요한 문서입니다" role="status">
        옛 형식(GLIDER)으로 저장된 문서라 서식 없이 원문을 보여 줍니다. 관리자가 문서 변환기를 실행하면 마크다운 문서로 바뀝니다.
        {wiki.canEdit && ' 지금 수정하면 원문을 마크다운 편집기에서 고쳐 마크다운 문서로 저장합니다(옛 서식은 깨질 수 있습니다).'}
      </Alert>
      <Code block aria-label="옛 형식 원문" style={{ whiteSpace: 'pre-wrap', wordBreak: 'break-word' }}>
        {wiki.source ?? ''}
      </Code>
    </Stack>
  );
}
