import { useState } from 'react';
import { Anchor, Button, Group, Loader, Modal, Paper, Stack, Text, Title } from '@mantine/core';
import { notifications } from '@mantine/notifications';
import { ApiError } from '../api/client';
import { type FavoriteType, useDeleteFavorite, useFavorites } from '../api/me';
import { ListPager, useClientPaging } from '../components/ListPager';
import { QueryError } from '../components/QueryError';

// 내 즐겨찾기 (R-019 7단계 첫 화면, 전에는 JSP /user/favorite).
// 공간은 React 공간 메인(/app/spaces, 35), 위키는 옛 주소(/wiki/{번호}, 형식에 따라 이동)로 연결한다. 목록은 지금 볼 수 있는 공간의 것만 온다(서버, R-043).

interface Target {
  type: FavoriteType;
  idx: number;
  label: string;
}

interface Row {
  key: string;
  href: string;
  label: string;
  addedAt: string;
  target: Target;
}

export function FavoritesPage() {
  const favorites = useFavorites();
  const deleteFavorite = useDeleteFavorite();
  const [pending, setPending] = useState<Target | null>(null);

  const confirmDelete = () => {
    if (!pending) return;
    deleteFavorite.mutate(
      { type: pending.type, idx: pending.idx },
      {
        onSuccess: () => notifications.show({ color: 'teal', message: `"${pending.label}"을(를) 즐겨찾기에서 지웠습니다.` }),
        onError: (error) =>
          notifications.show({
            color: 'red',
            title: '지우지 못했습니다',
            message: error instanceof ApiError ? error.message : '다시 시도하세요.',
          }),
        onSettled: () => setPending(null),
      },
    );
  };

  if (favorites.isPending) {
    return <Loader aria-label="불러오는 중" />;
  }
  if (favorites.isError) {
    return <QueryError error={favorites.error} onRetry={() => void favorites.refetch()} />;
  }

  const spaces: Row[] = favorites.data.spaces.map((s) => ({
    key: `space-${s.spaceIdx}`,
    href: `/app/spaces/${s.spaceIdx}`,
    label: s.name,
    addedAt: s.addedAt,
    target: { type: 'SPACE', idx: s.spaceIdx, label: s.name },
  }));
  const wikis: Row[] = favorites.data.wikis.map((w) => ({
    key: `wiki-${w.wikiIdx}`,
    href: `/app/wikis/${w.wikiIdx}`,
    label: w.title,
    addedAt: w.addedAt,
    target: { type: 'WIKI', idx: w.wikiIdx, label: w.title },
  }));

  return (
    <Stack gap="lg">
      <Title order={2}>즐겨찾기 목록</Title>
      <FavoriteSection title="공간 목록" empty="즐겨찾기한 공간 목록이 없습니다." rows={spaces} pagingKey="favoriteSpaces" onDelete={setPending} />
      <FavoriteSection title="위키 목록" empty="즐겨찾기한 위키 목록이 없습니다." rows={wikis} pagingKey="favoriteWikis" onDelete={setPending} />

      <Modal opened={pending !== null} onClose={() => setPending(null)} title="즐겨찾기 삭제" centered>
        <Stack>
          <Text>"{pending?.label}"을(를) 즐겨찾기에서 지울까요?</Text>
          <Group justify="flex-end">
            <Button variant="default" onClick={() => setPending(null)}>
              취소
            </Button>
            <Button color="red" loading={deleteFavorite.isPending} onClick={confirmDelete}>
              지우기
            </Button>
          </Group>
        </Stack>
      </Modal>
    </Stack>
  );
}

function FavoriteSection({
  title,
  empty,
  rows,
  pagingKey,
  onDelete,
}: {
  title: string;
  empty: string;
  rows: Row[];
  pagingKey: string;
  onDelete: (target: Target) => void;
}) {
  const paging = useClientPaging(rows, pagingKey);
  return (
    <Paper withBorder p="md" component="section" aria-label={title}>
      <Title order={4} mb="sm">
        {title}
      </Title>
      {rows.length === 0 ? (
        <Text c="dimmed">{empty}</Text>
      ) : (
        <Stack gap="xs">
          {paging.pageItems.map((row) => (
            <Group key={row.key} justify="space-between" wrap="nowrap">
              <Anchor href={row.href}>{row.label}</Anchor>
              <Group gap="sm" wrap="nowrap">
                <Text size="sm" c="dimmed">
                  {row.addedAt}
                </Text>
                <Button size="xs" variant="light" color="red" onClick={() => onDelete(row.target)}>
                  삭제
                </Button>
              </Group>
            </Group>
          ))}
          <ListPager {...paging.pager} label={`${title} 페이지`} />
        </Stack>
      )}
    </Paper>
  );
}
