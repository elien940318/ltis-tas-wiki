# 66. 위키 이동 권한: 등급 3·8 그룹 관리자는 관리하는 그룹 공간의 문서도 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-067 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/01_feature/66-wiki-move-group-manager.md` |
| 검증 기록 | `04_verify/01_feature/66-wiki-move-group-manager.md` |
| 작성일 | 2026-12-09 |

## 결과 요약
- 이동 권한(65)에 한 가지를 더했다. 등급 3·8 회원은 원래 공간이 자기가 관리하는 그룹의 공간이면 남의 문서도 옮긴다.
  - 그룹 공간: 관리자(`WE_GROUP_OWNER`)가 나인 사용 중 그룹이 공간의 지금 공개 범위에 맞는 그룹 권한 행(`WE_SPACE_GROUP`)에 있는 공간
- 원래 공간과 옮길 공간 양쪽 수정 권한, 처음 쓴 사람·등급 9 규칙은 그대로다.
- 화면·스키마는 바꾸지 않았다. 보기 화면의 "이동" 버튼은 서버의 `canMove`를 그대로 따른다.

## 서버
- `sql/WikiMove.xml`: `WikiMove.managesSpaceGroup`(새 쿼리)
  - `WE_SPACE` + `WE_SPACE_GROUP` + `WE_GROUP_INFO`를 잇는다.
  - 조건: 그룹 관리자가 나, 그룹 사용 중, 그리고 다음 중 하나
    - 조회 범위 `GROUP` + 조회 행(`view=1, insert=0, edit=0`)
    - 수정 범위 `GROUP` + 수정 행(`view=0, insert=1, edit=1`)
  - 행 구분은 `SpaceManage.checkGroupIntoMe`와 같고, 범위가 `GROUP`이 아닐 때 남은 행은 치지 않는다(`SpacePermissionService`와 같다).
- `WikiMoveDao.managesSpaceGroup(회원, 공간)`
- `WikiMoveService`
  - 정적 `decideMove(회원, 처음 쓴 사람, 원래 공간 수정 권한, 그룹 공간 관리)`: 판정만 한다. 65의 정적 `canMove(회원, 처음 쓴 사람, 원래 공간 수정 권한)`를 대신한다. 인스턴스 메서드와 인자 형식이 겹쳐 오버로드가 모호해서 이름을 바꿨다.
  - 인스턴스 `canMove(회원, 원래 공간, 처음 쓴 사람, 원래 공간 수정 권한)`: 등급 9나 처음 쓴 사람이면 바로 참이다. 등급 3·8일 때만 그룹 공간 쿼리를 부른다.
  - `requireMovable`(이동 API 3개)이 인스턴스 `canMove`를 쓴다.
- `MarkdownWikiApiController.get`: `canMove`를 인스턴스 메서드로 계산한다(`wikiMoveService` 주입).

## 테스트
- 자바 `WikiMoveServiceTest`(13 → 16건)
  - 기존 권한 표를 `decideMove`로 바꿨다. 그룹 공간이 아니면 등급 3·8도 거부한다.
  - 새로 넣은 시험
    - 등급 3·8 + 그룹 공간은 허용한다. 수정 권한이 없거나 등급 1·2면 거부한다.
    - 그룹 공간 쿼리는 등급 3·8이 남의 글을 볼 때만 부른다.
    - 그룹 관리자가 그룹 공간의 남의 글을 다른 공간 문서 아래로 옮긴다.
- 브라우저 `wikimove`에 새 단계를 넣었다(7 → 8단계).
  - 관리자가 회원을 등급 3으로 올리고, 회원이 관리하는 그룹, 그 그룹 공개 공간, 관리자 글을 만든다.
  - 회원이 다시 로그인해 그 글을 옮긴다.
  - 그룹 공간 밖의 관리자 글, 옮긴 글 되돌리기, 그룹을 지운 뒤의 글은 403이어야 한다.

## 문서
- `runtime-architecture.md`(마크다운 위키 "이동"), `api-conventions.md`(조회의 `canMove`, 이동 경로 권한 칸)
- 회귀 F44, 브라우저 README, B4 기준선(CLAUDE.md, `04_verify/10_test/README.md`), 대장 R-067
- 65의 02_plan·03_build 헤더에 `이후 변경`

## 겪은 문제
- 처음 빌드에서 테스트 컴파일이 실패했다(`reference to canMove is ambiguous`). 정적 `canMove(회원, Object, boolean, boolean)`와 인스턴스 `canMove(회원, int, Object, boolean)`에 정수 리터럴을 넘기면 둘 다 맞는다. 정적 메서드 이름을 `decideMove`로 바꿨다.
