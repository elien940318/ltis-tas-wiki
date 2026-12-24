import { useEffect, useRef, useState, type FormEvent, type ReactNode } from 'react';
import { Link } from 'react-router';
import { IconFileText, IconKey, IconLayoutGrid, IconStar, IconUserCircle, IconUsers, IconUsersGroup } from '../icons';
import {
  Alert,
  Anchor,
  Badge,
  Button,
  Checkbox,
  FileButton,
  Group,
  Image,
  Loader,
  Modal,
  NativeSelect,
  Paper,
  PasswordInput,
  Stack,
  Table,
  Text,
  TextInput,
  Title,
} from '@mantine/core';
import { notifications } from '@mantine/notifications';
import { ApiError, navigation } from '../api/client';
import { DEFAULT_PROFILE_IMAGE, useMe } from '../api/me';
import {
  type Friend,
  type MyGroup,
  type MyJoin,
  NAME_MAX,
  NICK_MAX,
  SITE_MAX,
  changePassword,
  leave,
  useDecideJoin,
  useDeletePhoto,
  useFriendActions,
  useFriends,
  useMyGroupMemberActions,
  useMyGroupMembers,
  useMyGroups,
  useMyJoins,
  useProfile,
  useSaveProfile,
  useUploadPhoto,
} from '../api/myinfo';
import type { UserOption } from '../api/spaceSettings';
import { FormSection } from '../components/FormSection';
import { PageHeader } from '../components/PageHeader';
import { QueryError } from '../components/QueryError';
import { SideNavLayout, type SideNavItem } from '../components/SideNavLayout';
import { UserPicker } from '../components/UserPicker';

// 내 정보 (40-my-info-screens, R-019 9-3. 전에는 JSP /user/profile·/user/password·/user/myspace·/user/connection).
// 회원 번호는 보내지 않는다(서버가 세션으로). 값은 모두 글자로 출력한다(R-025).
// 101(R-101 D안): 하위 메뉴는 왼쪽 세로 메뉴(지금 화면은 굵게·파란 막대).
// 내 그룹(82, R-083)은 등급 3 이상에게 메뉴를 보이고, 자기가 그룹 관리자인 그룹의 회원만 넣고 뺀다(서버가 다시 검사).

function errorMessage(error: unknown) {
  return error instanceof ApiError ? error.message : '다시 시도하세요.';
}

const fail = (title: string) => (error: unknown) => notifications.show({ color: 'red', title, message: errorMessage(error) });

const NAV_ICON = { size: 16, stroke: 1.7 } as const;

/** 내 정보 화면들의 왼쪽 메뉴와 머리. 비밀번호 강제 변경 중에는 메뉴를 숨긴다(다른 화면은 서버가 막는다) */
export function MyInfoLayout({ title, children }: { title: string; children: ReactNode }) {
  const me = useMe();
  const items: SideNavItem[] = [
    { to: '/my/profile', label: '프로필', icon: <IconUserCircle {...NAV_ICON} /> },
    { to: '/my/password', label: '비밀번호', icon: <IconKey {...NAV_ICON} /> },
    { to: '/my/spaces', label: '공간 가입·초대', icon: <IconLayoutGrid {...NAV_ICON} /> },
    { to: '/my/friends', label: '내 인맥', icon: <IconUsers {...NAV_ICON} /> },
    { to: '/my/wikis', label: '내 위키', icon: <IconFileText {...NAV_ICON} /> },
    { to: '/favorites', label: '즐겨찾기', icon: <IconStar {...NAV_ICON} /> },
  ];
  // 그룹 관리자 후보(등급 3 이상)에게만. 관리하는 그룹이 없으면 화면이 안내한다
  if ((me.data?.grade ?? 0) >= 3) items.splice(4, 0, { to: '/my/groups', label: '내 그룹', icon: <IconUsersGroup {...NAV_ICON} /> });
  const body = (
    <Stack>
      <PageHeader title={title} />
      {children}
    </Stack>
  );
  if (me.data?.passwordChangeRequired) return body;
  return (
    <SideNavLayout label="내 정보 메뉴" groups={[{ label: '내 정보', items }]}>
      {body}
    </SideNavLayout>
  );
}

export function MyProfilePage() {
  const profile = useProfile();
  return (
    <MyInfoLayout title="프로필">
      {profile.isPending && <Loader aria-label="불러오는 중" />}
      {profile.isError && <QueryError error={profile.error} onRetry={() => void profile.refetch()} />}
      {profile.isSuccess && (
        <>
          {/* 101(R-101): 한 상자 안의 구획(사진·회원 정보), 탈퇴는 빨간 테두리 상자 */}
          <Paper withBorder px="lg" py={4}>
            <PhotoField photoUrl={profile.data.photoUrl} />
            <ProfileForm key={`${profile.data.nick}/${profile.data.name}/${profile.data.site}`} initial={profile.data} userId={profile.data.userId} />
          </Paper>
          <LeaveSection />
        </>
      )}
    </MyInfoLayout>
  );
}

function PhotoField({ photoUrl }: { photoUrl: string | null }) {
  const upload = useUploadPhoto();
  const remove = useDeletePhoto();
  const [src, setSrc] = useState(photoUrl ?? DEFAULT_PROFILE_IMAGE);
  const reset = useRef<() => void>(null);
  useEffect(() => setSrc(photoUrl ?? DEFAULT_PROFILE_IMAGE), [photoUrl]);
  return (
    <FormSection title="사진" description="png·jpg·gif, 2MB까지">
      <Group align="center" gap="lg">
        <Image src={src} onError={() => setSrc(DEFAULT_PROFILE_IMAGE)} alt="프로필 사진" w={72} h={72} radius="xl" fit="cover" />
        <Stack gap={6}>
          <Group gap="xs">
            <FileButton
              resetRef={reset}
              accept="image/png,image/jpeg,image/gif"
              onChange={(file) => {
                if (!file) return;
                upload.mutate(file, {
                  onSuccess: () => notifications.show({ color: 'teal', message: '사진을 바꿨습니다.' }),
                  onError: fail('올리지 못했습니다'),
                  onSettled: () => reset.current?.(),
                });
              }}
            >
              {(props) => (
                <Button {...props} size="xs" loading={upload.isPending}>
                  사진 올리기
                </Button>
              )}
            </FileButton>
            {photoUrl && (
              <Button
                size="xs"
                variant="default"
                loading={remove.isPending}
                onClick={() =>
                  remove.mutate(undefined, {
                    onSuccess: () => notifications.show({ color: 'teal', message: '기본 그림으로 바꿨습니다.' }),
                    onError: fail('바꾸지 못했습니다'),
                  })
                }
              >
                기본 그림으로
              </Button>
            )}
          </Group>
        </Stack>
      </Group>
    </FormSection>
  );
}

function ProfileForm({ initial, userId }: { initial: { name: string; nick: string; site: string }; userId: string }) {
  const save = useSaveProfile();
  const [name, setName] = useState(initial.name ?? '');
  const [nick, setNick] = useState(initial.nick ?? '');
  const [site, setSite] = useState(initial.site ?? '');
  const ready = name.trim().length > 0 && nick.trim().length > 0;
  return (
    <FormSection title="회원 정보" description="닉네임은 글·댓글에 보입니다. 아이디는 바꿀 수 없습니다.">
    <form aria-label="회원 정보"
      onSubmit={(e: FormEvent) => {
        e.preventDefault();
        if (!ready) return;
        save.mutate(
          { name, nick, site },
          { onSuccess: () => notifications.show({ color: 'teal', message: '저장했습니다.' }), onError: fail('저장하지 못했습니다') },
        );
      }}
    >
      <Stack>
        <TextInput label="아이디" value={userId} readOnly />
        <TextInput label="이름" required maxLength={NAME_MAX} value={name} onChange={(e) => setName(e.currentTarget.value)} />
        <TextInput label="닉네임" required maxLength={NICK_MAX} value={nick} onChange={(e) => setNick(e.currentTarget.value)} />
        <TextInput label="사이트" maxLength={SITE_MAX} value={site} onChange={(e) => setSite(e.currentTarget.value)} />
        <Group justify="flex-end">
          <Button type="submit" loading={save.isPending} disabled={!ready}>
            저장
          </Button>
        </Group>
      </Stack>
    </form>
    </FormSection>
  );
}

function LeaveSection() {
  const [open, setOpen] = useState(false);
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const submit = async () => {
    setBusy(true);
    try {
      const r = await leave(password);
      notifications.show({ message: r.message });
      navigation.assign('/');
    } catch (error) {
      fail('탈퇴하지 못했습니다')(error);
      setBusy(false);
    }
  };
  return (
    <Paper withBorder p="md" component="section" aria-label="회원 탈퇴" style={{ borderColor: 'var(--mantine-color-red-outline)' }}>
      <Group justify="space-between" wrap="nowrap">
        <div>
          <Text fw={700} size="sm" c="red">
            회원 탈퇴
          </Text>
          <Text size="sm" c="dimmed">
            탈퇴하면 이름·닉네임·사진이 지워지고 다시 로그인할 수 없습니다.
          </Text>
        </div>
        <Button color="red" variant="outline" size="xs" onClick={() => setOpen(true)}>
          회원 탈퇴
        </Button>
      </Group>
      <Modal opened={open} onClose={() => setOpen(false)} title="회원 탈퇴">
        <Stack>
          <PasswordInput label="비밀번호 확인" value={password} onChange={(e) => setPassword(e.currentTarget.value)} />
          <Group justify="flex-end">
            <Button variant="default" onClick={() => setOpen(false)}>
              취소
            </Button>
            <Button color="red" loading={busy} disabled={password.length === 0} onClick={() => void submit()}>
              탈퇴
            </Button>
          </Group>
        </Stack>
      </Modal>
    </Paper>
  );
}

export function MyPasswordPage() {
  const me = useMe();
  const [current, setCurrent] = useState('');
  const [next, setNext] = useState('');
  const [check, setCheck] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const required = me.data?.passwordChangeRequired === true;
  const mismatch = check.length > 0 && next !== check;

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (mismatch) return;
    setBusy(true);
    setError(null);
    try {
      await changePassword(current, next);
      notifications.show({ color: 'teal', message: '비밀번호를 바꿨습니다.' });
      if (required) {
        navigation.assign('/app/dashboard'); // 막혀 있던 화면을 새로 연다
        return;
      }
      setCurrent('');
      setNext('');
      setCheck('');
    } catch (err) {
      setError(errorMessage(err));
    }
    setBusy(false);
  };

  return (
    <MyInfoLayout title="비밀번호 변경">
      {required && (
        <Alert color="yellow" title="비밀번호를 바꿔야 합니다" role="alert">
          관리자가 비밀번호를 초기화했습니다. 새 비밀번호로 바꾼 뒤 다른 화면을 쓸 수 있습니다.
        </Alert>
      )}
      <Paper withBorder p="md" component="form" aria-label="비밀번호 변경" onSubmit={(e: FormEvent) => void submit(e)}>
        <Stack>
          {error && (
            <Alert color="red" role="alert">
              {error}
            </Alert>
          )}
          <PasswordInput label="현재 비밀번호" required value={current} onChange={(e) => setCurrent(e.currentTarget.value)} />
          <PasswordInput label="새 비밀번호" description="6자 이상" required value={next} onChange={(e) => setNext(e.currentTarget.value)} />
          <PasswordInput
            label="새 비밀번호 확인"
            required
            value={check}
            error={mismatch ? '새 비밀번호와 다릅니다.' : undefined}
            onChange={(e) => setCheck(e.currentTarget.value)}
          />
          <Group justify="flex-end">
            <Button type="submit" loading={busy} disabled={!current || !next || !check || mismatch}>
              변경
            </Button>
          </Group>
        </Stack>
      </Paper>
    </MyInfoLayout>
  );
}

const statusLabel: Record<MyJoin['status'], string> = {
  REQUEST: '대기 중',
  APPROVE: '승인됨',
  REJECT: '거절됨',
  CANCEL: '취소함',
  REAPPLICATION: '다시 신청',
};

export function MySpacesPage() {
  const joins = useMyJoins();
  const decide = useDecideJoin();
  const act = (join: MyJoin, status: 'CANCEL' | 'APPROVE' | 'REJECT', done: string) =>
    decide.mutate({ join, status }, { onSuccess: () => notifications.show({ color: 'teal', message: done }), onError: fail('처리하지 못했습니다') });

  const row = (j: MyJoin, actions: ReactNode) => (
    <Table.Tr key={j.joinIdx}>
      <Table.Td>
        {j.status === 'APPROVE' ? (
          <Anchor component={Link} to={`/spaces/${j.spaceIdx}`}>
            {j.spaceName}
          </Anchor>
        ) : (
          j.spaceName
        )}
      </Table.Td>
      {j.inviterNick !== undefined && <Table.Td>{j.inviterNick ?? '알 수 없음'}</Table.Td>}
      <Table.Td>{j.createdAt?.slice(0, 10)}</Table.Td>
      <Table.Td>
        <Badge variant="light" color={j.status === 'REQUEST' ? 'blue' : 'gray'}>
          {statusLabel[j.status] ?? j.status}
        </Badge>
      </Table.Td>
      <Table.Td>{j.status === 'REQUEST' && actions}</Table.Td>
    </Table.Tr>
  );

  return (
    <MyInfoLayout title="공간 가입 신청·초대">
      {joins.isPending && <Loader aria-label="불러오는 중" />}
      {joins.isError && <QueryError error={joins.error} onRetry={() => void joins.refetch()} />}
      {joins.isSuccess && (
        <>
          <Paper withBorder p="md" component="section" aria-label="받은 초대">
            <Title order={3} size="h4" mb="sm">
              받은 초대
            </Title>
            {joins.data.invites.length === 0 ? (
              <Text size="sm" c="dimmed">
                받은 초대가 없습니다.
              </Text>
            ) : (
              <Table>
                <Table.Thead>
                  <Table.Tr>
                    <Table.Th>공간</Table.Th>
                    <Table.Th>초대한 사람</Table.Th>
                    <Table.Th>날짜</Table.Th>
                    <Table.Th>상태</Table.Th>
                    <Table.Th />
                  </Table.Tr>
                </Table.Thead>
                <Table.Tbody>
                  {joins.data.invites.map((j) =>
                    row(
                      j,
                      <Group gap={4}>
                        <Button size="compact-xs" aria-label={`${j.spaceName} 초대 수락`} onClick={() => act(j, 'APPROVE', '초대를 수락했습니다.')}>
                          수락
                        </Button>
                        <Button size="compact-xs" variant="default" aria-label={`${j.spaceName} 초대 거절`} onClick={() => act(j, 'REJECT', '초대를 거절했습니다.')}>
                          거절
                        </Button>
                      </Group>,
                    ),
                  )}
                </Table.Tbody>
              </Table>
            )}
          </Paper>
          <Paper withBorder p="md" component="section" aria-label="내 가입 신청">
            <Title order={3} size="h4" mb="sm">
              내 가입 신청
            </Title>
            {joins.data.requests.length === 0 ? (
              <Text size="sm" c="dimmed">
                가입 신청 내역이 없습니다.
              </Text>
            ) : (
              <Table>
                <Table.Thead>
                  <Table.Tr>
                    <Table.Th>공간</Table.Th>
                    <Table.Th>날짜</Table.Th>
                    <Table.Th>상태</Table.Th>
                    <Table.Th />
                  </Table.Tr>
                </Table.Thead>
                <Table.Tbody>
                  {joins.data.requests.map((j) =>
                    row(
                      j,
                      <Button size="compact-xs" variant="default" aria-label={`${j.spaceName} 신청 취소`} onClick={() => act(j, 'CANCEL', '가입 신청을 취소했습니다.')}>
                        신청 취소
                      </Button>,
                    ),
                  )}
                </Table.Tbody>
              </Table>
            )}
          </Paper>
        </>
      )}
    </MyInfoLayout>
  );
}

export function MyFriendsPage() {
  const friends = useFriends();
  const { add, remove } = useFriendActions();
  const me = useMe();
  const [picked, setPicked] = useState<UserOption[]>([]);
  const [adding, setAdding] = useState(false);

  const addOne = (userIdx: number) =>
    add.mutate(userIdx, { onSuccess: (r) => notifications.show({ message: r.message }), onError: fail('추가하지 못했습니다') });

  const addPicked = async () => {
    setAdding(true);
    for (const u of picked) {
      try {
        await add.mutateAsync(u.userIdx);
      } catch (error) {
        fail(`${u.nick}을(를) 추가하지 못했습니다`)(error);
      }
    }
    setPicked([]);
    setAdding(false);
    notifications.show({ color: 'teal', message: '인맥을 추가했습니다.' });
  };

  const name = (f: Friend) => (f.nick ? f.nick : '탈퇴한 회원');

  return (
    <MyInfoLayout title="내 인맥">
      <Paper withBorder p="md" component="section" aria-label="인맥 찾아 추가">
        <Stack gap="xs">
          <UserPicker label="회원 찾기" value={picked} onChange={setPicked} exclude={me.data ? [me.data.userIdx] : []} />
          <Group justify="flex-end">
            <Button size="xs" disabled={picked.length === 0} loading={adding} onClick={() => void addPicked()}>
              인맥 추가
            </Button>
          </Group>
        </Stack>
      </Paper>
      {friends.isPending && <Loader aria-label="불러오는 중" />}
      {friends.isError && <QueryError error={friends.error} onRetry={() => void friends.refetch()} />}
      {friends.isSuccess && (
        <>
          <Paper withBorder p="md" component="section" aria-label="내가 추가한 인맥">
            <Title order={3} size="h4" mb="sm">
              내가 추가한 인맥 {friends.data.mine.length}
            </Title>
            {friends.data.mine.length === 0 && (
              <Text size="sm" c="dimmed">
                추가한 인맥이 없습니다.
              </Text>
            )}
            <Stack gap={4}>
              {friends.data.mine.map((f) => (
                <Group key={f.userIdx} justify="space-between">
                  <Text size="sm">{name(f)}</Text>
                  <Group gap={6}>
                    <Text size="xs" c="dimmed">
                      {f.addedAt?.slice(0, 10)}
                    </Text>
                    <Button
                      size="compact-xs"
                      variant="subtle"
                      color="red"
                      aria-label={`${name(f)} 인맥 삭제`}
                      onClick={() => remove.mutate(f.userIdx, { onError: fail('지우지 못했습니다') })}
                    >
                      삭제
                    </Button>
                  </Group>
                </Group>
              ))}
            </Stack>
          </Paper>
          <Paper withBorder p="md" component="section" aria-label="나를 추가한 인맥">
            <Title order={3} size="h4" mb="sm">
              나를 추가한 인맥 {friends.data.toMe.length}
            </Title>
            {friends.data.toMe.length === 0 && (
              <Text size="sm" c="dimmed">
                나를 추가한 인맥이 없습니다.
              </Text>
            )}
            <Stack gap={4}>
              {friends.data.toMe.map((f) => (
                <Group key={f.userIdx} justify="space-between">
                  <Text size="sm">{name(f)}</Text>
                  <Group gap={6}>
                    <Text size="xs" c="dimmed">
                      {f.addedAt?.slice(0, 10)}
                    </Text>
                    {f.mutual ? (
                      <Badge size="xs" variant="light">
                        서로 인맥
                      </Badge>
                    ) : (
                      <Button size="compact-xs" variant="subtle" aria-label={`${name(f)} 인맥 추가`} onClick={() => addOne(f.userIdx)}>
                        나도 추가
                      </Button>
                    )}
                  </Group>
                </Group>
              ))}
            </Stack>
          </Paper>
        </>
      )}
    </MyInfoLayout>
  );
}

// ---- 내 그룹 (82, R-083) ----

export function MyGroupsPage() {
  const groups = useMyGroups();
  const [selected, setSelected] = useState<number | null>(null);
  const list = groups.data ?? [];
  const current = list.find((g) => g.groupIdx === selected) ?? list[0] ?? null;

  return (
    <MyInfoLayout title="내 그룹">
      <Text size="sm" c="dimmed">
        내가 그룹 관리자인 그룹의 회원을 넣고 뺍니다. 그룹에 넣으면 그 그룹이 권한을 가진 공간을 바로 보거나 고칠 수 있고, 빼면 바로
        못 합니다. 그룹 만들기·지우기와 그룹 관리자 바꾸기는 관리자에게 요청하세요.
      </Text>
      {groups.isPending ? (
        <Loader aria-label="불러오는 중" />
      ) : groups.isError ? (
        <QueryError error={groups.error} onRetry={() => void groups.refetch()} />
      ) : current === null ? (
        <Text c="dimmed">관리하는 그룹이 없습니다.</Text>
      ) : (
        <>
          {list.length > 1 && (
            <NativeSelect
              label="그룹"
              data={list.map((g) => ({ value: String(g.groupIdx), label: `${g.name} (${g.memberCount}명)` }))}
              value={String(current.groupIdx)}
              onChange={(e) => setSelected(Number(e.currentTarget.value))}
              maw={400}
            />
          )}
          <MyGroupPanel key={current.groupIdx} group={current} />
        </>
      )}
    </MyInfoLayout>
  );
}

function MyGroupPanel({ group }: { group: MyGroup }) {
  const members = useMyGroupMembers(group.groupIdx);
  const { add, remove } = useMyGroupMemberActions(group.groupIdx);
  const [picked, setPicked] = useState<UserOption[]>([]);
  const [checked, setChecked] = useState<number[]>([]);
  const toggle = (idx: number) => setChecked(checked.includes(idx) ? checked.filter((i) => i !== idx) : [...checked, idx]);

  return (
    <Paper withBorder p="md" component="section" aria-label={`${group.name} 그룹`}>
      <Stack gap="sm">
        <div>
          <Title order={3}>{group.name}</Title>
          {group.info && (
            <Text size="sm" c="dimmed" style={{ whiteSpace: 'pre-wrap' }}>
              {group.info}
            </Text>
          )}
        </div>
        {members.isPending ? (
          <Loader aria-label="회원을 불러오는 중" />
        ) : members.isError ? (
          <QueryError error={members.error} onRetry={() => void members.refetch()} />
        ) : (
          <>
            <UserPicker label="회원 찾기" value={picked} onChange={setPicked} exclude={members.data.map((m) => m.userIdx)} />
            <Group justify="flex-end">
              <Button
                disabled={picked.length === 0}
                loading={add.isPending}
                onClick={() =>
                  add.mutate(
                    picked.map((u) => u.userIdx),
                    {
                      onSuccess: (data) => {
                        notifications.show({ color: 'teal', message: `${data.added}명을 넣었습니다.` });
                        setPicked([]);
                      },
                      onError: fail('넣지 못했습니다'),
                    },
                  )
                }
              >
                고른 회원 넣기
              </Button>
            </Group>
            <Table aria-label={`${group.name} 회원 목록`}>
              <Table.Thead>
                <Table.Tr>
                  <Table.Th w={40} />
                  <Table.Th>닉네임</Table.Th>
                  <Table.Th>이름</Table.Th>
                  <Table.Th>넣은 날</Table.Th>
                </Table.Tr>
              </Table.Thead>
              <Table.Tbody>
                {members.data.map((m) => (
                  <Table.Tr key={m.userIdx}>
                    <Table.Td>
                      {!m.manager && (
                        <Checkbox aria-label={`${m.nick} 고르기`} checked={checked.includes(m.userIdx)} onChange={() => toggle(m.userIdx)} />
                      )}
                    </Table.Td>
                    <Table.Td>
                      {m.nick}{' '}
                      {m.manager && (
                        <Badge size="xs" variant="light">
                          그룹 관리자
                        </Badge>
                      )}
                    </Table.Td>
                    <Table.Td>{m.name ?? ''}</Table.Td>
                    <Table.Td>{m.addedAt ? m.addedAt.slice(0, 10) : ''}</Table.Td>
                  </Table.Tr>
                ))}
              </Table.Tbody>
            </Table>
            <Group justify="flex-end">
              <Button
                color="red"
                variant="light"
                disabled={checked.length === 0}
                loading={remove.isPending}
                onClick={() =>
                  remove.mutate(checked, {
                    onSuccess: () => {
                      notifications.show({ color: 'teal', message: `${checked.length}명을 뺐습니다.` });
                      setChecked([]);
                    },
                    onError: fail('빼지 못했습니다'),
                  })
                }
              >
                고른 회원 빼기
              </Button>
            </Group>
          </>
        )}
      </Stack>
    </Paper>
  );
}
