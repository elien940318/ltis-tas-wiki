# 용어집

최종 갱신: 2026-12-24 (R-098 SEMU 메뉴·메뉴별 위키 `02_plan/03_architecture/98-docs-refresh-semu.md`. R-092 계층 폴더 `02_plan/03_architecture/92-layering-packages.md`. R-091 서비스·데이터 계층 표준 구조 용어 `02_plan/03_architecture/91-layering-cleanup.md`. 그 전 R-077 `02_plan/01_feature/76-remove-wiki-lock.md`, 처음 R-073 `02_plan/03_architecture/72-maintenance-docs.md`)

화면·코드·문서에 같이 나오는 말의 뜻이다. 테이블·컬럼은 `04_data/data-dictionary.md`, 권한은 `09_security/permission-matrix.md`를 본다.

## 서비스
| 말 | 뜻 |
|---|---|
| 공간(스페이스) | 위키 문서·게시판을 묶는 단위. 공간마다 조회·수정 공개 범위와 개설자(관리자)가 있다. 테이블 `WE_SPACE` |
| 공개 범위 | 공간의 조회·수정을 누구에게 여는가: `ALLGROUP`(로그인한 모두), `GROUP`(지정 그룹), `USER`(지정 회원) |
| 권한 행 | 공간에 그룹·회원을 지정한 행(`WE_SPACE_GROUP`·`WE_SPACE_USER`). 조회 행과 수정 행이 따로 있다 |
| 개설자(공간 관리자) | 공간을 만든 회원(`WE_ADMIN_IDX`). 공간 설정·가입 관리 권한을 가진다. 관리자 화면에서 바꿀 수 있다 |
| 그룹 / 그룹 관리자 | 회원 묶음(`WE_GROUP_INFO`) / 그 그룹의 담당자(`WE_GROUP_OWNER`, 등급 3 이상). 내 정보 → 내 그룹에서 그 그룹의 회원을 넣고 뺀다(82). 1번 "기본그룹"에는 승인된 모든 회원이 들어간다 |
| 그룹 공간 | 내가 관리하는 그룹이 그 공간의 권한 행에 있는 공간(위키 이동 권한, R-067) |
| 가입 신청·초대 | 공간에 들어가는 두 길. 신청은 회원이 하고 관리자가 승인한다. 초대는 관리자가 하고 회원이 수락한다 |
| 등급 | 회원의 사이트 권한 단계 1·3·8·9(일반사용자·그룹관리자·사이트운영자·시스템어드민) |
| 위키(문서) | 공간 안의 마크다운 문서. 테이블 `WE_WIKI` |
| 하위 글 | 다른 문서 아래에 붙은 문서. 화면에서는 트리로 보인다 |
| 글타래 | 맨 위 문서와 그 하위 글 전체. DB에서는 `WE_WIKI_PARENT_IDX`가 글타래 번호(맨 위 문서 번호)다. 순서·깊이 컬럼으로 트리를 만든다 |
| 위키 트리 | 공간 메인의 문서 목록. 맨 위 문서 단위로 고른 개수(처음 20)씩 나눠 보여 준다(56·57). 하위 문서는 처음에 접혀 있고 단추로 한 단계씩 펼친다(80) |
| 리비전 | 문서를 저장할 때마다 올라가는 판 번호. 지난 판은 `WE_WIKI_BAK`에 남고 비교·되돌리기를 할 수 있다 |
| 보호 상태 | `WE_WIKI_PROTECT`. 9는 관리자 삭제. 2(잠금)는 R-077에서 기능과 함께 지웠다(V14가 기본 0으로) |
| 처음 쓴 사람 | 문서를 만든 회원(`WE_INS_USER`). 마지막으로 고친 사람과 다르다. 삭제·이동 권한에 쓴다 |
| 원문 보존 | 마크다운 원문을 서버가 고치지 않고 저장한다는 원칙(R-016). 화면에 넣는 HTML은 서버가 새니타이즈한 값뿐이다 |
| 옛 형식(GLIDER) | 원본 GliderWiki의 자체 태그 문서. 새 앱은 원문으로만 보여 주고, 사내 구축 때 변환기로 마크다운으로 바꾼다 |
| 변환기 | 옛 형식 문서를 마크다운으로 바꾸는 별도 jar(`converter/`, R-017) |
| 첨부(임시·저장) | 저장 전 올린 파일은 임시 첨부(`WE_FILE`, 올린 사람만), 저장하면 위키 첨부(`WE_WIKI_FILE`, 그 위키를 볼 수 있는 사람) |
| 템플릿 | 위키를 쓸 때 불러오는 마크다운 틀(`WE_TEMPLATE`). 공간에 딸리지 않는다 |
| 즐겨찾기 | 공간·위키를 표시해 두는 기능(`WE_FAVORITE`) |
| 인맥 | 관심 회원 목록(`WE_ADD_FRIEND`) |
| 포인트 | 활동(위키 등록 등)에 따라 쌓이는 점수(`WE_PROFILE.WE_POINT`, `WePoint`) |
| 접근 제어 | 관리자가 등록한 IP의 요청을 막는 기능(`WE_ACCESS`) |
| 헤더 메뉴 | 화면 맨 위 파란 헤더의 메뉴(`WE_MENU`). 관리자 화면에서 고친다 |

## 개발·운영
| 말 | 뜻 |
|---|---|
| 원본 | 이 프로젝트가 시작한 GPL-3.0 코드베이스 GliderWiki(패키지 `org.gliderwiki`, 지금 `com.ltis.taswiki`) |
| 옛 구조 | 원본에서 온 코드 방식(자체 ORM 엔티티, 원본 VO 등). 아직 쓰지만 새 코드의 본보기로 삼지 않는다. 코드 목록의 상태 칸. 표준 구조의 SVC·SVCImpl(인터페이스+구현)과는 다르다 |
| 지울 후보 | 쓰는 곳이 없는 클래스. 코드 목록의 상태 칸. 지우는 것은 따로 작업한다 |
| 자체 ORM | 원본의 `@Table`·`@Column` 엔티티로 SQL을 만드는 장치(`framework.orm`). 새 코드는 MyBatis 매퍼를 쓴다 |
| 표준 구조 | 서비스·데이터 계층의 회사 표준 구조(R-091): 컨트롤러 → SVC·SVCImpl → BIZ → DEM·DQM → Mapper XML. 규칙은 `application-layering.md` |
| SVC·SVCImpl | 컨트롤러가 부르는 서비스 인터페이스(`XxxSVC`)와 그 구현(`XxxSVCImpl`, `@Service`). 구현은 트랜잭션 경계만 두고 BIZ에 위임한다 |
| BIZ | 업무 로직과 권한 검사를 두는 클래스(`XxxBIZ`, `@Component`). 다른 BIZ와 매퍼를 부른다 |
| DEM | 테이블 하나의 등록·수정·삭제와 키 조회 매퍼 인터페이스. 테이블 이름을 쓴다(`WeWikiDEM`) |
| DQM | 조회만 하는 매퍼 인터페이스. 업무 이름을 쓴다(`WikiListDQM`) |
| 매퍼 | MyBatis `@Mapper` 인터페이스(DEM·DQM)와 같은 이름의 SQL 파일(resources의 인터페이스와 같은 경로, R-092 92. 89~91에는 `sql/<인터페이스 이름>.xml`). R-091 89 전에는 DAO 클래스와 업무별 XML이었다 |
| 계층 폴더 | 기능 패키지 아래 `svc`(SVC)·`svc/impl`(SVCImpl)·`biz`(BIZ)·`biz/dao`(매퍼)·`biz/dao/vo`(VO). 여러 기능이 쓰는 매퍼·VO는 `web/common/biz/dao`(`/vo`)(R-092) |
| 공통 서비스 | 표준 구조 밖에 남긴 `*Service` 클래스(`SpacePermissionService`·`PasswordService` 등). 목록은 `application-layering.md` "공통 서비스" |
| `viewableSpace` | 여러 공간을 가로지르는 목록 쿼리에 넣는 "볼 수 있는 공간만" 조건 조각(`web/common/biz/dao/CommonSQL.xml`의 `CommonSQL.viewableSpace`, R-091 89 전에는 `SpaceManage.xml`) |
| SEMU 메뉴 | 사내 DB에서 가져온 업무 메뉴 트리(`WE_SEMU_MENU`, V15 R-094). 대시보드 "메뉴별 위키"가 이 메뉴마다 위키 하나를 연결해 보여 준다 |
| 메뉴별 위키 | 대시보드 왼쪽의 SEMU 메뉴 트리 상자(R-096). 메뉴-위키 연결은 `WE_SEMU_MENU_WIKI`. 헤더 메뉴(`WE_MENU`, 관리자 → 헤더 메뉴)와는 다르다 |
| 데이터 폴더 | 업로드 파일·방문 수를 두는 폴더(`TASWIKI_DATA_DIR`, Docker 볼륨) |
| 개발 DB / 시드 DB | 로컬 Docker MySQL의 지금 데이터 / Flyway V1과 개발 시드만 넣은 처음 상태 |
| sdd | 이 저장소의 작업 기록 체계: 기획(`01_planning`) → 계획(`02_plan`) → 구현(`03_build`) → 검증(`04_verify`) → 운영(`05_operate`) |
| R-NNN / 작업 번호 | 요구사항 대장의 ID / sdd 작업 문서의 일련번호(`NN-주제.md`) |
| B1·B2·B4, F번호 | 검증 항목: 빌드·기동·단위 테스트, 기능 시나리오(`02_plan/10_test/regression_verification.md`) |
