# 07. Maven 도입 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-011 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/07-maven.md` |
| 날짜 | 2026-11-22 |
| 환경 | Windows 11, Docker 29.9.3, 앱 이미지 `ltis-tas-wiki-dev-app`(Tomcat 7.0 + OpenJDK 1.8.0_292 + Maven 3.9.9), MySQL 5.7 |
| 배포 | **배포하지 않음** (DEV/PROD 환경 없음) |

## 회귀 범위
B1, B2, B3, B4, S1, S3, F1~F5, D1. F6·F7·F8은 기준선과 같은 이유로 확인하지 않음(남은 위험).

## 결과
| ID | 항목 | 결과 | 근거 |
|---|---|---|---|
| B1 | `mvn -q -DskipTests package` | ✅ | `mvn exit=0`. `/tmp/target/ltis-tas-wiki.war`와 펼친 폴더 생성 |
| B2 | DB 연결 기동 | ✅ | `[taswiki] build` → `deploy` → Root·`rest`·`applicationContext` `initialization completed` 3줄, `SEVERE` 없음, `/` 200 |
| B3 | 금지 대상 | ✅ | `git ls-files '*.jar'`는 `lib/repo` 2개와 `resource/data/patch/v101/framework-20130302.jar`(런타임 데이터)뿐. `WebContent/`, `test/`, `build/`, `.classpath`, `.project` 없음. `src`의 XML에 `hsql` 0건 |
| B4 | `mvn test` | ✅ 기준선과 같음 | `Tests run: 30, Failures: 2, Errors: 0, Skipped: 4`. 실패는 `CalculatorTest.sumTest`, `multiTest`(기존). 세는 방식 차이는 `04_verify/10_test/README.md` B4 참고 |
| — | WEB-INF/lib 비교 | ✅ | 74개 → 63개. 차이는 `03_build/03_architecture/07-maven.md` 대응표와 같음 |
| F1 | 로그인 (관리자, 사용자) | ✅ | 둘 다 302 |
| S1 | 로그인 후 `/` | ✅ | 200, 공통 헤더 포함 |
| S3 | 헤더 하위 메뉴 `/menu/headerMenu?weMenuIdx=12…` | ✅ | `we_menu_url` 5건 |
| F2 | 위키 등록·수정·조회 | ✅ | `/wiki/new`, `/wiki/edit` → `"status":"SUCCESS"`(Jackson JSON), `/wiki/1` 200 |
| F3 | DWR 공감, `engine.js` | ✅ | `handleCallback("0","0",1)`, `/dwr/engine.js` 200 (lib/repo의 DWR 3.0.0-rc2) |
| F3 | 즐겨찾기, 인맥 추가 | ✅ | `1`, `{"result":"SUCCESS",...}` |
| F4 | 공간 가입·초대, 공간 목록 `/space` | ✅ | `1`, `"SUCCESS"`, `data-space-name="기본공간"`(한글 정상) |
| F5 | `/user/profile`, `action`, `favorite`, `connection`, `myspace` | ✅ | 모두 200 |
| — | 관리자 접근 제어 | ✅ | 관리자 `/admin/index` 200, 일반 사용자 403 |
| D1 | 매퍼 XML 로딩 | ✅ | 위 기능들이 매퍼 쿼리를 실행함. 기동 시 매퍼 파싱 오류 없음 |

### 명령
```bash
docker compose --profile app build app
docker compose --profile app run --rm --no-deps -T app mvn -B -q -f /src/pom.xml -Dbuild.dir=/tmp/target -DskipTests package; echo "mvn exit=$?"
docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test | grep "Tests run:" | tail -1
docker compose --profile app up -d
# 시나리오: 04_verify/10_test/README.md "시나리오" (curl)
```

## 진행 중 발견한 것
- 처음 기동에서 `hsqlDataSource` 생성 실패(`Driver for test database type [HSQL] is not available`). hsqldb jar를 빼면서 HSQL 임베디드 DB 정의도 지워야 했다 → 정의 삭제 후 정상.
- 첫 패키징에서 기존 lib에 없던 jar(`aspectjrt`, `aspectjweaver`, `jdom-1.0`, `xml-apis`, `stax-api`)가 전이 의존성으로 들어왔다 → exclusion으로 제외했다.
- DB 볼륨을 지우는 `docker compose down -v`는 실행 권한 단계에서 거부되어 쓰지 않았다. 이번 검증의 DB 볼륨은 이 작업 중에 처음 만들어진 것이라 초기 상태였다.

## 남은 위험
- F6(업로드), F7(메일 설정), F8(인스톨러), HTML·PDF 내보내기, 관리자 엑셀 일괄 등록은 확인하지 않았다. 엑셀 일괄 등록은 이번에 `xmlbeans`·`dom4j`가 추가되어 동작이 달라질 수 있다(`.xlsx`는 기존에 실패했을 것으로 보이며, 이제는 동작할 가능성이 높다).
- `spring-oxm`이 3.0.6에서 3.0.5로 내려갔다. `rest-servlet.xml`의 `Jaxb2Marshaller`·`MarshallingView`만 쓰고 `rest` 서블릿은 정상 초기화되었지만, REST XML 응답은 따로 확인하지 않았다.
- 실제 브라우저 화면과 JS 콘솔은 확인하지 않았다(기준선과 같음).
- VS Code Java 확장이 `pom.xml`로 프로젝트를 불러오는지는 GUI가 없어 확인하지 않았다.
