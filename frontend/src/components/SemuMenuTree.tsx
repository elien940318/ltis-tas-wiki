// 대시보드 "메뉴별 위키" 상자 (96-semu-menu-tree, R-096). WE_SEMU_MENU 메뉴를 트리로 보여 주고(Mantine Tree, jstree 대신),
// 한 번 누르면 선택(하위가 있으면 펼침·접힘), 더블클릭하면 연결 위키로 이동한다. 위쪽 칸에서 고른 메뉴의 위키 번호를 저장한다.
// 상자 자체도 접고 펼치며, 그 상태는 이 브라우저(localStorage)에 기억한다.
import { type CSSProperties, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router';
import {
  Button,
  Collapse,
  Group,
  Loader,
  Paper,
  Text,
  TextInput,
  Title,
  Tree,
  getTreeExpandedState,
  useTree,
  type TreeNodeData,
} from '@mantine/core';
import { notifications } from '@mantine/notifications';
import { ApiError } from '../api/client';
import { type SemuMenu, useSaveSemuMenuWiki, useSemuMenus } from '../api/semuMenus';
import { QueryError } from './QueryError';

export const SEMU_TREE_OPEN_KEY = 'taswiki.semuTree.open';
/** 처음 펼쳐 두는 깊이(맨 위가 1) */
const INITIAL_DEPTH = 2;
/** 처음 그릴 노드 수 한도(97, R-097): 메뉴가 많으면 펼치는 깊이를 줄여 첫 화면을 빨리 그린다. 1,131개를 모두 그리면 2초쯤 걸렸다 */
export const INITIAL_VISIBLE_LIMIT = 200;

/** 트리에 보이는 메뉴 이름: 메뉴 번호가 있으면 [번호]이름 */
export function menuLabel(menu: SemuMenu): string {
  const name = menu.name ?? menu.menuId;
  return menu.menuNo ? `[${menu.menuNo}]${name}` : name;
}

/** 마우스를 올리면 보이는 글(97, R-097): 한 줄에서 잘린 긴 이름도 전체를 보여 준다. 노드가 많아도 가볍게 브라우저 기본 title을 쓴다 */
export function menuTitle(menu: SemuMenu): string {
  const label = menuLabel(menu);
  return menu.wikiIdx ? `${label} (위키 ${menu.wikiIdx})\n더블클릭하면 위키로 이동` : label;
}

/** 평평한 목록 → 트리. 부모가 없거나 목록에 없는 메뉴는 맨 위. 목록의 순서(서버 정렬)를 그대로 쓴다 */
export function buildMenuTree(menus: SemuMenu[]): TreeNodeData[] {
  const nodes = new Map<string, TreeNodeData>();
  for (const m of menus) {
    nodes.set(m.menuId, { value: m.menuId, label: menuLabel(m), children: [] });
  }
  const roots: TreeNodeData[] = [];
  for (const m of menus) {
    const node = nodes.get(m.menuId)!;
    const parent = m.parentId && m.parentId !== m.menuId ? nodes.get(m.parentId) : undefined;
    (parent ? parent.children! : roots).push(node);
  }
  return roots;
}

// 노드 모양(97, R-097): 노드가 1천 개를 넘을 수 있어 Mantine Group·Text 대신 일반 요소와 Mantine CSS 변수로 그린다
const NODE_STYLE: CSSProperties = { display: 'flex', alignItems: 'center', gap: 6, cursor: 'pointer', userSelect: 'none' };
const NODE_TEXT_STYLE: CSSProperties = {
  fontSize: 'var(--mantine-font-size-sm)',
  lineHeight: 'var(--mantine-line-height-sm)',
  overflow: 'hidden',
  textOverflow: 'ellipsis',
  whiteSpace: 'nowrap',
  minWidth: 0,
};
const NODE_TEXT_SELECTED_STYLE: CSSProperties = { ...NODE_TEXT_STYLE, fontWeight: 700 };
const WIKI_NO_STYLE: CSSProperties = { fontSize: 'var(--mantine-font-size-xs)', color: 'var(--mantine-color-blue-text)', marginLeft: 4 };

/** 처음 펼칠 깊이: maxDepth까지 한 단계씩 펼치되 보이는 노드가 limit을 넘기 전에 멈춘다 */
export function initialExpandDepth(nodes: TreeNodeData[], maxDepth: number, limit: number): number {
  let depth = 0;
  let level = nodes;
  let visible = nodes.length;
  while (depth < maxDepth) {
    const next = level.flatMap((n) => n.children ?? []);
    if (next.length === 0 || visible + next.length > limit) break;
    visible += next.length;
    level = next;
    depth += 1;
  }
  return depth;
}

/** 깊이 depth까지의 노드 값(처음 펼침) */
function valuesToDepth(nodes: TreeNodeData[], depth: number): string[] {
  if (depth <= 0) return [];
  return nodes.flatMap((n) => [n.value, ...valuesToDepth(n.children ?? [], depth - 1)]);
}

function readOpen(): boolean {
  return window.localStorage.getItem(SEMU_TREE_OPEN_KEY) !== 'false';
}

export function SemuMenuTree() {
  const menus = useSemuMenus();
  const save = useSaveSemuMenuWiki();
  const navigate = useNavigate();
  const tree = useTree();
  const [open, setOpen] = useState(readOpen);
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [wikiInput, setWikiInput] = useState('');

  const byId = useMemo(() => new Map((menus.data ?? []).map((m) => [m.menuId, m])), [menus.data]);
  const data = useMemo(() => buildMenuTree(menus.data ?? []), [menus.data]);
  const selected = selectedId ? byId.get(selectedId) : undefined;

  // 처음 받았을 때만 2단계까지 펼친다(메뉴가 많으면 덜 펼침. 저장 뒤 다시 읽어도 사용자가 펼친 상태를 지킨다)
  const [initialized, setInitialized] = useState(false);
  useEffect(() => {
    if (!initialized && menus.isSuccess) {
      tree.setExpandedState(getTreeExpandedState(data, valuesToDepth(data, initialExpandDepth(data, INITIAL_DEPTH, INITIAL_VISIBLE_LIMIT))));
      setInitialized(true);
    }
  }, [initialized, menus.isSuccess, data, tree]);

  function toggleOpen() {
    setOpen((v) => {
      window.localStorage.setItem(SEMU_TREE_OPEN_KEY, String(!v));
      return !v;
    });
  }

  function choose(menu: SemuMenu) {
    setSelectedId(menu.menuId);
    setWikiInput(menu.wikiIdx ? String(menu.wikiIdx) : '');
  }

  function go(menu: SemuMenu) {
    if (menu.wikiIdx) {
      void navigate(`/wikis/${menu.wikiIdx}`);
    } else {
      notifications.show({ color: 'gray', title: '연결된 위키가 없습니다', message: `${menuLabel(menu)}에 위키 번호를 저장하면 이동할 수 있습니다.` });
    }
  }

  const trimmed = wikiInput.trim();
  const inputValid = trimmed === '' || /^[1-9][0-9]{0,8}$/.test(trimmed);

  function submit() {
    if (!selected || !inputValid) return;
    const wikiIdx = trimmed === '' ? null : Number(trimmed);
    save.mutate(
      { menuId: selected.menuId, wikiIdx },
      {
        onSuccess: () =>
          notifications.show({
            color: 'teal',
            title: '저장했습니다',
            message: wikiIdx ? `${menuLabel(selected)} → 위키 ${wikiIdx}` : `${menuLabel(selected)}의 연결을 지웠습니다.`,
          }),
        onError: (error) =>
          notifications.show({ color: 'red', title: '저장하지 못했습니다', message: error instanceof ApiError ? error.message : '다시 시도하세요.' }),
      },
    );
  }

  return (
    <Paper withBorder p="md" component="section" aria-label="메뉴별 위키">
      <Group justify="space-between" mb={open ? 'sm' : 0} wrap="nowrap">
        <Title order={3} size="h4">
          메뉴별 위키
        </Title>
        <Group gap="xs" wrap="nowrap">
          {open && data.length > 0 && (
            <>
              <Button size="compact-xs" variant="subtle" onClick={() => tree.expandAllNodes()}>
                모두 펼치기
              </Button>
              <Button size="compact-xs" variant="subtle" onClick={() => tree.collapseAllNodes()}>
                모두 접기
              </Button>
            </>
          )}
          <Button size="compact-xs" variant="light" aria-expanded={open} aria-controls="semu-menu-tree-body" onClick={toggleOpen}>
            {open ? '접기' : '펼치기'}
          </Button>
        </Group>
      </Group>
      <Collapse expanded={open} id="semu-menu-tree-body">
        {menus.isPending ? (
          <Group justify="center">
            <Loader size="sm" />
          </Group>
        ) : menus.isError ? (
          <QueryError error={menus.error} onRetry={() => void menus.refetch()} />
        ) : data.length === 0 ? (
          <Text size="sm" c="dimmed">
            등록된 메뉴가 없습니다.
          </Text>
        ) : (
          <>
            <Group gap="xs" align="flex-end" mb="sm" wrap="wrap">
              <TextInput label="선택메뉴명" size="xs" readOnly value={selected ? menuLabel(selected) : ''} placeholder="메뉴를 고르세요" style={{ flex: 2, minWidth: 160 }} />
              <TextInput label="메뉴ID" size="xs" readOnly value={selected?.menuId ?? ''} style={{ flex: 1, minWidth: 120 }} />
              <TextInput
                label="위키번호"
                size="xs"
                value={wikiInput}
                disabled={!selected}
                inputMode="numeric"
                error={inputValid ? undefined : '숫자만'}
                onChange={(e) => setWikiInput(e.currentTarget.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') submit();
                }}
                style={{ width: 110 }}
              />
              <Button size="xs" onClick={submit} disabled={!selected || !inputValid} loading={save.isPending}>
                저장
              </Button>
            </Group>
            <div style={{ maxHeight: 480, overflow: 'auto' }}>
              <Tree
                data={data}
                tree={tree}
                withLines
                selectOnClick
                aria-label="메뉴 트리"
                renderNode={({ node, expanded, hasChildren, selected: isSelected, elementProps }) => {
                  const menu = byId.get(node.value)!;
                  return (
                    <div
                      {...elementProps}
                      onClick={(e) => {
                        elementProps.onClick(e);
                        choose(menu);
                      }}
                      onDoubleClick={() => go(menu)}
                      title={menuTitle(menu)}
                      style={{ ...elementProps.style, ...NODE_STYLE }}
                    >
                      <span aria-hidden="true">{hasChildren ? (expanded ? '📂' : '📁') : '📄'}</span>
                      <span style={isSelected ? NODE_TEXT_SELECTED_STYLE : NODE_TEXT_STYLE}>
                        {menuLabel(menu)}
                        {menu.wikiIdx ? <span style={WIKI_NO_STYLE}>(위키 {menu.wikiIdx})</span> : null}
                      </span>
                    </div>
                  );
                }}
              />
            </div>
          </>
        )}
      </Collapse>
    </Paper>
  );
}
