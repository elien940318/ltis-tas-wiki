import type { ReactNode } from 'react';
import { Link } from 'react-router';
import { ActionIcon, Anchor, Avatar, Badge, Button, Grid, Group, Loader, Paper, Stack, Text, Title, Tooltip } from '@mantine/core';
import { notifications } from '@mantine/notifications';
import { useQueryClient, type InfiniteData } from '@tanstack/react-query';
import { ApiError } from '../api/client';
import {
  type DashboardWiki,
  type PointItem,
  type RankItem,
  type Section,
  type SectionItems,
  dashboardKeys,
  useDashboardSection,
  useDashboardSummary,
  useToggleWikiFavorite,
} from '../api/dashboard';
import { useTags } from '../api/lists';
import { DEFAULT_PROFILE_IMAGE } from '../api/me';
import { type Privacy, privacyLabel } from '../api/spaces';
import { QueryError } from '../components/QueryError';
import { SemuMenuTree } from '../components/SemuMenuTree';
import { UserNameMenu } from '../components/UserNameMenu';
import { FavoriteStar } from './SpacesPage';

// 대시보드 (39-dashboard-screen, R-019 9-3. 전에는 JSP /dashboard). 사용자 결정: 옛 화면의 상자를 모두 옮긴다.
// 목록은 5건씩 "더 보기"·"접기". 값은 모두 글자로 출력한다(R-025).

const day = (s: string | null) => s?.slice(0, 10) ?? '';

function PrivacyBadge({ privacy }: { privacy: Privacy }) {
  return (
    <Badge size="xs" variant="light" color={privacy === 'ALLGROUP' ? 'gray' : 'blue'}>
      {privacyLabel[privacy]}
    </Badge>
  );
}

function Box({ title, children }: { title: ReactNode; children: ReactNode }) {
  const label = typeof title === 'string' ? title : undefined;
  return (
    <Paper withBorder p="md" component="section" aria-label={label}>
      <Title order={3} size="h4" mb="sm">
        {title}
      </Title>
      {children}
    </Paper>
  );
}

/** 목록 상자의 본문: 불러오기·오류·빈 목록·더 보기/접기 */
function SectionList<S extends Section>({
  section,
  empty,
  render,
}: {
  section: S;
  empty: string;
  render: (item: SectionItems[S]) => ReactNode;
}) {
  const list = useDashboardSection(section);
  const queryClient = useQueryClient();
  if (list.isPending) return <Loader size="sm" aria-label="불러오는 중" />;
  if (list.isError) return <QueryError error={list.error} onRetry={() => void list.refetch()} />;
  const items = list.data.pages.flatMap((p) => p.items);
  const collapse = () =>
    queryClient.setQueryData<InfiniteData<unknown, number>>(dashboardKeys.section(section), (d) =>
      d ? { pages: d.pages.slice(0, 1), pageParams: d.pageParams.slice(0, 1) } : d,
    );
  return (
    <Stack gap={6}>
      {items.length === 0 && (
        <Text size="sm" c="dimmed">
          {empty}
        </Text>
      )}
      {items.map(render)}
      {(list.hasNextPage || list.data.pages.length > 1) && (
        <Group gap="xs" justify="center">
          {list.hasNextPage && (
            <Button size="compact-xs" variant="subtle" loading={list.isFetchingNextPage} onClick={() => void list.fetchNextPage()}>
              더 보기
            </Button>
          )}
          {list.data.pages.length > 1 && (
            <Button size="compact-xs" variant="subtle" color="gray" onClick={collapse}>
              접기
            </Button>
          )}
        </Group>
      )}
    </Stack>
  );
}

function WikiStar({ wiki }: { wiki: DashboardWiki }) {
  const toggle = useToggleWikiFavorite();
  return (
    <Tooltip label={wiki.favorited ? '즐겨찾기 해제' : '즐겨찾기 추가'}>
      <ActionIcon
        size="sm"
        variant="subtle"
        color="yellow"
        aria-label={`${wiki.title} 즐겨찾기 ${wiki.favorited ? '해제' : '추가'}`}
        aria-pressed={wiki.favorited}
        loading={toggle.isPending}
        onClick={() =>
          toggle.mutate(
            { wikiIdx: wiki.wikiIdx, on: !wiki.favorited },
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
        <span aria-hidden="true">{wiki.favorited ? '★' : '☆'}</span>
      </ActionIcon>
    </Tooltip>
  );
}

function WikiRow({ wiki }: { wiki: DashboardWiki }) {
  return (
    <Group key={wiki.wikiIdx} gap="xs" wrap="nowrap" justify="space-between">
      <Anchor component={Link} to={`/wikis/${wiki.wikiIdx}`} size="sm" lineClamp={1} style={{ flex: 1 }}>
        {wiki.title}
      </Anchor>
      <Group gap={6} wrap="nowrap">
        <Text size="xs" c="dimmed">
          {day(wiki.createdAt)}
        </Text>
        <UserNameMenu userIdx={wiki.authorIdx} nick={wiki.authorNick} size="xs" />
        <PrivacyBadge privacy={wiki.viewPrivacy} />
        <WikiStar wiki={wiki} />
      </Group>
    </Group>
  );
}

function RankList<T extends RankItem | PointItem>({ title, items, empty, render }: { title: string; items: T[]; empty: string; render: (item: T) => ReactNode }) {
  return (
    <Stack gap={4} component="section" aria-label={title}>
      <Text fw={600} size="sm">
        {title}
      </Text>
      {items.length === 0 ? (
        <Text size="xs" c="dimmed">
          {empty}
        </Text>
      ) : (
        items.map(render)
      )}
    </Stack>
  );
}

export function DashboardPage() {
  const summary = useDashboardSummary();
  const tags = useTags();

  return (
    <Stack>
      <Title order={2}>대시보드</Title>
      <Grid>
        <Grid.Col span={{ base: 12, md: 7 }}>
          <Stack>
            <Box title="최근 위키 목록">
              <SectionList section="recent-wikis" empty="등록된 위키 목록이 없습니다." render={(w) => <WikiRow key={w.wikiIdx} wiki={w} />} />
            </Box>
            <Box title="최근 생성된 공간">
              <SectionList
                section="spaces"
                empty="생성된 공간이 없습니다."
                render={(s) => (
                  <Group key={s.spaceIdx} gap="xs" wrap="nowrap" justify="space-between">
                    <Anchor component={Link} to={`/spaces/${s.spaceIdx}`} size="sm" lineClamp={1} style={{ flex: 1 }}>
                      {s.name}
                    </Anchor>
                    <Group gap={6} wrap="nowrap">
                      <Text size="xs" c="dimmed">
                        {day(s.createdAt)}
                      </Text>
                      <UserNameMenu userIdx={s.creatorIdx} nick={s.creatorNick} size="xs" />
                      <PrivacyBadge privacy={s.viewPrivacy} />
                      <FavoriteStar spaceIdx={s.spaceIdx} name={s.name} favorited={s.favorited} />
                    </Group>
                  </Group>
                )}
              />
            </Box>
            <SemuMenuTree />
            <Paper withBorder p="md" component="section" aria-label="전체 위키">
              <Title order={3} size="h4" mb="sm">
                전체 위키
                {summary.isSuccess && (
                  <Text span size="sm" c="dimmed" ml="xs">
                    총 공간 {summary.data.spaceCount}개, 위키 {summary.data.wikiCount}개
                  </Text>
                )}
              </Title>
              <SectionList section="all-wikis" empty="등록된 위키 목록이 없습니다." render={(w) => <WikiRow key={w.wikiIdx} wiki={w} />} />
            </Paper>
          </Stack>
        </Grid.Col>
        <Grid.Col span={{ base: 12, md: 5 }}>
          <Stack>
            <Box title="최근 공지사항">
              <SectionList
                section="notices"
                empty="최근 공지사항이 없습니다."
                render={(n) => (
                  <Group key={n.postIdx} gap="xs" wrap="nowrap" justify="space-between">
                    <Anchor component={Link} to={`/spaces/${n.spaceIdx}/board/${n.postIdx}`} size="sm" lineClamp={1} style={{ flex: 1 }}>
                      {n.title}
                    </Anchor>
                    <Text size="xs" c="dimmed">
                      {n.spaceName} · {day(n.createdAt)}
                    </Text>
                  </Group>
                )}
              />
            </Box>
            <Box title="최근 업데이트">
              <SectionList
                section="updates"
                empty="최근 업데이트 내역이 없습니다."
                render={(u) => (
                  <Group key={u.wikiIdx} gap="sm" wrap="nowrap" align="flex-start">
                    <Avatar src={u.profileImage ?? DEFAULT_PROFILE_IMAGE} size={36} alt="" />
                    <Stack gap={0} style={{ minWidth: 0, flex: 1 }}>
                      <Group gap={6}>
                        <UserNameMenu userIdx={u.authorIdx} nick={u.authorNick} size="xs" />
                        <Text size="xs" c="dimmed">
                          {day(u.updatedAt)}
                        </Text>
                      </Group>
                      <Anchor component={Link} to={`/wikis/${u.wikiIdx}`} size="sm" fw={600} lineClamp={1}>
                        {u.title}
                      </Anchor>
                      {u.excerpt && (
                        <Text size="xs" c="dimmed" lineClamp={2}>
                          {u.excerpt}
                        </Text>
                      )}
                    </Stack>
                  </Group>
                )}
              />
            </Box>
            <Box title="랭킹">
              {summary.isPending && <Loader size="sm" aria-label="불러오는 중" />}
              {summary.isError && <QueryError error={summary.error} onRetry={() => void summary.refetch()} />}
              {summary.isSuccess && (
                <Stack gap="md">
                  <RankList
                    title="베스트 공감 Top 5"
                    items={summary.data.ranking.agree}
                    empty="베스트 공감 내역이 없습니다."
                    render={(r) => <RankRow key={r.wikiIdx} item={r} />}
                  />
                  <RankList
                    title="베스트 즐겨찾기 Top 5"
                    items={summary.data.ranking.favorite}
                    empty="베스트 즐겨찾기 내역이 없습니다."
                    render={(r) => <RankRow key={r.wikiIdx} item={r} />}
                  />
                  <RankList
                    title="베스트 활동포인트 Top 5"
                    items={summary.data.ranking.point}
                    empty="회원 포인트 내역이 없습니다."
                    render={(p) => (
                      <Group key={p.userIdx} justify="space-between" gap="xs">
                        <UserNameMenu userIdx={p.userIdx} nick={p.nick} />
                        <Text size="xs" c="dimmed">
                          {p.point}점
                        </Text>
                      </Group>
                    )}
                  />
                </Stack>
              )}
            </Box>
          </Stack>
        </Grid.Col>
      </Grid>
      <Box title="Keyword 목록">
        {tags.isPending && <Loader size="sm" aria-label="불러오는 중" />}
        {tags.isError && <QueryError error={tags.error} onRetry={() => void tags.refetch()} />}
        {tags.isSuccess && tags.data.length === 0 && (
          <Text size="sm" c="dimmed">
            키워드가 없습니다.
          </Text>
        )}
        {tags.isSuccess && (
          <Group gap={6}>
            {tags.data.map((t) => (
              <Badge
                key={t.tag}
                component={Link}
                to={`/tags?tag=${encodeURIComponent(t.tag)}`}
                variant="outline"
                style={{ cursor: 'pointer', textTransform: 'none' }}
              >
                {t.tag} {t.wikiCount}
              </Badge>
            ))}
          </Group>
        )}
      </Box>
    </Stack>
  );
}

function RankRow({ item }: { item: RankItem }) {
  return (
    <Group justify="space-between" gap="xs" wrap="nowrap">
      <Anchor component={Link} to={`/wikis/${item.wikiIdx}`} size="sm" lineClamp={1} style={{ flex: 1 }}>
        {item.title}
      </Anchor>
      <Text size="xs" c="dimmed">
        {item.count}건
      </Text>
    </Group>
  );
}
