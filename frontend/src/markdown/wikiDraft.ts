// 위키 작성·수정 임시 저장 (64, R-062). 이 브라우저의 localStorage에만 둔다(서버·DB 변경 없음).
// 키에 회원 번호를 넣어 같은 PC의 다른 계정에 보이지 않게 하고, 로그아웃하면 모두 지운다(clearAllDrafts).
// 저장소를 쓸 수 없으면(사생활 보호 모드, 용량 초과) 조용히 넘어간다. 나갈 때 경고(beforeunload)는 그대로 있다.

export const DRAFT_PREFIX = 'taswiki.draft.';
/** 이보다 오래된 임시 저장본은 읽을 때 지운다 */
export const DRAFT_MAX_AGE_MS = 14 * 24 * 60 * 60 * 1000;

export interface WikiDraft {
  title: string;
  markdown: string;
  tags: string[];
  /** 이번 편집에서 올린 임시 첨부의 저장 이름(저장할 때 uploads로 보내야 위키에 붙는다, 32) */
  uploads: string[];
  /** 수정: 편집을 시작한 리비전 */
  baseRevision?: number;
  /** 저장 시각(ms) */
  savedAt: number;
}

export type DraftTarget = { kind: 'edit'; wikiIdx: number } | { kind: 'new'; spaceIdx: number; parentIdx?: number };

export function draftKey(userIdx: number, target: DraftTarget): string {
  const part = target.kind === 'edit' ? `wiki-${target.wikiIdx}` : `new-${target.spaceIdx}-${target.parentIdx ?? 0}`;
  return `${DRAFT_PREFIX}${userIdx}.${part}`;
}

function isDraft(value: unknown): value is WikiDraft {
  if (!value || typeof value !== 'object') return false;
  const d = value as Record<string, unknown>;
  return (
    typeof d.title === 'string' &&
    typeof d.markdown === 'string' &&
    Array.isArray(d.tags) &&
    d.tags.every((t) => typeof t === 'string') &&
    Array.isArray(d.uploads) &&
    d.uploads.every((u) => typeof u === 'string') &&
    typeof d.savedAt === 'number' &&
    (d.baseRevision === undefined || typeof d.baseRevision === 'number')
  );
}

export function readDraft(key: string, now = Date.now()): WikiDraft | null {
  try {
    const raw = window.localStorage.getItem(key);
    if (raw === null) return null;
    const value: unknown = JSON.parse(raw);
    if (!isDraft(value) || now - value.savedAt > DRAFT_MAX_AGE_MS) {
      window.localStorage.removeItem(key);
      return null;
    }
    return value;
  } catch {
    return null;
  }
}

export function writeDraft(key: string, draft: WikiDraft): boolean {
  try {
    window.localStorage.setItem(key, JSON.stringify(draft));
    return true;
  } catch {
    return false;
  }
}

export function removeDraft(key: string) {
  try {
    window.localStorage.removeItem(key);
  } catch {
    // 지우지 못해도 14일 뒤 읽을 때 지운다
  }
}

/** 이 브라우저의 위키 임시 저장본을 모두 지운다(로그아웃) */
export function clearAllDrafts() {
  try {
    const keys: string[] = [];
    for (let i = 0; i < window.localStorage.length; i++) {
      const key = window.localStorage.key(i);
      if (key?.startsWith(DRAFT_PREFIX)) keys.push(key);
    }
    keys.forEach((key) => window.localStorage.removeItem(key));
  } catch {
    // 저장소를 쓸 수 없으면 지울 것도 없다
  }
}
