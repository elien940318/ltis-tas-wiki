import { afterEach, describe, expect, it } from 'vitest';
import { DRAFT_MAX_AGE_MS, clearAllDrafts, draftKey, readDraft, removeDraft, writeDraft, type WikiDraft } from './wikiDraft';

const draft = (over: Partial<WikiDraft> = {}): WikiDraft => ({
  title: '제목',
  markdown: '본문',
  tags: ['SR'],
  uploads: [],
  savedAt: 1_000_000,
  ...over,
});

describe('위키 임시 저장(64, R-062)', () => {
  afterEach(() => window.localStorage.clear());

  it('키는 회원 번호와 대상(수정·새 글·하위 글)으로 나뉜다', () => {
    expect(draftKey(2, { kind: 'edit', wikiIdx: 7 })).toBe('taswiki.draft.2.wiki-7');
    expect(draftKey(2, { kind: 'new', spaceIdx: 1 })).toBe('taswiki.draft.2.new-1-0');
    expect(draftKey(2, { kind: 'new', spaceIdx: 1, parentIdx: 7 })).toBe('taswiki.draft.2.new-1-7');
    expect(draftKey(3, { kind: 'edit', wikiIdx: 7 })).not.toBe(draftKey(2, { kind: 'edit', wikiIdx: 7 }));
  });

  it('저장한 것을 읽고, 지우면 없다. 다른 회원의 키로는 읽히지 않는다', () => {
    const key = draftKey(2, { kind: 'edit', wikiIdx: 7 });
    expect(writeDraft(key, draft({ baseRevision: 3 }))).toBe(true);
    expect(readDraft(key, 1_000_001)).toEqual(draft({ baseRevision: 3 }));
    expect(readDraft(draftKey(3, { kind: 'edit', wikiIdx: 7 }), 1_000_001)).toBeNull();
    removeDraft(key);
    expect(readDraft(key, 1_000_001)).toBeNull();
  });

  it('14일이 지났거나 형식이 깨진 임시 저장본은 읽을 때 지운다', () => {
    const key = draftKey(2, { kind: 'new', spaceIdx: 1 });
    writeDraft(key, draft());
    expect(readDraft(key, 1_000_000 + DRAFT_MAX_AGE_MS)).not.toBeNull();
    expect(readDraft(key, 1_000_001 + DRAFT_MAX_AGE_MS)).toBeNull();
    expect(window.localStorage.getItem(key)).toBeNull();
    window.localStorage.setItem(key, '{"title":1}');
    expect(readDraft(key)).toBeNull();
    expect(window.localStorage.getItem(key)).toBeNull();
    window.localStorage.setItem(key, '깨진 JSON');
    expect(readDraft(key)).toBeNull();
  });

  it('로그아웃(전체 지우기)은 임시 저장본만 지우고 다른 설정은 남긴다', () => {
    writeDraft(draftKey(2, { kind: 'edit', wikiIdx: 7 }), draft());
    writeDraft(draftKey(3, { kind: 'new', spaceIdx: 1 }), draft());
    window.localStorage.setItem('taswiki.editorView', 'edit');
    clearAllDrafts();
    expect(window.localStorage.length).toBe(1);
    expect(window.localStorage.getItem('taswiki.editorView')).toBe('edit');
  });
});
