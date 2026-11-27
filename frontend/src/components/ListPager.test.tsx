import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MantineProvider } from '@mantine/core';
import { ListPager, useClientPaging } from './ListPager';

// 목록 페이지 나눔 공통 부품 (56-list-paging)

function List({ items, resetKey }: { items: number[]; resetKey?: string }) {
  const paging = useClientPaging(items, 'test', 20, resetKey ?? null);
  return (
    <>
      <p data-testid="shown">{paging.pageItems.join(',')}</p>
      <ListPager {...paging.pager} label="시험 페이지" />
    </>
  );
}

const range = (n: number) => Array.from({ length: n }, (_, i) => i + 1);

function renderList(items: number[], resetKey?: string) {
  return render(
    <MantineProvider env="test">
      <List items={items} resetKey={resetKey} />
    </MantineProvider>,
  );
}

function shown() {
  return screen.getByTestId('shown').textContent!.split(',').filter(Boolean).map(Number);
}

describe('ListPager', () => {
  beforeEach(() => window.localStorage.clear());
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('선택 상자는 페이지 번호의 오른쪽(뒤)에 있고, 선택지는 10·20·50·100', () => {
    renderList(range(45));
    const nav = screen.getByRole('button', { name: '3페이지' });
    const select = screen.getByRole('combobox', { name: '한 번에 볼 개수' }) as HTMLSelectElement;
    expect(nav.compareDocumentPosition(select) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(Array.from(select.options).map((o) => o.textContent)).toEqual(['10개씩', '20개씩', '50개씩', '100개씩']);
    expect(shown()).toEqual(range(20));
  });

  it('지워서 마지막 페이지가 비면 마지막 페이지로 당긴다', async () => {
    const user = userEvent.setup();
    const view = renderList(range(45));
    await user.click(screen.getByRole('button', { name: '3페이지' }));
    expect(shown()).toEqual([41, 42, 43, 44, 45]);
    view.rerender(
      <MantineProvider env="test">
        <List items={range(40)} />
      </MantineProvider>,
    );
    expect(shown()).toEqual(range(40).slice(20));
  });

  it('초기화 키(검색어 등)가 바뀌면 첫 페이지로', async () => {
    const user = userEvent.setup();
    const view = renderList(range(45), 'a');
    await user.click(screen.getByRole('button', { name: '2페이지' }));
    expect(shown()[0]).toBe(21);
    view.rerender(
      <MantineProvider env="test">
        <List items={range(45)} resetKey="b" />
      </MantineProvider>,
    );
    expect(shown()[0]).toBe(1);
  });

  it('브라우저 저장이 막혀도 기본값으로 동작하고 개수를 바꿀 수 있다', async () => {
    vi.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new Error('blocked');
    });
    vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new Error('blocked');
    });
    const user = userEvent.setup();
    renderList(range(45));
    expect(shown()).toHaveLength(20);
    await user.selectOptions(screen.getByRole('combobox', { name: '한 번에 볼 개수' }), '10');
    expect(shown()).toEqual(range(10));
  });

  it('저장된 값이 선택지가 아니면 기본값', () => {
    window.localStorage.setItem('taswiki.pageSize.test', '7');
    renderList(range(45));
    expect(shown()).toHaveLength(20);
  });
});
