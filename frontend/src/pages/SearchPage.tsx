import { useState } from 'react';
import { Button, Group, Loader, Stack, Text, TextInput } from '@mantine/core';
import { useSearchParams } from 'react-router';
import { useSearch } from '../api/lists';
import { ListPager, useClientPaging } from '../components/ListPager';
import { QueryError } from '../components/QueryError';
import { WikiGroups } from '../components/WikiGroups';
import { PageHeader } from '../components/PageHeader';

// 위키 검색 (34, 전에는 JSP /search). 제목 또는 본문, 볼 수 있는 공간만, 최대 200건.
// 검색어는 주소의 q에 둔다(헤더 검색창·옛 주소 /search?qry= 이동이 여기로 온다).
export function SearchPage() {
  const [params, setParams] = useSearchParams();
  const q = (params.get('q') ?? '').trim();
  return (
    <Stack gap="lg">
      <PageHeader title="위키 검색" />
      {/* key: 주소의 검색어가 바뀌면(헤더 검색창) 입력 칸도 새 값으로 */}
      <SearchForm key={q} initial={q} onSearch={(value) => setParams(value ? { q: value } : {})} />
      {q ? <Results q={q} /> : <Text c="dimmed">검색어를 입력하세요.</Text>}
    </Stack>
  );
}

function SearchForm({ initial, onSearch }: { initial: string; onSearch: (q: string) => void }) {
  const [value, setValue] = useState(initial);
  return (
    <form
      role="search"
      onSubmit={(event) => {
        event.preventDefault();
        onSearch(value.trim());
      }}
    >
      <Group gap="xs" align="flex-end">
        <TextInput
          label="검색어"
          value={value}
          onChange={(e) => setValue(e.currentTarget.value)}
          maxLength={100}
          style={{ flex: 1, maxWidth: 480 }}
        />
        <Button type="submit">검색</Button>
      </Group>
    </form>
  );
}

function Results({ q }: { q: string }) {
  const result = useSearch(q);
  const paging = useClientPaging(result.data?.items, q);
  if (result.isPending) return <Loader aria-label="검색하는 중" />;
  if (result.isError) return <QueryError error={result.error} onRetry={() => void result.refetch()} />;
  const { items, truncated } = result.data;
  return (
    <Stack gap="sm">
      <Text size="sm" aria-live="polite">
        "{result.data.query}" 검색 결과 {items.length}건{truncated ? ' (더 있습니다. 검색어를 좁혀 보세요)' : ''}
      </Text>
      <WikiGroups
        items={paging.pageItems}
        empty="검색 결과가 없습니다."
        detail={(w) => `${w.authorNick ?? ''} · 조회 ${w.viewCount ?? 0} · ${w.updatedAt}`}
      />
      <ListPager {...paging.pager} label="검색 결과 페이지" />
    </Stack>
  );
}
