import { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router';
import { Alert, Anchor, Badge, Button, Group, Loader, Modal, Paper, Radio, Stack, Table, Text, Title } from '@mantine/core';
import { notifications } from '@mantine/notifications';
import { useQueryClient } from '@tanstack/react-query';
import { ApiError, navigation } from '../api/client';
import { type Revision, restoreRevision, useRevision, useRevisions, useWiki } from '../api/wiki';
import { QueryError } from '../components/QueryError';
import { MarkdownView } from '../markdown/MarkdownView';
import { diffStats, lineDiff } from '../markdown/lineDiff';

// 리비전 기록 (R-016 8단계, 32. 전에는 JSP /wiki/engine/{번호}). 옛 형식 문서는 JSP 화면으로 보낸다.
// 두 리비전의 원문을 줄 단위로 비교하고, 마크다운 리비전은 보기·되돌리기(새 리비전으로)를 할 수 있다.
// 원문은 글자로만 출력한다. HTML은 서버가 새니타이즈한 리비전 html을 MarkdownView로만 넣는다.

function errorMessage(error: unknown) {
  return error instanceof ApiError ? error.message : '다시 시도하세요.';
}

export function WikiRevisionsPage() {
  const { wikiIdx } = useParams();
  const idx = Number(wikiIdx);
  const wiki = useWiki(idx);
  const revisions = useRevisions(idx);

  useEffect(() => {
    if (wiki.data?.format === 'GLIDER') navigation.assign(`/wiki/engine/${idx}`);
  }, [wiki.data, idx]);

  if (wiki.data?.format === 'GLIDER') return <Loader aria-label="기존 화면으로 이동하는 중" />;
  if (wiki.isPending || revisions.isPending) return <Loader aria-label="불러오는 중" />;
  if (wiki.isError) return <QueryError error={wiki.error} onRetry={() => void wiki.refetch()} />;
  if (revisions.isError) return <QueryError error={revisions.error} onRetry={() => void revisions.refetch()} />;
  return (
    <RevisionHistory
      wikiIdx={idx}
      title={wiki.data.title}
      currentRevision={wiki.data.revision}
      canEdit={wiki.data.canEdit}
      revisions={revisions.data}
    />
  );
}

function RevisionHistory({
  wikiIdx,
  title,
  currentRevision,
  canEdit,
  revisions,
}: {
  wikiIdx: number;
  title: string;
  currentRevision: number;
  canEdit: boolean;
  revisions: Revision[];
}) {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [search] = useSearchParams();
  const numbers = revisions.map((r) => r.revision);
  const pickInitial = (key: string, fallback: number | undefined) => {
    const v = Number(search.get(key));
    return numbers.includes(v) ? v : (fallback ?? null);
  };
  // 기본: 앞 리비전 ↔ 지금 리비전
  const [from, setFrom] = useState<number | null>(() => pickInitial('from', numbers[1] ?? numbers[0]));
  const [to, setTo] = useState<number | null>(() => pickInitial('to', numbers[0]));
  const [viewing, setViewing] = useState<number | null>(null);
  const [restoring, setRestoring] = useState<number | null>(null);
  const [busy, setBusy] = useState(false);

  const restore = async () => {
    const rev = restoring;
    setRestoring(null);
    if (rev === null) return;
    setBusy(true);
    try {
      const result = await restoreRevision(wikiIdx, rev, currentRevision);
      await queryClient.invalidateQueries({ queryKey: ['wiki', wikiIdx] });
      notifications.show({ color: 'teal', message: `리비전 ${rev}의 내용으로 리비전 ${result.revision}을(를) 만들었습니다.` });
      navigate(`/wikis/${wikiIdx}`);
    } catch (error) {
      notifications.show({ color: 'red', title: '되돌리지 못했습니다', message: errorMessage(error) });
    } finally {
      setBusy(false);
    }
  };

  return (
    <Stack gap="md">
      <Stack gap={4}>
        <Anchor component={Link} to={`/wikis/${wikiIdx}`} size="sm">
          ← {title}
        </Anchor>
        <Title order={2}>리비전 기록</Title>
      </Stack>
      <Table.ScrollContainer minWidth={640}>
        <Table striped aria-label="리비전 목록">
          <Table.Thead>
            <Table.Tr>
              <Table.Th>앞</Table.Th>
              <Table.Th>뒤</Table.Th>
              <Table.Th>리비전</Table.Th>
              <Table.Th>제목</Table.Th>
              <Table.Th>수정한 사람</Table.Th>
              <Table.Th>날짜</Table.Th>
              <Table.Th>사유</Table.Th>
              <Table.Th />
            </Table.Tr>
          </Table.Thead>
          <Table.Tbody>
            {revisions.map((r) => (
              <Table.Tr key={r.revision}>
                <Table.Td>
                  <Radio aria-label={`앞 리비전 ${r.revision}`} checked={from === r.revision} onChange={() => setFrom(r.revision)} />
                </Table.Td>
                <Table.Td>
                  <Radio aria-label={`뒤 리비전 ${r.revision}`} checked={to === r.revision} onChange={() => setTo(r.revision)} />
                </Table.Td>
                <Table.Td>
                  {r.revision}{' '}
                  {r.current && (
                    <Badge size="xs" variant="light">
                      지금
                    </Badge>
                  )}
                  {r.format === 'GLIDER' && (
                    <Badge size="xs" color="gray" variant="light">
                      옛 형식
                    </Badge>
                  )}
                </Table.Td>
                <Table.Td>{r.title}</Table.Td>
                <Table.Td>{r.editorNick ?? '알 수 없음'}</Table.Td>
                <Table.Td>{r.savedAt}</Table.Td>
                <Table.Td>{r.reason}</Table.Td>
                <Table.Td>
                  <Group gap={4} wrap="nowrap">
                    {r.format === 'MARKDOWN' && (
                      <Button size="compact-xs" variant="default" onClick={() => setViewing(r.revision)}>
                        보기
                      </Button>
                    )}
                    {canEdit && !r.current && r.format === 'MARKDOWN' && (
                      <Button size="compact-xs" variant="light" loading={busy && restoring === r.revision} onClick={() => setRestoring(r.revision)}>
                        되돌리기
                      </Button>
                    )}
                  </Group>
                </Table.Td>
              </Table.Tr>
            ))}
          </Table.Tbody>
        </Table>
      </Table.ScrollContainer>

      {from !== null && to !== null && <RevisionDiff wikiIdx={wikiIdx} from={from} to={to} />}

      <RevisionViewModal wikiIdx={wikiIdx} revision={viewing} onClose={() => setViewing(null)} />

      <Modal opened={restoring !== null} onClose={() => setRestoring(null)} title="리비전 되돌리기">
        <Stack>
          <Text size="sm">
            리비전 {restoring}의 제목·본문으로 새 리비전을 만듭니다. 지금 리비전({currentRevision})은 기록에 남습니다. 태그는 지금 것을 둡니다.
          </Text>
          <Group justify="flex-end">
            <Button variant="default" onClick={() => setRestoring(null)}>
              취소
            </Button>
            <Button onClick={() => void restore()}>되돌리기</Button>
          </Group>
        </Stack>
      </Modal>
    </Stack>
  );
}

function RevisionDiff({ wikiIdx, from, to }: { wikiIdx: number; from: number; to: number }) {
  const before = useRevision(wikiIdx, from);
  const after = useRevision(wikiIdx, to);
  const lines = useMemo(
    () => (before.data && after.data ? lineDiff(before.data.markdown ?? '', after.data.markdown ?? '') : null),
    [before.data, after.data],
  );
  if (before.isError) return <QueryError error={before.error} />;
  if (after.isError) return <QueryError error={after.error} />;
  if (!lines || !before.data || !after.data) return <Loader size="sm" aria-label="비교하는 중" />;
  if (before.data.format !== 'MARKDOWN' || after.data.format !== 'MARKDOWN') {
    return (
      <Alert color="gray" title="옛 형식 리비전">
        옛 형식 리비전의 원문은 여기서 비교하지 않습니다.
      </Alert>
    );
  }
  const stats = diffStats(lines);
  return (
    <Paper withBorder p="sm" component="section" aria-label="리비전 비교">
      <Text fw={700} size="sm" mb={4}>
        리비전 {from} → {to}: 추가 {stats.added}줄, 삭제 {stats.removed}줄
        {before.data.title !== after.data.title && ` · 제목 "${before.data.title}" → "${after.data.title}"`}
      </Text>
      {stats.added + stats.removed === 0 ? (
        <Text size="sm">본문이 같습니다.</Text>
      ) : (
        <div style={{ overflowX: 'auto' }}>
          <table className="line-diff">
            <tbody>
              {lines.map((l, i) => (
                <tr key={i} className={l.type} aria-label={l.type === 'add' ? '추가한 줄' : l.type === 'del' ? '지운 줄' : undefined}>
                  <td className="no">{l.oldNo ?? ''}</td>
                  <td className="no">{l.newNo ?? ''}</td>
                  <td className="no">{l.type === 'add' ? '+' : l.type === 'del' ? '-' : ''}</td>
                  <td>{l.text}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </Paper>
  );
}

function RevisionViewModal({ wikiIdx, revision, onClose }: { wikiIdx: number; revision: number | null; onClose: () => void }) {
  const detail = useRevision(wikiIdx, revision);
  return (
    <Modal opened={revision !== null} onClose={onClose} title={`리비전 ${revision ?? ''}`} size="xl">
      {detail.isError ? (
        <QueryError error={detail.error} />
      ) : detail.data ? (
        <Stack>
          <Title order={3}>{detail.data.title}</Title>
          <MarkdownView html={detail.data.html ?? ''} label={`리비전 ${revision} 본문`} />
        </Stack>
      ) : (
        <Loader size="sm" aria-label="불러오는 중" />
      )}
    </Modal>
  );
}
