import { Anchor, Badge, Group, Loader, Paper, Stack, Text, Title } from '@mantine/core';
import { Link, useSearchParams } from 'react-router';
import { useTagWikis, useTags } from '../api/lists';
import { ListPager, useClientPaging } from '../components/ListPager';
import { QueryError } from '../components/QueryError';
import { WikiGroups } from '../components/WikiGroups';
import { PageHeader } from '../components/PageHeader';

// 키워드 목록 (34, 전에는 JSP /space/tag). 지금 리비전에 붙은 태그를 문서 수 순으로, 고른 태그(?tag=)의 위키를 아래에.
// 볼 수 있는 공간의 문서만 센다(R-043·R-045).
export function TagsPage() {
  const [params] = useSearchParams();
  const selected = (params.get('tag') ?? '').trim();
  const tags = useTags();

  return (
    <Stack gap="lg">
      <PageHeader title="키워드 목록" />
      <Paper withBorder p="md" component="section" aria-label="키워드">
        {tags.isPending ? (
          <Loader aria-label="불러오는 중" />
        ) : tags.isError ? (
          <QueryError error={tags.error} onRetry={() => void tags.refetch()} />
        ) : tags.data.length === 0 ? (
          <Text c="dimmed">등록된 키워드가 없습니다.</Text>
        ) : (
          <Group gap="xs">
            {tags.data.map((t) => (
              <Anchor
                key={t.tag}
                component={Link}
                to={{ search: `?tag=${encodeURIComponent(t.tag)}` }}
                underline="never"
                aria-current={t.tag === selected ? 'true' : undefined}
              >
                <Badge variant={t.tag === selected ? 'filled' : 'light'} tt="none" size="lg">
                  {t.tag} ({t.wikiCount})
                </Badge>
              </Anchor>
            ))}
          </Group>
        )}
      </Paper>
      {selected && <TagWikis tag={selected} />}
    </Stack>
  );
}

function TagWikis({ tag }: { tag: string }) {
  const result = useTagWikis(tag);
  const paging = useClientPaging(result.data?.items, tag);
  return (
    <Stack gap="sm">
      <Title order={3}>"{tag}" 키워드의 위키</Title>
      {result.isPending ? (
        <Loader aria-label="불러오는 중" />
      ) : result.isError ? (
        <QueryError error={result.error} onRetry={() => void result.refetch()} />
      ) : (
        <>
          {result.data.truncated && <Text size="sm">최근 {result.data.items.length}건만 보여 줍니다.</Text>}
          <WikiGroups
            items={paging.pageItems}
            empty="이 키워드가 붙은 위키가 없습니다."
            detail={(w) => `${w.authorNick ?? ''} · ${w.updatedAt}`}
          />
          <ListPager {...paging.pager} label="키워드 위키 페이지" />
        </>
      )}
    </Stack>
  );
}
