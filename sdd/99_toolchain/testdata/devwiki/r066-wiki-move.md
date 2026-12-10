<!--
title: [개선 보고서] R-066 위키 이동(다른 부모·다른 공간)
tags: 개선보고서, R-066, 이동, 권한, SQL
by: t04.dev
stage: s13
req: R-066
summary: 문서를 다른 문서 아래나 공간 맨 위로, 하위 글이 원래 모양대로 함께. 양쪽 공간 수정 권한, 처음 쓴 사람·관리자
-->
# [개선 보고서] R-066 위키 이동(다른 부모·다른 공간)

| 항목 | 내용 |
|---|---|
| 요구사항 | R-066 (2026-12-08, 페르소나 검토 A2) |
| 작업 기록 | `sdd/02_plan/01_feature/65-wiki-move.md` |
| 커밋 | `1ad1784` |
| 상태 | 완료 |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
- 페르소나 검토 A2: "위키를 다른 부모나 다른 공간으로 옮길 수 없어 구조를 다시 짜려면 문서를 새로 써야 한다."
- 사용자 결정
  1. **원래 공간과 옮길 공간 양쪽에 수정 권한**이 있어야 옮긴다.
  2. **딸린 데이터는 함께** 옮긴다(하위 글, 첨부, 댓글, 태그, 리비전, 즐겨찾기).
  3. **처음 쓴 사람과 관리자(등급 9)만** 옮긴다.

### 분석
- 위키 트리는 별도 부모 컬럼이 아니라 **글타래**(`WE_WIKI_PARENT_IDX` = 맨 위 문서 번호)·순서(`ORDER_IDX`)·깊이(`DEPTH_IDX`)로 저장된다. 옮길 때는 하위 글 묶음을 잘라 새 글타래의 자리에 끼우고 순서·깊이를 다시 매긴다.
- 첨부·댓글·태그·리비전은 위키 번호로만 이어져 고칠 필요가 없다. 공간 번호를 가진 `WE_WIKI`·`WE_FAVORITE`·`WE_ALARM_INFO`만 고친다.
- 동시에 두 사람이 옮기면 순서가 꼬이므로 관련 글타래 맨 위 행을 **번호 순으로 잠근다**(`SELECT … FOR UPDATE`).

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 작성자는 **자기 문서 묶음을 다른 공간이나 다른 부모 아래로** 옮겨 구조를 고치고 싶다.

### 증상과 재현
1. 기능 시험 → "이동 시험 부모 A"(하위 글 A-1, 손자 글 A-1-가)를 연다.
2. 개선 전: 이동 기능이 없어, 새로 쓰고 옛 문서를 지워야 했다(리비전·댓글·첨부를 잃음).

{{shot:move-dialog|개선 후: 이동 버튼 → 공간·부모 문서를 고르는 창, "하위 글 2개도 함께 옮겨집니다"}}

### 흐름
```mermaid
sequenceDiagram
  participant U as 처음 쓴 사람
  participant A as WikiMoveApiController
  participant S as WikiMoveService
  participant P as SpacePermissionService
  participant DB as MySQL
  U->>A: POST /api/wikis/{n}/move {spaceIdx, parentIdx}
  A->>S: move()
  S->>P: requireEdit(원래 공간), requireEdit(옮길 공간)
  S->>S: 처음 쓴 사람 또는 등급 9?
  S->>DB: 글타래 맨 위 행 FOR UPDATE(번호 순)
  S->>DB: threadRows로 하위 글 묶음 찾기
  S->>DB: shiftOrders(끼울 자리 뒤 밀기)
  S->>DB: updatePosition(문서마다 공간·글타래·순서·깊이)
  S->>DB: moveFavorites, moveAlarms
  S-->>U: 200 + 새 위치
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 하위 글이 있는 문서를 다른 공간의 문서 아래로 옮기면 새 공간 트리에서 원래 모양대로 보이고 원래 공간에서 사라진다 | 브라우저 `wikimove`, 단위 테스트 |
| AC2 | 첨부·댓글·태그·리비전이 그대로 보이고, 위키 즐겨찾기 행의 공간 번호가 바뀐다 | 브라우저 `wikimove`(DB 확인 포함) |
| AC3 | 맨 위로 옮기면 새 글타래의 맨 위가 된다 | 단위 테스트 |
| AC4 | 처음 쓴 사람도 관리자도 아니면 403, 옮길 공간에 수정 권한이 없으면 403, 버튼이 보이지 않는다 | 단위 테스트, 브라우저 |
| AC5 | 자기 하위 글 아래·지금과 같은 자리는 400 | 단위 테스트 |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 다른 부모로
1. `user`로 "이동 시험 부모 A" → **이동** → 공간 "기능 시험", 부모 "이동 시험 부모 B".
- 기대 결과: 트리에서 B 아래에 A → A-1 → A-1-가가 그대로.

### TC2. 다른 공간으로
1. A를 `[시험] 권한 1 전체 공개`의 맨 위로 옮긴다.
- 기대 결과: 권한 1 트리 맨 위에 A 묶음, 댓글 수·첨부 그대로.

### TC3. 권한
1. `tester1`(처음 쓴 사람 아님)으로 A를 연다.
- 기대 결과: 이동 버튼 없음. API 403.
2. `user`가 A를 `운영 매뉴얼`로 옮기려 한다.
- 기대 결과: 공간 목록에 없음(수정 권한 없음), API 403.

### TC4. 잘못된 자리
1. A를 A-1 아래로 옮긴다.
- 기대 결과: 400 "자기 자신이나 하위 글 아래로는 옮길 수 없습니다."

## 5. 기능 명세 및 설계
### 바꾼 파일
- `WikiMoveApiController`·`WikiMoveService`·`WikiMoveDao`·`WikiMove.xml`(새), `MarkdownWikiApiController`(`canMove`), 화면 `WikiMoveDialog.tsx`(새)·`WikiViewPage.tsx`

### 핵심 코드 (Java)
```java
spacePermissionService.requireEdit(user, sourceSpace);               // 원래 공간 수정 권한
if (!canMove(user, sourceSpace, info.get("authorIdx"), true)) {      // 처음 쓴 사람 또는 등급 9
    throw ApiException.forbidden();
}
WeSpace space = spacePermissionService.requireEdit(user, spaceIdx);  // 옮길 공간 수정 권한
...
if (target is self or descendant) throw ApiException.badRequest("자기 자신이나 하위 글 아래로는 옮길 수 없습니다.");
```
### 핵심 SQL
```sql
-- 같은 글타래의 사용 중인 문서(순서대로) → 옮길 묶음 계산
SELECT WE_WIKI_IDX AS wikiIdx, WE_WIKI_ORDER_IDX AS orderIdx, WE_WIKI_DEPTH_IDX AS depthIdx
  FROM WE_WIKI WHERE WE_WIKI_PARENT_IDX = #{threadIdx} AND WE_USE_YN = 'Y'
 ORDER BY WE_WIKI_ORDER_IDX, WE_WIKI_IDX;
-- 한 문서의 새 위치(수정 시각·리비전은 바꾸지 않는다)
UPDATE WE_WIKI SET WE_SPACE_IDX = #{spaceIdx}, WE_WIKI_PARENT_IDX = #{threadIdx},
       WE_WIKI_ORDER_IDX = #{orderIdx}, WE_WIKI_DEPTH_IDX = #{depthIdx}
 WHERE WE_WIKI_IDX = #{wikiIdx};
```

## 6. 성능 목표 및 성공 지표
- 새 쿼리 중 행이 가장 많은 것은 글타래 조회(`WikiMove.threadRows`)다. 목표: 이동 한 번 1초 안.

{{plan:r066-thread}}

- 해석: `WE_WIKI`에는 기본 키 말고 인덱스가 없어 **`WE_WIKI_PARENT_IDX` 조건이 전체 스캔**(`type=ALL`)이다. 지금 규모(수백 건)에서는 1ms 안팎이라 목표를 만족한다.
- 후속 과제(제안): 문서가 수만 건이 되면 `WE_WIKI(WE_WIKI_PARENT_IDX, WE_WIKI_ORDER_IDX)` 인덱스를 추가한다. 위키 트리·삭제(R-051)도 같은 조건을 써서 함께 빨라진다.

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| 권한 표 | 위키 이동 행(처음 쓴 사람·등급 9, 양쪽 수정 권한) | 반영(`permission-matrix.md`) |
| 기능 지도 | 이동 경로(화면 → API → 서비스 → 매퍼) | 반영(`code-map.md`) |
| 사용자 매뉴얼 "위키 이동" | 누가·어디로·무엇이 함께 | 반영(기본공간 15번 문서) |
