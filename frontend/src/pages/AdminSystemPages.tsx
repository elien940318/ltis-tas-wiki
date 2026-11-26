// 관리자 헤더 메뉴·접근 제어 (46-admin-system-screens). 서버가 /app/admin과 /api/admin을 관리자(등급 9)에게만 연다
import { useState, type FormEvent } from 'react';
import { Alert, Badge, Button, Code, Group, Loader, Modal, NativeSelect, NumberInput, Stack, Table, Text, TextInput } from '@mantine/core';
import {
  LEVEL_LABELS,
  MENU_NAME_MAX,
  MENU_URL_MAX,
  useAccessList,
  useAddAccess,
  useAdminMenus,
  useCreateMenu,
  useDeleteMenu,
  useRemoveAccess,
  useUpdateMenu,
  type AccessItem,
  type AdminMenu,
} from '../api/adminSystem';
import { QueryError } from '../components/QueryError';
import { Confirm, Section, day, done, fail } from './AdminPages';

const levelOptions = Object.entries(LEVEL_LABELS).map(([value, label]) => ({ value, label }));

// ---- 메뉴 ----

type Editing = { mode: 'new'; parent: AdminMenu | null } | { mode: 'edit'; menu: AdminMenu; child: boolean };

function MenuForm({ editing, onDone }: { editing: Editing; onDone: () => void }) {
  const menu = editing.mode === 'edit' ? editing.menu : null;
  const child = editing.mode === 'edit' ? editing.child : editing.parent != null;
  const [name, setName] = useState(menu?.name ?? '');
  const [url, setUrl] = useState(menu?.url ?? '');
  const [orderIdx, setOrderIdx] = useState<number | string>(menu?.orderIdx ?? 1);
  const [level, setLevel] = useState(String(menu?.accessLevel ?? 1));
  const [useYn, setUseYn] = useState(menu?.useYn === 'N' ? 'N' : 'Y');
  const create = useCreateMenu();
  const update = useUpdateMenu();

  const submit = (e: FormEvent) => {
    e.preventDefault();
    const input = { name: name.trim(), url: url.trim(), orderIdx: Number(orderIdx) || 0, accessLevel: Number(level), useYn };
    const opts = {
      onSuccess: () => {
        done('저장했습니다.');
        onDone();
      },
      onError: fail('저장하지 못했습니다'),
    };
    if (editing.mode === 'edit') update.mutate({ ...input, menuIdx: editing.menu.menuIdx }, opts);
    else create.mutate({ ...input, parentIdx: editing.parent?.menuIdx ?? null }, opts);
  };

  return (
    <form aria-label="메뉴 정보" onSubmit={submit}>
      <Stack>
        {editing.mode === 'new' && editing.parent && <Text size="sm">상위 메뉴: {editing.parent.name}</Text>}
        <TextInput label="메뉴 이름" required maxLength={MENU_NAME_MAX} value={name} onChange={(e) => setName(e.currentTarget.value)} />
        <TextInput
          label="주소"
          required={child}
          maxLength={MENU_URL_MAX}
          placeholder="/app/spaces"
          description={child ? '/로 시작하는 사이트 안 주소' : '비우면 하위 메뉴를 펼치는 묶음 메뉴'}
          value={url}
          onChange={(e) => setUrl(e.currentTarget.value)}
        />
        <NumberInput label="순서" min={0} max={999} allowDecimal={false} value={orderIdx} onChange={setOrderIdx} />
        <NativeSelect label="볼 수 있는 등급" data={levelOptions} value={level} onChange={(e) => setLevel(e.currentTarget.value)} />
        <NativeSelect
          label="헤더에 보이기"
          data={[
            { value: 'Y', label: '보임' },
            { value: 'N', label: '숨김' },
          ]}
          value={useYn}
          onChange={(e) => setUseYn(e.currentTarget.value)}
        />
        <Group justify="flex-end">
          <Button type="submit" loading={create.isPending || update.isPending} disabled={!name.trim() || (child && !url.trim())}>
            저장
          </Button>
        </Group>
      </Stack>
    </form>
  );
}

function MenuRow({
  menu,
  child,
  onEdit,
  onAddChild,
  onDelete,
}: {
  menu: AdminMenu;
  child: boolean;
  onEdit: () => void;
  onAddChild?: () => void;
  onDelete: () => void;
}) {
  return (
    <Table.Tr>
      <Table.Td pl={child ? 32 : undefined}>
        {child ? '└ ' : ''}
        {menu.name} {menu.useYn === 'N' && <Badge size="xs" color="gray">숨김</Badge>}
      </Table.Td>
      <Table.Td>
        {menu.url ? <Code>{menu.url}</Code> : <Text size="xs" c="dimmed">묶음</Text>}{' '}
        {!menu.safeUrl && (
          <Badge size="xs" color="red">
            링크로 쓰지 않는 주소
          </Badge>
        )}
      </Table.Td>
      <Table.Td>{menu.orderIdx}</Table.Td>
      <Table.Td>{LEVEL_LABELS[String(menu.accessLevel ?? 0)] ?? menu.accessLevel}</Table.Td>
      <Table.Td>
        <Group gap={4} justify="flex-end" wrap="nowrap">
          {onAddChild && (
            <Button size="compact-xs" variant="default" onClick={onAddChild} aria-label={`${menu.name} 하위 메뉴 만들기`}>
              하위 메뉴
            </Button>
          )}
          <Button size="compact-xs" variant="default" onClick={onEdit} aria-label={`${menu.name} 고치기`}>
            고치기
          </Button>
          <Button size="compact-xs" color="red" variant="light" onClick={onDelete} aria-label={`${menu.name} 지우기`}>
            지우기
          </Button>
        </Group>
      </Table.Td>
    </Table.Tr>
  );
}

export function AdminMenusPage() {
  const menus = useAdminMenus();
  const remove = useDeleteMenu();
  const [editing, setEditing] = useState<Editing | null>(null);
  const [confirm, setConfirm] = useState<AdminMenu | null>(null);

  return (
    <Stack>
      <Section title="헤더 메뉴">
        <Text size="sm" c="dimmed">
          모든 화면의 머리 메뉴입니다. 하위 메뉴가 있는 메뉴는 펼침 메뉴가 됩니다. 로고·검색·관리자 링크는 고정입니다.
        </Text>
        <Group justify="flex-end">
          <Button onClick={() => setEditing({ mode: 'new', parent: null })}>맨 위 메뉴 만들기</Button>
        </Group>
        {menus.isPending ? (
          <Loader aria-label="불러오는 중" />
        ) : menus.isError ? (
          <QueryError error={menus.error} onRetry={() => void menus.refetch()} />
        ) : menus.data.length === 0 ? (
          <Text c="dimmed">메뉴가 없습니다.</Text>
        ) : (
          <Table.ScrollContainer minWidth={640}>
            <Table aria-label="헤더 메뉴 목록">
              <Table.Thead>
                <Table.Tr>
                  <Table.Th>메뉴</Table.Th>
                  <Table.Th>주소</Table.Th>
                  <Table.Th>순서</Table.Th>
                  <Table.Th>등급</Table.Th>
                  <Table.Th />
                </Table.Tr>
              </Table.Thead>
              <Table.Tbody>
                {menus.data.flatMap((m) => [
                  <MenuRow
                    key={m.menuIdx}
                    menu={m}
                    child={false}
                    onEdit={() => setEditing({ mode: 'edit', menu: m, child: false })}
                    onAddChild={() => setEditing({ mode: 'new', parent: m })}
                    onDelete={() => setConfirm(m)}
                  />,
                  ...(m.children ?? []).map((c) => (
                    <MenuRow
                      key={c.menuIdx}
                      menu={c}
                      child
                      onEdit={() => setEditing({ mode: 'edit', menu: c, child: true })}
                      onDelete={() => setConfirm(c)}
                    />
                  )),
                ])}
              </Table.Tbody>
            </Table>
          </Table.ScrollContainer>
        )}
      </Section>
      <Modal opened={editing != null} onClose={() => setEditing(null)} title={editing?.mode === 'edit' ? '메뉴 고치기' : '메뉴 만들기'}>
        {editing && (
          <MenuForm
            key={editing.mode === 'edit' ? editing.menu.menuIdx : `new-${editing.parent?.menuIdx ?? 0}`}
            editing={editing}
            onDone={() => setEditing(null)}
          />
        )}
      </Modal>
      <Confirm
        opened={confirm != null}
        title="메뉴 삭제"
        message={`"${confirm?.name ?? ''}" 메뉴를 지웁니다. 하위 메뉴가 있으면 먼저 지우세요.`}
        busy={remove.isPending}
        onClose={() => setConfirm(null)}
        onConfirm={() => {
          if (!confirm) return;
          remove.mutate(confirm.menuIdx, {
            onSuccess: () => {
              done('지웠습니다.');
              setConfirm(null);
            },
            onError: fail('지우지 못했습니다'),
          });
        }}
      />
    </Stack>
  );
}

// ---- 접근 제어 ----

export function AdminAccessPage() {
  const list = useAccessList();
  const add = useAddAccess();
  const remove = useRemoveAccess();
  const [ip, setIp] = useState('');
  const [confirm, setConfirm] = useState<AccessItem | null>(null);

  return (
    <Stack>
      <Section title="접근 제어(IP 차단)">
        <Text size="sm" c="dimmed">
          막은 주소에서는 로그인한 회원이 모든 화면을 쓸 수 없습니다. 주소는 서버가 아는 접속 주소로 판정합니다(프록시 뒤라면 서버 설정
          TASWIKI_FORWARD_HEADERS 필요).
        </Text>
        {list.data?.currentIp && (
          <Alert color="blue" role="status">
            지금 접속한 주소: <Code>{list.data.currentIp}</Code> (자기 주소는 막을 수 없습니다)
          </Alert>
        )}
        <form
          aria-label="차단 주소 더하기"
          onSubmit={(e) => {
            e.preventDefault();
            add.mutate(ip.trim(), {
              onSuccess: () => {
                done('막았습니다.');
                setIp('');
              },
              onError: fail('막지 못했습니다'),
            });
          }}
        >
          <Group align="flex-end">
            <TextInput label="IP 주소" placeholder="10.0.0.5" maxLength={45} value={ip} onChange={(e) => setIp(e.currentTarget.value)} />
            <Button type="submit" loading={add.isPending} disabled={!ip.trim()}>
              막기
            </Button>
          </Group>
        </form>
        {list.isPending ? (
          <Loader aria-label="불러오는 중" />
        ) : list.isError ? (
          <QueryError error={list.error} onRetry={() => void list.refetch()} />
        ) : list.data.items.length === 0 ? (
          <Text c="dimmed">막은 주소가 없습니다.</Text>
        ) : (
          <Table aria-label="차단 주소 목록">
            <Table.Thead>
              <Table.Tr>
                <Table.Th>IP 주소</Table.Th>
                <Table.Th>막은 사람</Table.Th>
                <Table.Th>막은 날</Table.Th>
                <Table.Th />
              </Table.Tr>
            </Table.Thead>
            <Table.Tbody>
              {list.data.items.map((a) => (
                <Table.Tr key={a.accessIdx}>
                  <Table.Td>
                    <Code>{a.ip}</Code>
                  </Table.Td>
                  <Table.Td>{a.createdByNick}</Table.Td>
                  <Table.Td>{day(a.createdAt)}</Table.Td>
                  <Table.Td>
                    <Button size="compact-xs" color="red" variant="light" onClick={() => setConfirm(a)} aria-label={`${a.ip} 풀기`}>
                      풀기
                    </Button>
                  </Table.Td>
                </Table.Tr>
              ))}
            </Table.Tbody>
          </Table>
        )}
      </Section>
      <Confirm
        opened={confirm != null}
        title="차단 풀기"
        message={`${confirm?.ip ?? ''} 주소의 차단을 풉니다.`}
        confirmLabel="풀기"
        busy={remove.isPending}
        onClose={() => setConfirm(null)}
        onConfirm={() => {
          if (!confirm) return;
          remove.mutate(confirm.accessIdx, {
            onSuccess: () => {
              done('풀었습니다.');
              setConfirm(null);
            },
            onError: fail('풀지 못했습니다'),
          });
        }}
      />
    </Stack>
  );
}
