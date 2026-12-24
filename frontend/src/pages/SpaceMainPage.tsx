import { type ReactNode, useState } from 'react';
import { ActionIcon, Alert, Anchor, Badge, Button, Group, Loader, Stack, Text, Title } from '@mantine/core';
import { notifications } from '@mantine/notifications';
import { IconFileText, IconInfoCircle, IconMessages, IconPlus, IconSettings, IconUsers } from '../icons';
import { Link, NavLink, useParams } from 'react-router';
import { ApiError } from '../api/client';
import {
  DEFAULT_SPACE_LOGO,
  type SpaceDetail,
  type WikiTreeNode,
  useJoinRequest,
  useSpace,
  useWikiTree,
} from '../api/spaces';
import { ListPager, usePageSize } from '../components/ListPager';
import { Panel } from '../components/Panel';
import { QueryError } from '../components/QueryError';
import { NotFoundPage } from './NotFoundPage';
import { FavoriteStar } from './SpacesPage';

// 공간 메인 (35, 전에는 JSP /space/main/{공간}). 위키 트리를 맨 위 문서 10개 단위로 나눠 보여 준다(사용자 결정 2026-11-25).
// 옛 메인의 최근 업데이트·최근 업로드 상자는 옮기지 않았다. 공간 설정·가입 관리는 React(36), 게시판(37)은 옮길 때까지 JSP 화면을 연다.
// 볼 권한이 없으면(403) 가입 신청 버튼을 보여 준다.
// 하위 문서는 처음에 접어 두고 단추로 한 단계씩 펼친다(80, R-081). 펼친 상태는 저장하지 않는다.
// 101(R-101 D안): 공간 머리(로고·이름·설명·주 동작) 아래 탭(위키·게시판·공간 정보 / 가입 관리·공간 설정)을 공간 화면들이 함께 쓴다.

export function SpaceMainPage() {
  const spaceIdx = Number(useParams().spaceIdx);
  const space = useSpace(spaceIdx);

  if (!Number.isInteger(spaceIdx) || spaceIdx <= 0) return <NotFoundPage />;
  if (space.isPending) return <Loader aria-label="불러오는 중" />;
  if (space.isError) {
    if (space.error instanceof ApiError && space.error.status === 403) return <NoAccess spaceIdx={spaceIdx} />;
    return <QueryError error={space.error} onRetry={() => void space.refetch()} />;
  }
  return <SpaceMain space={space.data} />;
}

function SpaceMain({ space }: { space: SpaceDetail }) {
  return (
    <Stack gap="lg">
      <SpaceHeader
        space={space}
        actions={
          <>
            <JoinStatusArea spaceIdx={space.spaceIdx} status={space.joinStatus} canRequest={space.canRequestJoin} />
            {space.canEdit && (
              <Button component={Link} to={`/spaces/${space.spaceIdx}/wikis/new`} size="sm" leftSection={<IconPlus size={15} stroke={1.8} />}>
                새 위키
              </Button>
            )}
          </>
        }
      />
      <WikiTree spaceIdx={space.spaceIdx} />
    </Stack>
  );
}

const TAB_ICON = { size: 15, stroke: 1.7 } as const;

/** 공간 머리: 로고·이름·즐겨찾기·설명(글자로만, 줄바꿈 유지)·오른쪽 주 동작, 아래 공간 탭. 관리 탭은 관리 권한이 있을 때만 */
export function SpaceHeader({ space, actions }: { space: SpaceDetail; actions?: ReactNode }) {
  const [logo, setLogo] = useState(space.logoUrl ?? DEFAULT_SPACE_LOGO);
  const id = space.spaceIdx;
  const tab = ({ isActive }: { isActive: boolean }) => (isActive ? 'active' : undefined);
  return (
    <Stack gap={12}>
      <Group align="flex-start" wrap="nowrap" gap="md">
        <img className="tw-space-logo" src={logo} onError={() => setLogo(DEFAULT_SPACE_LOGO)} alt={`${space.name} 로고`} />
        <Stack gap={2} style={{ minWidth: 0, flex: 1 }}>
          <Group gap={6} wrap="nowrap">
            <Title order={2} fz={21} style={{ letterSpacing: '-0.4px' }}>
              {space.name}
            </Title>
            <FavoriteStar spaceIdx={id} name={space.name} favorited={space.favorited} />
          </Group>
          {space.description && (
            <Text size="sm" c="dimmed" style={{ whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' }} data-testid="space-description">
              {space.description}
            </Text>
          )}
        </Stack>
        {actions && (
          <Group gap="xs" wrap="nowrap">
            {actions}
          </Group>
        )}
      </Group>
      <nav className="tw-ultabs" aria-label="공간 메뉴">
        <NavLink to={`/spaces/${id}`} end className={tab}>
          <IconFileText {...TAB_ICON} aria-hidden />
          위키
        </NavLink>
        <NavLink to={`/spaces/${id}/board`} className={tab}>
          <IconMessages {...TAB_ICON} aria-hidden />
          게시판
        </NavLink>
        <NavLink to={`/spaces/${id}/info`} className={tab}>
          <IconInfoCircle {...TAB_ICON} aria-hidden />
          공간 정보
        </NavLink>
        {space.canManage && (
          <>
            <span className="tw-ultabs-gap" />
            <NavLink to={`/spaces/${id}/members`} className={tab}>
              <IconUsers {...TAB_ICON} aria-hidden />
              가입 관리
            </NavLink>
            <NavLink to={`/spaces/${id}/settings`} className={tab}>
              <IconSettings {...TAB_ICON} aria-hidden />
              공간 설정
            </NavLink>
          </>
        )}
      </nav>
    </Stack>
  );
}

function JoinStatusArea({ spaceIdx, status, canRequest }: { spaceIdx: number; status: SpaceDetail['joinStatus']; canRequest: boolean }) {
  if (canRequest) return <JoinRequestButton spaceIdx={spaceIdx} />;
  if (status === 'REQUESTED') return <Badge variant="light">가입 신청 대기 중</Badge>;
  if (status === 'INVITED') return <Badge variant="light">초대받은 공간(내 정보에서 수락)</Badge>;
  return null;
}

function JoinRequestButton({ spaceIdx, onDone }: { spaceIdx: number; onDone?: () => void }) {
  const join = useJoinRequest();
  return (
    <Button
      size="sm"
      variant="light"
      loading={join.isPending}
      onClick={() =>
        join.mutate(spaceIdx, {
          onSuccess: (data) => {
            notifications.show({ color: 'teal', message: data.message });
            onDone?.();
          },
          onError: (error) =>
            notifications.show({
              color: 'red',
              title: '가입 신청하지 못했습니다',
              message: error instanceof ApiError ? error.message : '다시 시도하세요.',
            }),
        })
      }
    >
      가입 신청
    </Button>
  );
}

/** 볼 권한이 없을 때. 공간 이름·내용은 서버가 주지 않는다 */
function NoAccess({ spaceIdx }: { spaceIdx: number }) {
  const [sent, setSent] = useState(false);
  return (
    <Stack gap="md">
      <Alert color="yellow" title="이 공간을 볼 권한이 없습니다" role="alert">
        <Stack gap="sm">
          <Text size="sm">공간 관리자에게 가입을 신청할 수 있습니다. 관리자가 승인하면 볼 수 있습니다.</Text>
          {sent ? (
            <Text size="sm" fw={600}>
              가입 신청을 보냈습니다.
            </Text>
          ) : (
            <Group>
              <JoinRequestButton spaceIdx={spaceIdx} onDone={() => setSent(true)} />
            </Group>
          )}
        </Stack>
      </Alert>
      <Anchor component={Link} to="/spaces" size="sm">
        공간 목록으로
      </Anchor>
    </Stack>
  );
}

function WikiTree({ spaceIdx }: { spaceIdx: number }) {
  const [page, setPage] = useState(1);
  const [size, setSize] = usePageSize();
  const tree = useWikiTree(spaceIdx, page, size, true);

  return (
    <Panel
      title="위키 목록"
      right={
        tree.data && (
          <Text size="xs" c="dimmed">
            맨 위 문서 {tree.data.totalRoots}건 · 최근에 바뀐 순
          </Text>
        )
      }
    >
      {tree.isPending ? (
        <Loader aria-label="불러오는 중" />
      ) : tree.isError ? (
        <QueryError error={tree.error} onRetry={() => void tree.refetch()} />
      ) : tree.data.totalRoots === 0 ? (
        <Text c="dimmed">등록된 위키가 없습니다.</Text>
      ) : (
        <Stack gap="md">
          <ul aria-label="위키 트리" style={{ listStyle: 'none', margin: 0, padding: 0 }}>
            {tree.data.items.map((node) => (
              <TreeItem key={node.wikiIdx} node={node} depth={0} />
            ))}
          </ul>
          <ListPager
            label="위키 목록 페이지"
            total={tree.data.totalRoots}
            page={tree.data.page}
            totalPages={tree.data.totalPages}
            onPage={setPage}
            size={size}
            onSize={(n) => {
              setSize(n);
              setPage(1);
            }}
          />
        </Stack>
      )}
    </Panel>
  );
}

// 위키 트리 한 칸. 하위 문서가 있으면 제목 앞 단추(▸ 접힘·▾ 펼침)로 바로 아래 단계만 펼친다(80, R-081).
function TreeItem({ node, depth }: { node: WikiTreeNode; depth: number }) {
  const [open, setOpen] = useState(false);
  const hasChildren = node.children.length > 0;
  const childListId = `wiki-tree-children-${node.wikiIdx}`;
  return (
    <li>
      <Group justify="space-between" wrap="nowrap" gap="sm" py={4} pl={depth * 20}>
        <Group gap="xs" wrap="nowrap" style={{ minWidth: 0 }}>
          {depth > 0 && (
            <Text c="dimmed" aria-hidden="true">
              └
            </Text>
          )}
          {hasChildren ? (
            <ActionIcon
              size="sm"
              variant="subtle"
              color="gray"
              aria-label={`${node.title} 하위 문서 ${open ? '접기' : '펼치기'}`}
              aria-expanded={open}
              aria-controls={open ? childListId : undefined}
              onClick={() => setOpen((v) => !v)}
            >
              <span aria-hidden="true">{open ? '▾' : '▸'}</span>
            </ActionIcon>
          ) : (
            <span aria-hidden="true" style={{ display: 'inline-block', width: 22, flexShrink: 0 }} />
          )}
          <Anchor component={Link} to={`/wikis/${node.wikiIdx}`} truncate>
            {node.title}
          </Anchor>
          {hasChildren && (
            <Text size="xs" c="dimmed" style={{ whiteSpace: 'nowrap' }}>
              하위 {node.children.length}건
            </Text>
          )}
          {node.commentCount > 0 && (
            <Text size="xs" c="dimmed">
              댓글 {node.commentCount}
            </Text>
          )}
          {node.format === 'GLIDER' && (
            <Badge size="xs" variant="light" color="gray">
              옛 형식
            </Badge>
          )}
        </Group>
        <Text size="sm" c="dimmed" style={{ whiteSpace: 'nowrap' }}>
          {node.authorNick ?? '-'} · {node.updatedAt.slice(0, 10)}
        </Text>
      </Group>
      {hasChildren && open && (
        <ul id={childListId} aria-label={`${node.title} 하위 문서`} style={{ listStyle: 'none', margin: 0, padding: 0 }}>
          {node.children.map((child) => (
            <TreeItem key={child.wikiIdx} node={child} depth={depth + 1} />
          ))}
        </ul>
      )}
    </li>
  );
}
