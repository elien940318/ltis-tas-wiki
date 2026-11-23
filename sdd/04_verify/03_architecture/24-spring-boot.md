# 24. Spring Boot 2.7.18 전환 (5단계) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-015(5단계 몫), R-030, R-039, R-020(5단계 몫) |
| 계획 | `02_plan/03_architecture/24-spring-boot.md` |
| 검증일 | 2026-11-24 (중간 기록: 5-1·5-2) |
| 환경 | 로컬 Docker(앱: JDK 11 + 내장 Tomcat 9, `java -jar`, MySQL 5.7). **배포하지 않음** |

## 결과 (5-1·5-2)
| ID | 확인 | 결과 |
|---|---|---|
| B1·B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test` | ✅ BUILD SUCCESS, 33건 실패 0 |
| B2 | `docker compose --profile app up -d app`, 로그 `Started TasWikiApplication` | ✅ 기동 오류 없음 |
| 헬스 | `curl -s http://localhost:8080/actuator/health` (비로그인) | ✅ `{"status":"UP"}`(DB 포함), compose healthcheck healthy |
| S·정적 | 로그인 화면 CSS·JS·이미지 | ✅ 200 (처음에는 500 → 보안 필터 빈 자동 등록 끄기로 해결) |
| 업로드 | `/resource/real/...` 로그인 200, 비로그인 302, `..` 경로 404. 파일은 볼륨 `/data/real`에 있음 | ✅ |
| F1~F16 curl | `04_verify/10_test/README.md` 시나리오 | ✅ 변경 전과 같음 |
| F10 | 로그에 SQL·비밀번호·키 | ✅ 0 |
| F16 권한 | `bash sdd/99_toolchain/permission/all.sh <백업>` | ✅ OK 38, !! 0, 읽기 표 R-043 때와 같음, 목록 누출 0 |
| 브라우저 join | `bash sdd/99_toolchain/browser/run.sh join` | ✅ 3건, 403 또는 토큰 없음 0 |
| 브라우저 main | `bash sdd/99_toolchain/browser/run.sh main` | ✅ 14건, 403 또는 토큰 없음 0. 콘솔 오류는 기존 1건뿐 |
| 브라우저 rest | `bash sdd/99_toolchain/browser/run.sh rest WIKI=… NEWUSER=…` | ⚠️ **미확정**. 아래 참고 |

## 미확정: 브라우저 rest
1. **깨끗한 데이터(join → main 직후)에서 첫 실행**: 마지막 단계 "열려 있던 화면…"만 실패 — `page.goto: net::ERR_ABORTED at http://app:8080/`. 같은 상황(로그인 상태로 `goto('/')`)을 따로 실행하면 정상.
2. **같은 데이터로 두 번 더 실행**: 마지막 단계는 통과, 대신 "첨부 삭제 locator.click Timeout"과 "리비전 되돌리기 waitForURL Timeout" 실패. 첫 실행에서 첨부가 지워지고 리비전 번호가 바뀐 뒤라 **데이터 상태 때문일 가능성이 크다**(확인 안 됨). 나머지: 토큰 바뀜 true, 예전 화면 AJAX 200, 합계 8, 403 또는 토큰 없음 0.
3. 다음 확인: DB를 되돌린 뒤 join → main → rest를 한 번에 실행. `ERR_ABORTED`가 다시 나면 첫 화면(`/`)이 리다이렉트·다운로드로 응답하는지(응답 헤더, `Content-Type`) 앱 로그와 함께 본다.

## 아직 안 한 것
- 5-3 Flyway(D1·D2), 5-4 전체 회귀 재실행, 줄바꿈 확인 최종본
