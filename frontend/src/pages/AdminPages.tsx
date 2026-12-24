// 관리자 첫 화면·콘텐츠 관리 (42-admin-content-screens). 서버가 /app/admin과 /api/admin을 관리자(등급 9)에게만 연다
// 101(R-101 D안): 관리자 메뉴는 묶음(개요·콘텐츠·회원·시스템)별 왼쪽 세로 메뉴, 화면 머리는 지금 메뉴 이름, 상자는 머리 띠 방식
import { useState, type FormEvent, type ReactNode } from 'react';
import { Link, Outlet, matchPath, useLocation } from 'react-router';
import {
  Alert,
  Anchor,
  Badge,
  Button,
  Checkbox,
  Group,
  Loader,
  Modal,
  NativeSelect,
  Paper,
  SimpleGrid,
  Stack,
  Table,
  Text,
  TextInput,
  Textarea,
} from '@mantine/core';
import { notifications } from '@mantine/notifications';
import { ApiError } from '../api/client';
import { ListPager, useClientPaging } from '../components/ListPager';
import { useMe } from '../api/me';
import {
  PROTECT_LABELS,
  SPACE_DESC_MAX,
  SPACE_NAME_MAX,
  protectLabel,
  useAdminKeywords,
  useAdminPost,
  useAdminPosts,
  useAdminSpace,
  useAdminSpaces,
  useAdminWikis,
  useDeleteKeyword,
  useDeleteSpace,
  useDeleteWikis,
  useOverview,
  useSpaceNames,
  useUpdateSpace,
  useUpdateWikiStatus,
  type AdminSpaceDetail,
  type PostFilter,
  type WikiFilter,
} from '../api/admin';
import type { UserOption } from '../api/spaceSettings';
import { PageHeader } from '../components/PageHeader';
import { Panel } from '../components/Panel';
import { QueryError } from '../components/QueryError';
import { SideNavLayout, type SideNavGroup } from '../components/SideNavLayout';
import {
  IconFileText,
  IconHome,
  IconLayoutGrid,
  IconMenu2,
  IconMessages,
  IconShieldLock,
  IconTags,
  IconUser,
  IconUsersGroup,
} from '../icons';
import { UserPicker } from '../components/UserPicker';

function errorMessage(error: unknown) {
  return error instanceof ApiError ? error.message : '다시 시도하세요.';
}

export const fail = (title: string) => (error: unknown) => notifications.show({ color: 'red', title, message: errorMessage(error) });
export const done = (message: string) => notifications.show({ color: 'teal', message });
export const day = (s: string | null) => (s ? s.slice(0, 10) : '');

const NAV_ICON = { size: 16, stroke: 1.7 } as const;

const adminMenu: SideNavGroup[] = [
  { label: '개요', items: [{ to: '/admin', label: '첫 화면', end: true, icon: <IconHome {...NAV_ICON} /> }] },
  {
    label: '콘텐츠',
    items: [
      { to: '/admin/spaces', label: '공간', icon: <IconLayoutGrid {...NAV_ICON} /> },
      { to: '/admin/wikis', label: '위키', icon: <IconFileText {...NAV_ICON} /> },
      { to: '/admin/keywords', label: '키워드', icon: <IconTags {...NAV_ICON} /> },
      { to: '/admin/posts', label: '게시판', icon: <IconMessages {...NAV_ICON} /> },
    ],
  },
  {
    label: '회원',
    items: [
      { to: '/admin/users', label: '회원', icon: <IconUser {...NAV_ICON} /> },
      { to: '/admin/groups', label: '그룹', icon: <IconUsersGroup {...NAV_ICON} /> },
    ],
  },
  {
    label: '시스템',
    items: [
      { to: '/admin/menus', label: '메뉴', icon: <IconMenu2 {...NAV_ICON} /> },
      { to: '/admin/access', label: '접근 제어', icon: <IconShieldLock {...NAV_ICON} /> },
    ],
  },
];

/** 지금 주소에 맞는 메뉴 이름(하위 주소도 그 메뉴). 첫 화면은 "관리자" */
function currentLabel(pathname: string) {
  for (const g of adminMenu) {
    for (const m of g.items) {
      if (m.end ? matchPath({ path: '/admin', end: true }, pathname) : matchPath({ path: m.to, end: false }, pathname)) {
        return m.end ? '관리자' : m.label;
      }
    }
  }
  return '관리자';
}

/** 관리자 화면의 왼쪽 메뉴와 머리 */
export function AdminLayout() {
  const me = useMe();
  const { pathname } = useLocation();
  if (me.isPending) return <Loader aria-label="불러오는 중" />;
  if (!me.data?.admin) {
    return (
      <Alert color="red" title="관리자만 볼 수 있습니다" role="alert">
        관리자 등급의 회원만 이 화면을 쓸 수 있습니다.
      </Alert>
    );
  }
  const label = currentLabel(pathname);
  return (
    <SideNavLayout label="관리자 메뉴" groups={adminMenu}>
      <Stack>
        <PageHeader title={label} crumbs={label === '관리자' ? undefined : [<Link key="a" to="/admin">관리자</Link>]} />
        <Outlet />
      </Stack>
    </SideNavLayout>
  );
}

/** 관리자 화면의 상자: 머리 띠(제목)와 본문 */
export function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <Panel title={title}>
      <Stack gap="sm">{children}</Stack>
    </Panel>
  );
}

export function Confirm({
  opened,
  title,
  message,
  busy,
  confirmLabel = '지우기',
  onConfirm,
  onClose,
}: {
  opened: boolean;
  title: string;
  message: string;
  busy?: boolean;
  /** 확인 버튼 글자(기본 "지우기") */
  confirmLabel?: string;
  onConfirm: () => void;
  onClose: () => void;
}) {
  return (
    <Modal opened={opened} onClose={onClose} title={title}>
      <Stack>
        <Text size="sm">{message}</Text>
        <Group justify="flex-end">
          <Button variant="default" onClick={onClose}>
            취소
          </Button>
          <Button color="red" loading={busy} onClick={onConfirm}>
            {confirmLabel}
          </Button>
        </Group>
      </Stack>
    </Modal>
  );
}

export function AdminHomePage() {
  const overview = useOverview();
  if (overview.isPending) return <Loader aria-label="불러오는 중" />;
  if (overview.isError) return <QueryError error={overview.error} onRetry={() => void overview.refetch()} />;
  const { counts, visits, recentSpaces, recentWikis } = overview.data;
  const stats = [
    { label: '방문 (전체 / 오늘)', value: `${visits.total} / ${visits.today}` },
    { label: '회원', value: counts.users },
    { label: '그룹', value: counts.groups },
    { label: '공간', value: counts.spaces },
    { label: '위키', value: counts.wikis },
    { label: '태그', value: counts.tags },
  ];
  return (
    <Stack>
      <SimpleGrid cols={{ base: 2, sm: 6 }} aria-label="전체 통계">
        {stats.map((s) => (
          <Paper key={s.label} withBorder p="sm" ta="center">
            <Text size="xs" c="dimmed">
              {s.label}
            </Text>
            <Text fw={700}>{s.value}</Text>
          </Paper>
        ))}
      </SimpleGrid>
      <Section title="최근 30일 개설된 공간">
        {recentSpaces.length === 0 ? (
          <Text c="dimmed">없습니다.</Text>
        ) : (
          <Table>
            <Table.Thead>
              <Table.Tr>
                <Table.Th>번호</Table.Th>
                <Table.Th>공간</Table.Th>
                <Table.Th>관리자</Table.Th>
                <Table.Th>개설일</Table.Th>
              </Table.Tr>
            </Table.Thead>
            <Table.Tbody>
              {recentSpaces.map((s) => (
                <Table.Tr key={s.spaceIdx}>
                  <Table.Td>{s.spaceIdx}</Table.Td>
                  <Table.Td>
                    <Anchor component={Link} to={`/spaces/${s.spaceIdx}`}>
                      {s.name}
                    </Anchor>
                  </Table.Td>
                  <Table.Td>{s.adminNick}</Table.Td>
                  <Table.Td>{day(s.createdAt)}</Table.Td>
                </Table.Tr>
              ))}
            </Table.Tbody>
          </Table>
        )}
      </Section>
      <Section title="최근 30일 개설된 위키">
        {recentWikis.length === 0 ? (
          <Text c="dimmed">없습니다.</Text>
        ) : (
          <Table>
            <Table.Thead>
              <Table.Tr>
                <Table.Th>제목</Table.Th>
                <Table.Th>작성자</Table.Th>
                <Table.Th>상태</Table.Th>
                <Table.Th>개설일</Table.Th>
              </Table.Tr>
            </Table.Thead>
            <Table.Tbody>
              {recentWikis.map((w) => (
                <Table.Tr key={w.wikiIdx}>
                  <Table.Td>
                    <Anchor component={Link} to={`/wikis/${w.wikiIdx}`}>
                      {w.title}
                    </Anchor>
                  </Table.Td>
                  <Table.Td>{w.authorNick}</Table.Td>
                  <Table.Td>{protectLabel(w.protect)}</Table.Td>
                  <Table.Td>{day(w.createdAt)}</Table.Td>
                </Table.Tr>
              ))}
            </Table.Tbody>
          </Table>
        )}
      </Section>
    </Stack>
  );
}

function SpaceEditor({ space, onClose }: { space: AdminSpaceDetail; onClose: () => void }) {
  const [name, setName] = useState(space.name);
  const [description, setDescription] = useState(space.description ?? '');
  const [exposed, setExposed] = useState(space.exposed === 'N' ? 'N' : 'Y');
  const [admin, setAdmin] = useState<UserOption[]>(
    space.adminIdx != null ? [{ userIdx: space.adminIdx, nick: space.adminNick ?? String(space.adminIdx), name: null }] : [],
  );
  const [confirm, setConfirm] = useState(false);
  const update = useUpdateSpace(space.spaceIdx);
  const remove = useDeleteSpace();

  const save = (e: FormEvent) => {
    e.preventDefault();
    update.mutate(
      { name: name.trim(), description, exposed, adminIdx: admin.length ? admin[admin.length - 1].userIdx : null },
      { onSuccess: () => done('저장했습니다.'), onError: fail('저장하지 못했습니다') },
    );
  };

  return (
    <Stack>
      <form aria-label="공간 정보 수정" onSubmit={save}>
        <Stack>
          <TextInput label="공간 이름" required maxLength={SPACE_NAME_MAX} value={name} onChange={(e) => setName(e.currentTarget.value)} />
          <Textarea label="설명" maxLength={SPACE_DESC_MAX} autosize minRows={2} value={description} onChange={(e) => setDescription(e.currentTarget.value)} />
          {/* 고른 회원 중 마지막 한 명이 관리자 */}
          <UserPicker label="공간 관리자" value={admin} onChange={(users) => setAdmin(users.slice(-1))} />
          <NativeSelect
            label="공간 목록에 보이기"
            data={[
              { value: 'Y', label: '보임' },
              { value: 'N', label: '숨김' },
            ]}
            value={exposed}
            onChange={(e) => setExposed(e.currentTarget.value)}
          />
          <Text size="sm" c="dimmed">
            조회 권한 {space.viewPrivacy} · 수정 권한 {space.editPrivacy} (권한은 공간 설정 화면에서 바꿉니다)
          </Text>
          <Group justify="space-between">
            <Button color="red" variant="light" onClick={() => setConfirm(true)}>
              공간 삭제
            </Button>
            <Button type="submit" loading={update.isPending} disabled={!name.trim() || admin.length === 0}>
              저장
            </Button>
          </Group>
        </Stack>
      </form>
      <Text fw={600} size="sm">
        이 공간의 위키 {space.wikis.length}개
      </Text>
      <Stack gap={2}>
        {space.wikis.map((w) => (
          <Group key={w.wikiIdx} gap="xs">
            <Anchor component={Link} to={`/wikis/${w.wikiIdx}`} size="sm">
              {w.title}
            </Anchor>
            <Text size="xs" c="dimmed">
              {w.authorNick} · {protectLabel(w.protect)}
            </Text>
          </Group>
        ))}
      </Stack>
      <Confirm
        opened={confirm}
        title="공간 삭제"
        message={`"${space.name}" 공간과 그 공간의 위키를 모두 지웁니다.`}
        busy={remove.isPending}
        onClose={() => setConfirm(false)}
        onConfirm={() =>
          remove.mutate(space.spaceIdx, {
            onSuccess: () => {
              done('공간을 지웠습니다.');
              onClose();
            },
            onError: fail('지우지 못했습니다'),
          })
        }
      />
    </Stack>
  );
}

export function AdminSpacesPage() {
  const [input, setInput] = useState('');
  const [q, setQ] = useState('');
  const [open, setOpen] = useState<number | null>(null);
  const spaces = useAdminSpaces(q);
  const paging = useClientPaging(spaces.data, q);
  const detail = useAdminSpace(open);

  return (
    <Section title="공간 관리">
      <form
        aria-label="공간 찾기"
        onSubmit={(e) => {
          e.preventDefault();
          setQ(input.trim());
        }}
      >
        <Group align="flex-end">
          <TextInput label="공간 이름" value={input} onChange={(e) => setInput(e.currentTarget.value)} />
          <Button type="submit">찾기</Button>
        </Group>
      </form>
      <Text size="sm" c="dimmed">
        {q ? `"${q}" 검색 결과` : '최근 30일 개설된 공간'}
      </Text>
      {spaces.isError ? (
        <QueryError error={spaces.error} onRetry={() => void spaces.refetch()} />
      ) : spaces.isPending ? (
        <Loader aria-label="불러오는 중" />
      ) : spaces.data.length === 0 ? (
        <Text c="dimmed">공간이 없습니다.</Text>
      ) : (
        <Table>
          <Table.Thead>
            <Table.Tr>
              <Table.Th>번호</Table.Th>
              <Table.Th>공간</Table.Th>
              <Table.Th>관리자</Table.Th>
              <Table.Th>목록에 보임</Table.Th>
              <Table.Th>개설일</Table.Th>
              <Table.Th />
            </Table.Tr>
          </Table.Thead>
          <Table.Tbody>
            {paging.pageItems.map((s) => (
              <Table.Tr key={s.spaceIdx}>
                <Table.Td>{s.spaceIdx}</Table.Td>
                <Table.Td>
                  <Anchor component={Link} to={`/spaces/${s.spaceIdx}`}>
                    {s.name}
                  </Anchor>
                </Table.Td>
                <Table.Td>{s.adminNick}</Table.Td>
                <Table.Td>{s.exposed === 'N' ? '숨김' : '보임'}</Table.Td>
                <Table.Td>{day(s.createdAt)}</Table.Td>
                <Table.Td>
                  <Button size="xs" variant="light" onClick={() => setOpen(s.spaceIdx)} aria-label={`${s.name} 관리`}>
                    관리
                  </Button>
                </Table.Td>
              </Table.Tr>
            ))}
          </Table.Tbody>
        </Table>
      )}
      <ListPager {...paging.pager} label="공간 페이지" />
      <Modal opened={open != null} onClose={() => setOpen(null)} title="공간 정보" size="lg">
        {detail.isError ? (
          <QueryError error={detail.error} />
        ) : detail.data && detail.data.spaceIdx === open ? (
          <SpaceEditor key={open} space={detail.data} onClose={() => setOpen(null)} />
        ) : (
          <Loader aria-label="불러오는 중" />
        )}
      </Modal>
    </Section>
  );
}

const protectOptions = [{ value: '', label: '전체' }, ...Object.entries(PROTECT_LABELS).map(([value, label]) => ({ value, label }))];

export function AdminWikisPage() {
  const [form, setForm] = useState<WikiFilter>({});
  const [filter, setFilter] = useState<WikiFilter>({});
  const [checked, setChecked] = useState<number[]>([]);
  const [confirm, setConfirm] = useState(false);
  const wikis = useAdminWikis(filter);
  const wikiPaging = useClientPaging(wikis.data, filter);
  const status = useUpdateWikiStatus();
  const remove = useDeleteWikis();
  const field = (key: keyof WikiFilter) => ({
    value: form[key] ?? '',
    onChange: (e: { currentTarget: { value: string } }) => setForm({ ...form, [key]: e.currentTarget.value }),
  });
  const deletedView = filter.deleted === 'true';
  const searching = Object.entries(filter).some(([k, v]) => k !== 'deleted' && v && v.trim() !== '');

  return (
    <Section title="위키 관리">
      <form
        aria-label="위키 찾기"
        onSubmit={(e) => {
          e.preventDefault();
          setChecked([]);
          setFilter({ ...form });
        }}
      >
        <Group align="flex-end">
          <TextInput label="작성자" {...field('author')} />
          <TextInput label="제목" {...field('title')} />
          <TextInput label="내용" {...field('text')} />
          <TextInput label="공간 이름" {...field('space')} />
          <NativeSelect label="상태" data={protectOptions} {...field('protect')} />
          {/* 43(R-051): 지운 문서는 행이 남고 삭제 플래그·지운 사람·시각이 적힌다 */}
          <Checkbox
            label="삭제된 위키"
            checked={form.deleted === 'true'}
            onChange={(e) => setForm({ ...form, deleted: e.currentTarget.checked ? 'true' : undefined })}
          />
          <Button type="submit">찾기</Button>
        </Group>
      </form>
      <Group justify="space-between">
        <Text size="sm" c="dimmed">
          {deletedView ? '삭제된 위키(최근에 지운 것부터, 200건까지)' : searching ? '검색 결과(200건까지)' : '최근 30일 개설된 위키'}
        </Text>
        {!deletedView && (
          <Button color="red" variant="light" disabled={checked.length === 0} onClick={() => setConfirm(true)}>
            선택 위키 삭제
          </Button>
        )}
      </Group>
      {wikis.isError ? (
        <QueryError error={wikis.error} onRetry={() => void wikis.refetch()} />
      ) : wikis.isPending ? (
        <Loader aria-label="불러오는 중" />
      ) : wikis.data.length === 0 ? (
        <Text c="dimmed">위키가 없습니다.</Text>
      ) : deletedView ? (
        <Table aria-label="삭제된 위키">
          <Table.Thead>
            <Table.Tr>
              <Table.Th>번호</Table.Th>
              <Table.Th>제목</Table.Th>
              <Table.Th>공간</Table.Th>
              <Table.Th>작성자</Table.Th>
              <Table.Th>지운 사람</Table.Th>
              <Table.Th>지운 시각</Table.Th>
            </Table.Tr>
          </Table.Thead>
          <Table.Tbody>
            {wikiPaging.pageItems.map((w) => (
              <Table.Tr key={w.wikiIdx}>
                <Table.Td>{w.wikiIdx}</Table.Td>
                <Table.Td>{w.title}</Table.Td>
                <Table.Td>{w.spaceName}</Table.Td>
                <Table.Td>{w.authorNick}</Table.Td>
                <Table.Td>{w.deletedByNick}</Table.Td>
                <Table.Td>{w.deletedAt}</Table.Td>
              </Table.Tr>
            ))}
          </Table.Tbody>
        </Table>
      ) : (
        <Table>
          <Table.Thead>
            <Table.Tr>
              <Table.Th />
              <Table.Th>번호</Table.Th>
              <Table.Th>제목</Table.Th>
              <Table.Th>공간</Table.Th>
              <Table.Th>작성자</Table.Th>
              <Table.Th>상태</Table.Th>
              <Table.Th>조회</Table.Th>
              <Table.Th>개설일</Table.Th>
            </Table.Tr>
          </Table.Thead>
          <Table.Tbody>
            {wikiPaging.pageItems.map((w) => (
              <Table.Tr key={w.wikiIdx}>
                <Table.Td>
                  <Checkbox
                    aria-label={`${w.title} 고르기`}
                    checked={checked.includes(w.wikiIdx)}
                    onChange={(e) =>
                      setChecked(e.currentTarget.checked ? [...checked, w.wikiIdx] : checked.filter((i) => i !== w.wikiIdx))
                    }
                  />
                </Table.Td>
                <Table.Td>{w.wikiIdx}</Table.Td>
                <Table.Td>
                  <Anchor component={Link} to={`/wikis/${w.wikiIdx}`}>
                    {w.title}
                  </Anchor>
                </Table.Td>
                <Table.Td>{w.spaceName}</Table.Td>
                <Table.Td>{w.authorNick}</Table.Td>
                <Table.Td>
                  <NativeSelect
                    size="xs"
                    aria-label={`${w.title} 상태`}
                    data={protectOptions.slice(1)}
                    value={w.protect ?? '0'}
                    onChange={(e) =>
                      status.mutate(
                        { wikiIdx: w.wikiIdx, status: e.currentTarget.value },
                        { onSuccess: () => done('상태를 바꿨습니다.'), onError: fail('바꾸지 못했습니다') },
                      )
                    }
                  />
                </Table.Td>
                <Table.Td>{w.viewCount ?? 0}</Table.Td>
                <Table.Td>{day(w.createdAt)}</Table.Td>
              </Table.Tr>
            ))}
          </Table.Tbody>
        </Table>
      )}
      <ListPager {...wikiPaging.pager} label="위키 페이지" />
      <Confirm
        opened={confirm}
        title="위키 삭제"
        message={`고른 위키 ${checked.length}개를 관리자 삭제합니다.`}
        busy={remove.isPending}
        onClose={() => setConfirm(false)}
        onConfirm={() =>
          remove.mutate(checked, {
            onSuccess: () => {
              done('지웠습니다.');
              setChecked([]);
              setConfirm(false);
            },
            onError: fail('지우지 못했습니다'),
          })
        }
      />
    </Section>
  );
}

export function AdminKeywordsPage() {
  const keywords = useAdminKeywords();
  const remove = useDeleteKeyword();
  const [target, setTarget] = useState<{ tagIdx: number; tag: string } | null>(null);
  if (keywords.isPending) return <Loader aria-label="불러오는 중" />;
  if (keywords.isError) return <QueryError error={keywords.error} onRetry={() => void keywords.refetch()} />;
  const items = keywords.data.pages.flatMap((p) => p.items);
  return (
    <Section title="키워드 관리">
      {items.length === 0 ? (
        <Text c="dimmed">키워드가 없습니다.</Text>
      ) : (
        <Table>
          <Table.Thead>
            <Table.Tr>
              <Table.Th>키워드</Table.Th>
              <Table.Th>위키</Table.Th>
              <Table.Th>리비전</Table.Th>
              <Table.Th>등록일</Table.Th>
              <Table.Th />
            </Table.Tr>
          </Table.Thead>
          <Table.Tbody>
            {items.map((k) => (
              <Table.Tr key={k.tagIdx}>
                <Table.Td>
                  <Badge variant="light">{k.tag}</Badge>
                </Table.Td>
                <Table.Td>
                  <Anchor component={Link} to={`/wikis/${k.wikiIdx}`}>
                    {k.wikiTitle}
                  </Anchor>
                </Table.Td>
                <Table.Td>{k.revision}</Table.Td>
                <Table.Td>{day(k.createdAt)}</Table.Td>
                <Table.Td>
                  <Button size="xs" color="red" variant="light" aria-label={`${k.tag} 삭제`} onClick={() => setTarget(k)}>
                    삭제
                  </Button>
                </Table.Td>
              </Table.Tr>
            ))}
          </Table.Tbody>
        </Table>
      )}
      {keywords.hasNextPage && (
        <Button variant="default" loading={keywords.isFetchingNextPage} onClick={() => void keywords.fetchNextPage()}>
          더 보기
        </Button>
      )}
      <Confirm
        opened={target != null}
        title="키워드 삭제"
        message={`키워드 "${target?.tag ?? ''}"를 지웁니다.`}
        busy={remove.isPending}
        onClose={() => setTarget(null)}
        onConfirm={() =>
          target &&
          remove.mutate(target.tagIdx, {
            onSuccess: () => {
              done('지웠습니다.');
              setTarget(null);
            },
            onError: fail('지우지 못했습니다'),
          })
        }
      />
    </Section>
  );
}

export function AdminPostsPage() {
  const [form, setForm] = useState<PostFilter>({});
  const [filter, setFilter] = useState<PostFilter>({});
  const [open, setOpen] = useState<number | null>(null);
  const names = useSpaceNames();
  const posts = useAdminPosts(filter);
  const postPaging = useClientPaging(posts.data, filter);
  const post = useAdminPost(open);
  const field = (key: keyof PostFilter) => ({
    value: form[key] ?? '',
    onChange: (e: { currentTarget: { value: string } }) => setForm({ ...form, [key]: e.currentTarget.value }),
  });
  const spaceOptions = [{ value: '', label: '모든 공간' }, ...(names.data ?? []).map((s) => ({ value: String(s.spaceIdx), label: s.name }))];

  return (
    <Section title="게시판 관리">
      <form
        aria-label="게시글 찾기"
        onSubmit={(e) => {
          e.preventDefault();
          setFilter({ ...form });
        }}
      >
        <Group align="flex-end">
          <NativeSelect label="공간" data={spaceOptions} {...field('spaceIdx')} />
          <TextInput label="작성자" {...field('author')} />
          <TextInput label="제목" {...field('title')} />
          <TextInput label="내용" {...field('text')} />
          <Button type="submit">찾기</Button>
        </Group>
      </form>
      {posts.isError ? (
        <QueryError error={posts.error} onRetry={() => void posts.refetch()} />
      ) : posts.isPending ? (
        <Loader aria-label="불러오는 중" />
      ) : posts.data.length === 0 ? (
        <Text c="dimmed">글이 없습니다.</Text>
      ) : (
        <Table>
          <Table.Thead>
            <Table.Tr>
              <Table.Th>번호</Table.Th>
              <Table.Th>공간</Table.Th>
              <Table.Th>제목</Table.Th>
              <Table.Th>작성자</Table.Th>
              <Table.Th>조회</Table.Th>
              <Table.Th>댓글</Table.Th>
              <Table.Th>작성일</Table.Th>
            </Table.Tr>
          </Table.Thead>
          <Table.Tbody>
            {postPaging.pageItems.map((p) => (
              <Table.Tr key={p.postIdx}>
                <Table.Td>{p.postIdx}</Table.Td>
                <Table.Td>{p.spaceName}</Table.Td>
                <Table.Td>
                  <Anchor component="button" type="button" onClick={() => setOpen(p.postIdx)}>
                    {p.title}
                  </Anchor>
                </Table.Td>
                <Table.Td>{p.authorName}</Table.Td>
                <Table.Td>{p.views ?? 0}</Table.Td>
                <Table.Td>{p.comments}</Table.Td>
                <Table.Td>{day(p.createdAt)}</Table.Td>
              </Table.Tr>
            ))}
          </Table.Tbody>
        </Table>
      )}
      <ListPager {...postPaging.pager} label="게시글 페이지" />
      <Modal opened={open != null} onClose={() => setOpen(null)} title={post.data?.title ?? '게시글'} size="lg">
        {post.isError ? (
          <QueryError error={post.error} />
        ) : post.data && post.data.postIdx === open ? (
          <Stack>
            {/* 본문은 글자로(38과 같다) */}
            <Text style={{ whiteSpace: 'pre-wrap' }} data-testid="admin-post-text">
              {post.data.text}
            </Text>
            {posts.data && (
              <Anchor component={Link} to={`/spaces/${posts.data.find((x) => x.postIdx === open)?.spaceIdx}/board/${open}`} size="sm">
                게시판에서 보기
              </Anchor>
            )}
          </Stack>
        ) : (
          <Loader aria-label="불러오는 중" />
        )}
      </Modal>
    </Section>
  );
}
