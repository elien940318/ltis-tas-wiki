// 화면 머리 (101, R-101 D안): 경로(있으면)·제목·설명 한 줄·오른쪽 주 동작, 아래 선. 화면마다 제목(h2)은 이것 하나
import type { ReactNode } from 'react';
import { Text, Title } from '@mantine/core';
import { IconChevronRight } from '../icons';

export function PageHeader({
  title,
  description,
  actions,
  crumbs,
}: {
  title: ReactNode;
  description?: ReactNode;
  actions?: ReactNode;
  /** 제목 위 경로(링크들). 사이에 › 를 넣는다 */
  crumbs?: ReactNode[];
}) {
  return (
    <div className="tw-ph">
      <div style={{ minWidth: 0 }}>
        {crumbs && crumbs.length > 0 && (
          <div className="tw-ph-crumb">
            {crumbs.map((c, i) => (
              <span key={i} style={{ display: 'contents' }}>
                {i > 0 && <IconChevronRight size={13} stroke={1.8} aria-hidden />}
                {c}
              </span>
            ))}
          </div>
        )}
        <Title order={2} fz={21} style={{ letterSpacing: '-0.4px' }}>
          {title}
        </Title>
        {description && (
          <Text size="sm" c="dimmed" mt={3}>
            {description}
          </Text>
        )}
      </div>
      {actions && <div className="tw-ph-actions">{actions}</div>}
    </div>
  );
}
