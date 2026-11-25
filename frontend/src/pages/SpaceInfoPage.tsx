import { Anchor, Badge, Group, Loader, Paper, Stack, Table, Text } from '@mantine/core';
import { Link, useParams } from 'react-router';
import { privacyLabel, type Privacy, type SpaceMember, useSpace } from '../api/spaces';
import { QueryError } from '../components/QueryError';
import { NotFoundPage } from './NotFoundPage';
import { SpaceHeader } from './SpaceMainPage';

// 공간 정보 (35, 전에는 JSP /space/{공간}). 관리자, 공개 범위, 볼 수 있는·수정할 수 있는 그룹·회원.
// 권한 지정·삭제는 공간 설정(36)에서 한다.

export function SpaceInfoPage() {
  const spaceIdx = Number(useParams().spaceIdx);
  const space = useSpace(spaceIdx);

  if (!Number.isInteger(spaceIdx) || spaceIdx <= 0) return <NotFoundPage />;
  if (space.isPending) return <Loader aria-label="불러오는 중" />;
  if (space.isError) return <QueryError error={space.error} onRetry={() => void space.refetch()} />;
  const s = space.data;

  return (
    <Stack gap="lg">
      <SpaceHeader space={s} />
      <Paper withBorder p="md" component="section" aria-label="공간 정보">
        <Table variant="vertical" layout="fixed" withRowBorders>
          <Table.Tbody>
            <Table.Tr>
              <Table.Th w={200}>관리자</Table.Th>
              <Table.Td>{s.adminNick ?? '-'}</Table.Td>
            </Table.Tr>
            <Table.Tr>
              <Table.Th>대시보드 공개</Table.Th>
              <Table.Td>{s.exposed ? '공개(전체 사용자가 업데이트 정보를 봄)' : '공개 안 함'}</Table.Td>
            </Table.Tr>
            <Table.Tr>
              <Table.Th>위키를 볼 수 있는 사람</Table.Th>
              <Table.Td>
                <Members privacy={s.viewPrivacy} members={s.viewMembers} label="조회" />
              </Table.Td>
            </Table.Tr>
            <Table.Tr>
              <Table.Th>위키를 만들고 고칠 수 있는 사람</Table.Th>
              <Table.Td>
                <Members privacy={s.editPrivacy} members={s.editMembers} label="수정" />
              </Table.Td>
            </Table.Tr>
          </Table.Tbody>
        </Table>
      </Paper>
      <Anchor component={Link} to={`/spaces/${s.spaceIdx}`} size="sm">
        공간 메인으로
      </Anchor>
    </Stack>
  );
}

function Members({ privacy, members, label }: { privacy: Privacy; members: SpaceMember[]; label: string }) {
  if (privacy === 'ALLGROUP') return <Text>전체 사용자</Text>;
  return (
    <Stack gap={6}>
      <Text size="sm" c="dimmed">
        {privacyLabel[privacy]}
      </Text>
      {members.length === 0 ? (
        <Text size="sm">지정된 {privacy === 'GROUP' ? '그룹' : '회원'}이 없습니다(관리자만).</Text>
      ) : (
        <Group gap={6} aria-label={`${label} 권한`}>
          {members.map((m) => (
            <Badge key={`${m.type}-${m.name}`} variant="light" tt="none" color={m.type === 'GROUP' ? 'blue' : 'grape'}>
              {m.type === 'GROUP' ? '그룹' : '회원'} {m.name}
            </Badge>
          ))}
        </Group>
      )}
    </Stack>
  );
}
