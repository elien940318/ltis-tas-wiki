import { Anchor, Badge, Group, Paper, Stack, Text, Title } from '@mantine/core';
import { Link } from 'react-router';
import { groupBySpace, type WikiListItem } from '../api/lists';

// 공간별로 묶은 위키 목록 (내 위키·검색·키워드 화면 공통, 34).
// 위키는 화면 안 보기(/wikis/{번호})로 연다. 옛 형식 문서는 보기 화면이 JSP로 보낸다.
// 공간 이름은 공간 메인(/spaces/{번호}, 35)으로 연다. 제목·이름은 글자로만 그린다.

export function WikiGroups({
  items,
  empty,
  detail,
}: {
  items: WikiListItem[];
  empty: string;
  detail: (item: WikiListItem) => string;
}) {
  if (items.length === 0) {
    return <Text c="dimmed">{empty}</Text>;
  }
  return (
    <Stack gap="md">
      {groupBySpace(items).map((group) => (
        <Paper key={group.spaceIdx} withBorder p="md" component="section" aria-label={`공간 ${group.spaceName}`}>
          <Title order={4} mb="sm">
            <Anchor component={Link} to={`/spaces/${group.spaceIdx}`} inherit>
              {group.spaceName}
            </Anchor>
          </Title>
          <Stack gap="xs">
            {group.items.map((item) => (
              <Group key={item.wikiIdx} justify="space-between" wrap="nowrap" gap="sm">
                <Group gap="xs" wrap="nowrap" style={{ minWidth: 0 }}>
                  <Anchor component={Link} to={`/wikis/${item.wikiIdx}`} truncate>
                    {item.title}
                  </Anchor>
                  {item.format === 'GLIDER' && (
                    <Badge size="xs" variant="light" color="gray">
                      옛 형식
                    </Badge>
                  )}
                </Group>
                <Text size="sm" c="dimmed" style={{ whiteSpace: 'nowrap' }}>
                  {detail(item)}
                </Text>
              </Group>
            ))}
          </Stack>
        </Paper>
      ))}
    </Stack>
  );
}
