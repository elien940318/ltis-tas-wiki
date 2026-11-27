import { useState } from 'react';
import { Group, NativeSelect, Pagination } from '@mantine/core';

// 목록 페이지 나눔 공통 부품 (56-list-paging, R-055).
// 페이지 번호 맨 오른쪽에 한 번에 볼 개수 선택 상자를 둔다. 고른 개수는 화면마다 브라우저에 기억한다.

export const PAGE_SIZES = [10, 20, 50, 100] as const;
const STORAGE_PREFIX = 'taswiki.pageSize.';

function readSize(key: string, fallback: number) {
  try {
    const saved = Number(window.localStorage.getItem(STORAGE_PREFIX + key));
    return (PAGE_SIZES as readonly number[]).includes(saved) ? saved : fallback;
  } catch {
    return fallback;
  }
}

/** 화면 키마다 고른 개수. 저장이 막힌 브라우저에서는 기본값으로 동작한다 */
export function usePageSize(key: string, fallback = 20): [number, (size: number) => void] {
  const [size, setSize] = useState(() => readSize(key, fallback));
  const change = (next: number) => {
    setSize(next);
    try {
      window.localStorage.setItem(STORAGE_PREFIX + key, String(next));
    } catch {
      // 기억하지 못해도 이번 화면에서는 고른 개수로 보인다
    }
  };
  return [size, change];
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
 * 서버가 전부 준 목록을 화면에서 나눈다. resetKey(검색어·탭·조건)가 바뀌거나 개수를 바꾸면 첫 페이지로 간다.
 * 지워서 마지막 페이지가 비면 마지막 페이지로 당긴다.
 */
export function useClientPaging<T>(items: readonly T[] | undefined, key: string, fallback = 20, resetKey: unknown = null) {
  const [size, setSize] = usePageSize(key, fallback);
  const [state, setState] = useState<{ resetKey: unknown; page: number }>({ resetKey, page: 1 });
  const requested = Object.is(state.resetKey, resetKey) ? state.page : 1;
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
      onPage: (p: number) => setState({ resetKey, page: p }),
      onSize: (n: number) => {
        setSize(n);
        setState({ resetKey, page: 1 });
      },
    } satisfies ListPagerProps,
  };
}
