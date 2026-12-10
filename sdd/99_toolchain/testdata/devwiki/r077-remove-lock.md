<!--
title: [개선 보고서] R-077 위키 잠금 기능 삭제
tags: 개선보고서, R-077, 삭제, 위키
by: admin
stage: s13
req: R-077
summary: 잠금 버튼·잠김 표시·잠금 API·잠긴 문서 수정 제한을 지우고, 잠긴 문서를 V14로 일반 상태로
-->
# [개선 보고서] R-077 위키 잠금 기능 삭제

| 항목 | 내용 |
|---|---|
| 요구사항 | R-077 (2026-12-09) |
| 작업 기록 | `sdd/02_plan/01_feature/76-remove-wiki-lock.md` |
| 커밋 | `bbd4a10` |
| 상태 | 완료 |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
- "위키 위에 잠금 버튼은 뭐야?" → "잠금 기능은 누가 사용할 수 있어?" → **"잠금 기능은 싹 지워버리자. 필요없는 기능같고 있어봤자 사용자 혼동만 온다."**

### 분석
- 잠금은 원본(GLiDER)의 보호 코드 2였다. 등급 3·8·9가 잠그면 등급 3 미만은 고칠 수 없었다.
- 공간 수정 권한(보기·수정 분리)과 겹쳐서 "왜 수정이 안 되지?"라는 혼동을 만들었다.
- 지울 범위: 보기 화면 "잠금" 버튼·"잠김" 표시, 잠금 API(`PUT /api/wikis/{n}/protect`), 서버의 잠긴 문서 수정 거절, 관리자 상태 선택지 "보호".
- 이미 잠긴 문서는 그대로 두면 상태만 이상하게 남으므로 **Flyway V14로 일반 상태(0)** 로 되돌린다. 보호 코드 9(관리자 삭제)는 그대로 쓴다.

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 회원은 **공간 수정 권한만 보면** 문서를 고칠 수 있는지 알 수 있기를 바란다.

### 증상과 재현
1. 개선 전: 등급 3 회원이 문서를 잠그면, 같은 공간 수정 권한이 있는 등급 1 회원에게 수정 버튼이 사라졌다. 이유를 알 수 없었다.
2. 개선 후: 문서 동작 줄에 잠금 버튼이 없고, 수정 버튼은 공간 수정 권한만 따른다.

{{shot:wiki-actions|개선 후 위키 보기 문서 동작 줄: 수정·공감·즐겨찾기·신고·하위 글·리비전·인쇄·HTML 저장·전체 화면·이동·삭제(잠금 없음)}}

### 흐름
```mermaid
flowchart LR
  subgraph 전
    A1[수정 요청] --> B1{공간 수정 권한?} -->|예| C1{"잠김(코드 2)?"}
    C1 -->|예| D1{등급 3 이상?} -->|아니오| X1[403]
  end
  subgraph 후
    A2[수정 요청] --> B2{공간 수정 권한?} -->|예| OK2[수정]
  end
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 보기 화면에 잠금 버튼·잠김 표시가 없다 | 화면 테스트 |
| AC2 | 잠금 API가 없다(404) | `permission/write.sh` |
| AC3 | 예전에 잠긴 문서도 공간 수정 권한이 있으면 등급 1이 고칠 수 있다(`canEdit` true) | API |
| AC4 | DB에 보호 코드 2인 사용 중 문서가 0건, 관리자 상태 선택지에 "보호"가 없다(2를 보내면 400) | DB, `AdminContentServiceTest` |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 화면
1. 아무 문서나 연다.
- 기대 결과: 문서 동작 줄에 "잠금"이 없다.

### TC2. API
1. `PUT /api/wikis/{n}/protect`(CSRF 토큰 포함).
- 기대 결과: 404.

### TC3. 예전 잠긴 문서
1. 마이그레이션 전 잠겨 있던 문서를 등급 1(수정 권한 있음)로 연다.
- 기대 결과: 수정 버튼이 있고 저장된다.

## 5. 기능 명세 및 설계
### 바꾼 파일
- 서버: `WikiApiController`(잠금 API 삭제), `MarkdownWikiApiController`, `MarkdownWikiService`, `WikiFunctionService(Impl)`, `MarkdownWiki.xml`, `AdminContentService`
- 화면: `WikiViewPage.tsx`, `WikiEditPage.tsx`, `api/wiki.ts`, `api/admin.ts`
- 스키마: `V14__remove_wiki_lock.sql`

### 전후 비교 (Java)
```diff
- boolean locked = MarkdownWikiService.isProtected(row.get("protect"));
- data.put("locked", locked);
- // 잠긴 문서는 등급 3 이상만 수정(31, 서버도 PUT에서 검사)
- data.put("canEdit", canEdit && (!locked || MarkdownWikiService.canEditProtected(loginUser)));
- Integer grade = loginUser.getWeGrade();
- data.put("canManage", canEdit && grade != null && (grade == 3 || grade == 8 || grade == 9));
+ // 위키 잠금은 R-077에서 지웠다. 수정은 공간 수정 권한만 본다
+ data.put("canEdit", canEdit);
```
```diff
  // MarkdownWikiService.update
- if (isProtected(current.get("protect")) && !canEditProtected(user)) {
-     throw new ApiException(403, "FORBIDDEN", "잠긴 문서는 수정할 수 없습니다.");
- }
```
### 스키마 (SQL)
```sql
-- V14__remove_wiki_lock.sql: 잠금(보호 코드 2)을 없앤다. 사용 중 문서만, 삭제(9)는 그대로
UPDATE WE_WIKI SET WE_WIKI_PROTECT = '0' WHERE WE_WIKI_PROTECT = '2' AND WE_USE_YN = 'Y';
```

## 6. 성능 목표 및 성공 지표
- 조회 쿼리는 `protect` 컬럼 하나를 덜 읽을 뿐 실행 계획이 같다(기본 키 조회). 비교 대상이 아니다.
- V14는 한 번만 실행된다(개발 DB에서 잠긴 문서 3건 → 0건).
- 성공 지표: 잠금 관련 코드·API 0건(참조 검색), 잠긴 문서 0건.

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| 권한 표 | 잠금 행 삭제 | 반영(`permission-matrix.md`) |
| 데이터 사전 | 보호 코드 2 없음, V14 | 반영(`data-dictionary.md`, `schema-management.md`) |
| API 규칙 | 잠금 API 삭제 | 반영(`api-conventions.md`) |
| 관리자 매뉴얼 | 위키 상태 선택지에서 "보호" 삭제 | 반영(`admin-guide.md`) |
