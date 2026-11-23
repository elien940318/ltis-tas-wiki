# 20. 원격 패치·확장 기능, 업체 서버용 REST, REST 예제 제거 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-042 |
| 계획 | `02_plan/01_feature/20-remove-remote-patch.md` |
| 검증 | `04_verify/01_feature/20-remove-remote-patch.md` |
| 구현일 | 2026-11-23 |

## 지운 것
| 구분 | 대상 |
|---|---|
| 관리자 화면 | `admin/PatchController`(`/admin/patch`, `/admin/getPatch`, `/admin/getExtention`, `/admin/license`, `/admin/extension`), `views/admin/extension/` 3개(패치 정보·확장 기능·라이선스) |
| 업체 서버 REST·예제 | `rest` 패키지 12개 파일(`PatchServiceRest`, `PatchService*`, `PatchServiceDao*`, `EmployeeController`, `Employee`, `EmployeeList`, `EmployeeClient`, `EmployeeDS`, `AtomUtil`, `DownloadView`) |
| 이것들만 쓰던 코드 | `web/vo/PatchInfoVo`, 도메인 `WeFunction`·`WePatch`, `install/InstallPropertyUtil`(라이선스 키를 `config.properties`에 씀), `util/PropertyUtil`(버전 정보 읽기, 남은 사용처 없음) |
| 설정 | `web.xml`의 `rest` 서블릿과 `/service/*` 매핑, 루트 컨텍스트의 `rest-context.xml`(예제 `employeeDS`, `restTemplate`), `spring/rest/` 폴더, 인코딩 필터의 `/service/*`, SiteMesh 제외 패턴 `/service/*`, `spring/properties/version/`(버전 정보 3개 파일) |
| 매퍼 | `mybatis-config.xml` 별칭 `weFunction`·`wePatch`, `AdminManage.getCurrentFunctionList`·`getWePatchInfo` |
| 보안 설정 | `/service/*` 규칙 5줄(비로그인 POST·GET 4개, 나머지 관리자) |
| 관리자 메뉴 | `adminHeader.jsp` 상단 "정보관리"와 그 하위 메뉴(패치 정보·라이선스·확장 기능) |
| 라이브러리 | rome 1.0, jdom 1.1.3, Apache HttpClient 4.2.1 계열 5개(httpclient, httpcore, httpmime, httpclient-cache, fluent-hc). 쓰던 곳이 `rest` 패키지와 `PatchController`뿐 |
| 기타 | `SystemController`의 쓰지 않는 `PropertyUtil` import |

## 남긴 것
- 테이블 `we_patch`, `we_function` → R-029(11단계)
- `config.properties`의 `we.domain`, `we.active.key` → R-028(10단계)
- `web.xml`의 `/NightHawk/*` 매핑 등 원본 흔적(동작에 영향 없음)

## 문서
`runtime-architecture.md`(구성 요소에서 gliderwiki.org 제거, 비로그인 허용 목록에서 `/service/*` 제거, 런타임 properties 쓰기 없음), 회귀 기준·시나리오 F7(지운 경로 404)
- 보완(2026-11-23): 원격 패치가 내려주던 파일 폴더 `resource/data/patch/`(v101 jar, v102 JSP)도 지웠다. 쓰는 코드 없음.
