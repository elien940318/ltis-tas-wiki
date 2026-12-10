<!--
title: [개선 보고서] R-051 일반 회원이 본인 위키 삭제
tags: 개선보고서, R-051, 삭제, 권한, SQL
by: t04.dev
stage: s09
req: R-051
summary: 처음 쓴 사람이 수정 권한이 있는 공간에서 자기 문서를 지움. 하위 글 안내, 삭제 이력(지운 회원·시각)
-->
# [개선 보고서] R-051 일반 회원이 본인 위키 삭제

| 항목 | 내용 |
|---|---|
| 요구사항 | R-051 (2026-11-26 접수 → 완료) |
| 작업 기록 | `sdd/02_plan/01_feature/43-author-wiki-delete.md`, `04_data/44-wiki-delete-columns.md` |
| 커밋 | `d1e574d`, `79b6b63` |
| 상태 | 완료 |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
- 일반 회원이 **본인이 쓴 위키를 지울 수 있게** 해 달라.

### 분석
- 지금은 등급 3·8·9이면서 공간 수정 권한이 있어야만 지울 수 있다. 원본(GLiDER)에도 작성자 삭제가 없었다.
- 정할 것 4가지를 사용자와 정했다.
  1. 누가: **처음 쓴 사람**(`WE_INS_USER`) + 그 공간 수정 권한
  2. 하위 글: 지우지 않고 남긴다(한 단계 위로). 확인 창에서 알린다.
  3. 행: 지우지 않는다. 기존 사용 여부(`N`) + 보호 코드 9로 숨기고, **지운 회원·시각**(`WE_DEL_USER`·`WE_DEL_DATE`, V7)만 남긴다.
  4. 관리자는 삭제 이력을 본다.

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 회원은 **잘못 쓴 자기 문서를 직접 지우고** 싶다(관리자에게 부탁하지 않고).
- 관리자는 **누가 언제 지웠는지** 알고 싶다.

### 증상과 재현
1. `user`로 자기가 쓴 문서를 연다.
2. 개선 전: 삭제 버튼이 없다(등급 1).

{{shot:delete-confirm|개선 후: 처음 쓴 사람(user)의 삭제 확인 창. 하위 글이 있으면 남는다고 알린다}}

### 흐름
```mermaid
flowchart TD
  A[삭제 누름] --> B{공간 수정 권한?}
  B -->|아니오| X[403]
  B -->|예| C{등급 3·8·9<br/>또는 처음 쓴 사람?}
  C -->|아니오| X
  C -->|예| D[확인 창: 하위 글 수 안내]
  D --> E["WE_USE_YN='N', 보호 코드 9<br/>WE_DEL_USER·WE_DEL_DATE 기록"]
  E --> F[보기·목록·검색·트리에서 빠짐]
  E --> G[관리자 삭제 이력]
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 일반 회원이 수정 권한이 있는 공간에서 처음 쓴 문서를 지울 수 있다. 남의 문서·수정 권한 없는 공간은 403 | 단위 테스트, 권한 행렬 |
| AC2 | 하위 글이 있으면 확인 창이 개수를 알리고, 하위 글은 남는다 | 브라우저 `wikidelete` |
| AC3 | 지운 행은 남고 지운 회원·시각이 적힌다. 관리자가 삭제 이력에서 본다 | DB, 관리자 화면 |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 본인 문서 삭제
1. `user`로 기능 시험 → "이동 시험 부모 B"(user가 씀)를 연다.
2. 삭제 → 지우기.
- 기대 결과: 공간 트리에서 사라진다.

### TC2. 하위 글 안내
1. "이동 시험 부모 A"를 열고 삭제를 누른다.
- 기대 결과: "하위 글이 2개 있습니다" 안내. 취소한다.

### TC3. 남의 문서
1. `user`로 admin이 쓴 문서를 연다.
- 기대 결과: 삭제 버튼이 없다. API로 보내도 403.

### TC4. 삭제 이력
1. `admin` → 관리자 → 위키 → 삭제 이력.
- 기대 결과: TC1 문서, 지운 회원 "사용자", 지운 시각.

## 5. 기능 명세 및 설계
### 바꾼 파일
- `WikiDeleteService`·`WikiDeleteDao`·`WikiDelete.xml`(새), `MarkdownWikiApiController`(`canDelete`), `AdminContent.xml`(삭제 이력), `V7__wiki_delete_flag.sql`·`V8__drop_wiki_del_yn.sql`

### 전후 비교 (Java)
```diff
- // 옛 판정: 등급 3·8·9만
- if (grade == 3 || grade == 8 || grade == 9) { ... }
+ /** 공간 수정 권한(canEdit)이 있을 때 등급 3·8·9 또는 처음 쓴 사람 */
+ public static boolean canDelete(MemberSessionVo user, Object authorIdx, boolean canEdit) {
+     if (!canEdit || user == null || user.isGuest()) return false;
+     Integer grade = user.getWeGrade();
+     if (grade != null && (grade == 3 || grade == 8 || grade == 9)) return true;
+     return authorIdx instanceof Number && user.getWeUserIdx() != null
+             && ((Number) authorIdx).intValue() == user.getWeUserIdx().intValue();
+ }
```
### 전후 비교 (SQL, 관리자 삭제 이력)
```diff
-  WHERE w.WE_DEL_YN = 'Y'                         -- 43: 새 플래그 컬럼(V7)
+  WHERE w.WE_USE_YN = 'N' AND w.WE_WIKI_PROTECT = '9'   -- 44: 기존 사용 여부로 되돌림(V8에서 플래그 삭제)
   ORDER BY w.WE_DEL_DATE DESC, w.WE_WIKI_IDX DESC LIMIT 200
```

## 6. 성능 목표 및 성공 지표
- 삭제 자체는 기본 키(`WE_WIKI_IDX`) 갱신이라 영향이 없다.
- 새로 생긴 쿼리는 관리자 삭제 이력이다(개선 전에는 화면이 없었다).

{{plan:r051-after}}

- 해석: `WE_WIKI`에 사용 여부·보호 코드 인덱스가 없어 전체 스캔이지만, 관리자만 가끔 여는 화면이고 `LIMIT 200`이다. 목표(관리자 화면 1초 안)를 넉넉히 만족한다.

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| 권한 표 | 위키 삭제: 처음 쓴 사람 추가 | 반영(`permission-matrix.md`) |
| 데이터 사전 | `WE_DEL_USER`·`WE_DEL_DATE`(V7) | 반영(`data-dictionary.md`) |
| 사용자 매뉴얼 "위키 삭제" | 본인 삭제와 하위 글 안내 | 반영(기본공간 16번 문서) |
| 관리자 매뉴얼 | 삭제 이력 화면 | 반영(`admin-guide.md`) |
