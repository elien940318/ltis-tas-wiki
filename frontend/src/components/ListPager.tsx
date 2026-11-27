import { useState, useSyncExternalStore } from 'react';
import { Group, NativeSelect, Pagination } from '@mantine/core';

// 목록 페이지 나눔 공통 부품 (56-list-paging, 57-page-size-global, R-055).
// 페이지 번호 맨 오른쪽에 한 번에 볼 개수 선택 상자를 둔다.
// 처음은 20건이고, 어느 목록에서든 마지막으로 고른 값을 브라우저(localStorage)에 하나만 두어 모든 목록에 쓴다(57).

export const PAGE_SIZES = [10, 20, 50, 100] as const;
export const DEFAULT_PAGE_SIZE = 20;
export const PAGE_SIZE_STORAGE_KEY = 'taswiki.pageSize';

const listeners = new Set<() => void>();
let memory: number | null = null; // 저장이 막힌 브라우저에서만 쓴다(이번 창에서는 고른 값으로 보이게)

function isPageSize(n: number) {
  return (PAGE_SIZES as readonly number[]).includes(n);
}

function readSize(): number {
  try {
    const saved = Number(window.localStorage.getItem(PAGE_SIZE_STORAGE_KEY));
    if (isPageSize(saved)) return saved;
  } catch {
    // 아래 기본값
  }
  return memory ?? DEFAULT_PAGE_SIZE;
}

function writeSize(next: number) {
  try {
    window.localStorage.setItem(PAGE_SIZE_STORAGE_KEY, String(next));
    memory = null;
  } catch {
    memory = next; // 기억하지 못해도 이번 창에서는 고른 개수로 보인다
  }
  listeners.forEach((l) => l());
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  // 다른 탭에서 바꾼 값도 따른다
  const onStorage = (e: StorageEvent) => {
    if (e.key === PAGE_SIZE_STORAGE_KEY) listener();
  };
  window.addEventListener('storage', onStorage);
  return () => {
    listeners.delete(listener);
    window.removeEventListener('storage', onStorage);
  };
}

/** 모든 목록이 함께 쓰는 한 번에 볼 개수. 처음 20, 바꾸면 모든 목록에 바로 반영된다 */
export function usePageSize(): [number, (size: number) => void] {
  const size = useSyncExternalStore(subscribe, readSize, () => DEFAULT_PAGE_SIZE);
  return [size, writeSize];
}

/** 시험용: 기억한 값을 지운다 */
export function resetPageSizeMemory() {
  memory = null;
}

export interface ListPagerProps {
  /** 전체 건수. 가장 작은 선택지 이하면 아무것도 그리지 않는다 */
  total: number;
  page: number;
  totalPages: number;
  onPage: (page: number) => void;
  size: number;
  onSize: (size: number) => void;
  /** 페이지 번호의 접근성 이름 */
  label?: string;
}

export function ListPager({ total, page, totalPages, onPage, size, onSize, label = '페이지' }: ListPagerProps) {
  if (total <= PAGE_SIZES[0]) return null;
  return (
    <Group justify="center" gap="md" wrap="wrap">
      {totalPages > 1 && (
        <Pagination
          aria-label={label}
          total={totalPages}
          value={page}
          onChange={onPage}
          getControlProps={(control) => ({ 'aria-label': control === 'previous' ? '이전 페이지' : control === 'next' ? '다음 페이지' : control })}
          getItemProps={(p) => ({ 'aria-label': `${p}페이지` })}
        />
      )}
      <NativeSelect
        aria-label="한 번에 볼 개수"
        size="xs"
        w={96}
        value={String(size)}
        onChange={(e) => onSize(Number(e.currentTarget.value))}
        data={PAGE_SIZES.map((n) => ({ value: String(n), label: `${n}개씩` }))}
      />
    </Group>
  );
}

/**
 * 서버가 전부 준 목록을 화면에서 나눈다. resetKey(검색어·탭·조건)가 바뀌거나 개수가 바뀌면 첫 페이지로 간다.
 * 지워서 마지막 페이지가 비면 마지막 페이지로 당긴다.
 */
export function useClientPaging<T>(items: readonly T[] | undefined, resetKey: unknown = null) {
  const [size, setSize] = usePageSize();
  const [state, setState] = useState<{ resetKey: unknown; size: number; page: number }>({ resetKey, size, page: 1 });
  const requested = Object.is(state.resetKey, resetKey) && state.size === size ? state.page : 1;
  const total = items?.length ?? 0;
  const totalPages = Math.max(1, Math.ceil(total / size));
  const page = Math.min(requested, totalPages);
  const pageItems = items ? items.slice((page - 1) * size, page * size) : [];
  return {
    pageItems,
    pager: {
      total,
      page,
      totalPages,
      size,
      onPage: (p: number) => setState({ resetKey, size, page: p }),
      onSize: (n: number) => {
        setSize(n);
        setState({ resetKey, size: n, page: 1 });
      },
    } satisfies ListPagerProps,
  };
}
