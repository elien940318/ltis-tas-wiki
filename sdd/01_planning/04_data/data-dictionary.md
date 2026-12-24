# 데이터 사전 (테이블·컬럼의 뜻과 주의점)

최종 갱신: 2026-12-24 (R-097 메뉴별 위키 목록 쿼리 `02_plan/02_screen/97-semu-menu-tree-tooltip-perf.md`, R-096 메뉴별 위키 트리가 SEMU 테이블을 씀 `02_plan/02_screen/96-semu-menu-tree.md`, R-095 `WE_WIKI` 추가 컬럼 `02_plan/04_data/95-wiki-request-columns.md`, R-094 SEMU 메뉴·엑셀 공유 테이블 `02_plan/04_data/94-semu-menu-shared-sheets.md`, R-077 위키 잠금 삭제 `02_plan/01_feature/76-remove-wiki-lock.md`, 처음 R-073 `02_plan/03_architecture/72-maintenance-docs.md`)

- DB는 MySQL 5.7, 이름 `glider`(원본 그대로 두기로 함, R-032), 문자셋 utf8이다. 스키마는 Flyway가 관리한다(`schema-management.md`, `src/main/resources/db/migration`). 외래 키는 없다.
- 이 문서는 "이름만 봐서는 모르는 것"을 적는다. 컬럼 전체는 V1(`V1__baseline.sql`)과 뒤 마이그레이션, 또는 DB의 컬럼 주석(`information_schema.columns`)을 본다.
- 용어(공간·글타래·리비전·보호 상태 등)는 `03_architecture/glossary.md`

## 1. 테이블 전체에 공통인 규칙
- **지우기는 행을 지우지 않는다.** 대부분 `WE_USE_YN='N'`으로 바꾼다. 조회 쿼리는 늘 `WE_USE_YN='Y'`를 건다. 그룹·그룹 회원·위키·첨부·댓글·즐겨찾기·인맥이 모두 이렇다.
- `WE_INS_USER`·`WE_UPD_USER`는 회원 번호(`WE_USER.WE_USER_IDX`), `WE_INS_DATE`·`WE_UPD_DATE`는 시각이다.
- 권한 행의 표시(`WE_VIEW_PERMIT`·`WE_INSERT_PERMIT`·`WE_EDIT_PERMIT`)는 CHAR(1)의 `'1'`·`'0'`이다. 조회 행은 `1,0,0`, 수정 행은 `0,1,1`이다.
- 위키에 딸린 테이블(첨부·댓글·태그·리비전·목차·각주·링크)은 **위키 번호로만** 이어진다. 공간 번호를 따로 가진 것은 `WE_WIKI`·`WE_FAVORITE`·`WE_ALARM_INFO`뿐이다(위키를 옮길 때 이 셋만 고친다).
- 자체 ORM 엔티티(`web.domain`의 `We*`)는 모든 컬럼을 INSERT·UPDATE한다. **새로 더한 컬럼은 엔티티에 넣지 않고 MyBatis 매퍼에서만 다룬다**(`WE_WIKI_FORMAT`·`WE_DEL_USER`·`WE_DEL_DATE`·`WE_TEMPLATE_FORMAT`). 넣으면 옛 경로가 덮어쓴다.
- HashMap으로 받는 쿼리에서 파생 테이블 컬럼은 별칭을 붙인다(`a.col AS col`). MySQL 5.7의 `derived_merge` 때문에 키가 대문자가 된다.

## 2. 회원·그룹

| 테이블 | 뜻 | 주의점 |
|---|---|---|
| `WE_USER` | 회원 계정 | `WE_USER_ID`는 로그인 아이디(소문자로 저장·조회, `PasswordService.normalizeUserId`). `WE_USER_PWD`는 BCrypt 저장 값(`{bcrypt}…`). 로그·세션·API에 내보내지 않는다. `WE_USER_AUTH_YN='N'`이면 가입 승인 대기, `WE_USER_PWD_RESET_YN='Y'`면 다음 로그인 때 비밀번호 변경 강제. `WE_USER_AUTH`(옛 메일 인증 값)는 쓰지 않는다 |
| `WE_PROFILE` | 회원 프로필 | `WE_GRADE`: 등급 1·3·8·9(`09_security/permission-matrix.md`). `WE_AWAY_YN='Y'`면 탈퇴. `WE_POINT`: 포인트. 사진은 `WE_FILE_SAVE_PATH`·`WE_THUMB_*`(파일은 데이터 폴더). `WE_NOTI_CHECKED`는 옛 알림 기능 흔적 |
| `WE_GROUP_INFO` | 그룹 | `WE_GROUP_OWNER`: 그룹 관리자(등급 3 이상). `WE_REQUIRED_YN='Y'`인 1번 "기본그룹"은 가입 승인 때 모든 회원이 들어가고 지울 수 없다. 지우면 `WE_USE_YN='N'`(그 그룹 회원 행도) |
| `WE_GROUP_USER` | 그룹 회원 | 키가 없어 예전에 겹친 행이 있을 수 있다(새 코드는 겹치게 만들지 않음). 빼면 `WE_USE_YN='N'`, 다시 넣으면 그 행을 되살린다 |
| `WE_ADD_FRIEND` | 인맥(관심 회원) | `WE_USER_IDX`가 `WE_TARGET_USER_IDX`를 인맥으로 더함. 지우면 `WE_USE_YN='N'` |

## 3. 공간

| 테이블 | 뜻 | 주의점 |
|---|---|---|
| `WE_SPACE` | 공간 | `WE_VIEW_PRIVACY`·`WE_EDIT_PRIVACY`: `ALLGROUP`(로그인한 모두)·`GROUP`·`USER`. `WE_ADMIN_IDX`: 개설자(공간 관리 권한). `WE_SPACE_EXPOSED`: 목록 노출. 1번 "기본공간" |
| `WE_SPACE_GROUP` | 공간의 그룹 권한 행 | 공개 범위가 `GROUP`일 때만 권한으로 친다(범위를 바꾼 뒤 남은 행은 무시). 설정을 저장하면 행을 지우고 다시 넣는다 |
| `WE_SPACE_USER` | 공간의 회원 권한 행 | 가입 승인·초대 수락·설정에서 지정한 회원. `GROUP`·`USER` 범위 모두에서 인정 |
| `WE_SPACE_JOIN` | 가입 신청·초대 | `WE_JOIN_TYPE`: `INVITE`·`REQUEST`. `WE_JOIN_STATUS`: `APPROVE`·`REQUEST`·`CANCEL`·`REJECT`·`REAPPLICATION`. 초대면 `WE_USER_IDX`가 초대한 회원, `WE_INS_USER`가 신청·대상자 |
| `WE_SPACE_IMAGE` | 공간 로고 | 파일은 데이터 폴더(`real/space/{공간}`). `WE_USED`(BIT)가 사용 중 표시 |
| `WE_BBS` / `WE_BBS_COMMENT` | 공간 게시판 글 / 댓글 | 본문은 일반 글자(마크다운 아님). 댓글 본문 컬럼 이름도 `WE_BBS_TEXT` |

## 4. 위키

| 테이블 | 뜻 | 주의점 |
|---|---|---|
| `WE_WIKI` | 위키 문서(지금 리비전) | 아래 4-1 |
| `WE_WIKI_BAK` | 리비전 기록 | 저장할 때마다 이전 리비전을 넣는다. `WE_WIKI_FORMAT` 있음 |
| `WE_WIKI_TAG` | 태그 | **리비전마다** 행이 있다. 지금 태그는 `WE_WIKI_REVISION`이 위키의 지금 리비전과 같은 행 |
| `WE_WIKI_FILE` | 위키에 붙은 첨부 | 저장 이름(`WE_FILE_SAVE_NAME`)으로 `/api/files/{저장 이름}`에서 내려받는다. 파일은 데이터 폴더 `real/` |
| `WE_FILE` | 저장 전 임시 첨부 | 위키를 저장하면 `WE_WIKI_FILE`로 옮기고 지운다. 파일은 `temp/` |
| `WE_WIKI_COMMENT` | 위키 댓글 | 본문 컬럼 이름이 `WE_BBS_TEXT`(원본 그대로) |
| `WE_WIKI_AGREE` | 공감한 회원 | 위키당 회원당 한 번. 수는 `WE_WIKI.WE_WIKI_AGREE` |
| `WE_WIKI_LINK`·`WE_WIKI_NOTE`·`WE_WIKI_SUMMARY` | 본문 안 링크·각주·목차(파생 데이터) | 리비전마다 다시 만든다 |
| `WE_WIKI_LOG` | 작성·수정·삭제 기록 | `WE_WIKI_ACTION_TYPE`: `I`·`U`·`D`. 대시보드·내 활동이 읽는다 |
| `WE_TEMPLATE` | 위키 템플릿 | `WE_TEMPLATE_FORMAT`(V4): `GLIDER`·`MARKDOWN`. 새 화면은 `MARKDOWN`만. 공간에 딸리지 않는다 |
| `WE_GLIDER_BACKUP` | 옛 형식 문서 변환 전 원문(변환기) | 사내 구축 때 변환기(`converter/`)가 쓴다. V5보다 앞의 DB 백업을 V5 뒤에 되돌리지 않는다 |

### 4-1. `WE_WIKI`의 주의점
- **상하위 관계는 글타래 방식이다.**
  - `WE_WIKI_PARENT_IDX`는 부모 번호가 아니라 **글타래 번호**(맨 위 문서의 번호)다. 맨 위 문서는 자기 번호를 쓴다.
  - `WE_WIKI_ORDER_IDX`는 글타래 안 순서, `WE_WIKI_DEPTH_IDX`는 깊이(맨 위 0)다.
  - 트리는 사용 중인 행만으로 묶는다. 각 문서는 앞에 나온 문서 중 자기보다 얕은 가장 가까운 문서 아래에 붙는다(`WikiTree`).
- `WE_WIKI_FORMAT`(V3): `GLIDER`(옛 위키 태그)·`MARKDOWN`. 옛 형식은 원문으로만 보이고, 저장하면 마크다운이 된다.
- `WE_WIKI_TEXT`는 원문이다. 서버가 고치지 않고 저장한다. `WE_WIKI_MARKUP`은 옛 HTML이라 새 화면은 쓰지 않는다.
- `WE_WIKI_PROTECT`(보호 상태): `0` 기본, `9` 관리자 삭제. `2`(잠금)는 R-077에서 기능과 함께 지웠다(V14가 사용 중인 위키의 `2`를 `0`으로, 관리자 상태 목록에서도 뺌). 그 밖의 값(1·3·4·6·7·8)은 원본 정의만 있다.
- **삭제**는 `WE_USE_YN='N'` + 보호 `9` + `WE_DEL_USER`·`WE_DEL_DATE`(V7)이다. V8에서 `WE_DEL_YN`은 지웠다.
- `WE_WIKI_REVISION`은 지금 리비전 번호다. 수정 API는 화면이 가진 리비전과 다르면 409로 막는다.
- **사내 DB에서 온 추가 컬럼(V16)**: `svc_dmnd_id`·`CRLTN_YMD`(8자리 날짜)·`DMND_CL_NM`·`STS_NM`·`DEV_PIC_NM`·`ANL_TICKET`·`DEV_TICKET`·`TEST_PIC_NM`(모두 `CHAR`, NULL)과 `STORY_POINT`(NOT NULL, 기본 0). 이름은 사내 DB 그대로라 `WE_` 접두어가 없고 `svc_dmnd_id`만 소문자다. 앱은 읽지도 쓰지도 않는다(엔티티 `WeWiki`에 넣지 않음, 새 위키는 기본값). 리비전 백업 `WE_WIKI_BAK`에는 없다.
- `WE_WIKI_QUOTA`는 신고 수, `WE_WIKI_AGREE`는 공감 수, `WE_WIKI_VIEW_CNT`는 조회수다.
- `WE_WIKI_STATUS`(`T` 임시·`S` 저장), `WE_WIKI_URL`·`PREV`·`NEXT`, `WE_EDIT_YN`은 원본 컬럼이다. 새 코드는 쓰지 않는다.

## 5. 기타

| 테이블 | 뜻 | 주의점 |
|---|---|---|
| `WE_FAVORITE` | 즐겨찾기 | `WE_FAVORITE_TYPE`: `SPACE`·`WIKI`. 위키 행도 공간 번호를 가진다(위키를 옮기면 고친다) |
| `WE_MENU` | 헤더 메뉴 | `WE_MENU_TYPE`: `M`(맨 위)·`C`(하위). 옛 `S`·`T`는 쓰지 않는다. `WE_ACCESS_LEVEL`: 0~9, 내 등급 이하만 보인다 |
| `WE_ACCESS` | 접근 제어(IP 차단) | `WE_TARGET_IP`(V10에서 길이 늘림), 적용 기간, 사용 여부. 앱이 목록을 읽어 두고 필터가 막는다 |
| `WE_ALARM_INFO`·`WE_USER_ALARM`·`WE_META_INFO` | 옛 알림 기능 | 기능은 없앴고(R-004) 테이블만 남겼다(V12 사용자 결정) |
| `WE_SEMU_MENU` | SEMU 메뉴 트리(V15) | 사내 DB와 같은 구조. `UP_MENU_ID`가 상위 메뉴, `MENU_LV_CD`가 단계, `MENU_INDCT_SEQ`·`MENU_INDCT_YN`이 표시 순서·여부. 대시보드 "메뉴별 위키" 트리가 읽는다(R-096, `USE_YN`·`MENU_INDCT_YN`이 `'N'`인 행은 뺀다). 앱은 메뉴를 바꾸지 않는다(사내 DB에서 옮기거나 로컬 개발 시드의 `DEV…` 예시) |
| `WE_SEMU_MENU_WIKI` | SEMU 메뉴와 위키 문서의 연결(V15) | `MENU_ID` ↔ `WE_WIKI.WE_WIKI_IDX`. 키가 없어 같은 짝이 여러 번 들어갈 수 있다. 메뉴별 위키 트리가 메뉴마다 지우고 하나 넣는다(R-096, 로그인 회원 누구나, 그 위키 조회 권한 필요). 여럿이면 트리는 가장 큰 번호를 쓴다. 인덱스도 없어 트리 목록은 연결을 파생 테이블에서 한 번에 모은다(R-097, 메뉴마다 찾으면 1천 개에서 0.8초) |
| `SHARED_SHEETS` | 엑셀 공유(V15) | 컬럼 이름이 소문자고 `WE_` 접두어가 없다(사내 DB 그대로). `sheet_data`는 셀 데이터 JSON, `is_locked`·`locked_by`·`locked_at`은 편집 잠금, `updated_by`는 회원 번호가 아니라 문자열이다. 앱은 아직 쓰지 않는다(R-087 방식 미정) |
| `flyway_schema_history` | Flyway 적용 이력 | 손대지 않는다 |

- V12에서 쓰지 않는 테이블 13개를 지웠다(메일·라이선스·패치·배너·로그 등). 엔티티 일부(`WeCategory`·`WeTmpFile`·`WeUserInfo`·`Temp`·`Attachment`)는 이미 없는 테이블을 가리키며 `지울 후보`로 표시했다(`known-issues.md`).

## 6. 데이터 폴더 (DB 밖)
- 위치: `TASWIKI_DATA_DIR`(Docker 볼륨 `app-data`, 운영 `taswiki-data`)
- `real/`: 저장한 첨부·썸네일, 프로필 사진(지금은 `real/profile/{회원}`, 옛 사진은 `real/{회원}/{날짜}/…`), 공간 로고(`real/space/{공간}`). 경로는 DB 행(`WE_*_SAVE_PATH`·`WE_THUMB_PATH`·`WE_IMG_PATH`)에 있고 주소 `/resource/real/**`로 내려 준다
- `temp/`: 저장 전 임시 첨부
- `visitCountInfo.dat`: 방문 수
- **DB의 경로 값과 폴더의 파일은 함께 백업·복원한다.** 어긋나면 그림이 404가 된다(개발 DB의 회원 2번 사진처럼).
