<!--
title: [개선 보고서] R-045 태그 구름·키워드 화면이 비어 있던 문제
tags: 개선보고서, R-045, 태그, SQL
by: admin
stage: s09
req: R-045
summary: 태그가 사용 안 함으로 저장되고 옛 구름이 권한을 보지 않던 문제. 쿼리 전후 실행 계획 비교
-->
# [개선 보고서] R-045 태그 구름·키워드 화면이 비어 있던 문제

| 항목 | 내용 |
|---|---|
| 요구사항 | R-045 (R-043 검증 중 발견, 2026-11-23 접수 → 2026-11-25 완료) |
| 요청 | 공간 권한(R-043) 검증 중 발견 |
| 작업 기록 | `sdd/02_plan/02_screen/34-wiki-list-screens.md` |
| 커밋 | `ba13324` |
| 상태 | 완료 |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
- 위키에 태그를 달아도 대시보드 태그 구름과 키워드 화면이 비어 있다.

### 분석
- 옛 저장 경로는 태그 행을 **사용 안 함(`WE_USE_YN='N'`)** 으로 넣었고, 구름 쿼리는 `'Y'`만 셌다. 그래서 비어 보였다.
- 옛 구름 쿼리(`CommonManage.getTagList`)는 문제가 하나 더 있었다.
  - 모든 **리비전**의 태그 행을 세서, 여러 번 고친 문서의 태그가 부풀려졌다.
  - **공간 권한을 보지 않아**, 볼 수 없는 공간의 태그 이름까지 드러났다(정보 노출).
- 마크다운 저장 경로(30)는 태그를 `'Y'`로 넣으므로, 집계 쿼리를 "지금 리비전 · 사용 중 문서 · 볼 수 있는 공간" 기준으로 새로 만든다.

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 회원은 **키워드 화면에서 많이 쓰인 태그와 문서 수**를 보고, 같은 주제의 문서를 모아 보고 싶다.
- 관리자는 권한이 없는 회원에게 **비공개 공간의 태그 이름이 보이지 않기**를 바란다.

### 증상과 재현
1. 태그 `배포`를 달아 위키를 저장한다.
2. 대시보드 태그 구름과 `/app/tags`를 연다. → 개선 전에는 비어 있었다.
3. 비공개 공간에만 있는 태그를 일반 회원으로 본다. → 개선 전 구름에는 그 이름이 보였다.

{{shot:tags|개선 후 키워드 화면(user 계정): 볼 수 있는 공간의 지금 리비전 기준 태그와 문서 수}}

### 흐름
```mermaid
flowchart LR
  A[위키 저장] -->|태그 Y로 저장| T[(WE_WIKI_TAG)]
  K[키워드 화면] --> API["GET /api/tags"]
  API --> Q{지금 리비전?<br/>사용 중 문서?<br/>볼 수 있는 공간?}
  Q -->|예| C[문서 수 집계]
  Q -->|아니오| X[제외]
  C --> K
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 태그를 단 문서를 저장하면 키워드 화면에 그 태그와 문서 수가 나온다 | 화면, `lists.sh` |
| AC2 | 같은 문서를 여러 번 고쳐도 문서 수는 1이다(지금 리비전만) | API |
| AC3 | 권한 없는 회원에게 비공개 공간의 태그 이름이 어디에도 없다 | `sdd/99_toolchain/wikilist/lists.sh` |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 태그 집계
1. `user`로 로그인해 기능 시험 공간에 태그 `시험태그`를 단 문서를 저장한다.
2. 메뉴 → 키워드를 연다.
- 기대 결과: `시험태그 1건`이 보인다.

### TC2. 리비전이 늘어도 1건
1. TC1 문서를 두 번 고쳐 저장한다(태그 그대로).
2. 키워드 화면을 다시 연다.
- 기대 결과: 여전히 `1건`.

### TC3. 비공개 공간의 태그
1. `admin`으로 `경영 지원 (관리자 전용)` 문서에 태그 `비공개태그`를 단다.
2. `user`로 키워드 화면을 연다.
- 기대 결과: `비공개태그`가 없다. `admin`에게는 보인다.

## 5. 기능 명세 및 설계
### 바꾼 파일
- `WikiList.xml`(새 `WikiList.tags`), `WikiListApiController`(`GET /api/tags`), `TagCountVo`, 화면 `TagsPage.tsx`

### 전후 비교 (SQL)
```diff
- <!-- CommonManage.getTagList: 최근 한 달, 모든 리비전, 공간 권한 없음 -->
- select we_tag as weTag, count(*) as tagCnt
-   from we_wiki_tag
-  where we_use_yn = 'Y' and we_ins_date >= #{month}
-  group by we_tag order by tagCnt desc, weTag limit #{maxLimit}
+ <!-- WikiList.tags: 지금 리비전·사용 중 문서·볼 수 있는 공간 -->
+ SELECT t.WE_TAG AS tag, COUNT(DISTINCT w.WE_WIKI_IDX) AS wikiCount
+   FROM WE_WIKI_TAG t
+   JOIN WE_WIKI w ON w.WE_WIKI_IDX = t.WE_WIKI_IDX AND w.WE_WIKI_REVISION = t.WE_WIKI_REVISION
+   JOIN WE_SPACE s ON s.WE_SPACE_IDX = w.WE_SPACE_IDX
+  WHERE t.WE_USE_YN = 'Y' AND w.WE_USE_YN = 'Y' AND s.WE_USE_YN = 'Y'
+    AND <include refid="SpaceManage.viewableSpace"><property name="spaceCol" value="w.WE_SPACE_IDX"/></include>
+  GROUP BY t.WE_TAG ORDER BY wikiCount DESC, t.WE_TAG LIMIT #{limit}
```

## 6. 성능 목표 및 성공 지표
- 목표: 키워드 화면 응답이 체감 지연 없이(100ms 안) 나온다.
- 같은 개발 DB에서 전후 쿼리를 각각 20회 실행해 비교했다.

**개선 전 (`CommonManage.getTagList`)**

{{plan:r045-before}}

**개선 후 (`WikiList.tags`, 보는 사람 user)**

{{plan:r045-after}}

- 해석
  - 개선 후 쿼리가 **더 느리다**. 정확성(지금 리비전)과 보안(공간 권한)을 위해 `WE_WIKI`·`WE_SPACE` 조인과 공간마다 권한 하위 쿼리가 붙었다.
  - `WE_WIKI_TAG`는 기본 키 말고 인덱스가 없다. 그래서 `t`가 전체 스캔(`type=ALL`)이다.
  - 지금 데이터 규모에서는 목표(100ms) 안이다.
- 후속 과제(제안): 문서가 수만 건이 되면 `WE_WIKI_TAG(WE_WIKI_IDX, WE_WIKI_REVISION)` 인덱스를 Flyway `V15`로 추가하고 다시 측정한다.

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| 사용자 매뉴얼 "태그와 키워드 화면" | 지금 리비전·볼 수 있는 공간 기준으로 센다는 설명 | 반영(기본공간 11번 문서) |
| 화면 설계서 키워드 화면 | 옛 JSP 구름 → React 목록(문서 수) | 반영(`01_planning/02_screen`) |
| 권한 표 | 키워드 API도 공간 권한을 따름 | 반영(`permission-matrix.md`) |
