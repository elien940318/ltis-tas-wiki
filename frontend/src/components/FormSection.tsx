// 폼 구획 (101, R-101 D안): 왼쪽 구획 제목·설명, 오른쪽 입력. 구획 사이에 선. 공간 만들기·설정, 프로필에서 쓴다
import type { ReactNode } from 'react';

export function FormSection({ title, description, children }: { title: string; description?: ReactNode; children: ReactNode }) {
  return (
    <section className="tw-fsec" aria-label={title}>
      <div>
        <h3>{title}</h3>
        {description && <p>{description}</p>}
      </div>
      <div style={{ minWidth: 0 }}>{children}</div>
    </section>
  );
}

/** 아래에 붙는 저장 막대: 왼쪽 안내(있으면), 오른쪽 버튼 */
export function SaveBar({ note, children }: { note?: ReactNode; children: ReactNode }) {
  return (
    <div className="tw-savebar">
      {note && <span style={{ fontSize: 12.5, color: 'var(--tw-mute)' }}>{note}</span>}
      <div style={{ flex: 1 }} />
      {children}
    </div>
  );
}
