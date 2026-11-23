# 13. 웹 인스톨러 제거, 초기 관리자 자동 생성 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-023 (3단계 범위) |
| 계획 | `02_plan/06_iac/13-remove-web-installer.md` |
| 검증일 | 2026-11-23 |
| 환경 | 로컬 Docker(앱 + MySQL 5.7). **배포하지 않음** |

## 변경 전 상태
- `curl http://localhost:8080/admin/install` → **200** (비로그인). 저장소의 `init.properties`가 `install.status=N`이라 인스톨러가 열려 있었다.

## 결과
| ID | 방법 | 결과 |
|---|---|---|
| B1·B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target package` | ✅ BUILD SUCCESS, 테스트 16건 실패 0 (처음에는 slf4j 인자 3개 호출로 컴파일 오류 → `Object[]`로 고침) |
| B2 | `docker compose restart app` 후 로그 | ✅ Root WebApplicationContext, `rest`, `applicationContext` 초기화 완료. 첫 화면 200 |
| B3 | `src`·`docker`·`pom.xml`·`docker-compose.yml`·`.vscode`에서 `InstallController\|SingleDatasourceDao\|LoadTableData\|MySQLVariable\|ShellCommands\|admin/install\|installUpload\|install\.status\|init\.properties\|INIT_NAME\|CreateJDBCProperties\|createInitProperties` | ✅ 0건 |
| F8 인스톨러 | 비로그인 `GET /admin/install`, `/admin/install/dropTables?charType=utf8`, `/admin/install/jdbcConnection?...`, `POST /admin/installUpload`, `POST /admin/install/createTables` | ✅ 모두 404 |
| F8 초기 관리자 (1) 값 없음 | 개발 DB의 `we_user`·`we_profile`을 백업하고 비운 뒤 `docker compose restart app` | ✅ 경고 로그 한 줄 "사용자가 한 명도 없습니다. 환경 변수 TASWIKI_ADMIN_ID와 TASWIKI_ADMIN_PASSWORD를 지정하고…"(루트 컨텍스트에서 한 번만), 앱 기동 정상 |
| F8 (2) 값 있음 | `TASWIKI_ADMIN_ID=boot-admin@taswiki.local TASWIKI_ADMIN_PASSWORD='Init Pass 2026' docker compose --profile app up -d app` | ✅ 로그 "관리자 계정 boot-admin@taswiki.local을(를) 만들었습니다". DB: `we_user_idx=1`, 닉네임 `ADMIN`, 승인 `Y`, 키 128자, 등급 9 |
| F8 (2) 로그인 | 그 계정으로 `POST /user/login`(공백이 든 비밀번호 그대로) | ✅ 302 → `/`, 첫 화면에 로그아웃 링크, `/admin/index`·`/admin/filter`·`/admin/user`·`/user/profile` 200. 틀린 비밀번호(공백 없음)는 `login_error`, 그 세션의 `/admin/index`는 302 |
| F8 (3) 사용자 있음 | 환경 변수가 남은 채로 `docker compose restart app` | ✅ "초기 관리자" 로그 없음, 사용자 1명 그대로 |
| F10 | 위 과정의 앱 로그에서 비밀번호(`Init Pass 2026`, 틀린 값), 생성된 키(128자), 암호문 검색 | ✅ 모두 0건 |
| 되돌리기 | 사용자를 지우고 백업(`mysqldump --no-create-info`)을 넣은 뒤 환경 변수 없이 `up -d app` | ✅ 1번 `admin@taswiki.local`(등급 9), 2번 `user@taswiki.local`(등급 1)로 복원, 컨테이너의 `TASWIKI_ADMIN_ID` 빈 값 |
| F1·F7 | 복원 후 두 개발 계정으로 로그인, `/admin/filter` | ✅ 둘 다 로그인(첫 화면에 로그아웃 링크). 관리자 200, 일반 사용자 403 |
| D1 | 매퍼 XML 변경 없음(`git diff --stat`), 새 코드는 `JdbcTemplate` | ✅ |
| 줄바꿈 | 바뀐 파일의 `git diff --numstat`이 실제 바꾼 줄 수만큼, CR 수 = LF 수 | ✅ |

검증 시나리오는 `04_verify/10_test/README.md`의 F8과 "초기 관리자 확인"에 넣었다.

## 남은 위험
- **보안 설정에 기본 거부 규칙이 없다(R-036).** 인스톨러 경로는 핸들러가 없어서 404지만, 목록에 없는 다른 관리자 경로는 여전히 비로그인으로 호출된다.
- 초기 관리자를 만든 뒤에도 환경 변수가 컨테이너에 남아 있으면 `docker inspect`로 비밀번호가 보인다. 안내 로그와 문서에 "로그인 후 비밀번호를 바꾸고 환경 변수를 지운다"고 적었다. 시크릿 관리는 R-028.
- 사용자를 모두 지운 DB에서 앱을 다시 시작하면 환경 변수가 남아 있을 때 관리자가 다시 생긴다(의도한 동작. 사용자가 0명일 때만).
- 비밀번호는 아직 복호화할 수 있는 방식이다(R-018, 6단계).
- 라이선스 키 화면(`PatchController`)은 여전히 실행 중에 `config.properties`를 쓰고 원본 업체 서버를 부른다(R-028).
- 인스톨러만 쓰던 SQL 파일이 남아 있다(5단계에서 정리, `schema-management.md`에 "쓰지 않음"으로 적음).
- 조사 중 발견: R-033의 관리자 승인이 회원을 기본 그룹에 넣지 않는다(예전 메일 인증은 넣었음). R-038로 따로 고친다.
