<!--
title: [개선 보고서] R-062 위키 작성 중 임시 저장
tags: 개선보고서, R-062, 편집기, 임시저장
by: t02.devlead
stage: s12
req: R-062
summary: 쓰던 내용을 브라우저(localStorage)에 자동 저장, 다시 열면 불러오기·버리기 안내. 회원별 키, 14일
-->
# [개선 보고서] R-062 위키 작성 중 임시 저장

| 항목 | 내용 |
|---|---|
| 요구사항 | R-062 (2026-12-08, 페르소나 검토 D7) |
| 작업 기록 | `sdd/02_plan/02_screen/64-persona-screen-fixes.md` |
| 커밋 | `109d04c` |
| 상태 | 완료 |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
- 페르소나 검토 D7: "쓰다가 나가면 내용이 사라진다." 나갈 때 브라우저 경고는 이미 있지만, 탭이 닫히거나 세션이 끝나면 잃는다.

### 분석
- 서버에 임시 저장 테이블을 두면 스키마·API가 늘고 남은 초안 정리가 필요하다. **이 브라우저의 `localStorage`에만** 두기로 했다(서버·DB 변경 없음).
- 같은 PC를 다른 계정이 쓸 수 있으므로 키에 **회원 번호**를 넣고, 로그아웃하면 모두 지운다.
- 그 사이 다른 사람이 문서를 고쳤으면(리비전이 바뀜) 불러올 때 **덮어쓰기를 경고**한다.

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 작성자는 실수로 화면을 나가도 **쓰던 제목·본문·태그·첨부를 되살리고** 싶다.

### 증상과 재현
1. 기능 시험 → "임시 저장 연습 방법" → 수정, 본문에 한 줄을 덧붙인다.
2. 저장하지 않고 대시보드로 갔다가 다시 수정을 연다.
3. 개선 전: 덧붙인 줄이 사라졌다.

{{shot:draft|개선 후: 다시 열면 "임시 저장본이 있습니다" 안내와 불러오기·버리기}}

### 흐름
```mermaid
sequenceDiagram
  participant U as 작성자
  participant E as WikiEditPage
  participant L as localStorage
  U->>E: 입력
  E->>L: taswiki.draft.{회원}.wiki-{번호} 저장(잠시 뒤)
  U->>E: 저장하지 않고 나감
  U->>E: 다시 수정 열기
  E->>L: 읽기(14일 지난 것은 지움)
  E-->>U: 안내(리비전이 바뀌었으면 경고)
  alt 불러오기
    E->>E: 제목·본문·태그·첨부 되살림
  else 버리기 또는 저장 성공
    E->>L: 삭제
  end
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 쓰다가 저장하지 않고 나간 뒤 다시 열면 안내가 뜨고, 불러오기를 누르면 제목·본문·태그가 돌아온다 | 화면 테스트, 브라우저 `persona64` |
| AC2 | 버리기를 누르거나 저장에 성공하면 임시 저장본이 지워져 다시 열어도 안내가 없다 | 화면 테스트 |
| AC3 | 다른 회원에게 보이지 않고, 로그아웃하면 지워지며, 14일이 지나면 지워진다 | 단위 테스트 `wikiDraft.test.ts` |
| AC4 | 임시 저장 뒤 문서 리비전이 바뀌었으면 덮어쓰기를 경고한다 | 화면 테스트 |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 되살리기
1. `user`로 위 재현 1~2를 한다.
2. 안내의 **불러오기**를 누른다.
- 기대 결과: 덧붙인 줄이 본문에 있다.

### TC2. 버리기
1. TC1을 다시 하고 **버리기**를 누른다. 화면을 다시 연다.
- 기대 결과: 안내가 없다.

### TC3. 다른 계정
1. `user`로 쓰다가 나간 뒤 로그아웃, `tester1`로 같은 문서 수정을 연다.
- 기대 결과: 안내가 없다.

## 5. 기능 명세 및 설계
### 바꾼 파일
- `markdown/wikiDraft.ts`(새), `pages/WikiEditPage.tsx`, `layout/AppLayout.tsx`(로그아웃 때 `clearAllDrafts`)

### 전후 비교 (TypeScript)
```ts
// 위키 작성·수정 임시 저장 (64, R-062). 이 브라우저의 localStorage에만 둔다(서버·DB 변경 없음).
export const DRAFT_PREFIX = 'taswiki.draft.';
/** 이보다 오래된 임시 저장본은 읽을 때 지운다 */
export const DRAFT_MAX_AGE_MS = 14 * 24 * 60 * 60 * 1000;

export type DraftTarget = { kind: 'edit'; wikiIdx: number } | { kind: 'new'; spaceIdx: number; parentIdx?: number };
export function draftKey(userIdx: number, target: DraftTarget): string {
  const part = target.kind === 'edit' ? `wiki-${target.wikiIdx}` : `new-${target.spaceIdx}-${target.parentIdx ?? 0}`;
  return `${DRAFT_PREFIX}${userIdx}.${part}`;
}
```
```diff
  // AppLayout.tsx 로그아웃 버튼
  onClick={() => {
+   clearAllDrafts(); // 64(R-062): 같은 PC를 여럿이 쓸 수 있어 위키 임시 저장본을 지운다
    void logout();
  }}
```

## 6. 성능 목표 및 성공 지표
- 쿼리 변경 없음(서버 변경 없음).
- 성공 지표: 다시 열었을 때 안내 표시율 100%(브라우저 `persona64`), 저장 성공 뒤 남은 임시 저장본 0건.

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| UI 설계서(위키 편집) | 임시 저장 표시·복구 안내 | 반영 |
| 사용자 매뉴얼 "임시 저장" | 브라우저에만 있다는 주의 | 반영(기본공간 14번 문서) |
| 개인정보·보안 검토 | 로그아웃 때 삭제, 회원별 키 | 반영(`runtime-architecture.md`) |
