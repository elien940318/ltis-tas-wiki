import { ActionIcon, Anchor, Badge, Button, Group, Loader, Paper, Stack, Table, Tabs, Text, Tooltip } from '@mantine/core';
import { notifications } from '@mantine/notifications';
import { Link, useSearchParams } from 'react-router';
import { ApiError } from '../api/client';
import { useMe } from '../api/me';
import { CREATE_GRADE } from '../api/spaceSettings';
import { privacyLabel, type SpaceListItem, type SpaceScope, useSpaces, useToggleSpaceFavorite } from '../api/spaces';
import { ListPager, useClientPaging } from '../components/ListPager';
import { QueryError } from '../components/QueryError';
import { PageHeader } from '../components/PageHeader';
import { IconPlus } from '../icons';

// 공간 목록 (35, 전에는 JSP /space·/space/entryList·/space/openList). 서버가 볼 수 있는 공간만 돌려준다(R-043).
// 공간 만들기(/spaces/new, 36)는 등급 3 이상에게만 보인다(서버도 같은 등급을 검사).

const tabs: { value: SpaceScope; label: string; empty: string }[] = [
  { value: 'all', label: '전체 공간', empty: '볼 수 있는 공간이 없습니다.' },
  { value: 'joined', label: '가입한 공간', empty: '가입한 공간이 없습니다.' },
  { value: 'owned', label: '개설한 공간', empty: '개설한 공간이 없습니다.' },
];

function toScope(value: string | null): SpaceScope {
  return value === 'joined' || value === 'owned' ? value : 'all';
}

export function SpacesPage() {
  const me = useMe();
  const [params, setParams] = useSearchParams();
  const scope = toScope(params.get('scope'));

  return (
    <Stack gap="lg">
      <PageHeader
        title="공간 목록"
        actions={
          me.data &&
          me.data.grade >= CREATE_GRADE && (
            <Button component={Link} to="/spaces/new" size="sm" leftSection={<IconPlus size={15} stroke={1.8} />}>
              공간 만들기
            </Button>
          )
        }
      />
      <Tabs value={scope} onChange={(v) => setParams(v === 'all' || !v ? {} : { scope: v })}>
        <Tabs.List>
          {tabs.map((t) => (
            <Tabs.Tab key={t.value} value={t.value}>
              {t.label}
            </Tabs.Tab>
          ))}
        </Tabs.List>
      </Tabs>
      <SpaceTable scope={scope} empty={tabs.find((t) => t.value === scope)!.empty} />
    </Stack>
  );
}

function SpaceTable({ scope, empty }: { scope: SpaceScope; empty: string }) {
  const spaces = useSpaces(scope);
  const paging = useClientPaging(spaces.data, scope);
  if (spaces.isPending) return <Loader aria-label="불러오는 중" />;
  if (spaces.isError) return <QueryError error={spaces.error} onRetry={() => void spaces.refetch()} />;
  if (spaces.data.length === 0) return <Text c="dimmed">{empty}</Text>;

  return (
    <Stack gap="md">
      <Paper withBorder>
        <Table.ScrollContainer minWidth={560}>
          <Table verticalSpacing="sm" aria-label="공간 목록">
            <Table.Thead>
              <Table.Tr>
                <Table.Th>공간</Table.Th>
                <Table.Th>관리자</Table.Th>
                <Table.Th>위키</Table.Th>
                <Table.Th>만든 날</Table.Th>
                <Table.Th aria-label="즐겨찾기" />
              </Table.Tr>
            </Table.Thead>
            <Table.Tbody>
              {paging.pageItems.map((s) => (
                <SpaceRow key={s.spaceIdx} space={s} />
              ))}
            </Table.Tbody>
          </Table>
        </Table.ScrollContainer>
      </Paper>
      <ListPager {...paging.pager} label="공간 목록 페이지" />
    </Stack>
  );
}

function SpaceRow({ space }: { space: SpaceListItem }) {
  return (
    <Table.Tr>
      <Table.Td>
        <Group gap="xs" wrap="nowrap">
          <Anchor component={Link} to={`/spaces/${space.spaceIdx}`}>
            {space.name}
          </Anchor>
          <Badge size="xs" variant="light" color={space.viewPrivacy === 'ALLGROUP' ? 'teal' : 'gray'}>
            {privacyLabel[space.viewPrivacy]}
          </Badge>
        </Group>
      </Table.Td>
      <Table.Td>{space.adminNick ?? '-'}</Table.Td>
      <Table.Td>{space.wikiCount}</Table.Td>
      <Table.Td style={{ whiteSpace: 'nowrap' }}>{space.createdAt.slice(0, 10)}</Table.Td>
      <Table.Td>
        <FavoriteStar spaceIdx={space.spaceIdx} name={space.name} favorited={space.favorited} />
      </Table.Td>
    </Table.Tr>
  );
}

/** 즐겨찾기 별(목록·메인 공통) */
export function FavoriteStar({ spaceIdx, name, favorited }: { spaceIdx: number; name: string; favorited: boolean }) {
  const toggle = useToggleSpaceFavorite();
  const label = favorited ? `${name} 즐겨찾기 해제` : `${name} 즐겨찾기 추가`;
  return (
    <Tooltip label={favorited ? '즐겨찾기 해제' : '즐겨찾기 추가'}>
      <ActionIcon
        variant="subtle"
        color="yellow"
        aria-label={label}
        aria-pressed={favorited}
        loading={toggle.isPending}
        onClick={() =>
          toggle.mutate(
            { spaceIdx, on: !favorited },
            {
              onError: (error) =>
                notifications.show({
                  color: 'red',
                  title: '즐겨찾기를 바꾸지 못했습니다',
                  message: error instanceof ApiError ? error.message : '다시 시도하세요.',
                }),
            },
          )
        }
      >
        <span aria-hidden="true">{favorited ? '★' : '☆'}</span>
      </ActionIcon>
    </Tooltip>
  );
}
