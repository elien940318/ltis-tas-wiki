// 관리자 회원·그룹 관리 (45-admin-member-screens). 서버가 /app/admin과 /api/admin을 관리자(등급 9)에게만 연다
import { useState, type FormEvent } from 'react';
import {
  Alert,
  Anchor,
  Badge,
  Button,
  Checkbox,
  Code,
  Group,
  Loader,
  Modal,
  NativeSelect,
  NumberInput,
  Stack,
  Table,
  Text,
  TextInput,
  Textarea,
} from '@mantine/core';
import { useMe } from '../api/me';
import {
  GRADE_LABELS,
  GROUP_INFO_MAX,
  GROUP_NAME_MAX,
  GROUP_TYPE_LABELS,
  gradeLabel,
  useAddGroupUsers,
  useAdminGroups,
  useAdminUser,
  useAdminUsers,
  useApproveUser,
  useCreateGroup,
  useDeleteGroup,
  useGroupUsers,
  useManagers,
  useRemoveGroupUsers,
  useResetPassword,
  useUpdateGroup,
  useUpdateUser,
  type AdminGroup,
  type AdminUserDetail,
  type UserFilter,
} from '../api/adminMembers';
import type { UserOption } from '../api/spaceSettings';
import { ListPager, useClientPaging } from '../components/ListPager';
import { QueryError } from '../components/QueryError';
import { UserPicker } from '../components/UserPicker';
import { Confirm, Section, day, done, fail } from './AdminPages';

const gradeOptions = Object.entries(GRADE_LABELS).map(([value, label]) => ({ value, label }));
const statusOptions = [
  { value: 'all', label: '전체(탈퇴 제외)' },
  { value: 'pending', label: '승인 대기' },
  { value: 'away', label: '탈퇴' },
];

function userState(u: { authYn: string | null; away: string }) {
  if (u.away === 'Y') return <Badge color="gray">탈퇴</Badge>;
  if (u.authYn === 'N') return <Badge color="orange">승인 대기</Badge>;
  return <Badge color="teal">승인</Badge>;
}

// ---- 회원 ----

function UserEditor({ user, isSelf }: { user: AdminUserDetail; isSelf: boolean }) {
  const [grade, setGrade] = useState(String(user.grade));
  const [techYn, setTechYn] = useState(user.techYn === 'Y' ? 'Y' : 'N');
  const [point, setPoint] = useState<number | string>(user.point ?? 0);
  const [confirmReset, setConfirmReset] = useState(false);
  const [temp, setTemp] = useState('');
  const update = useUpdateUser(user.userIdx);
  const approve = useApproveUser();
  const reset = useResetPassword();
  const away = user.away === 'Y';

  const save = (e: FormEvent) => {
    e.preventDefault();
    update.mutate(
      { grade: Number(grade), techYn, point: typeof point === 'number' ? point : Number(point) || 0 },
      { onSuccess: () => done('저장했습니다.'), onError: fail('저장하지 못했습니다') },
    );
  };

  return (
    <Stack>
      <Table variant="vertical" aria-label="회원 정보">
        <Table.Tbody>
          <Table.Tr>
            <Table.Th w={110}>아이디</Table.Th>
            <Table.Td>{user.userId}</Table.Td>
          </Table.Tr>
          <Table.Tr>
            <Table.Th>닉네임 / 이름</Table.Th>
            <Table.Td>
              {user.nick} / {user.name}
            </Table.Td>
          </Table.Tr>
          <Table.Tr>
            <Table.Th>이메일</Table.Th>
            <Table.Td>{user.email}</Table.Td>
          </Table.Tr>
          <Table.Tr>
            <Table.Th>가입 / 최근 방문</Table.Th>
            <Table.Td>
              {day(user.joinedAt)} / {day(user.visitedAt)}
            </Table.Td>
          </Table.Tr>
          <Table.Tr>
            <Table.Th>상태</Table.Th>
            <Table.Td>{userState(user)}</Table.Td>
          </Table.Tr>
          <Table.Tr>
            <Table.Th>가입 그룹</Table.Th>
            <Table.Td>{user.groups.length === 0 ? '없음' : user.groups.map((g) => g.name).join(', ')}</Table.Td>
          </Table.Tr>
        </Table.Tbody>
      </Table>

      {!away && (
        <form aria-label="회원 등급 수정" onSubmit={save}>
          <Stack>
            <NativeSelect
              label="등급"
              data={gradeOptions}
              value={grade}
              disabled={isSelf}
              description={isSelf ? '자기 등급은 바꿀 수 없습니다.' : undefined}
              onChange={(e) => setGrade(e.currentTarget.value)}
            />
            <NativeSelect
              label="전문사용자"
              data={[
                { value: 'N', label: '아니오' },
                { value: 'Y', label: '예' },
              ]}
              value={techYn}
              onChange={(e) => setTechYn(e.currentTarget.value)}
            />
            <NumberInput label="활동 포인트" min={0} max={9999999} allowDecimal={false} value={point} onChange={setPoint} />
            <Group justify="flex-end">
              <Button type="submit" loading={update.isPending}>
                저장
              </Button>
            </Group>
          </Stack>
        </form>
      )}

      {!away && user.authYn === 'N' && (
        <Group justify="space-between">
          <Text size="sm">가입 승인을 기다리는 회원입니다.</Text>
          <Button
            loading={approve.isPending}
            onClick={() => approve.mutate(user.userIdx, { onSuccess: () => done('승인했습니다.'), onError: fail('승인하지 못했습니다') })}
          >
            승인
          </Button>
        </Group>
      )}

      {!away && user.authYn === 'Y' && (
        <Group justify="space-between">
          <Text size="sm">임시 비밀번호를 만들고, 다음 로그인 때 비밀번호를 바꾸게 합니다.</Text>
          <Button color="red" variant="light" onClick={() => setConfirmReset(true)}>
            비밀번호 초기화
          </Button>
        </Group>
      )}
      {temp && (
        <Alert color="yellow" title="임시 비밀번호" role="status">
          <Stack gap={4}>
            <Code fz="md" aria-label="임시 비밀번호">
              {temp}
            </Code>
            <Text size="sm">이 창을 닫으면 다시 볼 수 없습니다. 회원에게 안전하게 전달하세요.</Text>
          </Stack>
        </Alert>
      )}
      <Confirm
        opened={confirmReset}
        title="비밀번호 초기화"
        message={`${user.nick} 회원의 비밀번호를 임시 비밀번호로 바꿉니다.`}
        confirmLabel="초기화"
        busy={reset.isPending}
        onClose={() => setConfirmReset(false)}
        onConfirm={() =>
          reset.mutate(user.userIdx, {
            onSuccess: (data) => {
              setConfirmReset(false);
              setTemp(data.tempPassword);
            },
            onError: fail('초기화하지 못했습니다'),
          })
        }
      />
    </Stack>
  );
}

function UserModal({ userIdx, onClose }: { userIdx: number | null; onClose: () => void }) {
  const user = useAdminUser(userIdx);
  const me = useMe();
  return (
    <Modal opened={userIdx != null} onClose={onClose} title="회원 관리" size="lg">
      {user.isPending ? (
        <Loader aria-label="불러오는 중" />
      ) : user.isError ? (
        <QueryError error={user.error} />
      ) : (
        <UserEditor key={user.data.userIdx} user={user.data} isSelf={me.data?.userIdx === user.data.userIdx} />
      )}
    </Modal>
  );
}

export function AdminUsersPage() {
  const groups = useAdminGroups();
  const [form, setForm] = useState<UserFilter>({ q: '', grade: '', groupIdx: '', status: 'all' });
  const [filter, setFilter] = useState<UserFilter>({ status: 'all' });
  const [selected, setSelected] = useState<number | null>(null);
  const users = useAdminUsers(filter);
  const paging = useClientPaging(users.data, 'adminUsers', 20, filter);
  const set = (k: keyof UserFilter) => (e: { currentTarget: { value: string } }) => setForm({ ...form, [k]: e.currentTarget.value });

  return (
    <Stack>
      <Section title="회원 찾기">
        <form
          aria-label="회원 찾기"
          onSubmit={(e) => {
            e.preventDefault();
            setFilter({ ...form });
          }}
        >
          <Group align="flex-end">
            <TextInput label="아이디·닉네임·이름" maxLength={50} value={form.q} onChange={set('q')} />
            <NativeSelect label="등급" data={[{ value: '', label: '전체' }, ...gradeOptions]} value={form.grade} onChange={set('grade')} />
            <NativeSelect
              label="그룹"
              data={[{ value: '', label: '전체' }, ...(groups.data ?? []).map((g) => ({ value: String(g.groupIdx), label: g.name }))]}
              value={form.groupIdx}
              onChange={set('groupIdx')}
            />
            <NativeSelect label="상태" data={statusOptions} value={form.status} onChange={set('status')} />
            <Button type="submit">찾기</Button>
          </Group>
        </form>
      </Section>
      <Section title="회원 목록">
        {users.isPending ? (
          <Loader aria-label="불러오는 중" />
        ) : users.isError ? (
          <QueryError error={users.error} onRetry={() => void users.refetch()} />
        ) : users.data.length === 0 ? (
          <Text c="dimmed">회원이 없습니다.</Text>
        ) : (
          <Table.ScrollContainer minWidth={640}>
            <Table highlightOnHover aria-label="회원 목록">
              <Table.Thead>
                <Table.Tr>
                  <Table.Th>아이디</Table.Th>
                  <Table.Th>닉네임</Table.Th>
                  <Table.Th>이름</Table.Th>
                  <Table.Th>가입일</Table.Th>
                  <Table.Th>등급</Table.Th>
                  <Table.Th>포인트</Table.Th>
                  <Table.Th>상태</Table.Th>
                </Table.Tr>
              </Table.Thead>
              <Table.Tbody>
                {paging.pageItems.map((u) => (
                  <Table.Tr key={u.userIdx}>
                    <Table.Td>
                      <Anchor component="button" type="button" size="sm" onClick={() => setSelected(u.userIdx)}>
                        {u.userId}
                      </Anchor>
                    </Table.Td>
                    <Table.Td>{u.nick}</Table.Td>
                    <Table.Td>{u.name}</Table.Td>
                    <Table.Td>{day(u.joinedAt)}</Table.Td>
                    <Table.Td>{gradeLabel(u.grade)}</Table.Td>
                    <Table.Td>{u.point}</Table.Td>
                    <Table.Td>{userState(u)}</Table.Td>
                  </Table.Tr>
                ))}
              </Table.Tbody>
            </Table>
          </Table.ScrollContainer>
        )}
        <ListPager {...paging.pager} label="회원 페이지" />
        {users.data && users.data.length >= 200 && (
          <Text size="xs" c="dimmed">
            200명까지 보입니다. 조건을 좁혀 찾으세요.
          </Text>
        )}
      </Section>
      <UserModal userIdx={selected} onClose={() => setSelected(null)} />
    </Stack>
  );
}

// ---- 그룹 ----

function GroupForm({ group, onDone }: { group: AdminGroup | null; onDone: () => void }) {
  const [name, setName] = useState(group?.name ?? '');
  const [type, setType] = useState(group?.type === '0' ? '0' : '1');
  const [info, setInfo] = useState(group?.info ?? '');
  const [owner, setOwner] = useState(group?.ownerIdx != null ? String(group.ownerIdx) : '');
  const managers = useManagers();
  const create = useCreateGroup();
  const update = useUpdateGroup(group?.groupIdx ?? 0);
  const busy = create.isPending || update.isPending;

  const submit = (e: FormEvent) => {
    e.preventDefault();
    const input = { name: name.trim(), type, info, ownerIdx: owner ? Number(owner) : null };
    const opts = {
      onSuccess: () => {
        done(group ? '저장했습니다.' : '그룹을 만들었습니다.');
        onDone();
      },
      onError: fail(group ? '저장하지 못했습니다' : '만들지 못했습니다'),
    };
    if (group) update.mutate(input, opts);
    else create.mutate(input, opts);
  };

  return (
    <form aria-label={group ? '그룹 수정' : '그룹 만들기'} onSubmit={submit}>
      <Stack>
        <TextInput label="그룹 이름" required maxLength={GROUP_NAME_MAX} value={name} onChange={(e) => setName(e.currentTarget.value)} />
        <NativeSelect
          label="그룹 형태"
          data={Object.entries(GROUP_TYPE_LABELS).map(([value, label]) => ({ value, label }))}
          value={type}
          onChange={(e) => setType(e.currentTarget.value)}
        />
        <Textarea label="설명" maxLength={GROUP_INFO_MAX} autosize minRows={2} value={info} onChange={(e) => setInfo(e.currentTarget.value)} />
        {managers.isError ? (
          <QueryError error={managers.error} />
        ) : (
          <NativeSelect
            label="그룹 관리자"
            description="등급 3(그룹관리자) 이상의 회원"
            data={[
              { value: '', label: managers.isPending ? '불러오는 중' : '고르세요' },
              ...(managers.data ?? []).map((m) => ({ value: String(m.userIdx), label: `${m.nick} (${m.userId})` })),
            ]}
            value={owner}
            onChange={(e) => setOwner(e.currentTarget.value)}
          />
        )}
        <Group justify="flex-end">
          <Button type="submit" loading={busy} disabled={!name.trim() || !owner}>
            {group ? '저장' : '만들기'}
          </Button>
        </Group>
      </Stack>
    </form>
  );
}

function GroupMembers({ group }: { group: AdminGroup }) {
  const members = useGroupUsers(group.groupIdx);
  const add = useAddGroupUsers(group.groupIdx);
  const remove = useRemoveGroupUsers(group.groupIdx);
  const [picked, setPicked] = useState<UserOption[]>([]);
  const [checked, setChecked] = useState<number[]>([]);

  if (members.isPending) return <Loader aria-label="불러오는 중" />;
  if (members.isError) return <QueryError error={members.error} onRetry={() => void members.refetch()} />;
  const toggle = (idx: number) => setChecked(checked.includes(idx) ? checked.filter((i) => i !== idx) : [...checked, idx]);

  return (
    <Stack>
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
                  done(`${data.added}명을 넣었습니다.`);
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
      {members.data.length === 0 ? (
        <Text c="dimmed">그룹 회원이 없습니다.</Text>
      ) : (
        <Table aria-label={`${group.name} 회원 목록`}>
          <Table.Thead>
            <Table.Tr>
              <Table.Th w={40} />
              <Table.Th>아이디</Table.Th>
              <Table.Th>닉네임</Table.Th>
              <Table.Th>넣은 날</Table.Th>
            </Table.Tr>
          </Table.Thead>
          <Table.Tbody>
            {members.data.map((m) => (
              <Table.Tr key={m.userIdx}>
                <Table.Td>
                  <Checkbox aria-label={`${m.nick} 고르기`} checked={checked.includes(m.userIdx)} onChange={() => toggle(m.userIdx)} />
                </Table.Td>
                <Table.Td>{m.userId}</Table.Td>
                <Table.Td>{m.nick}</Table.Td>
                <Table.Td>{day(m.addedAt)}</Table.Td>
              </Table.Tr>
            ))}
          </Table.Tbody>
        </Table>
      )}
      <Group justify="flex-end">
        <Button
          color="red"
          variant="light"
          disabled={checked.length === 0}
          loading={remove.isPending}
          onClick={() =>
            remove.mutate(checked, {
              onSuccess: () => {
                done('뺐습니다.');
                setChecked([]);
              },
              onError: fail('빼지 못했습니다'),
            })
          }
        >
          고른 회원 빼기
        </Button>
      </Group>
    </Stack>
  );
}

export function AdminGroupsPage() {
  const groups = useAdminGroups();
  const [selected, setSelected] = useState<number | null>(null);
  const [editing, setEditing] = useState<AdminGroup | 'new' | null>(null);
  const [confirm, setConfirm] = useState<AdminGroup | null>(null);
  const remove = useDeleteGroup();
  const current = groups.data?.find((g) => g.groupIdx === selected) ?? null;

  return (
    <Stack>
      <Section title="그룹 목록">
        <Group justify="flex-end">
          <Button onClick={() => setEditing('new')}>그룹 만들기</Button>
        </Group>
        {groups.isPending ? (
          <Loader aria-label="불러오는 중" />
        ) : groups.isError ? (
          <QueryError error={groups.error} onRetry={() => void groups.refetch()} />
        ) : groups.data.length === 0 ? (
          <Text c="dimmed">그룹이 없습니다.</Text>
        ) : (
          <Table.ScrollContainer minWidth={560}>
            <Table highlightOnHover aria-label="그룹 목록">
              <Table.Thead>
                <Table.Tr>
                  <Table.Th>그룹</Table.Th>
                  <Table.Th>형태</Table.Th>
                  <Table.Th>관리자</Table.Th>
                  <Table.Th>회원</Table.Th>
                  <Table.Th />
                </Table.Tr>
              </Table.Thead>
              <Table.Tbody>
                {groups.data.map((g) => (
                  <Table.Tr key={g.groupIdx} bg={g.groupIdx === selected ? 'var(--mantine-color-blue-light)' : undefined}>
                    <Table.Td>
                      <Anchor component="button" type="button" size="sm" onClick={() => setSelected(g.groupIdx)}>
                        {g.name}
                      </Anchor>{' '}
                      {g.required === 1 && <Badge size="xs">기본</Badge>}
                    </Table.Td>
                    <Table.Td>{GROUP_TYPE_LABELS[g.type ?? ''] ?? g.type}</Table.Td>
                    <Table.Td>{g.ownerNick}</Table.Td>
                    <Table.Td>{g.memberCount}</Table.Td>
                    <Table.Td>
                      <Group gap={4} justify="flex-end" wrap="nowrap">
                        <Button size="compact-xs" variant="default" onClick={() => setEditing(g)}>
                          고치기
                        </Button>
                        {g.required !== 1 && (
                          <Button size="compact-xs" color="red" variant="light" onClick={() => setConfirm(g)}>
                            지우기
                          </Button>
                        )}
                      </Group>
                    </Table.Td>
                  </Table.Tr>
                ))}
              </Table.Tbody>
            </Table>
          </Table.ScrollContainer>
        )}
      </Section>
      {current && (
        <Section title={`${current.name} 회원`}>
          {current.info && (
            <Text size="sm" c="dimmed">
              {current.info}
            </Text>
          )}
          <GroupMembers key={current.groupIdx} group={current} />
        </Section>
      )}
      <Modal opened={editing != null} onClose={() => setEditing(null)} title={editing === 'new' ? '그룹 만들기' : '그룹 고치기'}>
        {editing != null && (
          <GroupForm
            key={editing === 'new' ? 'new' : editing.groupIdx}
            group={editing === 'new' ? null : editing}
            onDone={() => setEditing(null)}
          />
        )}
      </Modal>
      <Confirm
        opened={confirm != null}
        title="그룹 삭제"
        message={`"${confirm?.name ?? ''}" 그룹을 지웁니다. 그룹 회원도 모두 빠집니다.`}
        busy={remove.isPending}
        onClose={() => setConfirm(null)}
        onConfirm={() => {
          if (!confirm) return;
          const idx = confirm.groupIdx;
          remove.mutate(idx, {
            onSuccess: () => {
              done('그룹을 지웠습니다.');
              setConfirm(null);
              if (selected === idx) setSelected(null);
            },
            onError: fail('지우지 못했습니다'),
          });
        }}
      />
    </Stack>
  );
}
