// 왼쪽 세로 메뉴 레이아웃 (101, R-101 D안): 내 정보·관리자 화면. 묶음 이름 아래 링크들, 지금 화면은 굵게·파란 막대
import type { ReactNode } from 'react';
import { NavLink } from 'react-router';

export interface SideNavItem {
  to: string;
  label: string;
  icon?: ReactNode;
  /** 하위 주소에서는 켜지지 않게(첫 화면 등) */
  end?: boolean;
}

export interface SideNavGroup {
  label?: string;
  items: SideNavItem[];
}

export function SideNavLayout({ label, groups, children }: { label: string; groups: SideNavGroup[]; children: ReactNode }) {
  return (
    <div className="tw-side">
      <nav className="tw-side-nav" aria-label={label}>
        {groups.map((g, i) => (
          <div key={g.label ?? i} style={{ display: 'contents' }}>
            {g.label && (
              <div className={i === 0 ? 'tw-side-group first' : 'tw-side-group'} aria-hidden>
                {g.label}
              </div>
            )}
            {g.items.map((m) => (
              <NavLink key={m.to} to={m.to} end={m.end} className={({ isActive }) => (isActive ? 'active' : undefined)}>
                {m.icon}
                {m.label}
              </NavLink>
            ))}
          </div>
        ))}
      </nav>
      <div style={{ minWidth: 0 }}>{children}</div>
    </div>
  );
}
