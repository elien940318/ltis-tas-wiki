# 20. 원격 패치·확장 기능, 업체 서버용 REST, REST 예제 제거 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-042 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 4단계 첫 작업. 다음은 R-015(Spring 5.3·Security 5.7), R-026(CSRF) |
| 상태 | 완료 (2026-11-23) |
| 작성일 | 2026-11-23 |
| 구현 기록 | `03_build/01_feature/20-remove-remote-patch.md` |
| 검증 기록 | `04_verify/01_feature/20-remove-remote-patch.md` |

## 배경
원본 GliderWiki는 업체 서버(`gliderwiki.org`)가 패치·확장 기능 파일을 배포하고, 설치된 위키의 관리자 화면이 그 파일을 받아 서버에 설치하는 구조다. 같은 코드에 업체 서버 쪽 REST(`/service/*`)도 들어 있다. 사내 위키에는 필요 없고, 외부에서 받은 파일을 서버에 설치하는 구조는 위험하다. 4단계(Spring 5.3) 전에 지워서 옮길 코드와 CSRF 예외를 줄인다(사용자 결정 2026-11-23 "지운다").

## 조사 결과 (2026-11-23)
- 관리자 "정보관리" 메뉴(`adminHeader.jsp` 상단 메뉴 4): `PatchController`의 `/admin/patch`(패치 정보), `/admin/getPatch`, `/admin/getExtention`(외부에서 파일 받아 설치), `/admin/license`(라이선스 키를 `config.properties`에 씀, 메뉴는 주석 처리됨), `/admin/extension`(확장 기능). 화면 `admin/extension/patchMgr.jsp`, `extensionMgr.jsp`, `licenseMgr.jsp`.
- `rest` 서블릿(`web.xml`, `/service/*`, `rest-servlet.xml`): `PatchServiceRest`(업체 서버 쪽, 비로그인 POST 4개를 보안 설정에서 열어 둠), `EmployeeController`(예제). `rest-context.xml`(루트 컨텍스트)은 예제용 `employeeDS`와 `PatchController`가 쓰는 `restTemplate`만 정의한다.
- `rest` 패키지 12개 파일: 예제(`Employee*`, JAXB 사용 → Java 11에서 빠짐), 패치(`PatchService*`, `PatchServiceDao*`), `AtomUtil`(rome), `DownloadView`. 패키지 밖에서 쓰는 곳 없음.
- 이것들만 쓰는 것: `PatchInfoVo`, 도메인 `WeFunction`·`WePatch`(+ `mybatis-config.xml` 별칭), 매퍼 `AdminManage.getCurrentFunctionList`·`getWePatchInfo`, `InstallPropertyUtil`(라이선스 화면만 씀), `PropertyUtil.getVersionProps`, `package-info.properties`의 `rest` 줄. 라이브러리 rome·httpclient 계열은 쓰는 곳을 확인해 남은 곳이 없으면 뺀다.
- 테이블 `we_patch`, `we_function`은 다른 곳에서 쓰지 않는다.

## 결정
- 위 코드·화면·설정을 지운다. 관리자 상단 메뉴의 "정보관리"를 뺀다.
- 테이블은 남긴다(스키마 변경은 R-029, 11단계).
- `/NightHawk/*` 서블릿 매핑 등 다른 원본 흔적은 이번 범위가 아니다.

## 범위
**포함**: 위 Java·JSP·XML·properties, 보안 설정의 `/service/*` 규칙, `pom.xml`(쓰지 않게 된 라이브러리), 문서(아키텍처, 대장, 회귀 기준)

**제외**: 테이블 삭제(R-029), `config.properties`의 `we.domain`·`we.active.key` 정리(R-028)

## 완료 기준
- [x] `/admin/patch`, `/admin/extension`, `/admin/license`, `/admin/getPatch`, `/admin/getExtention`, `/service/*`가 404
- [x] 관리자 상단 메뉴에 "정보관리" 없음, 나머지 관리자 화면 정상
- [x] 참조 검색(`src/main`, `src/test`) 결과 남은 참조 없음
- [x] B1·B2·B4(24건 실패 0)
- [x] 줄바꿈이 바뀐 파일 없음, 배포하지 않음

## 회귀 범위
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1·B2·B4 | 클래스·서블릿·라이브러리 삭제 |
| ✅ | S1 | 루트 컨텍스트(`rest-context.xml` 제거) 기동 |
| ✅ | F7 | 관리자 화면·메뉴 |
| ✅ | F12 | 보안 설정에서 `/service/*` 규칙 삭제 |
| ⛔ | F1~F6, F8~F11, F13, F14, D | 사용자 화면·가입·로그·API·트랜잭션·출력·스키마는 바뀌지 않음 |

## 실행 체크리스트
- [x] 1. 조사, 계획, 대장(R-042 진행)
- [x] 2. 코드·설정·화면 삭제, 라이브러리 정리
- [x] 3. 빌드·테스트, 회귀
- [x] 4. sdd 기록, 커밋·푸시

## 검증 방법
`04_verify/01_feature/20-remove-remote-patch.md`에 기록한다.
