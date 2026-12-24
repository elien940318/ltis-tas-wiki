# 코드 목록 (자동 생성)

> 이 파일은 `sdd/99_toolchain/codemap/build_codemap.py`가 만든다. 직접 고치지 않는다. 설명을 바꾸려면 코드 안 주석을 고친다(규칙은 그 스크립트와 README).
> 기능별로 어느 파일을 보는지는 `code-map.md`(기능 지도)를 본다.

- 자바 클래스 311개(패키지 119개), 매퍼 48개, 화면 파일 67개
- 상태: `옛 구조` 67개(원본에서 온 방식. 새 코드의 본보기로 삼지 않는다), `지울 후보` 25개(쓰는 곳이 없다. 지우는 것은 따로 작업한다)

## 자바

### (루트)

앱 시작점과 Boot 설정(필터·리스너·오류 페이지·업로드 파일 경로).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `TasWikiApplication` | 기타 | TAS Wiki 시작점 (R-015 5단계, sdd/02_plan/03_architecture/24-spring-boot.md). |  |
| `TasWikiWebConfig` | 설정 | 전에 web.xml에 있던 필터·리스너·오류 페이지 (R-015 5단계). |  |

### admin

옛 관리자 화면 주소를 React 관리자 화면(/app/admin/...)으로 이동시키는 컨트롤러.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AdminController` | 컨트롤러 | 옛 관리자 첫 화면·관리자 로그인 주소를 React 화면(/app/admin, /app/login)으로 이동시킨다. |  |
| `ContentController` | 컨트롤러 | 옛 관리자 공간·위키·키워드·게시판 주소를 React 관리자 화면(/app/admin/...)으로 이동시킨다. |  |
| `GroupController` | 컨트롤러 | 옛 관리자 그룹·회원 주소를 React 관리자 화면(/app/admin/groups, /app/admin/users)으로 이동시킨다. |  |
| `SystemController` | 컨트롤러 | 옛 관리자 메뉴·접근 제어 주소를 React 관리자 화면(/app/admin/menus, /app/admin/access)으로 이동시킨다. |  |

### admin.biz

관리자 공간·위키·키워드: 업무 로직(BIZ) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AdminKeywordBIZ` | BIZ | 키워드(태그) 삭제 업무 로직. | 옛 구조 |
| `AdminSpaceBIZ` | BIZ | 관리자 공간 수정·삭제 업무 로직. | 옛 구조 |
| `AdminWikiBIZ` | BIZ | 위키 삭제(여러 개·한 개)와 상태 변경 업무 로직. | 옛 구조 |

### admin.content.biz

관리자 첫 화면·공간·위키·키워드·게시판 관리: 업무 로직(BIZ) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AdminContentBIZ` | BIZ | 관리자 첫 화면·콘텐츠 관리 (42-admin-content-screens, R-019 9-4). |  |

### admin.content.biz.dao

관리자 첫 화면·공간·위키·키워드·게시판 관리: 매퍼 인터페이스(DQM·DEM).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AdminContentDQM` | DQM | 관리자 콘텐츠 조회 매퍼(DQM): 현황 수, 공간·위키·키워드·게시글 목록과 상세. |  |

### admin.content.svc

관리자 첫 화면·공간·위키·키워드·게시판 관리: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AdminContentSVC` | SVC | 관리자 첫 화면·콘텐츠 관리 서비스(R-091 90). |  |

### admin.content.svc.impl

관리자 첫 화면·공간·위키·키워드·게시판 관리: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AdminContentSVCImpl` | SVCImpl | 관리자 첫 화면·콘텐츠 관리 서비스 구현(R-091 90). |  |

### admin.member.biz

관리자 회원·그룹 관리: 업무 로직(BIZ) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AdminMemberBIZ` | BIZ | 관리자 회원·그룹 관리 (45-admin-member-screens, R-019 9-4). |  |

### admin.member.biz.dao

관리자 회원·그룹 관리: 매퍼 인터페이스(DQM·DEM).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AdminMemberDQM` | DQM | 관리자 회원·그룹 조회 매퍼(DQM): 회원 목록·상세, 그룹·그룹 회원, 그룹 관리자 후보. |  |

### admin.member.svc

관리자 회원·그룹 관리: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AdminMemberSVC` | SVC | 관리자 회원·그룹 관리 서비스(R-091 90). |  |

### admin.member.svc.impl

관리자 회원·그룹 관리: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AdminMemberSVCImpl` | SVCImpl | 관리자 회원·그룹 관리 서비스 구현(R-091 90). |  |

### admin.system.biz

관리자 헤더 메뉴·접근 제어: 업무 로직(BIZ) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AccessControlBIZ` | BIZ | 접근 제어(IP 차단) 관리 (46-admin-system-screens, R-019 9-4). |  |
| `MenuManageBIZ` | BIZ | 헤더 메뉴(맨 위 M과 그 하위 C) 조회·관리 (46-admin-system-screens, R-019 9-4. |  |

### admin.system.biz.dao

관리자 헤더 메뉴·접근 제어: 매퍼 인터페이스(DQM·DEM).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AdminSystemDQM` | DQM | 관리자 시스템 조회 매퍼(DQM): 헤더 메뉴, 접근 허용 IP. |  |

### admin.system.svc

관리자 헤더 메뉴·접근 제어: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AccessControlSVC` | SVC | 접근 제어(IP 차단) 관리 서비스(R-091 90). |  |
| `MenuManageSVC` | SVC | 헤더 메뉴 조회·관리 서비스(R-091 90). |  |

### admin.system.svc.impl

관리자 헤더 메뉴·접근 제어: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AccessControlSVCImpl` | SVCImpl | 접근 제어(IP 차단) 관리 서비스 구현(R-091 90). |  |
| `MenuManageSVCImpl` | SVCImpl | 헤더 메뉴 조회·관리 서비스 구현(R-091 90). |  |

### api

React 화면이 부르는 REST API(/api/**) 컨트롤러와 응답 전용 값·공통 도우미.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AccountApiController` | 컨트롤러 | 로그인 전 계정 기능 (R-022: DWR LoginService 대체, 41-login-join-screens: 첫 화면 통계·가입). |  |
| `ApiException` | 예외 | REST API(/api/**) 오류. |  |
| `ApiResponses` | 기타 | REST API(/api/**) 응답과 공통 검사. |  |
| `DashboardApiController` | 컨트롤러 | 대시보드 API (39-dashboard-screen, R-019 9-3). |  |
| `FavoritesVo` | 값 | 내 즐겨찾기 (GET /api/me/favorites, R-019). |  |
| `MarkdownTemplateApiController` | 컨트롤러 | 마크다운 템플릿 API (32-markdown-wiki-extras). |  |
| `MarkdownWikiApiController` | 컨트롤러 | 마크다운 위키 문서 API (R-016 8단계, 30-markdown-engine). |  |
| `MeApiController` | 컨트롤러 | 로그인한 회원 자신의 정보 (R-019 7단계, React 화면용). |  |
| `MeVo` | 값 | 로그인 회원 요약 (GET /api/me, R-019). |  |
| `MenuApiController` | 컨트롤러 | React 헤더 메뉴 (46-admin-system-screens, 사용자 결정: 헤더가 메뉴 데이터를 읽는다). |  |
| `MyGroupApiController` | 컨트롤러 | 내 그룹 API (82, R-083): 그룹 관리자가 자기 그룹의 회원을 보고 넣고 뺀다. |  |
| `MyInfoApiController` | 컨트롤러 | 내 정보 API (40-my-info-screens, R-019 9-3). |  |
| `PageSizes` | 기타 | 서버에서 나누는 목록의 한 번에 볼 개수 (56-list-paging, R-055). |  |
| `SemuMenuApiController` | 컨트롤러 | 메뉴별 위키 트리 API (96-semu-menu-tree, R-096). |  |
| `SemuMenuNodeVo` | 값 | 메뉴별 위키 트리의 메뉴 하나 (GET /api/semu-menus, 96-semu-menu-tree, R-096). |  |
| `SpaceApiController` | 컨트롤러 | 공간 보기 API (35-space-view-screens, R-019 9-2). |  |
| `SpaceBoardApiController` | 컨트롤러 | 공간 게시판 API (38-space-board-screens, R-019 9-2). |  |
| `SpaceListItemVo` | 값 | 공간 목록 한 줄 (35-space-view-screens). |  |
| `SpaceSettingsApiController` | 컨트롤러 | 공간 관리 API (36-space-manage-screens, R-019 9-2). |  |
| `TagCountVo` | 값 | 키워드 목록의 한 줄 (GET /api/tags, 34-wiki-list-screens). |  |
| `UploadedImage` | 기타 | 올린 그림 검사(36 공간 로고에서 빼냄, 40 프로필 사진): 확장자 png·jpg·jpeg·gif, 2MB까지, 실제 그림(ImageIO가 읽음). |  |
| `UserApiController` | 컨트롤러 | 회원·인맥·즐겨찾기·공간 가입 (R-022: DWR CommonService·UserActionService·WikiFunctionService 일부 대체). |  |
| `WikiApiController` | 컨트롤러 | 위키 기능 버튼 (R-022: DWR WikiFunctionService·AdminWikiService.entityDeleteWiki 대체. |  |
| `WikiFileApiController` | 컨트롤러 | 마크다운 위키 첨부 API (32-markdown-wiki-extras). |  |
| `WikiListApiController` | 컨트롤러 | 여러 공간을 가로지르는 위키 목록 API (34-wiki-list-screens, R-019 9-1). |  |
| `WikiListItemVo` | 값 | 여러 공간을 가로지르는 위키 목록의 한 줄 (34-wiki-list-screens): 내 위키, 검색, 태그의 위키. |  |
| `WikiMoveApiController` | 컨트롤러 | 위키 이동 API (65-wiki-move, R-066). |  |
| `WikiPageApiController` | 컨트롤러 | React 위키 보기 화면의 동작 (31): 조회수, 즐겨찾기, 댓글. |  |
| `WikiTreeNodeVo` | 값 | 공간 메인의 위키 트리 한 칸 (35-space-view-screens). |  |

### api.admin

관리자 REST API(/api/admin/**, 등급 9만).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AdminApiSupport` | 기타 | 관리자 API 공통 도우미. |  |
| `AdminContentApiController` | 컨트롤러 | 관리자 첫 화면·공간·위키·키워드·게시판 관리 (R-022: DWR 대체. |  |
| `AdminSystemApiController` | 컨트롤러 | 관리자 헤더 메뉴·접근 제어 (46-admin-system-screens, R-019 9-4. |  |
| `AdminUserApiController` | 컨트롤러 | 관리자 회원·그룹 관리 (R-022: DWR 대체. |  |

### framework.exception

앱 공통 예외와 화면 요청 예외 처리기.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AuthenticationNotException` | 예외 | 로그인 인증 실패(승인 전 계정 등)를 알리는 예외. | 옛 구조 |
| `DBHandleException` | 예외 | DB 처리 실패를 감싸는 실행 예외. | 옛 구조 |
| `FilePermitMsgException` | 예외 | 업로드 파일을 받을 수 없음(확장자·크기)을 알리는 예외. |  |
| `FtpException` | 예외 | FTP 응답 오류 예외. | 지울 후보 |
| `MetanetException` | 예외 | 앱 공통 실행 예외의 부모. |  |
| `MetanetHandlerExceptionResolver` | 기타 | 화면 요청의 예외를 상태 코드로 바꿔 오류 화면(/error)으로 넘기는 예외 처리기(안내 문구는 요청 속성 message). |  |
| `MsgException` | 예외 | 안내 문구를 담는 옛 예외. | 지울 후보 |
| `PageMoveException` | 예외 | 화면 이동용 옛 예외. | 지울 후보 |
| `PasswordMismatchException` | 예외 | 로그인 비밀번호가 맞지 않음을 알리는 예외. | 옛 구조 |
| `ResourceNotFoundException` | 예외 | 찾는 자원(위키·공간·글 등)이 없을 때 던지는 예외. |  |
| `SpaceAccessDeniedException` | 예외 | 공간의 조회·수정·관리 권한이 없을 때 (R-043). |  |
| `UserNotFoundException` | 예외 | 로그인할 때 회원을 찾지 못함을 알리는 예외. |  |

### framework.filter

요청 단위 안전망 필터(트랜잭션 누수 정리).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `TransactionLeakGuardFilter` | 기타 | 요청이 끝났는데 작업 스레드에 트랜잭션 자원이 남아 있으면 정리하는 안전망 (R-040). |  |

### framework.mybatis

MyBatis 공통 부품(자체 ORM DAO의 부모 클래스, 날짜 타입 처리기).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AutowiredSqlSessionDaoSupport` | 기타 | 자체 ORM DAO(EntityDaoImpl)의 부모. | 옛 구조 |
| `LegacyDateTimeTypeHandler` | 기타 | DATETIME 컬럼을 예전처럼 java.sql.Timestamp(java.util.Date)로 돌려준다 (R-015 5단계). |  |

### framework.orm.sql

[옛 구조] 자체 ORM: @Table·@Column 엔티티로 SQL을 만들어 MyBatis로 실행한다.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `EntityManager` | 기타 | 자체 ORM: @Table·@Column 엔티티로 넣기·고치기·지우기·조회 SQL을 만들어 MyBatis로 실행한다. | 옛 구조 |

### framework.orm.sql.annotation

[옛 구조] 자체 ORM의 엔티티 어노테이션(@Table·@Column).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `Column` | 어노테이션 | 자체 ORM: 엔티티 필드와 DB 컬럼을 잇는 어노테이션. | 옛 구조 |
| `Table` | 어노테이션 | 자체 ORM: 엔티티 클래스와 DB 테이블을 잇는 어노테이션. | 옛 구조 |

### framework.orm.sql.builder

[옛 구조] 자체 ORM의 SQL 생성기 부모 클래스.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `DynamicSqlBuilder` | 기타 | 자체 ORM: 값이 있는 필드로만 조건을 만드는 SQL 생성기의 부모. | 옛 구조 |
| `StaticSqlBuilder` | 기타 | 자체 ORM: 모든 컬럼을 쓰는 SQL 생성기(INSERT·UPDATE)의 부모. | 옛 구조 |

### framework.orm.sql.source

[옛 구조] 자체 ORM의 SQL 종류별 생성기(INSERT·UPDATE·DELETE·SELECT·COUNT).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `DeleteSqlSource` | 기타 | 자체 ORM: 엔티티의 DELETE SQL. | 옛 구조 |
| `InsertSqlSource` | 기타 | 자체 ORM: 엔티티의 INSERT SQL(모든 컬럼). | 옛 구조 |
| `SelectCountSqlSource` | 기타 | 자체 ORM: 엔티티의 COUNT SQL. | 옛 구조 |
| `SelectListSqlSource` | 기타 | 자체 ORM: 엔티티 목록 SELECT SQL(조건·정렬). | 옛 구조 |
| `SelectOneSqlSource` | 기타 | 자체 ORM: 엔티티 하나 SELECT SQL. | 옛 구조 |
| `SelectSqlSource` | 기타 | 자체 ORM: SELECT SQL 생성기의 부모. | 옛 구조 |
| `UpdateSqlSource` | 기타 | 자체 ORM: 엔티티의 UPDATE SQL(모든 컬럼). | 옛 구조 |

### framework.orm.sql.util

[옛 구조] 자체 ORM 도우미(어노테이션 읽기, SQL 조각 잇기, 조회 조건).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AnnotationUtil` | 기타 | 자체 ORM: 엔티티의 @Table·@Column 정보를 읽는 도우미. | 옛 구조 |
| `ParserUtil` | 기타 | 자체 ORM: SQL 조각을 잇는 도우미. | 옛 구조 |
| `Search` | 기타 | 자체 ORM: 목록 조회의 조건·정렬 값. | 옛 구조 |

### framework.util

공통 도우미: 업로드 파일 쓰기·썸네일, 날짜·문자열, 트랜잭션 정리.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `Base64Coder` | 기타 | Base64 인코더·디코더(외부 공개 코드). |  |
| `ByteUtils` | 기타 | 바이트 변환 도우미(옛 코드). | 지울 후보 |
| `DateUtil` | 기타 | 날짜 문자열 만들기·더하기 도우미. | 옛 구조 |
| `FileUploader` | 기타 | 업로드 파일을 데이터 폴더의 임시·저장 위치에 쓰고 썸네일을 만든다. | 옛 구조 |
| `FtpFileUploader` | 기타 | FTP 업로드 도우미. | 지울 후보 |
| `FtpReply` | 기타 | FTP 서버 응답(외부 공개 코드). | 지울 후보 |
| `GetThumbImage` | 기타 | 그림을 줄여 썸네일 파일을 만든다(FileUploader가 쓴다). |  |
| `StringUtil` | 기타 | 문자열 도우미(빈 값 처리, 태그 제거 등). | 옛 구조 |
| `TransactionUtil` | 기타 | 프로그램 방식 트랜잭션(tx.getTransaction()) 도우미 (R-040). |  |

### framework.util.constant

업로드 허용 확장자 등 상수.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `FtpConstant` | 기타 | 업로드 허용 확장자 목록과 옛 FTP 상수. | 옛 구조 |

### install

설치 대신 기동할 때 하는 일(처음 관리자 계정 만들기).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `InitialAdminCreator` | 서비스 | 초기 관리자 계정을 만든다 (웹 인스톨러를 대체, R-023). |  |

### install.migration

자바로 쓴 Flyway 마이그레이션(SQL 마이그레이션은 src/main/resources/db/migration).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `V2__bcrypt_passwords` | 부품 | Flyway V2: 비밀번호를 BCrypt로 바꾼다 (R-018, 2026-11-24). |  |

### util

[옛 구조] 요청·세션 도우미.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `PageNavigation` | 기타 | 옛 게시판 페이지 번호 도우미. | 지울 후보 |
| `RequestManager` | 기타 | 요청에서 접속 IP(X-forwarded-for 포함)와 세션 값을 읽는 도우미. | 옛 구조 |
| `SessionUtil` | 기타 | 세션 값 도우미. | 지울 후보 |

### web.common

[옛 구조] 공통 기능.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `DownLoadAction` | 기타 | 옛 파일 내려받기 처리. | 지울 후보 |

### web.common.biz.dao

여러 기능이 함께 쓰는 테이블 매퍼(DEM, 테이블 하나의 등록·수정·삭제·키 조회).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `WeAccessDEM` | DEM | WE_ACCESS 테이블 매퍼(DEM): 접근 허용 IP 등록·사용 여부. |  |
| `WeAddFriendDEM` | DEM | WE_ADD_FRIEND 테이블 매퍼(DEM): 인맥 추가·되살리기·끊기. |  |
| `WeAlarmInfoDEM` | DEM | WE_ALARM_INFO 테이블 매퍼(DEM): 알림 행의 공간 옮기기. |  |
| `WeBbsCommentDEM` | DEM | WE_BBS_COMMENT 테이블 매퍼(DEM): 게시글 댓글 등록·수정·삭제 표시. |  |
| `WeBbsDEM` | DEM | WE_BBS 테이블 매퍼(DEM): 공간 게시글 등록·수정·삭제 표시·조회 수. |  |
| `WeFavoriteDEM` | DEM | WE_FAVORITE 테이블 매퍼(DEM): 즐겨찾기 등록·해제·공간 옮기기. |  |
| `WeFileDEM` | DEM | WE_FILE 테이블 매퍼(DEM): 저장 전 임시 파일 지우기. |  |
| `WeGroupInfoDEM` | DEM | WE_GROUP_INFO 테이블 매퍼(DEM): 그룹 등록·수정·삭제 표시. |  |
| `WeGroupUserDEM` | DEM | WE_GROUP_USER 테이블 매퍼(DEM): 그룹 회원 넣기·되살리기·빼기. |  |
| `WeMenuDEM` | DEM | WE_MENU 테이블 매퍼(DEM): 헤더 메뉴 등록·수정·삭제. |  |
| `WeProfileDEM` | DEM | WE_PROFILE 테이블 매퍼(DEM): 등급·점수·탈퇴·사이트·사진 수정. |  |
| `WeSpaceDEM` | DEM | WE_SPACE 테이블 매퍼(DEM): 공간 등록·수정. |  |
| `WeSpaceGroupDEM` | DEM | WE_SPACE_GROUP 테이블 매퍼(DEM): 공간 그룹 권한 행 바꾸기. |  |
| `WeSpaceImageDEM` | DEM | WE_SPACE_IMAGE 테이블 매퍼(DEM): 공간 로고 등록·수정. |  |
| `WeSpaceJoinDEM` | DEM | WE_SPACE_JOIN 테이블 매퍼(DEM): 가입 요청 처리·초대. |  |
| `WeSpaceUserDEM` | DEM | WE_SPACE_USER 테이블 매퍼(DEM): 공간 회원 권한 행 바꾸기·조회 권한 주기. |  |
| `WeTemplateDEM` | DEM | WE_TEMPLATE 테이블 매퍼(DEM): 마크다운 서식 등록·수정·삭제 표시. |  |
| `WeUserDEM` | DEM | WE_USER 테이블 매퍼(DEM): 승인·비밀번호·탈퇴·이름 수정. |  |
| `WeWikiAgreeDEM` | DEM | WE_WIKI_AGREE 테이블 매퍼(DEM): 위키 추천 기록. |  |
| `WeWikiBakDEM` | DEM | WE_WIKI_BAK 테이블 매퍼(DEM): 위키 이전 판 보관. |  |
| `WeWikiDEM` | DEM | WE_WIKI 테이블 매퍼(DEM): 위키 등록·수정·삭제 표시·조회 수·글타래 순서·위치. |  |
| `WeWikiFileDEM` | DEM | WE_WIKI_FILE 테이블 매퍼(DEM): 위키 첨부 등록·사용 여부. |  |
| `WeWikiLinkDEM` | DEM | WE_WIKI_LINK 테이블 매퍼(DEM): 위키 링크 행 사용 여부. |  |
| `WeWikiLogDEM` | DEM | WE_WIKI_LOG 테이블 매퍼(DEM): 위키 작업 기록. |  |
| `WeWikiNoteDEM` | DEM | WE_WIKI_NOTE 테이블 매퍼(DEM): 위키 각주 행 사용 여부. |  |
| `WeWikiSummaryDEM` | DEM | WE_WIKI_SUMMARY 테이블 매퍼(DEM): 위키 요약 행 사용 여부. |  |
| `WeWikiTagDEM` | DEM | WE_WIKI_TAG 테이블 매퍼(DEM): 태그 사용 여부 수정. |  |

### web.common.biz.dao.vo

여러 기능이 함께 쓰는 VO: 자체 ORM 엔티티(WE_* 테이블 한 행, 옛 구조)·업무 열거형·로그인 세션 값 등(옛 web/domain·web/vo) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `Attachment` | 엔티티 | 옛 첨부 엔티티(attachments). | 지울 후보 |
| `AttachmentCategory` | 열거형 | 옛 첨부 분류. | 지울 후보 |
| `AttachmentType` | 열거형 | 옛 첨부 보기·내려받기 구분. | 지울 후보 |
| `AuthorityType` | 열거형 | 공간 공개 범위: ALLGROUP(로그인한 모두)·GROUP(지정 그룹)·USER(지정 회원). |  |
| `BaseObjectBean` | 기타 | 엔티티·값 객체의 공통 부모(toString·equals와 옛 결과 칸). |  |
| `FavorityType` | 열거형 | 즐겨찾기 종류: SPACE(공간)·WIKI(위키). |  |
| `ImageInfo` | 기타 | 그림 크기 정보. | 지울 후보 |
| `JoinStatus` | 열거형 | 공간 가입 신청·초대 상태: APPROVE·REQUEST·CANCEL·REJECT·REAPPLICATION. |  |
| `JoinType` | 열거형 | 공간 가입 구분: INVITE(초대)·REQUEST(가입 신청). |  |
| `JsonResponse` | 기타 | 옛 AJAX 응답 묶음. | 지울 후보 |
| `MemberSessionVo` | 값 | 로그인 회원 세션 값(번호·아이디·닉네임·등급 등). |  |
| `Temp` | 엔티티 | 옛 시험용 엔티티(TEMP). | 지울 후보 |
| `TempUploadVo` | 값 | 업로드한 파일 정보(저장 이름·경로·크기). |  |
| `TempVo` | 값 | 옛 임시 값. | 지울 후보 |
| `UploadFileVo` | 값 | 옛 업로드 값. | 지울 후보 |
| `WeAddFriend` | 엔티티 | 엔티티: WE_ADD_FRIEND(인맥). | 옛 구조 |
| `WeBbs` | 엔티티 | 엔티티: WE_BBS(공간 게시판 글). | 옛 구조 |
| `WeCategory` | 엔티티 | 엔티티: WE_CATEGORY(옛 분류). | 지울 후보 |
| `WeFavorite` | 엔티티 | 엔티티: WE_FAVORITE(공간·위키 즐겨찾기). | 옛 구조 |
| `WeFile` | 엔티티 | 엔티티: WE_FILE(위키 저장 전 임시 첨부). | 옛 구조 |
| `WeGroupInfo` | 엔티티 | 엔티티: WE_GROUP_INFO(그룹. | 옛 구조 |
| `WeGroupUser` | 엔티티 | 엔티티: WE_GROUP_USER(그룹 회원. | 옛 구조 |
| `WeMenu` | 엔티티 | 엔티티: WE_MENU(헤더 메뉴). | 옛 구조 |
| `WePoint` | 열거형 | 회원 포인트 종류와 점수(위키 등록 등). |  |
| `WeProfile` | 엔티티 | 엔티티: WE_PROFILE(회원 프로필: 등급·포인트·사진). | 옛 구조 |
| `WeSpace` | 엔티티 | 엔티티: WE_SPACE(공간: 이름·공개 범위·관리자). | 옛 구조 |
| `WeSpaceAuthority` | 기타 | 옛 공간 권한 값. | 지울 후보 |
| `WeSpaceGroup` | 엔티티 | 엔티티: WE_SPACE_GROUP(공간 그룹 권한 행). | 지울 후보 |
| `WeSpaceImage` | 엔티티 | 엔티티: WE_SPACE_IMAGE(공간 로고). | 지울 후보 |
| `WeSpaceJoin` | 엔티티 | 엔티티: WE_SPACE_JOIN(공간 가입 신청·초대). | 옛 구조 |
| `WeSpaceUser` | 엔티티 | 엔티티: WE_SPACE_USER(공간 회원 권한 행). | 지울 후보 |
| `WeTemplate` | 엔티티 | 엔티티: WE_TEMPLATE(위키 템플릿). | 옛 구조 |
| `WeTmpFile` | 엔티티 | 엔티티: WE_TMP_FILE(옛 임시 파일). | 지울 후보 |
| `WeUser` | 엔티티 | 엔티티: WE_USER(회원 계정). | 옛 구조 |
| `WeUserInfo` | 엔티티 | 엔티티: WE_USER_INFO. | 지울 후보 |
| `WeWiki` | 엔티티 | 엔티티: WE_WIKI(위키 문서). | 옛 구조 |
| `WeWikiAgree` | 엔티티 | 엔티티: WE_WIKI_AGREE(위키 공감). | 옛 구조 |
| `WeWikiBak` | 엔티티 | 엔티티: WE_WIKI_BAK(위키 리비전 기록). | 옛 구조 |
| `WeWikiComment` | 엔티티 | 엔티티: WE_WIKI_COMMENT(위키 댓글). | 옛 구조 |
| `WeWikiFile` | 엔티티 | 엔티티: WE_WIKI_FILE(위키에 붙은 첨부). | 옛 구조 |
| `WeWikiLink` | 엔티티 | 엔티티: WE_WIKI_LINK(위키 안 링크). | 옛 구조 |
| `WeWikiLog` | 기타 | 위키 활동 기록 한 줄(WeWikiLogDEM.insertWikiLog). | 옛 구조 |
| `WeWikiNote` | 엔티티 | 엔티티: WE_WIKI_NOTE(위키 각주). | 옛 구조 |
| `WeWikiSummary` | 엔티티 | 엔티티: WE_WIKI_SUMMARY(위키 목차). | 옛 구조 |
| `WeWikiTag` | 엔티티 | 엔티티: WE_WIKI_TAG(위키 태그, 리비전마다). | 옛 구조 |
| `WikiFavoriteVo` | 값 | 즐겨찾기 위키 한 줄(UserFavorDQM.xml). | 옛 구조 |

### web.common.dao

[옛 구조] 자체 ORM 엔티티 공통 DAO.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `EntityDao` | 인터페이스 | 자체 ORM 엔티티의 넣기·고치기·지우기·조회 DAO 인터페이스. | 옛 구조 |
| `EntityDaoImpl` | DAO | EntityDao 구현(EntityManager로 SQL을 만든다). | 옛 구조 |

### web.common.service

[옛 구조] 자체 ORM 엔티티 공통 서비스(엔티티 하나 읽기 getRowEntity 등).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `EntityService` | 인터페이스 | 자체 ORM 엔티티 공통 서비스 인터페이스. | 옛 구조 |
| `EntityServiceImpl` | 서비스 | EntityService 구현. | 옛 구조 |

### web.error

오류 화면 /error 하나(화면 요청은 안내, /api/** 요청은 JSON).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `ErrorPageController` | 컨트롤러 | 오류 화면 (48, R-044). |  |

### web.frontend

React 화면(/app/**)의 index.html을 내려 주는 컨트롤러.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `FrontendController` | 컨트롤러 | React 화면의 시작 파일 (R-019 7단계). |  |

### web.login.account

로그인 전 계정 기능: 첫 화면 통계, 가입, 아이디 찾기(새 구조, AccountDQM).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `DevLoginAccounts` | 부품 | 로그인 화면에 보여 줄 개발용 시험 계정 목록 (R-076). |  |

### web.login.account.biz

가입·아이디 찾기·첫 화면 통계(로그인 전): 업무 로직(BIZ) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AccountBIZ` | BIZ | 로그인 전 계정 기능 (41-login-join-screens, R-019 9-3): 첫 화면 통계, 가입, 아이디 찾기. |  |

### web.login.account.biz.dao

가입·아이디 찾기·첫 화면 통계(로그인 전): 매퍼 인터페이스(DQM·DEM).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AccountDQM` | DQM | 회원 가입 조회 매퍼(DQM): 아이디·별명 중복 확인. |  |

### web.login.account.svc

가입·아이디 찾기·첫 화면 통계(로그인 전): 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AccountSVC` | SVC | 로그인 전 계정 기능(첫 화면 통계·가입·아이디 찾기) 서비스(R-091 90). |  |

### web.login.account.svc.impl

가입·아이디 찾기·첫 화면 통계(로그인 전): 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AccountSVCImpl` | SVCImpl | 로그인 전 계정 기능(첫 화면 통계·가입·아이디 찾기) 서비스 구현(R-091 90). |  |

### web.login.biz

로그인 회원 조회·가입 저장·비밀번호 변경: 업무 로직(BIZ) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `LoginBIZ` | BIZ | 로그인 회원 조회·가입 저장·비밀번호 변경·마지막 방문 시각 업무 로직. | 옛 구조 |

### web.login.biz.dao

로그인 회원 조회·가입 저장·비밀번호 변경: 매퍼 인터페이스(DQM·DEM).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `LoginDQM` | DQM | 로그인 조회 매퍼(DQM): 아이디로 세션 정보, 비밀번호 저장 값(R-018). |  |

### web.login.controller

옛 가입 주소를 React 가입 화면으로 이동시키는 컨트롤러.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `LoginController` | 컨트롤러 | 옛 가입 주소(/join)를 React 가입 화면(/app/join)으로 이동시킨다. |  |

### web.login.service

비밀번호 저장·비교·아이디 규칙(PasswordService, 공통 서비스).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `PasswordService` | 서비스 | 비밀번호 저장·비교와 아이디 규칙 (R-018, R-034). |  |

### web.login.svc

로그인 회원 조회·가입 저장·비밀번호 변경: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `LoginSVC` | SVC | 로그인할 때 회원 조회(Spring Security의 MetanetUserDetailService·UserIdPasswordAuthenticationService가 부른다) 서비스(R-091 90). |  |

### web.login.svc.impl

로그인 회원 조회·가입 저장·비밀번호 변경: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `LoginSVCImpl` | SVCImpl | 로그인할 때 회원 조회(Spring Security의 MetanetUserDetailService·UserIdPasswordAuthenticationService가 부른다) 서비스 구현(R-091 90). |  |

### web.main.biz

첫 화면 통계와 방문 수: 업무 로직(BIZ) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `MainBIZ` | BIZ | 첫 화면 통계와 방문 수 서비스. | 옛 구조 |
| `VisitCounter` | 기타 | 방문 수(오늘·전체) 집계. |  |

### web.main.biz.dao

첫 화면 통계와 방문 수: 매퍼 인터페이스(DQM·DEM).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `MainDQM` | DQM | 첫 화면 수 조회 매퍼(DQM): 위키 수·태그 수. |  |

### web.main.controller

옛 첫 화면·검색·대시보드 주소를 React 화면으로 이동시키는 컨트롤러.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `MainController` | 컨트롤러 | 첫 화면·검색·대시보드 옛 주소. |  |

### web.main.dashboard.biz

대시보드: 업무 로직(BIZ) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `DashboardBIZ` | BIZ | 대시보드 업무 로직: 구간 고르기·쪽 나눔·요약(R-091 88, 처음 39-dashboard-screen). |  |

### web.main.dashboard.biz.dao

대시보드: 매퍼 인터페이스(DQM·DEM).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `DashboardDQM` | DQM | 대시보드 조회 쿼리(DashboardDQM.xml, R-091 88). |  |

### web.main.dashboard.svc

대시보드: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `DashboardSVC` | SVC | 대시보드 서비스(R-091 88). |  |

### web.main.dashboard.svc.impl

대시보드: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `DashboardSVCImpl` | SVCImpl | 대시보드 서비스 구현(R-091 88). |  |

### web.main.semumenu.biz

메뉴별 위키: 업무 로직(BIZ) (R-096).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `SemuMenuBIZ` | BIZ | 메뉴별 위키 업무 로직: 메뉴 목록, 메뉴-위키 연결 저장(96-semu-menu-tree, R-096). |  |

### web.main.semumenu.biz.dao

메뉴별 위키: 매퍼 인터페이스(DQM·DEM), XML은 resources 같은 경로 (R-096).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `SemuMenuDQM` | DQM | 메뉴별 위키 조회 쿼리(SemuMenuDQM.xml, resources 같은 경로, 96-semu-menu-tree, R-096). |  |
| `WeSemuMenuDEM` | DEM | WE_SEMU_MENU 테이블 매퍼(DEM): 메뉴 키 조회(96-semu-menu-tree, R-096). |  |
| `WeSemuMenuWikiDEM` | DEM | WE_SEMU_MENU_WIKI 테이블 매퍼(DEM): 메뉴-위키 연결 삭제·추가(96-semu-menu-tree, R-096). |  |

### web.main.semumenu.svc

메뉴별 위키: 서비스 인터페이스(SVC) (R-096).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `SemuMenuSVC` | SVC | 메뉴별 위키 서비스(96-semu-menu-tree, R-096). |  |

### web.main.semumenu.svc.impl

메뉴별 위키: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-096).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `SemuMenuSVCImpl` | SVCImpl | 메뉴별 위키 서비스 구현(96-semu-menu-tree, R-096). |  |

### web.space.biz.dao

공간 권한 행 조회: 매퍼 인터페이스(DQM·DEM).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `SpaceDQM` | DQM | 공간 권한 조회 매퍼(DQM): 그룹·회원 권한 행 확인(SpacePermissionService, R-043). |  |

### web.space.board.biz

공간 게시판: 업무 로직(BIZ) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `SpaceBoardBIZ` | BIZ | 공간 게시판 (38-space-board-screens, R-019 9-2). |  |

### web.space.board.biz.dao

공간 게시판: 매퍼 인터페이스(DQM·DEM).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `SpaceBoardDQM` | DQM | 공간 게시판 조회 매퍼(DQM): 글 수·글 목록·글·댓글. |  |

### web.space.board.biz.dao.vo

공간 게시판: 이 기능만 쓰는 VO (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `PostForm` | 값 | 게시글 쓰기·수정 본문 {title, text} (38-space-board-screens). |  |

### web.space.board.svc

공간 게시판: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `SpaceBoardSVC` | SVC | 공간 게시판 서비스(R-091 90). |  |

### web.space.board.svc.impl

공간 게시판: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `SpaceBoardSVCImpl` | SVCImpl | 공간 게시판 서비스 구현(R-091 90). |  |

### web.space.controller

옛 공간·게시판 화면 주소를 React 화면으로 이동시키는 컨트롤러.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `BoardController` | 컨트롤러 | 옛 공간 게시판 화면 주소. |  |
| `SpaceController` | 컨트롤러 | 옛 공간 화면 주소. |  |

### web.space.service

공간 권한의 서버 판정(SpacePermissionService).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `AuthorityProcessor` | 인터페이스 | 옛 공간 권한 처리 인터페이스. | 지울 후보 |
| `SpacePermissionService` | 서비스 | 공간 권한의 서버 판정 (R-043, sdd/02_plan/09_security/23-space-permission.md). |  |

### web.space.settings.biz

공간 만들기·설정·로고·가입 관리: 업무 로직(BIZ) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `SpaceSettingsBIZ` | BIZ | 공간 만들기·설정·로고·가입 관리 (36-space-manage-screens, R-019 9-2). |  |

### web.space.settings.biz.dao

공간 만들기·설정·로고·가입 관리: 매퍼 인터페이스(DQM·DEM).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `SpaceSettingsDQM` | DQM | 공간 설정 조회 매퍼(DQM): 이름 중복, 권한 행, 그룹·회원 고르기, 로고, 가입 요청·초대. |  |

### web.space.settings.biz.dao.vo

공간 만들기·설정·로고·가입 관리: 이 기능만 쓰는 VO (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `SpaceForm` | 값 | 공간 만들기·수정 요청 본문 (36-space-manage-screens). |  |

### web.space.settings.svc

공간 만들기·설정·로고·가입 관리: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `SpaceSettingsSVC` | SVC | 공간 만들기·설정·로고·가입 관리 서비스(R-091 90). |  |

### web.space.settings.svc.impl

공간 만들기·설정·로고·가입 관리: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `SpaceSettingsSVCImpl` | SVCImpl | 공간 만들기·설정·로고·가입 관리 서비스 구현(R-091 90). |  |

### web.space.view.biz

공간 목록·공간 메인·위키 트리: 업무 로직(BIZ) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `SpaceViewBIZ` | BIZ | 공간 보기 (35-space-view-screens, R-019 9-2). |  |

### web.space.view.biz.dao

공간 목록·공간 메인·위키 트리: 매퍼 인터페이스(DQM·DEM).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `SpaceViewDQM` | DQM | 공간 보기 조회 매퍼(DQM): 공간 목록·상세·구성원·가입 상태·위키 트리. |  |

### web.space.view.biz.dao.vo

공간 목록·공간 메인·위키 트리: 이 기능만 쓰는 VO (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `WikiTree` | 기타 | 공간 위키를 상하위 관계로 묶고 맨 위 문서 단위로 페이지를 나눈다 (35-space-view-screens, 사용자 결정 2026-11-25). |  |

### web.space.view.svc

공간 목록·공간 메인·위키 트리: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `SpaceViewSVC` | SVC | 공간 보기 서비스(R-091 90). |  |

### web.space.view.svc.impl

공간 목록·공간 메인·위키 트리: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `SpaceViewSVCImpl` | SVCImpl | 공간 보기 서비스 구현(R-091 90). |  |

### web.system

시스템 부품: 데이터 폴더 경로, 운영 설정 검사, 옛 상수·세션 도우미.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `ProdConfigCheck` | 부품 | 운영(prod 프로필) 필수 설정 검사 (R-028, 2026-11-26 51). |  |
| `SessionService` | 기타 | 보안 표현식에서 로그인 회원의 역할을 확인하는 도우미. | 옛 구조 |
| `SystemConst` | 기타 | 설정 파일(config.properties) 값과 공통 상수. | 옛 구조 |
| `TasWikiPaths` | 부품 | 앱이 쓰는 파일의 위치 (R-030, 5단계). |  |

### web.system.argumentresolver

컨트롤러 인자 @LoginUser에 로그인 회원을 넣는 부품.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `LoginUser` | 어노테이션 | 로그인 사용자 웹 객체를 컨트롤러의 인자로 받게 해준다. |  |
| `LoginUserWebArgumentResolver` | 기타 | LoginUser 어노테이션이 있는 컨트롤러 메소드에 로그인 사용자 객체를 주입해준다. |  |

### web.system.interceptor

MVC 인터셉터(관리자가 비밀번호를 초기화한 회원의 다른 요청 막기).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `PasswordChangeRequiredInterceptor` | 기타 | 관리자가 비밀번호를 초기화한 회원은 비밀번호를 바꾸기 전까지 다른 기능을 쓸 수 없다 (R-034, 2026-11-24 사용자 결정 "첫 로그인 때 바꾸도록"). |  |

### web.system.security

Spring Security 부품: 로그인 인증, 등급별 역할과 leastLevel 표현식, 로그인 성공·실패·로그아웃 처리, 401·403 응답, IP 차단 필터, 자동 로그인 키.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `ApiAwareAuthenticationEntryPoint` | 기타 | 로그인하지 않은 사용자가 보호된 경로를 요청했을 때. |  |
| `AuthenticationService` | 인터페이스 | 아이디·비밀번호 로그인 인증 인터페이스. | 옛 구조 |
| `AuthenticationUtils` | 기타 | 지금 로그인한 회원(MemberSessionVo)과 역할을 보안 컨텍스트에서 꺼내는 도우미. |  |
| `IPRestrictFilter` | 기타 | 접근 제어(IP 차단) 목록에 있는 주소의 요청을 막는 필터. |  |
| `MetanetAccessDeniedHandler` | 기타 | 권한 없는 요청(403) 처리: /api/**는 JSON, 화면 요청은 오류 화면. |  |
| `MetanetAuthenticationProvider` | 기타 | 로그인 인증 제공자: 아이디·비밀번호를 확인하고 로그인 회원 정보를 만든다. |  |
| `MetanetAuthorityType` | 열거형 | 보안 역할: ROLE_USER·ROLE_SPACE_ADMIN(등급 3)·ROLE_MANAGER(8)·ROLE_SUPER_ADMIN(9). |  |
| `MetanetLogoutHandler` | 기타 | 로그아웃 성공 처리: 세션을 끝내고 정해진 주소로 이동한다. |  |
| `MetanetSecurityExpressionRoot` | 기타 | 보안 설정의 leastLevel(n) 표현식(회원 등급이 n 이상). |  |
| `MetanetUserDetailService` | 기타 | 아이디로 회원을 읽어 등급별 보안 역할을 붙인 로그인 정보를 만든다. |  |
| `MetanetUserDetails` | 기타 | Spring Security 로그인 정보에 로그인 회원(MemberSessionVo)을 담는다. |  |
| `MetanetWebSecurityExpressionHandler` | 기타 | leastLevel 표현식을 쓰게 하는 보안 표현식 처리기. |  |
| `RememberMeKey` | 기타 | 자동 로그인(remember-me) 쿠키 서명 키 (R-018, 2026-11-24). |  |
| `UserAuthenticationFailureHandler` | 기타 | 로그인 실패 처리: 실패 이동 주소를 이 앱 안의 경로로만 허용한다. |  |
| `UserAuthenticationSuccessHandler` | 기타 | 로그인 성공 처리: 저장해 둔 원래 주소(없으면 기본 주소)로 이동한다. |  |
| `UserIdPasswordAuthenticationService` | 서비스 | AuthenticationService 구현: 아이디로 회원을 찾고 비밀번호를 PasswordService로 비교한다. | 옛 구조 |

### web.user.biz

회원 활동·즐겨찾기·탈퇴: 업무 로직(BIZ) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `UserActionBIZ` | BIZ | 공간 가입 신청·초대 상태 변경 업무 로직. | 옛 구조 |
| `UserFavorBIZ` | BIZ | 내 즐겨찾기 목록 업무 로직. | 옛 구조 |
| `UserProfileBIZ` | BIZ | 회원 탈퇴 업무 로직. | 옛 구조 |

### web.user.biz.dao

회원 활동·즐겨찾기·탈퇴: 매퍼 인터페이스(DQM·DEM).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `UserFavorDQM` | DQM | 즐겨찾기 조회 매퍼(DQM): 내 즐겨찾기 공간·위키. |  |

### web.user.biz.dao.vo

회원 활동·즐겨찾기·탈퇴: 이 기능만 쓰는 VO (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `ProfileVo` | 값 | 회원 프로필 값(탈퇴 처리). | 옛 구조 |

### web.user.controller

옛 내 정보 화면 주소를 React 화면으로 이동시키는 컨트롤러.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `MyInfoController` | 컨트롤러 | 옛 내 정보 화면 주소. |  |

### web.user.myinfo.biz

내 정보: 업무 로직(BIZ) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `MyGroupBIZ` | BIZ | 그룹 관리자가 자기 그룹의 회원을 넣고 뺀다 (82, R-083). |  |
| `MyInfoBIZ` | BIZ | 내 정보 (40-my-info-screens, R-019 9-3). |  |

### web.user.myinfo.biz.dao

내 정보: 매퍼 인터페이스(DQM·DEM).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `MyInfoDQM` | DQM | 내 정보 조회 매퍼(DQM): 프로필·별명 중복·가입 요청·인맥. |  |

### web.user.myinfo.svc

내 정보: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `MyGroupSVC` | SVC | 그룹 관리자의 자기 그룹 회원 관리 서비스(R-091 90). |  |
| `MyInfoSVC` | SVC | 내 정보 서비스(R-091 90). |  |

### web.user.myinfo.svc.impl

내 정보: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `MyGroupSVCImpl` | SVCImpl | 그룹 관리자의 자기 그룹 회원 관리 서비스 구현(R-091 90). |  |
| `MyInfoSVCImpl` | SVCImpl | 내 정보 서비스 구현(R-091 90). |  |

### web.user.svc

회원 활동·즐겨찾기·탈퇴: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `UserActionSVC` | SVC | 공간 가입 신청·초대 상태 변경 서비스(R-091 90). |  |
| `UserFavorSVC` | SVC | 내 즐겨찾기 목록 서비스(R-091 90). |  |

### web.user.svc.impl

회원 활동·즐겨찾기·탈퇴: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `UserActionSVCImpl` | SVCImpl | 공간 가입 신청·초대 상태 변경 서비스 구현(R-091 90). |  |
| `UserFavorSVCImpl` | SVCImpl | 내 즐겨찾기 목록 서비스 구현(R-091 90). |  |

### web.wiki.common.biz

즐겨찾기·인맥·임시 첨부·포인트 등 공통 업무: 업무 로직(BIZ) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `CommonBIZ` | BIZ | 즐겨찾기 추가·삭제, 인맥 삭제, 임시 첨부, 포인트 등 여러 기능이 함께 쓰는 업무 로직. | 옛 구조 |

### web.wiki.common.service

접근 제어 IP 목록(RestrictIpService, 공통 서비스).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `RestrictIpService` | 기타 | 접근 제어 IP 목록을 DB에서 읽어 두고 IPRestrictFilter가 확인하게 한다. |  |

### web.wiki.common.svc

즐겨찾기·인맥·임시 첨부·포인트 등 공통 업무: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `CommonSVC` | SVC | 공간 즐겨찾기 추가·즐겨찾기 삭제·인맥 삭제 서비스(R-091 90). |  |

### web.wiki.common.svc.impl

즐겨찾기·인맥·임시 첨부·포인트 등 공통 업무: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `CommonSVCImpl` | SVCImpl | 공간 즐겨찾기 추가·즐겨찾기 삭제·인맥 삭제 서비스 구현(R-091 90). |  |

### web.wiki.delete.biz

위키 삭제: 업무 로직(BIZ) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `WikiDeleteBIZ` | BIZ | 위키 삭제 (43-author-wiki-delete, R-051 사용자 결정 2026-11-26). |  |

### web.wiki.delete.biz.dao

위키 삭제: 매퍼 인터페이스(DQM·DEM).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `WikiDeleteDQM` | DQM | 위키 삭제 조회 매퍼(DQM): 위키 정보·같은 글타래 행. |  |

### web.wiki.delete.svc

위키 삭제: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `WikiDeleteSVC` | SVC | 위키 삭제 서비스(R-091 90). |  |

### web.wiki.delete.svc.impl

위키 삭제: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `WikiDeleteSVCImpl` | SVCImpl | 위키 삭제 서비스 구현(R-091 90). |  |

### web.wiki.keyword.controller

옛 키워드(태그) 화면 주소를 React 화면으로 이동시키는 컨트롤러.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `TagController` | 컨트롤러 | 키워드 화면은 React(34-wiki-list-screens, R-019 9-1, 데이터는 GET /api/tags·/api/tags/wikis). |  |

### web.wiki.list

여러 공간을 가로지르는 위키 목록: 내 위키·검색·키워드(새 구조, WikiListDQM)와 옛 목록 주소 이동.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `LegacyRedirects` | 기타 | 옛 목록 주소(JSP 헤더 검색창, 태그 구름 링크, 메뉴)를 React 화면 주소로 바꾼다 (34-wiki-list-screens). |  |

### web.wiki.list.biz

위키 목록·검색·키워드: 업무 로직(BIZ) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `WikiListBIZ` | BIZ | 내 위키·검색·키워드 목록 (34-wiki-list-screens, R-019 9-1). |  |

### web.wiki.list.biz.dao

위키 목록·검색·키워드: 매퍼 인터페이스(DQM·DEM).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `WikiListDQM` | DQM | 여러 공간을 가로지르는 위키 목록 조회 매퍼(DQM): 내 위키·검색·태그(R-043 viewableSpace). |  |

### web.wiki.list.svc

위키 목록·검색·키워드: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `WikiListSVC` | SVC | 내 위키·검색·키워드 목록 서비스(R-091 90). |  |

### web.wiki.list.svc.impl

위키 목록·검색·키워드: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `WikiListSVCImpl` | SVCImpl | 내 위키·검색·키워드 목록 서비스 구현(R-091 90). |  |

### web.wiki.markdown

마크다운 위키: 렌더러·새니타이저, 문서 저장·리비전, 첨부, 템플릿, 댓글(MarkdownWikiDQM, 쓰기는 WeWikiDEM 등 테이블 DEM).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `MarkdownHtmlPolicy` | 기타 | 마크다운 렌더링 결과에 쓰는 HTML 허용 목록 (R-016 8단계, R-025). |  |
| `MarkdownRenderer` | 부품 | 위키 마크다운 렌더러 (R-016 8단계). |  |
| `MarkdownTooLongException` | 예외 | 마크다운 원문이 MarkdownRenderer#MAX_LENGTH를 넘음 |  |
| `RenderedMarkdown` | 기타 | 마크다운 렌더링 결과 (R-016 8단계). |  |

### web.wiki.markdown.biz

마크다운 위키 저장·첨부·템플릿·댓글: 업무 로직(BIZ) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `MarkdownFileBIZ` | BIZ | 마크다운 위키 첨부 (R-016 8단계, 32-markdown-wiki-extras). |  |
| `MarkdownTemplateBIZ` | BIZ | 마크다운 템플릿 (R-016 8단계, 32-markdown-wiki-extras). |  |
| `MarkdownWikiBIZ` | BIZ | 마크다운 위키 문서 저장 (R-016 8단계, 30-markdown-engine). |  |
| `WikiCommentBIZ` | BIZ | 위키 댓글 (31, React 보기 화면). |  |

### web.wiki.markdown.biz.dao

마크다운 위키 저장·첨부·템플릿·댓글: 매퍼 인터페이스(DQM·DEM).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `MarkdownWikiDQM` | DQM | 마크다운 위키 조회 매퍼(DQM): 위키·잠금·글타래 위치·첨부·서식·개정판·댓글. |  |

### web.wiki.markdown.biz.dao.vo

마크다운 위키 저장·첨부·템플릿·댓글: 이 기능만 쓰는 VO (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `WikiDraft` | 기타 | 저장할 마크다운 위키 값(검사를 마친 값). |  |

### web.wiki.markdown.svc

마크다운 위키 저장·첨부·템플릿·댓글: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `MarkdownFileSVC` | SVC | 마크다운 위키 첨부 서비스(R-091 90). |  |
| `MarkdownTemplateSVC` | SVC | 마크다운 템플릿 서비스(R-091 90). |  |
| `MarkdownWikiSVC` | SVC | 마크다운 위키 문서 서비스(R-091 90). |  |
| `WikiCommentSVC` | SVC | 위키 댓글 서비스(R-091 90). |  |

### web.wiki.markdown.svc.impl

마크다운 위키 저장·첨부·템플릿·댓글: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `MarkdownFileSVCImpl` | SVCImpl | 마크다운 위키 첨부 서비스 구현(R-091 90). |  |
| `MarkdownTemplateSVCImpl` | SVCImpl | 마크다운 템플릿 서비스 구현(R-091 90). |  |
| `MarkdownWikiSVCImpl` | SVCImpl | 마크다운 위키 문서 서비스 구현(R-091 90). |  |
| `WikiCommentSVCImpl` | SVCImpl | 위키 댓글 서비스 구현(R-091 90). |  |

### web.wiki.move.biz

위키 이동: 업무 로직(BIZ) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `WikiMoveBIZ` | BIZ | 위키 이동 (65-wiki-move, R-066 사용자 결정 2026-12-08). |  |

### web.wiki.move.biz.dao

위키 이동: 매퍼 인터페이스(DQM·DEM).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `WikiMoveDQM` | DQM | 위키 이동 조회 매퍼(DQM): 위키 정보·글타래 잠금·순서·공간 그룹 관리자 확인·공간 목록. |  |

### web.wiki.move.svc

위키 이동: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `WikiMoveSVC` | SVC | 위키 이동 서비스(R-091 90). |  |

### web.wiki.move.svc.impl

위키 이동: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `WikiMoveSVCImpl` | SVCImpl | 위키 이동 서비스 구현(R-091 90). |  |

### web.wiki.parser.biz

위키 공감·신고·즐겨찾기: 업무 로직(BIZ) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `WikiBIZ` | BIZ | 위키 즐겨찾기 추가 업무 로직. | 옛 구조 |
| `WikiFunctionBIZ` | BIZ | 위키 공감·신고 업무 로직. | 옛 구조 |

### web.wiki.parser.controller

옛 위키·템플릿 주소를 React 화면으로 이동시키는 컨트롤러.

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `TemplateController` | 컨트롤러 | 옛 템플릿 주소를 React 템플릿 화면(/app/templates)으로 이동시킨다. |  |
| `WikiController` | 컨트롤러 | 옛 위키 주소. |  |

### web.wiki.parser.svc

위키 공감·신고·즐겨찾기: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `WikiFunctionSVC` | SVC | 위키 공감·신고 서비스(R-091 90). |  |
| `WikiSVC` | SVC | 위키 즐겨찾기 추가 서비스(R-091 90). |  |

### web.wiki.parser.svc.impl

위키 공감·신고·즐겨찾기: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).

| 클래스 | 종류 | 설명 | 상태 |
|---|---|---|---|
| `WikiFunctionSVCImpl` | SVCImpl | 위키 공감·신고 서비스 구현(R-091 90). |  |
| `WikiSVCImpl` | SVCImpl | 위키 즐겨찾기 추가 서비스 구현(R-091 90). |  |

## MyBatis 매퍼 (`src/main/resources/com/ltis/taswiki` 아래 `…/biz/dao/*.xml`, 인터페이스와 같은 경로)

| 파일 | 설명 |
|---|---|
| `admin/content/biz/dao/AdminContentDQM.xml` | AdminContentDQM: 관리자 콘텐츠 조회: 현황 수·공간·위키·키워드·게시글 목록 (옛 AdminContent.xml). |
| `admin/member/biz/dao/AdminMemberDQM.xml` | AdminMemberDQM: 관리자 회원·그룹 조회: 회원 목록·상세, 그룹·그룹 회원, 그룹 관리자 후보 (옛 AdminMember.xml). |
| `admin/system/biz/dao/AdminSystemDQM.xml` | AdminSystemDQM: 관리자 시스템 조회: 헤더 메뉴, 접근 허용 IP (옛 AdminSystem.xml). |
| `web/common/biz/dao/CommonSQL.xml` | 여러 매퍼가 함께 쓰는 SQL 조각. |
| `web/common/biz/dao/WeAccessDEM.xml` | WeAccessDEM: WE_ACCESS 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeAddFriendDEM.xml` | WeAddFriendDEM: WE_ADD_FRIEND 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeAlarmInfoDEM.xml` | WeAlarmInfoDEM: WE_ALARM_INFO 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeBbsCommentDEM.xml` | WeBbsCommentDEM: WE_BBS_COMMENT 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeBbsDEM.xml` | WeBbsDEM: WE_BBS 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeFavoriteDEM.xml` | WeFavoriteDEM: WE_FAVORITE 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeFileDEM.xml` | WeFileDEM: WE_FILE 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeGroupInfoDEM.xml` | WeGroupInfoDEM: WE_GROUP_INFO 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeGroupUserDEM.xml` | WeGroupUserDEM: WE_GROUP_USER 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeMenuDEM.xml` | WeMenuDEM: WE_MENU 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeProfileDEM.xml` | WeProfileDEM: WE_PROFILE 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeSpaceDEM.xml` | WeSpaceDEM: WE_SPACE 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeSpaceGroupDEM.xml` | WeSpaceGroupDEM: WE_SPACE_GROUP 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeSpaceImageDEM.xml` | WeSpaceImageDEM: WE_SPACE_IMAGE 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeSpaceJoinDEM.xml` | WeSpaceJoinDEM: WE_SPACE_JOIN 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeSpaceUserDEM.xml` | WeSpaceUserDEM: WE_SPACE_USER 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeTemplateDEM.xml` | WeTemplateDEM: WE_TEMPLATE 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeUserDEM.xml` | WeUserDEM: WE_USER 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeWikiAgreeDEM.xml` | WeWikiAgreeDEM: WE_WIKI_AGREE 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeWikiBakDEM.xml` | WeWikiBakDEM: WE_WIKI_BAK 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeWikiDEM.xml` | WeWikiDEM: WE_WIKI 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeWikiFileDEM.xml` | WeWikiFileDEM: WE_WIKI_FILE 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeWikiLinkDEM.xml` | WeWikiLinkDEM: WE_WIKI_LINK 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeWikiLogDEM.xml` | WeWikiLogDEM: WE_WIKI_LOG 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeWikiNoteDEM.xml` | WeWikiNoteDEM: WE_WIKI_NOTE 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeWikiSummaryDEM.xml` | WeWikiSummaryDEM: WE_WIKI_SUMMARY 테이블 등록·수정·삭제. |
| `web/common/biz/dao/WeWikiTagDEM.xml` | WeWikiTagDEM: WE_WIKI_TAG 테이블 등록·수정·삭제. |
| `web/login/account/biz/dao/AccountDQM.xml` | AccountDQM: 회원 가입 조회: 아이디·별명 중복 확인 (옛 Account.xml). |
| `web/login/biz/dao/LoginDQM.xml` | LoginDQM: 로그인 조회: 아이디로 세션 정보, 비밀번호 저장 값 (옛 MemberManage.xml). |
| `web/main/biz/dao/MainDQM.xml` | MainDQM: 첫 화면 수 조회: 위키 수·태그 수 (옛 MainManage.xml). |
| `web/main/dashboard/biz/dao/DashboardDQM.xml` | 대시보드 조회 쿼리(DashboardDQM 인터페이스, R-091 88, 처음 39-dashboard-screen). |
| `web/main/semumenu/biz/dao/SemuMenuDQM.xml` | 메뉴별 위키 조회 쿼리(SemuMenuDQM 인터페이스, 96-semu-menu-tree, R-096). |
| `web/main/semumenu/biz/dao/WeSemuMenuDEM.xml` | WeSemuMenuDEM: WE_SEMU_MENU 테이블 키 조회(96-semu-menu-tree, R-096) |
| `web/main/semumenu/biz/dao/WeSemuMenuWikiDEM.xml` | WeSemuMenuWikiDEM: WE_SEMU_MENU_WIKI 테이블 삭제·추가(96-semu-menu-tree, R-096). |
| `web/space/biz/dao/SpaceDQM.xml` | SpaceDQM: 공간 권한 조회: 그룹·회원 권한 행 확인(사용 중인 그룹·그룹 회원만). |
| `web/space/board/biz/dao/SpaceBoardDQM.xml` | SpaceBoardDQM: 공간 게시판 조회: 글 목록·글·댓글 (옛 SpaceBoard.xml). |
| `web/space/settings/biz/dao/SpaceSettingsDQM.xml` | SpaceSettingsDQM: 공간 설정 조회: 이름 중복, 권한 행, 그룹·회원 고르기, 로고, 가입 요청·초대 (옛 SpaceSettings.xml). |
| `web/space/view/biz/dao/SpaceViewDQM.xml` | SpaceViewDQM: 공간 보기 조회: 공간 목록·상세·구성원·가입 상태·위키 트리 (옛 SpaceView.xml). |
| `web/user/biz/dao/UserFavorDQM.xml` | UserFavorDQM: 즐겨찾기 조회: 내 즐겨찾기 공간·위키 (옛 MemberManage.xml). |
| `web/user/myinfo/biz/dao/MyInfoDQM.xml` | MyInfoDQM: 내 정보 조회: 프로필·별명 중복·가입 요청·인맥 (옛 MyInfo.xml). |
| `web/wiki/delete/biz/dao/WikiDeleteDQM.xml` | WikiDeleteDQM: 위키 삭제 조회: 위키 정보·같은 글타래 행 (옛 WikiDelete.xml). |
| `web/wiki/list/biz/dao/WikiListDQM.xml` | WikiListDQM: 여러 공간을 가로지르는 위키 목록 조회: 내 위키·검색·태그 (옛 WikiList.xml). |
| `web/wiki/markdown/biz/dao/MarkdownWikiDQM.xml` | MarkdownWikiDQM: 마크다운 위키 조회: 위키·잠금·글타래 위치·첨부·서식·개정판·댓글 (옛 MarkdownWiki.xml). |
| `web/wiki/move/biz/dao/WikiMoveDQM.xml` | WikiMoveDQM: 위키 이동 조회: 위키 정보·글타래 잠금·순서·공간 그룹 관리자 확인·공간 목록 (옛 WikiMove.xml). |

## 화면 (`frontend/src`, 테스트 제외)

| 파일 | 설명 |
|---|---|
| `App.tsx` | 앱 최상위: 화면 주소(라우트) 목록, 서버 조회(React Query) 설정, Mantine 테마·색 모드(70)·알림. |
| `api/account.ts` | 로그인 전 계정 API (41-login-join-screens). |
| `api/admin.ts` | 관리자 첫 화면·콘텐츠 API (42-admin-content-screens). |
| `api/adminMembers.ts` | 관리자 회원·그룹 API (45-admin-member-screens). |
| `api/adminSystem.ts` | 관리자 헤더 메뉴·접근 제어 API (46-admin-system-screens). |
| `api/board.ts` | 공간 게시판 API (38-space-board-screens). |
| `api/client.ts` | 서버 REST API 호출 (R-019). |
| `api/comments.ts` | 댓글 API 훅 (31 위키, 38 게시판). |
| `api/dashboard.ts` | 대시보드 API (39-dashboard-screen). |
| `api/lists.ts` | 여러 공간을 가로지르는 위키 목록 (34-wiki-list-screens): 내 위키, 검색, 키워드. |
| `api/me.ts` | 로그인 회원 자신의 데이터 (GET /api/me, /api/me/favorites, DELETE /api/favorites/...) |
| `api/menus.ts` | 헤더 메뉴 (46-admin-system-screens, 사용자 결정: React 헤더가 메뉴 데이터를 읽는다) |
| `api/myinfo.ts` | 내 정보 API (40-my-info-screens). |
| `api/semuMenus.ts` | 메뉴별 위키 트리 API (96-semu-menu-tree, R-096). |
| `api/spaceSettings.ts` | 공간 관리 API (36-space-manage-screens): 만들기·설정·로고, 고를 수 있는 그룹·회원, 가입 관리·초대. |
| `api/spaces.ts` | 공간 보기 API (35-space-view-screens): 목록, 정보, 위키 트리, 즐겨찾기, 가입 신청. |
| `api/wiki.ts` | 위키 문서 (R-016 8단계, 31). |
| `components/CommentThread.tsx` | 댓글 목록·쓰기·수정·삭제 (31 위키 보기에서 빼냄, 38 게시판). |
| `components/FormSection.tsx` | 폼 구획 (101, R-101 D안): 왼쪽 구획 제목·설명, 오른쪽 입력. |
| `components/ListPager.tsx` | 목록 페이지 나눔 공통 부품 (56-list-paging, 57-page-size-global, R-055). |
| `components/MarkdownGuide.tsx` | 마크다운 활용 안내 창 (87, R-090). |
| `components/PageHeader.tsx` | 화면 머리 (101, R-101 D안): 경로(있으면)·제목·설명 한 줄·오른쪽 주 동작, 아래 선. |
| `components/Panel.tsx` | 카드 머리 띠가 있는 상자 (101, R-101 D안): 회색 띠에 제목·오른쪽 동작(개수·더 보기 등), 아래 본문. |
| `components/QueryError.tsx` | 조회 실패 안내. |
| `components/SemuMenuTree.tsx` | 대시보드 "메뉴별 위키" 상자 (96-semu-menu-tree, R-096). |
| `components/SideNavLayout.tsx` | 왼쪽 세로 메뉴 레이아웃 (101, R-101 D안): 내 정보·관리자 화면. |
| `components/UserNameMenu.tsx` | 회원 이름(39 대시보드. |
| `components/UserPicker.tsx` | 회원 고르기 (36: 공간 권한·초대). |
| `components/WikiGroups.tsx` | 공간별로 묶은 위키 목록 (내 위키·검색·키워드 화면 공통, 34). |
| `components/WikiMoveDialog.tsx` | 위키 이동 창 (R-066, 65). |
| `icons.ts` | 화면에서 쓰는 아이콘 목록 (101, R-101). |
| `layout/AppLayout.tsx` | React 화면 공통 레이아웃 (R-019). |
| `main.tsx` | React 화면 진입점: Mantine 스타일을 불러오고, 주소 /app 아래에서 라우터와 App을 그린다. |
| `markdown/DiagramZoom.tsx` | 다이어그램 크게 보기 (59, R-057). |
| `markdown/MarkdownEditor.tsx` | 마크다운 원문 편집기 (R-016, 31). |
| `markdown/MarkdownView.tsx` | 마크다운 본문 표시 (R-016, 31). |
| `markdown/exportHtml.ts` | HTML 저장 (R-016, 32. |
| `markdown/highlight.ts` | 보기 화면 코드 강조 (69, R-070 페르소나 검토 D3). |
| `markdown/lineDiff.ts` | 리비전 원문 비교 (R-016, 32). |
| `markdown/markdownCommands.ts` | 편집기 툴바 명령 (R-016, 31). |
| `markdown/mermaid.ts` | Mermaid 다이어그램 (R-016, 31). |
| `markdown/previewFollow.ts` | 분할 보기에서 미리보기가 편집 위치를 따라감 (R-061, 63). |
| `markdown/tablePaste.ts` | 표 붙여 넣기 (68, R-069 페르소나 검토 D6). |
| `markdown/wikiDraft.ts` | 위키 작성·수정 임시 저장 (64, R-062). |
| `pages/AdminMemberPages.tsx` | 관리자 회원·그룹 관리 (45-admin-member-screens). |
| `pages/AdminPages.tsx` | 관리자 첫 화면·콘텐츠 관리 (42-admin-content-screens). |
| `pages/AdminSystemPages.tsx` | 관리자 헤더 메뉴·접근 제어 (46-admin-system-screens). |
| `pages/BoardPages.tsx` | 공간 게시판 (38-space-board-screens, R-019 9-2. |
| `pages/DashboardPage.tsx` | 대시보드 (39-dashboard-screen, R-019 9-3. |
| `pages/FavoritesPage.tsx` | 내 즐겨찾기 (R-019 7단계 첫 화면, 전에는 JSP /user/favorite). |
| `pages/GuestPages.tsx` | 로그인 전 화면 (41-login-join-screens): 로그인(통계·아이디 찾기)과 가입. |
| `pages/MyInfoPages.tsx` | 내 정보 (40-my-info-screens, R-019 9-3. |
| `pages/MyWikisPage.tsx` | 내 위키 목록 (34, 전에는 JSP /wiki/mywiki). |
| `pages/NotFoundPage.tsx` | 없는 화면 주소(/app/...)의 안내 화면. |
| `pages/SearchPage.tsx` | 위키 검색 (34, 전에는 JSP /search). |
| `pages/SpaceFormPage.tsx` | 공간 만들기(/spaces/new)·설정(/spaces/:spaceIdx/settings) (36, 전에는 JSP /space/form, /space/{공간}/form). |
| `pages/SpaceInfoPage.tsx` | 공간 정보 (35, 전에는 JSP /space/{공간}). |
| `pages/SpaceMainPage.tsx` | 공간 메인 (35, 전에는 JSP /space/main/{공간}). |
| `pages/SpaceMembersPage.tsx` | 가입 관리 (36, 전에는 JSP /space/joinManage/{공간}). |
| `pages/SpacesPage.tsx` | 공간 목록 (35, 전에는 JSP /space·/space/entryList·/space/openList). |
| `pages/TagsPage.tsx` | 키워드 목록 (34, 전에는 JSP /space/tag). |
| `pages/TemplateNewPage.tsx` | 새 템플릿(34, 전에는 JSP /template, 옛 태그 편집기)과 템플릿 수정(81, R-082). |
| `pages/TemplatesPage.tsx` | 템플릿 목록·보기 (34, 전에는 JSP /template/list·/template/view). |
| `pages/WikiEditPage.tsx` | 위키 작성·수정 (R-016 8단계, 31). |
| `pages/WikiRevisionsPage.tsx` | 리비전 기록 (R-016 8단계, 32. |
| `pages/WikiViewPage.tsx` | 위키 보기 (R-016 8단계, 31. |
| `theme.ts` | Mantine 테마 (101, R-101 D안): 브랜드 파랑·모서리·글꼴·어두운 색과 컴포넌트 기본값. |
