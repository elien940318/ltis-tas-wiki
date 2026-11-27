import { Loader, Stack, Text, Title } from '@mantine/core';
import { useMyWikis } from '../api/lists';
import { ListPager, useClientPaging } from '../components/ListPager';
import { QueryError } from '../components/QueryError';
import { WikiGroups } from '../components/WikiGroups';

// 내 위키 목록 (34, 전에는 JSP /wiki/mywiki). 내가 만든 사용 중인 위키를 공간별로. 지금 볼 수 없는 공간의 글은 빠진다(R-043).
export function MyWikisPage() {
  const wikis = useMyWikis();
  const paging = useClientPaging(wikis.data, 'myWikis');

  return (
    <Stack gap="lg">
      <Title order={2}>내 위키 목록</Title>
      {wikis.isPending ? (
        <Loader aria-label="불러오는 중" />
      ) : wikis.isError ? (
        <QueryError error={wikis.error} onRetry={() => void wikis.refetch()} />
      ) : (
        <>
          <Text size="sm" c="dimmed">
            {wikis.data.length}건
          </Text>
          <WikiGroups
            items={paging.pageItems}
            empty="작성한 위키가 없습니다."
            detail={(w) => `rev.${w.revision} · 조회 ${w.viewCount ?? 0} · 공감 ${w.agreeCount ?? 0} · ${w.createdAt}`}
          />
          <ListPager {...paging.pager} label="내 위키 페이지" />
        </>
      )}
    </Stack>
  );
}
