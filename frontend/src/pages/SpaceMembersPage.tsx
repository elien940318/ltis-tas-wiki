import { useState } from 'react';
import { Alert, Anchor, Badge, Button, Group, Loader, Paper, Stack, Table, Text, Title } from '@mantine/core';
import { notifications } from '@mantine/notifications';
import { Link, useParams } from 'react-router';
import { ApiError } from '../api/client';
import { type InviteItem, type UserOption, useDecideJoin, useInvite, useJoins } from '../api/spaceSettings';
import { useSpace } from '../api/spaces';
import { QueryError } from '../components/QueryError';
import { UserPicker } from '../components/UserPicker';
import { NotFoundPage } from './NotFoundPage';

// 가입 관리 (36, 전에는 JSP /space/joinManage/{공간}). 가입 신청 승인·거절, 회원 초대, 보낸 초대의 상태.
// 승인하거나 초대를 수락하면 그 회원은 조회 권한을 얻는다(그룹 공개 공간도, 36 사용자 결정).

const inviteStatus: Record<InviteItem['status'], { label: string; color: string }> = {
  REQUEST: { label: '대기', color: 'gray' },
  REAPPLICATION: { label: '대기', color: 'gray' },
  APPROVE: { label: '수락', color: 'teal' },
  REJECT: { label: '거절', color: 'red' },
  CANCEL: { label: '취소', color: 'gray' },
};

function errorMessage(error: unknown) {
  return error instanceof ApiError ? error.message : '다시 시도하세요.';
}

export function SpaceMembersPage() {
  const spaceIdx = Number(useParams().spaceIdx);
  const space = useSpace(spaceIdx);
  const joins = useJoins(spaceIdx);
  if (!Number.isInteger(spaceIdx) || spaceIdx <= 0) return <NotFoundPage />;
  if (joins.isPending || space.isPending) return <Loader aria-label="불러오는 중" />;
  if (joins.isError) return <QueryError error={joins.error} onRetry={() => void joins.refetch()} />;
  if (space.isError) return <QueryError error={space.error} onRetry={() => void space.refetch()} />;
  const openToAll = space.data.viewPrivacy === 'ALLGROUP' || space.data.editPrivacy === 'ALLGROUP';

  return (
    <Stack gap="lg">
      <Group justify="space-between">
        <Title order={2}>가입 관리</Title>
        <Anchor component={Link} to={`/spaces/${spaceIdx}`} size="sm">
          {space.data.name} 메인으로
        </Anchor>
      </Group>
      {openToAll && (
        <Alert color="blue" title="전체 공개 공간입니다">
          누구나 볼 수 있어 가입 신청·초대가 필요 없습니다.
        </Alert>
      )}
      <Requests spaceIdx={spaceIdx} items={joins.data.requests} />
      {!openToAll && <InviteForm spaceIdx={spaceIdx} adminIdx={space.data.adminIdx} />}
      <Invites items={joins.data.invites} />
    </Stack>
  );
}

function Requests({ spaceIdx, items }: { spaceIdx: number; items: { joinIdx: number; nick: string | null; requestedAt: string }[] }) {
  const decide = useDecideJoin(spaceIdx);
  const act = (joinIdx: number, action: 'approve' | 'reject', nick: string) =>
    decide.mutate(
      { joinIdx, action },
      {
        onSuccess: () => notifications.show({ color: 'teal', message: `${nick}님의 가입 신청을 ${action === 'approve' ? '승인' : '거절'}했습니다.` }),
        onError: (e) => notifications.show({ color: 'red', title: '처리하지 못했습니다', message: errorMessage(e) }),
      },
    );
  return (
    <Paper withBorder p="md" component="section" aria-label="가입 신청">
      <Title order={4} mb="sm">
        가입 신청
      </Title>
      {items.length === 0 ? (
        <Text c="dimmed">대기 중인 가입 신청이 없습니다.</Text>
      ) : (
        <Table>
          <Table.Tbody>
            {items.map((r) => {
              const nick = r.nick ?? '알 수 없는 회원';
              return (
                <Table.Tr key={r.joinIdx}>
                  <Table.Td>{nick}</Table.Td>
                  <Table.Td>{r.requestedAt.slice(0, 16)}</Table.Td>
                  <Table.Td>
                    <Group gap="xs" justify="flex-end">
                      <Button size="xs" onClick={() => act(r.joinIdx, 'approve', nick)} aria-label={`${nick} 승인`} loading={decide.isPending}>
                        승인
                      </Button>
                      <Button size="xs" variant="default" onClick={() => act(r.joinIdx, 'reject', nick)} aria-label={`${nick} 거절`} loading={decide.isPending}>
                        거절
                      </Button>
                    </Group>
                  </Table.Td>
                </Table.Tr>
              );
            })}
          </Table.Tbody>
        </Table>
      )}
    </Paper>
  );
}

function InviteForm({ spaceIdx, adminIdx }: { spaceIdx: number; adminIdx: number }) {
  const [users, setUsers] = useState<UserOption[]>([]);
  const invite = useInvite(spaceIdx);
  return (
    <Paper withBorder p="md" component="section" aria-label="초대">
      <Stack gap="sm">
        <Title order={4}>초대</Title>
        <UserPicker label="초대할 회원" value={users} onChange={setUsers} exclude={[adminIdx]} />
        <Group justify="flex-end">
          <Button
            disabled={users.length === 0}
            loading={invite.isPending}
            onClick={() =>
              invite.mutate(
                users.map((u) => u.userIdx),
                {
                  onSuccess: (r) => {
                    notifications.show({
                      color: 'teal',
                      message: `${r.invited.length}명을 초대했습니다.${r.skipped.length ? ` ${r.skipped.length}명은 이미 구성원이거나 신청·초대 기록이 있어 건너뛰었습니다.` : ''}`,
                    });
                    setUsers([]);
                  },
                  onError: (e) => notifications.show({ color: 'red', title: '초대하지 못했습니다', message: errorMessage(e) }),
                },
              )
            }
          >
            초대하기
          </Button>
        </Group>
      </Stack>
    </Paper>
  );
}

function Invites({ items }: { items: InviteItem[] }) {
  return (
    <Paper withBorder p="md" component="section" aria-label="보낸 초대">
      <Title order={4} mb="sm">
        보낸 초대
      </Title>
      {items.length === 0 ? (
        <Text c="dimmed">초대한 내역이 없습니다.</Text>
      ) : (
        <Table>
          <Table.Tbody>
            {items.map((i) => (
              <Table.Tr key={i.joinIdx}>
                <Table.Td>{i.nick ?? '알 수 없는 회원'}</Table.Td>
                <Table.Td>{i.invitedAt.slice(0, 16)}</Table.Td>
                <Table.Td style={{ textAlign: 'right' }}>
                  <Badge variant="light" color={inviteStatus[i.status]?.color ?? 'gray'}>
                    {inviteStatus[i.status]?.label ?? i.status}
                  </Badge>
                </Table.Td>
              </Table.Tr>
            ))}
          </Table.Tbody>
        </Table>
      )}
    </Paper>
  );
}
