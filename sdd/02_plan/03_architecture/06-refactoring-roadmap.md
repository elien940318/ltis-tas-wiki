# 06. 리팩토링 로드맵 (개정)

| 항목 | 내용 |
|---|---|
| 작성일 | 2026-11-22 |
| 대체 대상 | `00-refactoring-baseline.md` 8장의 로드맵 (기준선 문서는 스냅샷이므로 본문 유지) |
| 상태 | 확정된 방향. 각 단계를 시작할 때 `sdd/02_plan/<section>/NN-*.md`로 실행 계획을 따로 쓴다 |
| 요구사항 | 요구사항 대장 `01_planning/01_feature/requirements.md` (이 문서의 요청·결정은 R-010~R-032로 등록) |

## 진행 현황
| 단계 | 요구사항 | 상태 | 기록 |
|---|---|---|---|
| 1. Maven 도입 | R-011 | 완료 (2026-11-22) | `07-maven.md` |
| 2. 패키지 이름 변경 | R-012 | 완료 (2026-11-22), `com.ltis.taswiki` | `08-rename-package.md` |
| (추가) 단위 테스트 정리 | R-013 | 완료 (2026-11-22), 16건·실패 0·실패 시 빌드 중단 | `02_plan/10_test/09-test-cleanup.md` |
| 3. Boot 이전 사전 정리 | R-022, R-023, R-024, R-025 | 진행 중. R-024 완료 (2026-11-23) | `09_security/10-security-cleanup.md` |

## 1. 배경
사용자가 로드맵을 다음 4단계로 바꾸기로 했다.
1. Maven 도입
2. Java 11 + Spring Boot로 변경 (처음 요청은 2.4.5)
3. 자체 위키 태그를 제거하고 마크다운 방식의 위키 작성 기능 제공
4. Spring Security로 계정 비밀번호를 단방향 암호화

추가로 필요한 개선을 검토해 달라는 요청과, 프런트엔드를 React 또는 Vue로 바꾸고 싶다는 요청이 함께 있었다. 이 문서는 코드 조사 결과를 바탕으로 그 요청을 단계별 로드맵으로 정리한 것이다.

사용자 결정 (2026-11-22)
- Spring Boot 버전: "Java 11과 호환되는 버전을 찾아달라" → 조사 결과에 따라 **2.7.18**을 제안한다(2장).
- 기존 위키 문서: **마크다운으로 변환**한다. **다른 환경에 있는 위키 문서도 변환할 수 있어야** 한다(4장 8-1).
- 프런트엔드: 이 프로젝트에 맞는 쪽을 판단해 달라 → **Vue 3**를 제안한다(3장).

## 2. Spring Boot 버전 (Java 11 호환)
| 라인 | Java | 무료(OSS) 지원 | 판단 |
|---|---|---|---|
| 2.4.x (처음 요청: 2.4.5) | 8+ | 종료 (2021~2022년 초, 자료마다 차이) | Spring 5.3.6을 쓴다. Spring4Shell(CVE-2022-22965)의 조건이 "JDK 9+ 그리고 WAR로 Tomcat에 배포"인데, JSP 때문에 WAR로 가는 이 프로젝트의 이전 후 구성과 맞는다 |
| 2.5.x / 2.6.x | 8+ | 종료 (2022) | — |
| **2.7.18** | 8+ (11 가능) | 2023-11 종료. 2.x의 마지막 OSS 릴리스. 유상 지원도 2026년 말 종료 | **제안.** 작업량은 2.4.5와 같다(javax 패키지, Java 11). 2.x 중 알려진 취약점이 가장 많이 수정된 버전 |
| 3.x | **17+** | 지원 중 | Java 11에서 쓸 수 없음 |

**결론**: Java 11에서 쓸 수 있는 Spring Boot는 2.x뿐이고, **2.x는 모두 무료 지원이 끝났다.** 2.7.18로 진행하되, 운영에 들어가기 전에 Java 17 + Boot 3 전환을 다시 판단한다(4장 12단계).

출처: [Spring Boot 2.7.18 available now](https://spring.io/blog/2023/11/23/spring-boot-2-7-18-available-now/), [Spring Boot 2.7 Support Period Extended](https://spring.io/blog/2024/09/27/spring-boot-2-7-support-period-extended), [Spring Boot 3.0 Release Notes](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-3.0-Release-Notes), [endoflife.date — Spring Boot](https://endoflife.date/spring-boot)

## 3. 프런트엔드 프레임워크: Vue 3
### 현재 화면 규모 (2026-11-22 조사)
- JSP 약 68개 화면: 관리자 18, 위키 10, 공간 8, 사용자 8, 공통·오류 등
- SiteMesh 레이아웃(데코레이터 2개), JSP 태그 파일 5개
- jQuery 1.7.2 + 자체 JS 약 6,200줄 (그중 28개 파일은 코드 하이라이터, 위키 에디터 약 400줄)
- DWR로 서버 메서드를 직접 호출하는 곳이 JSP 18곳
- 사내 위키라 검색 노출(SEO)이 필요 없다 → SSR(Next/Nuxt) 없이 **SPA**로 충분하다.

### 비교
| 기준 | Vue 3 | React | 이 프로젝트에서 |
|---|---|---|---|
| 점진적 전환 | 템플릿이 HTML이라 JSP 구조를 옮기기 쉽고, 기존 화면 일부에 얹어 섞어 쓰기 쉽다 | JSX로 다시 작성한다. 화면 일부에 얹을 수는 있지만 빌드 체계가 먼저 필요하다 | 68개 화면을 한 번에 바꾸기보다 화면 단위로 옮겨야 한다 → **Vue 유리** |
| 학습 곡선 | JSP·jQuery 경험자에게 익숙한 템플릿과 디렉티브 | JSX와 훅 개념을 새로 익혀야 한다 | 백엔드 중심 팀이면 **Vue 유리** |
| 화면 성격 | 폼·목록·관리자 CRUD 화면에 적합하다. 라우터와 상태 관리(Vue Router, Pinia)가 공식 구성으로 정해져 있다 | 자유도가 높은 대신 조합을 직접 정해야 한다 | CRUD 위주 → **Vue 유리** |
| 마크다운 에디터 | md-editor-v3 등이 있다. Toast UI Editor의 공식 래퍼는 Vue 2용이라 코어(바닐라 JS)를 직접 감싸야 한다 | 선택지가 더 많다(@uiw/react-md-editor 등) | **React 유리.** 다만 코어를 감싸는 작업은 작아서 결정적이지 않다 |
| 채용·생태계 규모 | 크다 | 더 크다 | React 약간 유리 |

### 결론과 구성
- **Vue 3 + Vite + TypeScript + Vue Router + Pinia**를 제안한다. 화면 단위 점진 전환, CRUD 위주 화면, JSP에서 넘어오는 학습 곡선을 고려했다. 팀에 React 경험이 많다면 React로 바꿔도 로드맵의 단계 위치와 순서는 같다.
- 백엔드는 REST API만 제공하고, 프런트는 별도 프로젝트(`frontend/`)로 빌드해 Boot가 정적 파일로 서빙한다(컨테이너 1개).
- 인증은 지금처럼 **세션 쿠키 + Spring Security**를 유지한다. CSRF는 쿠키 기반 토큰(`CookieCsrfTokenRepository`)을 쓴다. 사내 단일 도메인이라 JWT는 필요 없다.
- 전환이 끝나면 JSP·SiteMesh·jQuery·자체 에디터 JS가 모두 사라진다. JSP 때문에 필요했던 WAR·jasper도 필요 없어져 Boot를 **실행형 JAR**로 패키징할 수 있다. Vue가 출력 이스케이프를 기본으로 하므로 XSS 정리 범위도 줄어든다(`v-html`은 새니타이저를 거친 HTML에만 허용).

## 4. 개정 로드맵
| # | 단계 | 요청 대비 | 핵심 범위 |
|---|---|---|---|
| 1 | **Maven 도입** | 요청 1 | jar 74개를 의존성으로 바꾼다. `src/main/java`·`src/test/java` 구조로 옮기고, `build/classes`와 쓰지 않는 것(HSQL 임베디드 DB 정의, jodconverter 등)을 정리한다. 앱 컨테이너와 검증 B1·B4를 `mvn`으로 전환한다 |
| 2 | (선택) 패키지 이름 변경 `org.gliderwiki` → 새 이름 | 추가 | 기계적 변경이다. Maven 직후, 큰 수정 전에 해야 diff가 깨끗하다 |
| 3 | **Boot 이전 사전 정리 + REST API 규칙** | 추가 (2단계 요청의 선행, Vue 전환의 토대) | **DWR 제거**: DWR 원격 클래스 13개(그중 원격 메서드가 있는 서비스 11개, 메서드 42개)와 이를 쓰는 JSP 18곳을 REST + AJAX로 바꾼다. DWR은 2017년 이후 관리되지 않고 Spring 5와의 호환도 불확실하다. 이때 **Vue가 그대로 쓸 REST API 규칙**(URL, JSON 응답·오류 형식, 페이징)을 정한다. **웹 인스톨러 제거**: 실행 중에 properties 파일을 쓰는 구조는 Boot·Docker와 맞지 않고, 인증 없는 `dropTables`가 있다 → 스키마 마이그레이션 도구(Flyway)와 초기 관리자 생성으로 대체한다. 관리자 메일 설정 화면의 properties 쓰기 제거, 비밀번호를 로그에 남기는 코드 제거, 매퍼 `${}` 수정, 전환 기간 XSS 최소 조치(사용자 입력을 그대로 출력하는 제목·닉네임 등) |
| 4 | **Java 11 + Spring 5.3 / Security 5.7** (XML 설정 유지, 외장 Tomcat 9) | 요청 2를 둘로 나눔 | Spring 3.0 → 5.3, Security 3.0 → 5.7, Jackson 1 → 2, MyBatis 3.0 → 3.5. **자체 ORM이 MyBatis 내부 API(`SqlSourceBuilder`, `BoundSql`)에 의존**하므로 호환 수정이 필요하다. **CSRF가 기본으로 켜지므로** AJAX POST 74곳과 폼 31곳에 토큰을 넣는다. Spring 3에서 Boot까지 한 번에 가면 문제의 원인을 찾기 어려워서 둘로 나눴다 |
| 5 | **Spring Boot 2.7.18 전환** | 요청 2 | `application.yml`과 프로필(local/prod), 실행형 WAR + JSP(`tomcat-embed-jasper`, Vue 전환이 끝날 때까지만), SiteMesh 필터 등록, HikariCP, MySQL 커넥터 8, Flyway, 설정·업로드 경로 외부화(기존 로드맵 3번 흡수), actuator health(Docker용), log4j 1.x → logback |
| 6 | **비밀번호 단방향 암호화** | 요청 4 (마크다운보다 앞당김) | Spring Security `DelegatingPasswordEncoder`(BCrypt). **지금 방식은 복호화할 수 있다**(`PBEWithMD5AndDES`, 고정 salt). 그래서 기존 비밀번호를 일괄 복호화해 BCrypt로 다시 저장할 수 있다(사용자에게 재설정을 강요하지 않아도 됨). **`WE_USER_PWD`가 VARCHAR(50)이라 BCrypt 값(68자)을 담지 못한다** → 컬럼 확장 마이그레이션. **"비밀번호 찾기"가 평문 비밀번호를 메일로 보낸다** → 재설정 링크(토큰·만료) 방식으로 바꾼다. 바꿀 곳: 가입, 로그인, 프로필 변경, 탈퇴, 초기 관리자. `WE_USER_KEY` 폐기, remember-me 키 하드코딩 제거. **앞당긴 이유**: 평문 복구·발송이 가장 심각한 보안 문제이고, 4·5단계를 마친 뒤에는 작업량이 작다 |
| 7 | **프런트엔드 기반 (Vue 3)** | 추가 요청 | `frontend/` 프로젝트(Vite·TypeScript·Vue Router·Pinia), Maven 빌드 연동(또는 Docker 멀티스테이지), 개발 서버 프록시. 로그인·세션·CSRF(쿠키 토큰) 연동, 공통 레이아웃(헤더·메뉴 API), 오류 처리. 위험이 낮은 화면(내 정보 등) 몇 개로 패턴을 확정한다. **JSP와 공존**: 옮긴 경로만 Vue로, 나머지는 JSP로 둔다 |
| 8 | **마크다운 위키 (Vue 화면으로)** | 요청 3 | 에디터와 뷰어를 **처음부터 Vue 컴포넌트로** 만든다. JSP용 에디터를 따로 만들었다가 버리지 않도록 7단계 다음에 둔다. 서버 렌더링은 flexmark-java(GFM 표·취소선·각주·목차·자동 링크)를 쓰고, **HTML 새니타이저**를 거친다(지금은 저장된 HTML을 이스케이프 없이 출력한다). 에디터는 마크다운 에디터 코어를 감싼 Vue 컴포넌트(예: Toast UI Editor 코어, md-editor-v3). 파생 테이블(`WE_WIKI_LINK`/`NOTE`/`SUMMARY`/`GRAPH`)을 마크다운 구문 트리에서 추출한다. 템플릿(`TemplateController`), 미리보기(`WikiTagController`), HTML/PDF 내보내기도 바꾼다. 전환 기간용 문서 형식 컬럼(예: `WE_WIKI_FORMAT`)을 둔다 |
| 8-1 | **기존 문서 변환기** | 요청 3 + 사용자 조건 | **앱과 분리된 실행 도구(CLI)**로 만든다(같은 Maven 프로젝트의 별도 모듈 또는 실행 클래스). 그래야 **이 환경과 다른 환경 모두에서 실행**할 수 있다. 입력: 대상 DB 접속 정보(또는 덤프). 동작: 시험 실행(dry-run) 보고서 → 원문 백업(별도 컬럼이나 테이블) → 변환 → 형식 표시(다시 실행해도 안전). 대상: 현재본(`WE_WIKI`), 리비전(`WE_WIKI_BAK`), 템플릿. 태그 27종의 처리는 5장 표를 따른다 |
| 9 | **나머지 화면 Vue 전환, JSP 제거** | 추가 요청 | 위키 → 공간 → 사용자 → 관리자 순으로 화면 단위로 옮긴다(약 68개 화면). 끝나면 JSP·SiteMesh·jQuery·자체 JS·태그 파일을 제거하고 Boot를 **실행형 JAR**로 전환한다. XSS는 Vue의 기본 이스케이프로 해결하고, `v-html`은 새니타이저를 거친 마크다운 HTML에만 허용한다(규칙으로 정함). JSP의 이스케이프 없는 출력 약 392곳은 곧 지울 코드이므로 일일이 고치지 않는다 |
| 10 | 시크릿 분리·키 교체, **운영용 Docker 이미지** | 기존 로드맵 유지 | 메일 비밀번호, `we.active.key`, `activekey.txt`를 환경변수나 secret으로 옮기고, git 이력에 노출된 값은 교체한다. Vue 빌드 결과를 포함한 실행형 JAR 하나로 Dockerfile을 단순하게 만든다(컨테이너 1개) |
| 11 | DB 정리 | 추가 | MySQL 8.0(5.7은 2023-10 지원 종료, utf8mb4), 쓰지 않는 알림 테이블 제거. jQuery 업그레이드는 9단계에서 jQuery 자체가 사라지므로 필요 없다 |
| 12 | (검토) Java 17 + Boot 3 | 추가 | 2.x 지원 종료 대응. javax → jakarta. 9단계로 JSP·SiteMesh가 사라지면 전환 부담이 크게 줄어든다. 운영 전에 사용자가 결정한다 |

### 처음 요청과 달라진 점
| 변경 | 이유 |
|---|---|
| Boot 2.4.5 → 2.7.18 | Java 11에서 쓸 수 있는 마지막 2.x이고 작업량은 같다. 2.4.5에는 이 프로젝트 구성에 해당하는 알려진 취약점이 있다 |
| Boot 이전에 3단계(사전 정리) 추가 | DWR과 웹 인스톨러는 Boot·Docker 구조와 맞지 않아 먼저 걷어내야 한다 |
| Boot 전환을 4·5단계로 분리 | 한 번에 바꾸면 문제가 생겼을 때 원인을 찾기 어렵다 |
| 비밀번호(요청 4)를 마크다운(요청 3)보다 먼저 | 평문 비밀번호 복구·발송이 가장 심각한 보안 문제이고, 작업량도 작다 |
| 마크다운 앞에 Vue 기반(7단계) | 마크다운 에디터를 JSP용으로 만들었다가 버리지 않기 위해서다 |

## 5. 위키 태그 27종의 마크다운 처리 (8-1 변환기 기준안)
| 구분 | 태그 | 처리 |
|---|---|---|
| 바로 대응 | BOLD, ITALIC, STRIKE, HR, HIPERLINK, IMG, H1(제목), TABLE, SYNTAXBEFORE/SYNTAXAFTER(코드), BR, NOTE(각주) | 마크다운 문법으로 바꾼다 |
| 허용 HTML로 | SUPERSCRIPT, SUBERSCRIPT(위·아래 첨자), UNDERLINING(밑줄) | `<sup>`, `<sub>`, `<u>`만 새니타이저에서 허용 |
| 대응 없음 | COLOR, BACKGROUND, FONT, FONTSIZE, FONTALIGN, INDENT, LINE | 기본안은 서식을 빼고 텍스트만 남기고 보고서에 기록. 정책은 8단계 시작 전에 확정 |
| 상자류 | ALERT, INFO, BOX, FIELD | 기본안은 `> [!NOTE]`류의 알림 블록 확장 문법 |
| 그래프 | GRAPH | 기본안은 코드 블록(예: ```` ```chart ````)으로 보존하고 렌더러 확장으로 그린다. 쓰는 문서가 없으면 제거 |

## 6. 검토 보고 — 추가로 필요한 개선
요청에 없던 항목 중 위 로드맵에 넣은 것과 그 근거다. 우선순위: 🔴 반드시 / 🟠 해야 함 / 🟡 여유 있을 때

| 우선 | 항목 | 근거 (2026-11-22 조사) | 단계 |
|---|---|---|---|
| 🔴 | 평문 비밀번호 복구·메일 발송 | `LoginServiceImpl.findUserPassword`가 비밀번호를 복호화해 메일 본문에 넣는다 | 6 |
| 🔴 | XSS | JSP에서 이스케이프 없이 출력하는 곳 약 392곳(`c:out`은 1곳). 위키 본문도 `show.jsp`에서 `${weWiki.we_wiki_markup}`로 그대로 출력 | 3(최소 조치), 8(새니타이저), 9(근본 해결) |
| 🔴 | CSRF 보호 없음 | Spring Security 3 설정에 CSRF가 없다. Security 5에서 기본으로 켜진다 | 4 |
| 🔴 | 인증 없는 웹 인스톨러 | `install.status=N`인 동안 `GET /admin/install/dropTables`로 테이블 전체 삭제 가능. 인스톨러는 문자열을 이어 붙여 SQL을 만든다(`SingleDatasourceDao`) | 3 |
| 🟠 | 매퍼의 `${}` | `MemberManage.updateUserAuth`의 `${we_user_idx}`, `${we_user_auth}`(회원 인증 링크 값). 앞 단계에서 같은 값으로 일치 여부를 확인해 실제 악용은 어렵지만 `#{}`로 고친다 | 3 |
| 🟠 | 비밀번호를 로그에 기록 | `SystemController`, `InstallController`, `SendMailSMTP`, `rest/EmployeeController`, `GliderwikiAuthenticationProvider` | 3 |
| 🟠 | 취약하고 지원이 끝난 라이브러리 | commons-fileupload 1.2.1, POI 3.8, Jackson 1.9, log4j 1.2.15, Spring 3.0.5 → 4·5단계에서 교체. jQuery 1.7.2·jQuery UI 1.8은 9단계에서 제거 | 4, 5, 9 |
| 🟠 | DWR(관리 중단), 자체 ORM의 MyBatis 내부 API 의존 | DWR 원격 메서드 42개. 자체 ORM이 `org.apache.ibatis.builder.SqlSourceBuilder` 등을 직접 사용 | 3, 4 |
| 🟠 | 스키마 변경 관리 도구 없음 | 비밀번호 컬럼 확장, 문서 형식 컬럼, 알림 테이블 제거처럼 스키마 변경이 줄줄이 생긴다 → Flyway | 3, 5 |
| 🟡 | Spring Boot 2.x 전부 지원 종료 | 2장 | 12 |
| 🟡 | 다른 환경 데이터 | 변환기를 이식할 수 있게 만든다(8-1). 다른 환경의 사용자 비밀번호도 옮긴다면 그 환경의 암호화 키(`activeKey`)로 복호화해야 한다 → 6단계 도구에 키 입력 옵션 | 6, 8-1 |

## 7. 미결 사항 (해당 단계를 시작하기 전에 확인)
- **다른 환경**: DB 종류와 버전, 원본 버전(스키마 차이), **이 시스템으로 합칠지 아니면 그 환경에서 제자리 변환할지**, 첨부 파일과 사용자 계정도 옮길지 (8-1, 6단계 전)
- 마크다운에 대응하는 문법이 없는 태그(색·정렬·그래프 등)의 처리 정책 (8단계 전)
- 패키지·DB 이름 변경 여부와 새 이름 (2단계 전)
- 팀의 React/Vue 경험. React 경험이 많으면 7~9단계의 프레임워크만 React로 바꾸고 순서는 그대로 둔다 (7단계 전)
- 운영 전 Java 17 + Boot 3 전환 여부 (12단계)
