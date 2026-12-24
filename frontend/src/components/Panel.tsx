// 카드 머리 띠가 있는 상자 (101, R-101 D안): 회색 띠에 제목·오른쪽 동작(개수·더 보기 등), 아래 본문. 표는 flush로 여백 없이
import type { ReactNode } from 'react';
import { Paper } from '@mantine/core';

export function Panel({
  title,
  right,
  label,
  flush = false,
  children,
}: {
  title?: ReactNode;
  right?: ReactNode;
  /** 영역 이름(aria-label). 없으면 제목이 글자일 때 그 글자 */
  label?: string;
  /** 본문 여백 없이(표·줄 목록) */
  flush?: boolean;
  children: ReactNode;
}) {
  const name = label ?? (typeof title === 'string' ? title : undefined);
  return (
    <Paper withBorder component="section" aria-label={name} className="tw-panel">
      {(title || right) && (
        <div className="tw-panel-head">
          {title && <h3>{title}</h3>}
          {right && <div className="tw-panel-right">{right}</div>}
        </div>
      )}
      <div className={flush ? 'tw-panel-body flush' : 'tw-panel-body'}>{children}</div>
    </Paper>
  );
}
