# TAS Wiki — GliderWiki 리팩토링

2015년에 멈춘 오픈소스 위키 **GliderWiki**(GPL-3.0)를 사내 지식 공유용으로 되살린 프로젝트입니다. 낡은 플랫폼을 Java 11·Spring Boot·React로 다시 세우고, 보안 구멍을 막고, 위키 문법을 마크다운으로 바꾸고, Docker로 운영할 수 있게 만들었습니다.

모든 작업은 **요구사항 ID(R-NNN) → 계획 → 구현 → 검증 기록 → 커밋**으로 이어지는 문서 체계(SDD)와 AI 코딩 에이전트(Claude Code)를 함께 써서 진행했습니다. 무엇을 왜 바꿨는지는 [`sdd/`](sdd/)에 남아 있습니다.

| 기간 | 커밋 | 바뀐 파일 | 요구사항 | 자동 테스트 |
|---|---|---|---|---|
| 2026-11-22 ~ 2026-12-24 | 170여 개 | 1,800여 개 | 96건 (완료 89) | 30건(실패 6) → **368건(실패 0)** |

> 이 브랜치(`ltis-tas-wiki`)는 서비스·데이터 계층을 회사 표준 구조(SVC·SVCImpl·BIZ·DEM·DQM)로 바꾼 판입니다(R-091). `community` 브랜치에 병합하지 않고 따로 유지합니다.

---

## 한눈에 보는 전후 비교

| 영역 | 원본 GliderWiki (2015) | 지금 TAS Wiki |
|---|---|---|
| 언어·프레임워크 | Java 1.6, Spring 3.0.5, Spring Security 3.0 | **Java 11, Spring Boot 2.7.18** (Spring 5.3, Security 5.7) |
| 빌드 | 빌드 도구 없음, jar 77개를 저장소에 직접 보관 | **Maven**, 저장소 안 jar 0개 (모두 Maven Central) |
| 화면 | JSP 76개 + jQuery 1.7 + SiteMesh | **React 19 SPA** (TypeScript, Vite, Mantine), JSP 0개 |
| 서비스·데이터 계층 | 서비스(인터페이스+Impl)에 트랜잭션·로직, DAO 클래스, 업무별 SQL XML | **표준 구조**: SVC·SVCImpl(트랜잭션) → BIZ(업무 로직) → DEM·DQM 매퍼 → 같은 이름 XML, 기능 패키지마다 `svc`·`svc/impl`·`biz`·`biz/dao`·`biz/dao/vo` 폴더. 이름·의존 방향·폴더는 테스트로 검사 |
| 서버 통신 | DWR 원격 호출 (회원 객체를 통째로 내보냄) | **REST API** (`/api/**`, 전용 응답 객체, 규칙 문서화) |
| 위키 문법 | 자체 태그 27종 | **마크다운** (GFM, Mermaid 다이어그램, 코드 강조) + 옛 문서 변환기 |
| 비밀번호 | 되돌릴 수 있는 암호화 | **BCrypt 단방향** (기존 비밀번호 일괄 변환) |
| 접근 제어 | 목록에 없는 경로는 열림, CSRF 보호 없음 | **기본 거부**, **CSRF 토큰**, 공간 권한을 서버에서 검사 |
| XSS | 출력 이스케이프 일부 | 출력 이스케이프 + **허용 목록 HTML 새니타이저** (OWASP) |
| DB 스키마 | 웹 인스톨러 (인증 없이 열림) | **Flyway** 마이그레이션 (기동할 때 자동 적용) |
| 외부 의존 | Redis, socket.io 알림 서버, 메일 서버, 원격 패치 | 모두 제거, **MySQL 하나만** 필요 |
| 설정·시크릿 | 설정 파일에 키·메일 계정 | `application.yml` + 환경 변수, 운영 시크릿은 저장소 밖 |
| 배포 | 외장 Tomcat 7에 직접 배포 | **Docker 운영 이미지** (JRE 11, 비루트 실행, 헬스 체크) |
| 테스트 | 30건 실행 중 6건 실패, 실패해도 그냥 넘어감 | 자바 195건 + 화면 173건, **실패하면 빌드 중단** |
| 개발 기록 | 없음 | 요구사항 대장, 작업마다 계획·구현·검증 기록, 코드 지도 |

수치 근거: 원본은 마지막 커밋 `d1fd5fa`(2015-09-09)과 [리팩토링 기준선](sdd/02_plan/03_architecture/00-refactoring-baseline.md), 지금은 이 저장소의 `HEAD`입니다.

---

## 구조

**원본**

```mermaid
flowchart LR
  B1[브라우저<br/>JSP + jQuery] -->|화면 요청| T1[외장 Tomcat 7<br/>Spring 3.0 · SiteMesh]
  B1 -->|DWR 원격 호출| T1
  B1 -->|실시간 알림| S1[socket.io 서버]
  T1 --> R1[(Redis)]
  T1 --> M1[(MySQL 5.7)]
  T1 --> X1[메일 서버]
  T1 -.원격 패치.-> P1[업체 서버]
```

**지금**

```mermaid
flowchart LR
  B2[브라우저<br/>React SPA] -->|REST API + CSRF 토큰| A2
  subgraph D2[Docker 컨테이너]
    A2[Spring Boot 2.7 실행형 WAR<br/>내장 Tomcat 9 · Security 5.7]
  end
  A2 -->|MyBatis · Flyway| M2[(MySQL 5.7)]
  A2 --> V2[(데이터 볼륨<br/>업로드 파일)]
```

- React 화면은 별도 서버 없이 앱에 묶여 같은 주소(`/app/**`)로 나갑니다. CORS 설정이 필요 없고 로그인 세션과 CSRF 보호를 그대로 씁니다.
- 위키 본문은 서버가 마크다운을 HTML로 바꾼 뒤 허용 목록 새니타이저를 거쳐 내보냅니다. 화면은 그 결과만 그립니다.
- 상세: [런타임 아키텍처](sdd/01_planning/03_architecture/runtime-architecture.md), [기능 지도(화면 → API → DB)](sdd/01_planning/03_architecture/code-map.md)

---

## 무엇을 바꿨나

괄호 안은 [요구사항 대장](sdd/01_planning/01_feature/requirements.md)의 ID입니다. ID마다 계획·구현·검증 기록이 있습니다.

### 1. 플랫폼 현대화
- 빌드 도구 없던 프로젝트에 Maven 도입, 표준 디렉터리 구조로 정리 (R-011)
- Spring 3.0 → 5.3 → Spring Boot 2.7.18 실행형 WAR, 외장 Tomcat 배포도 유지 (R-015)
- DWR 제거, REST API 규칙 확정 (R-022)
- 웹 인스톨러 제거, 스키마는 Flyway로, 초기 관리자는 환경 변수로 생성 (R-023·R-039)
- Redis·실시간 알림·메일·원격 패치 기능과 외부 서버 의존 제거 (R-001·R-004·R-033·R-042)
- 쓰지 않는 테이블 13개 삭제 (R-029의 일부)
- 서비스·데이터 계층을 회사 표준 구조(SVC·SVCImpl → BIZ → DEM·DQM 매퍼 → XML)로: 옛 DAO 38개를 매퍼 인터페이스로, 업무 서비스 28개를 BIZ로, 컨트롤러가 부르는 23개에 SVC·SVCImpl. 조회 응답은 바꾸기 전과 같음 (R-091). 기능 패키지마다 `svc`(SVC)·`svc/impl`(SVCImpl)·`biz`(BIZ)·`biz/dao`(매퍼, XML은 옆에)·`biz/dao/vo`(VO) 폴더로 정리 (R-092). 빈 이름 주입(`@Resource(name = …)`)을 모두 타입 주입(`@Autowired`)으로 (R-093)
- 사내 DB와 맞추려고 SEMU 메뉴·메뉴-위키 연결·엑셀 공유 테이블과 `WE_WIKI` 추가 컬럼 9개를 Flyway(V15·V16)로 더함 (R-094·R-095)

### 2. 보안
| 문제 (원본) | 조치 |
|---|---|
| 비밀번호를 되돌릴 수 있게 저장하고, DWR이 그 암호문과 키를 화면에 내보냄 | BCrypt 단방향 암호화, 회원 객체를 응답에 넣지 않는 API 규칙 (R-018·R-022) |
| 목록에 없는 경로는 로그인 없이 열림, 비로그인으로 위키 열람 | 기본 거부, 비로그인은 로그인·가입 화면만 (R-036·R-041) |
| GET 요청으로 상태 변경, CSRF 보호 없음 | 모든 변경 요청에 CSRF 토큰, GET 변경 5곳을 POST로 (R-026) |
| 공간 권한을 화면에서만 확인 | 공간 조회·수정·관리 권한을 서버에서 검사, 지운 그룹의 권한도 차단 (R-043·R-068) |
| 로그에 비밀번호, SQL에 문자열 이어 붙이기(`${}`) | 로그 정리, 매퍼 바인딩 수정 (R-024) |
| 출력 이스케이프 누락 | 출력 이스케이프, 마크다운 HTML은 허용 목록 새니타이저와 XSS 테스트 (R-025·R-016) |
| 설정 파일에 키·메일 계정 | 시크릿을 환경 변수로, 운영 프로필은 값이 없으면 기동 거부 (R-028) |

### 3. 위키 작성 방식
- 자체 위키 태그 27종을 버리고 마크다운으로 작성 (R-016): GFM 표·체크박스, 알림 블록, 각주, Mermaid 다이어그램, 코드 강조 10개 언어 (R-070)
- 옛 문서는 앱과 분리된 변환기(`converter/`)로 마크다운으로 바꾸고 원문을 백업 컬럼에 남김 (R-017)
- 편집기: CodeMirror 6, 분할 미리보기 스크롤 맞춤, 브라우저 임시 저장, 엑셀·HTML 표 붙여 넣기, 태그 제안 (R-061~R-064·R-069)

### 4. 화면·사용성
- 약 68개 화면(JSP)을 React로 옮기고 JSP·SiteMesh·jQuery 제거 (R-019)
- 다크 모드, 다이어그램·이미지 크게 보기, 목록 페이지 나눔과 보기 개수 선택 (R-071·R-057·R-065·R-055)
- 위키 이동(하위 문서 함께), 하위 문서 접기, 템플릿 수정, 본인 문서 삭제 (R-066·R-081·R-082·R-051)
- 그룹 관리자가 자기 그룹 회원을 직접 관리 (R-083)
- 대시보드 "메뉴별 위키" 트리: 업무 메뉴(`WE_SEMU_MENU`)마다 위키 문서를 연결해 두고 더블클릭으로 이동, 긴 이름은 마우스를 올려 확인, 메뉴 1천 개에서도 첫 화면 2초 안팎 (R-096·R-097)

### 5. 운영
- Docker 운영 이미지: JRE 11 + 실행형 WAR, 비루트 사용자, 헬스 체크, 업로드는 볼륨 (R-020)
- 스모크 확인 스크립트로 시크릿 누락 시 기동 거부, 빈 DB 마이그레이션, 로그인·업로드·재기동 후 데이터 유지를 자동 점검 ([`sdd/99_toolchain/prod/`](sdd/99_toolchain/prod/))
- 운영 문서: [관리자 안내](sdd/01_planning/02_screen/admin-guide.md), [운영 절차](sdd/01_planning/06_iac/operations.md), [설정](sdd/01_planning/06_iac/configuration.md), [권한 표](sdd/01_planning/09_security/permission-matrix.md), [데이터 사전](sdd/01_planning/04_data/data-dictionary.md), [알려진 제약](sdd/01_planning/08_nonfunctional/known-issues.md)

---

## 개발 방식: SDD + AI 에이전트

```mermaid
flowchart LR
  R[요구사항 등록<br/>R-NNN] --> P[계획<br/>02_plan] --> I[구현] --> RV[규칙 리뷰<br/>sdd-reviewer] --> V[검증<br/>04_verify] --> C[커밋·푸시]
  I --> BD[구현 기록<br/>03_build]
```

| 구성 | 역할 | 위치 |
|---|---|---|
| 요구사항 대장 | 모든 요청을 R-NNN으로 등록. 끝난 요구사항도 지우지 않아 처리 이력이 됨 | [`requirements.md`](sdd/01_planning/01_feature/requirements.md) |
| 작업 기록 | 작업마다 같은 번호로 계획·구현·검증 문서 (97건) | [작업 목록](sdd/02_plan/README.md) |
| 작업 지침 | AI 에이전트가 따르는 규칙. 겪은 문제에서 나온 "꼭 지킬 것" (보안·트랜잭션·출력 이스케이프 등) | [`CLAUDE.md`](CLAUDE.md), [`.claude/skills/sdd/`](.claude/skills/sdd/SKILL.md) |
| 서브에이전트 | 영향 범위 조사, 규칙 리뷰, 검증 실행을 맡는 읽기 전용 에이전트 3종. 계획·구현·커밋은 메인 세션이 함 | [`.claude/agents/`](.claude/agents/) |
| MCP | Context7(라이브러리 최신 문서), Playwright(로컬 브라우저로 화면 확인) | [`.mcp.json`](.mcp.json) |
| 자동 검사 | 작업 목록·코드 지도 일관성 검사, 권한·브라우저·운영 이미지 검증 스크립트 | [`sdd/99_toolchain/`](sdd/99_toolchain/) |
| 코드 지도 | 모든 클래스·매퍼·화면 파일의 한 줄 설명 목록 | [`code-index.md`](sdd/01_planning/03_architecture/code-index.md) |

---

## 실행하기

### 로컬 (Docker만 있으면 됨)

```bash
docker compose --profile app up -d     # MySQL + 앱. 처음에는 이미지와 의존성을 받느라 몇 분 걸림
docker compose logs -f app             # "Started TasWikiApplication"이 나오면 준비 완료
```

- 접속: http://localhost:8080 (관리자 화면 `/app/admin`)
- 개발 계정 (로컬 DB 전용): `admin@taswiki.local`(관리자), `user@taswiki.local`(일반), 비밀번호 `taswiki1234`
- 코드 변경 반영: `docker compose restart app` / 중지: `docker compose --profile app down` / DB 초기화: `down -v`
- 단위 테스트: `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test` (PC에 `frontend/node_modules`가 있으면 `-v /src/frontend/node_modules`를 붙여야 빨리 끝난다)
- 화면 개발: `frontend/`에서 `npm ci` → `npm run dev` (http://localhost:5173/app/, 앱 컨테이너가 떠 있어야 함)
- 포트를 바꾸려면 저장소 최상위 `.env`에 `MYSQL_PORT`·`APP_PORT`·`DEBUG_PORT`
- 메뉴별 위키: 대시보드 왼쪽 "최근 생성된 공간" 아래 상자. 메뉴를 누르면 선택, 더블클릭하면 연결된 위키로 이동, 고른 메뉴에 위키 번호를 넣고 **저장**하면 연결된다. 로컬 DB에는 예시 메뉴(`DEV…`)가 들어 있다. 사용법과 메뉴 데이터 넣기는 [관리자 안내 9장](sdd/01_planning/02_screen/admin-guide.md)
- VS Code 작업·디버거 설정 포함. 상세: [로컬 개발 환경](sdd/01_planning/06_iac/local-dev-environment.md)

### 운영 이미지

```bash
bash docker/prod/build.sh                      # WAR 빌드(테스트 포함) → ltis-tas-wiki:<버전>-<커밋>, latest
cp docker/prod/.env.example docker/prod/.env   # DB 접속 정보, 자동 로그인 키, 초기 관리자를 채움
docker compose -f docker/prod/docker-compose.yml up -d
bash sdd/99_toolchain/prod/smoke.sh            # 스모크 확인: 로컬 개발 DB에 빈 DB를 만들어 점검 (마지막 줄 "!! 0")
```

DB는 컨테이너 밖 MySQL 5.7을 씁니다. 상세: [운영 이미지](sdd/01_planning/06_iac/production-image.md)

---

## 기술 스택

| 구분 | 내용 |
|---|---|
| 백엔드 | Java 11, Spring Boot 2.7.18 (Spring 5.3, Security 5.7, XML 보안 설정), MyBatis 3.5, Flyway 7.15, HikariCP |
| 마크다운 | flexmark 0.64.8 (GFM), OWASP Java HTML Sanitizer |
| 프런트엔드 | React 19, TypeScript 5.9, Vite 8, Mantine 9, TanStack Query 5, CodeMirror 6, Mermaid, highlight.js |
| DB | MySQL 5.7 (커넥터 8) |
| 테스트 | JUnit, Vitest + Testing Library |
| 실행 | Docker Compose (로컬), JRE 11 운영 이미지 |

## 디렉터리

```
├─ src/main/java/       백엔드 (com.ltis.taswiki, 시작 클래스 TasWikiApplication)
├─ src/main/resources/  application.yml, 보안 설정 XML, MyBatis 매퍼, Flyway 스크립트
├─ src/test/            자바 단위 테스트
├─ frontend/            React 화면 (빌드 결과는 WAR에 포함)
├─ converter/           옛 위키 문서 → 마크다운 변환기 (앱과 별도 빌드)
├─ docker/              로컬 앱 이미지, 개발 계정 시드, 운영 이미지(prod/)
├─ sdd/                 요구사항·계획·구현·검증·운영 문서와 검증 도구
├─ CLAUDE.md            AI 에이전트 작업 지침
└─ .claude/             SDD 스킬, 서브에이전트 정의
```

## 문서 안내

| 먼저 볼 문서 | 내용 |
|---|---|
| [요구사항 대장](sdd/01_planning/01_feature/requirements.md) | 모든 요구사항의 상태와 변경 이력 |
| [리팩토링 로드맵](sdd/02_plan/03_architecture/06-refactoring-roadmap.md) | 단계 순서와 그렇게 정한 이유 |
| [리팩토링 기준선](sdd/02_plan/03_architecture/00-refactoring-baseline.md) | 시작 시점의 상태와 기술 부채 |
| [런타임 아키텍처](sdd/01_planning/03_architecture/runtime-architecture.md) | 지금 구조와 규칙 |
| [서비스·데이터 계층 규칙](sdd/01_planning/03_architecture/application-layering.md) | SVC·BIZ·DEM·DQM 구조, 표준과 다른 점, 옛 이름 대응표 |
| [`sdd/README.md`](sdd/README.md) | 문서 체계 규칙 |

## 알려진 제약

- 배포 환경(DEV/PROD)은 아직 없습니다. 운영 이미지는 로컬에서 빌드·스모크 확인까지 했습니다.
- MySQL 8 전환과 Java 17 + Spring Boot 3 전환은 보류했습니다(당장 운영에 문제가 없어서).
- 비밀번호 찾기(메일)는 없습니다. 관리자가 초기화하면 회원이 첫 로그인 때 새 비밀번호로 바꿉니다.
- 그 밖의 제약: [알려진 제약](sdd/01_planning/08_nonfunctional/known-issues.md)

## 라이선스와 출처

- 원본: GliderWiki (GPL-3.0). 원본 커밋 이력은 이 저장소에 그대로 남아 있습니다.
- 이 프로젝트도 GPL-3.0을 따릅니다. 전문은 [`license.txt`](license.txt)를 보세요.
