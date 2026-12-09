# 65. 위키 이동(부모 변경·공간 이동, 하위 글과 딸린 데이터 함께) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-066 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/01_feature/65-wiki-move.md` |
| 검증 기록 | `04_verify/01_feature/65-wiki-move.md` |
| 이후 변경 | 66-wiki-move-group-manager(등급 3·8 그룹 관리자도 관리하는 그룹 공간의 남의 문서를 옮김) |
| 작성일 | 2026-12-08 |

## 결과 요약
- 위키 보기 화면에 "이동" 버튼과 창이 생겼다. 처음 쓴 사람이나 등급 9가, 원래 공간과 옮길 공간 양쪽에 수정 권한이 있으면 문서를 다른 문서 아래나 공간의 맨 위로 옮긴다.
- 하위 글은 원래 모양대로 함께 간다. 첨부·댓글·태그·리비전은 위키 번호로 이어져 그대로 따라오고, 위키 즐겨찾기·알림 행의 공간 번호를 고친다.
- DB 스키마는 바꾸지 않았다(기존 컬럼 값만 바꿈).

## 서버
- `sql/WikiMove.xml`(새 매퍼, `mybatis-config.xml`에 등록)
  - 조회: `info`(공간·처음 쓴 사람·글타래 위치), `threadRows`(사용 중인 문서, 트리와 같은 정렬), `maxOrderExcept`, `spaces`(사용 중인 공간)
  - 잠금: `lock`(`FOR UPDATE`)
  - 변경: `shiftOrders`(N칸), `updatePosition`(공간·글타래·순서·깊이만, 수정 시각·리비전은 그대로), `moveFavorites`(위키 행만), `moveAlarms`
- `web/wiki/move/WikiMoveDao`, `WikiMoveService`(`@Transactional(rollbackFor = Throwable.class)`, 선언 방식)
  - `canMove(회원, 처음 쓴 사람, 원래 공간 수정 권한)`: 수정 권한이 있을 때 등급 9 또는 처음 쓴 사람. 삭제(43)와 달리 등급 3·8은 남의 글을 옮기지 못한다.
  - `move`
    - 권한: 원래 공간 `requireEdit` + `canMove`(403), 옮길 공간 `requireEdit` + 사용 중(404).
    - 부모가 있으면 부모의 공간이 옮길 공간이다(요청의 공간과 다르면 400).
    - 두 글타래의 맨 위 행을 번호 순으로 잠그고 다시 읽는다. 그 사이 위치가 바뀌었으면 409.
    - 하위 글 범위(`subtree`)를 구한다. 그 범위 안의 부모(자기 하위 글 아래)는 400, 지금 트리상 부모(`currentParent`)와 같은 공간·같은 부모도 400.
    - 새 자리
      - 부모 아래: `MarkdownWikiDao.nextSiblingOrder`·`lastOrder`(하위 글 쓰기와 같은 계산). 형제가 있으면 그 자리부터 옮길 수만큼 민다.
      - 맨 위: 글타래 번호 = 자기 번호, 순서는 그 글타래에 남은 다른 행 뒤(없으면 0, 맨 위 글 저장과 같음).
    - `positions`가 상대 깊이를 유지한 새 순서·깊이를 만든다.
    - 공간이 바뀌면 즐겨찾기·알림 행의 공간 번호를 고친다.
  - `spaces`: 사용 중인 공간 가운데 수정 권한이 있는 것, 지금 공간 표시
  - `parents`: 그 공간의 위키 트리(`SpaceViewDao.wikiTreeRows` + `WikiTree.build`, 공간 메인과 같은 묶음)를 펼친 목록. 옮기는 문서와 그 아래는 뺀다.
- `api/WikiMoveApiController`(새): `GET /api/wikis/{idx}/move/spaces`, `GET …/move/parents?spaceIdx=`, `POST …/move` `{spaceIdx, parentIdx}`. 회원은 `@LoginUser`, 응답은 camelCase 맵.
- `MarkdownWikiApiController.get`: `canMove`를 더했다.

## 화면
- `api/wiki.ts`: `Wiki.canMove`, `useMoveSpaces`·`useMoveParents`·`moveWiki`와 타입
- `components/WikiMoveDialog.tsx`(새)
  - 공간 `Select`(지금 공간이 처음 값, "(지금 공간)" 표시)
  - 부모 `Select`: "맨 위 (부모 없음)" + 트리 순서. 깊이만큼 들여 쓰고(`renderOption`) 제목으로 찾는다.
  - 하위 글이 있으면 "하위 글 N개도 함께 옮겨집니다"를 보인다.
  - 서버 거부 문구는 창 안 `Alert`로 보인다. 성공하면 "하위 글 N개와 함께 옮겼습니다." 알림을 띄우고 질의를 모두 무효화해 다시 읽는다.
- `pages/WikiViewPage.tsx`: 문서 동작의 "삭제" 앞에 "이동"(`canMove`)

## 테스트
- 자바 `WikiMoveServiceTest`(새, 13건, Mockito)
  - 권한 판정
  - 범위·지금 부모·새 자리 계산
  - 다른 공간 부모 아래(잠금 두 개, 즐겨찾기 공간 변경)
  - 형제가 있을 때 밀기
  - 맨 위로(같은 공간이면 즐겨찾기 그대로)
  - 남은 지운 행 뒤
  - 400 6가지, 403, 옮길 공간 권한 없음, 404, 부모 후보 펼치기
- 화면 `WikiPages.test.tsx` 1건: 버튼 표시 → 같은 자리 400 문구 → 다른 공간·부모 고르기 → 보낸 본문
- 브라우저 `99_toolchain/browser/csrf-check.js` 새 단계 `wikimove`, README

## 문서
- `runtime-architecture.md`(마크다운 위키 "이동"), `api-conventions.md`(경로 3개·`canMove`)
- 회귀 F44, B4 기준선(CLAUDE.md, `04_verify/10_test/README.md`)
- 대장 R-066, 페르소나 검토 문서 A2의 대장 ID 칸

## 겪은 문제
- 처음 단위 테스트 1건이 실패했다(404 기대, 403). Mockito 1.8.5의 기본 응답은 `Map`을 돌려주는 메서드에 빈 맵을, `Integer`를 돌려주는 메서드에 0을 준다. 그래서 "없는 문서(null)"가 흉내 나지 않았다. 테스트에서 `null`을 명시해 고쳤다(서비스 코드는 그대로).
- 화면 테스트에서 Mantine `Select` 입력란은 `textbox` 역할 이름으로 찾을 수 없고, 같은 라벨이 목록에도 붙는다. 기존 테스트처럼 `getAllByLabelText(...)[0]`으로 찾았다.
