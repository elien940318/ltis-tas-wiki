import { type ReactNode, useEffect, useRef, useState } from 'react';
import {
  Alert,
  Button,
  Checkbox,
  FileButton,
  Group,
  Image,
  Loader,
  MultiSelect,
  Paper,
  Radio,
  Stack,
  Text,
  Textarea,
  TextInput,
} from '@mantine/core';
import { notifications } from '@mantine/notifications';
import { useNavigate, useParams } from 'react-router';
import { ApiError } from '../api/client';
import { useMe } from '../api/me';
import {
  CREATE_GRADE,
  type GroupOption,
  type SpaceFormValues,
  type SpaceSettings,
  type UserOption,
  useCreateSpace,
  useDeleteLogo,
  useGroupOptions,
  useSpaceSettings,
  useUpdateSpace,
  useUploadLogo,
} from '../api/spaceSettings';
import { DEFAULT_SPACE_LOGO, type Privacy, useSpace } from '../api/spaces';
import { FormSection, SaveBar } from '../components/FormSection';
import { PageHeader } from '../components/PageHeader';
import { QueryError } from '../components/QueryError';
import { UserPicker } from '../components/UserPicker';
import { NotFoundPage } from './NotFoundPage';
import { SpaceHeader } from './SpaceMainPage';

// 공간 만들기(/spaces/new)·설정(/spaces/:spaceIdx/settings) (36, 전에는 JSP /space/form, /space/{공간}/form).
// 권한 3종: 전체 사용자 / 그룹(+ 그룹 밖에서 허락한 회원: 가입 승인·초대로 들어온 회원, 36 사용자 결정) / 구성원.
// 로고는 설정 화면에서 올린다(만들기는 저장 뒤 설정 화면으로 간다).
// 101(R-101 D안): 한 상자 안에 구획(왼쪽 제목·설명, 오른쪽 입력)을 두고 아래에 붙는 저장 막대. 설정은 공간 머리·탭 아래에 둔다.

interface Draft {
  name: string;
  description: string;
  exposed: boolean;
  viewPrivacy: Privacy;
  editPrivacy: Privacy;
  viewGroups: string[];
  viewUsers: UserOption[];
  editGroups: string[];
  editUsers: UserOption[];
}

const emptyDraft: Draft = {
  name: '',
  description: '',
  exposed: true,
  viewPrivacy: 'ALLGROUP',
  editPrivacy: 'ALLGROUP',
  viewGroups: [],
  viewUsers: [],
  editGroups: [],
  editUsers: [],
};

function fromSettings(s: SpaceSettings): Draft {
  return {
    name: s.name,
    description: s.description ?? '',
    exposed: s.exposed,
    viewPrivacy: s.viewPrivacy,
    editPrivacy: s.editPrivacy,
    viewGroups: s.viewGroups.map((g) => String(g.groupIdx)),
    viewUsers: s.viewUsers,
    editGroups: s.editGroups.map((g) => String(g.groupIdx)),
    editUsers: s.editUsers,
  };
}

/** 저장 본문. 공개 범위에 맞지 않는 목록은 서버도 비우지만 화면에서도 보내지 않는다 */
export function toValues(d: Draft): SpaceFormValues {
  const groups = (p: Privacy, ids: string[]) => (p === 'GROUP' ? ids.map(Number) : []);
  const users = (p: Privacy, list: UserOption[]) => (p === 'ALLGROUP' ? [] : list.map((u) => u.userIdx));
  return {
    name: d.name.trim(),
    description: d.description.trim(),
    exposed: d.exposed,
    viewPrivacy: d.viewPrivacy,
    editPrivacy: d.editPrivacy,
    viewGroups: groups(d.viewPrivacy, d.viewGroups),
    viewUsers: users(d.viewPrivacy, d.viewUsers),
    editGroups: groups(d.editPrivacy, d.editGroups),
    editUsers: users(d.editPrivacy, d.editUsers),
  };
}

function errorMessage(error: unknown) {
  return error instanceof ApiError ? error.message : '다시 시도하세요.';
}

export function SpaceCreatePage() {
  const me = useMe();
  if (me.isPending) return <Loader aria-label="불러오는 중" />;
  if (me.data && me.data.grade < CREATE_GRADE) {
    return (
      <Alert color="yellow" title="공간을 만들 수 없습니다" role="alert">
        공간은 등급 {CREATE_GRADE} 이상인 회원이 만들 수 있습니다. 관리자에게 문의하세요.
      </Alert>
    );
  }
  return <SpaceForm mode="create" initial={emptyDraft} />;
}

export function SpaceSettingsPage() {
  const spaceIdx = Number(useParams().spaceIdx);
  const settings = useSpaceSettings(spaceIdx);
  const space = useSpace(spaceIdx);
  if (!Number.isInteger(spaceIdx) || spaceIdx <= 0) return <NotFoundPage />;
  if (settings.isPending) return <Loader aria-label="불러오는 중" />;
  if (settings.isError) return <QueryError error={settings.error} onRetry={() => void settings.refetch()} />;
  return (
    <Stack gap="lg">
      {space.isSuccess && <SpaceHeader space={space.data} />}
      <SpaceForm
        mode="edit"
        spaceIdx={spaceIdx}
        initial={fromSettings(settings.data)}
        adminNick={settings.data.adminNick}
        logo={<LogoField spaceIdx={spaceIdx} logoUrl={settings.data.logoUrl} />}
      />
    </Stack>
  );
}

function SpaceForm({
  mode,
  spaceIdx,
  initial,
  adminNick,
  logo,
}: {
  mode: 'create' | 'edit';
  spaceIdx?: number;
  initial: Draft;
  adminNick?: string | null;
  /** 설정 화면의 로고 구획 */
  logo?: ReactNode;
}) {
  const navigate = useNavigate();
  const [draft, setDraft] = useState<Draft>(initial);
  const groups = useGroupOptions();
  const create = useCreateSpace();
  const update = useUpdateSpace(spaceIdx ?? 0);
  const saving = create.isPending || update.isPending;
  const set = (patch: Partial<Draft>) => setDraft((d) => ({ ...d, ...patch }));
  const groupData = (groups.data ?? []).map((g: GroupOption) => ({ value: String(g.groupIdx), label: g.name }));

  const save = () => {
    if (!draft.name.trim()) {
      notifications.show({ color: 'red', message: '공간 이름을 입력하세요.' });
      return;
    }
    const values = toValues(draft);
    if (mode === 'create') {
      create.mutate(values, {
        onSuccess: (r) => {
          notifications.show({ color: 'teal', message: '공간을 만들었습니다. 로고는 이 화면에서 올릴 수 있습니다.' });
          navigate(`/spaces/${r.spaceIdx}/settings`);
        },
        onError: (e) => notifications.show({ color: 'red', title: '만들지 못했습니다', message: errorMessage(e) }),
      });
    } else {
      update.mutate(values, {
        onSuccess: () => notifications.show({ color: 'teal', message: '저장했습니다.' }),
        onError: (e) => notifications.show({ color: 'red', title: '저장하지 못했습니다', message: errorMessage(e) }),
      });
    }
  };

  return (
    <Stack gap={0}>
      <PageHeader
        title={mode === 'create' ? '공간 만들기' : '공간 설정'}
        description={mode === 'create' ? '로고는 만든 뒤 설정 화면에서 올립니다.' : undefined}
      />
      <Paper withBorder px="lg" py={4} mt="md">
      <FormSection title="기본 정보" description="이름과 설명은 공간 목록과 공간 머리에 보입니다.">
        <Stack gap="sm">
          <TextInput label="공간 이름" required maxLength={100} value={draft.name} onChange={(e) => set({ name: e.currentTarget.value })} />
          <Textarea label="설명" autosize minRows={2} maxLength={800} value={draft.description} onChange={(e) => set({ description: e.currentTarget.value })} />
          <Checkbox
            label="대시보드에 공간의 업데이트 정보를 전체 사용자에게 보여 줌"
            checked={draft.exposed}
            onChange={(e) => set({ exposed: e.currentTarget.checked })}
          />
          {adminNick && (
            <Text size="sm" c="dimmed">
              관리자: {adminNick}
            </Text>
          )}
        </Stack>
      </FormSection>
      <PrivacyField
        title="위키를 볼 수 있는 사람"
        description="공간과 위키·게시판을 볼 수 있는 범위입니다."
        kind="조회"
        privacy={draft.viewPrivacy}
        groupIds={draft.viewGroups}
        users={draft.viewUsers}
        groupData={groupData}
        groupsLoading={groups.isPending}
        onChange={(p) => set({ viewPrivacy: p.privacy ?? draft.viewPrivacy, viewGroups: p.groupIds ?? draft.viewGroups, viewUsers: p.users ?? draft.viewUsers })}
      />
      <PrivacyField
        title="위키를 만들고 고칠 수 있는 사람"
        description="새 위키를 쓰고 고칠 수 있는 범위입니다."
        kind="수정"
        privacy={draft.editPrivacy}
        groupIds={draft.editGroups}
        users={draft.editUsers}
        groupData={groupData}
        groupsLoading={groups.isPending}
        onChange={(p) => set({ editPrivacy: p.privacy ?? draft.editPrivacy, editGroups: p.groupIds ?? draft.editGroups, editUsers: p.users ?? draft.editUsers })}
      />
      {logo}
      </Paper>
      <SaveBar>
        <Button variant="default" onClick={() => navigate(mode === 'create' ? '/spaces' : `/spaces/${spaceIdx}`)}>
          취소
        </Button>
        <Button onClick={save} loading={saving}>
          {mode === 'create' ? '만들기' : '저장'}
        </Button>
      </SaveBar>
    </Stack>
  );
}

function PrivacyField({
  title,
  description,
  kind,
  privacy,
  groupIds,
  users,
  groupData,
  groupsLoading,
  onChange,
}: {
  title: string;
  description?: string;
  kind: string;
  privacy: Privacy;
  groupIds: string[];
  users: UserOption[];
  groupData: { value: string; label: string }[];
  groupsLoading: boolean;
  onChange: (patch: { privacy?: Privacy; groupIds?: string[]; users?: UserOption[] }) => void;
}) {
  return (
    <FormSection title={title} description={description}>
      <Stack gap="sm">
        <Radio.Group aria-label={title} value={privacy} onChange={(v) => onChange({ privacy: v as Privacy })}>
          <Group>
            <Radio value="ALLGROUP" label="전체 사용자" />
            <Radio value="GROUP" label="그룹 지정" />
            <Radio value="USER" label="구성원 지정" />
          </Group>
        </Radio.Group>
        {privacy === 'GROUP' && (
          <MultiSelect
            label={`${kind} 그룹`}
            placeholder={groupsLoading ? '불러오는 중' : '그룹 고르기'}
            data={groupData}
            value={groupIds}
            onChange={(v) => onChange({ groupIds: v })}
            searchable
            clearable
          />
        )}
        {privacy !== 'ALLGROUP' && (
          <UserPicker
            label={privacy === 'GROUP' ? `그룹 밖 ${kind} 회원(가입·초대로 들어온 회원)` : `${kind} 구성원`}
            value={users}
            onChange={(v) => onChange({ users: v })}
          />
        )}
        {privacy !== 'ALLGROUP' && (
          <Text size="xs" c="dimmed">
            공간 관리자는 늘 볼 수 있고 고칠 수 있습니다.
          </Text>
        )}
      </Stack>
    </FormSection>
  );
}

function LogoField({ spaceIdx, logoUrl }: { spaceIdx: number; logoUrl: string | null }) {
  const upload = useUploadLogo(spaceIdx);
  const remove = useDeleteLogo(spaceIdx);
  const [src, setSrc] = useState(logoUrl ?? DEFAULT_SPACE_LOGO);
  const reset = useRef<() => void>(null);
  useEffect(() => setSrc(logoUrl ?? DEFAULT_SPACE_LOGO), [logoUrl]);

  return (
    <FormSection title="로고" description="png·jpg·gif, 2MB까지. 정사각형이 잘 보입니다.">
      <Group align="center" gap="lg">
        <Image src={src} onError={() => setSrc(DEFAULT_SPACE_LOGO)} alt="공간 로고" w={72} h={72} radius="md" fit="cover" />
        <Stack gap={6}>
          <Group gap="xs">
            <FileButton
              resetRef={reset}
              accept="image/png,image/jpeg,image/gif"
              onChange={(file) => {
                if (!file) return;
                upload.mutate(file, {
                  onSuccess: () => notifications.show({ color: 'teal', message: '로고를 바꿨습니다.' }),
                  onError: (e) => notifications.show({ color: 'red', title: '올리지 못했습니다', message: errorMessage(e) }),
                  onSettled: () => reset.current?.(),
                });
              }}
            >
              {(props) => (
                <Button {...props} size="xs" loading={upload.isPending}>
                  로고 올리기
                </Button>
              )}
            </FileButton>
            {logoUrl && (
              <Button
                size="xs"
                variant="default"
                loading={remove.isPending}
                onClick={() =>
                  remove.mutate(undefined, {
                    onSuccess: () => notifications.show({ color: 'teal', message: '기본 그림으로 바꿨습니다.' }),
                    onError: (e) => notifications.show({ color: 'red', title: '바꾸지 못했습니다', message: errorMessage(e) }),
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
