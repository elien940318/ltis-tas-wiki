# 20. 원격 패치·확장 기능, 업체 서버용 REST, REST 예제 제거 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-042 |
| 계획 | `02_plan/01_feature/20-remove-remote-patch.md` |
| 검증일 | 2026-11-23 |
| 환경 | 로컬 Docker(앱 + MySQL 5.7). **배포하지 않음** |

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| 참조 | `src/main`, `src/test`에서 지운 클래스·경로·별칭(`PatchController`, `taswiki.rest`, `PropertyUtil`, `InstallPropertyUtil`, `PatchInfoVo`, `weFunction`, `wePatch`, `restTemplate`, `/service/`, `/admin/patch` 등) 검색 | ✅ 남은 참조 0 |
| B1·B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test` | ✅ BUILD SUCCESS, 24건 실패 0 |
| B2·S1 | `docker compose restart app` | ✅ 기동 오류 없음(루트 컨텍스트에서 `rest-context.xml` 빠짐) |
| R-042 | `/admin/patch`, `/admin/extension`, `/admin/license`, `/service/patchService`, `/service/extentionList/1` | ✅ 관리자 404, 사용자 403(`/admin/**`)·404(`/service/*`), 비로그인 로그인 화면으로. 비로그인 `POST /service/patchService`도 로그인 화면으로(전에는 허용) |
| F7 | 관리자 `/admin/index`, `user`, `group`, `space`, `wiki`, `keyword`, `board`, `filter` | ✅ 관리자 200, 사용자 403 |
| F7 | 관리자 메뉴 | ✅ "정보관리" 없음 |
| F12 | 사용자 화면 `/dashboard`, `/wiki/17` | ✅ 로그인 200, 비로그인 로그인 화면으로 |
| 줄바꿈 | 바뀐 파일의 CR·LF 수 | ✅ 모두 CRLF 그대로 |

## 남은 위험
- 테이블 `we_patch`, `we_function`이 남아 있다(쓰지 않음) → R-029.
