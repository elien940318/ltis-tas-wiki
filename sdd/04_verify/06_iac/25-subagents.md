# 25. 서브에이전트 도입 (조사·리뷰·검증 위임) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-046 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/06_iac/25-subagents.md` |
| 구현 | `03_build/06_iac/25-subagents.md` |
| 환경 | 로컬(Windows, Git Bash, Docker). **배포하지 않음** |
| 날짜 | 2026-11-24 |

## 회귀 범위
앱 코드를 바꾸지 않았다. B1·B4만 확인했다(verifier 시험과 겸함). B2·F 시나리오·DB를 바꾸는 도구는 대상 아님. sdd 규칙은 `build_index.py --check`.

## 결과
| 항목 | 방법 | 결과 |
|---|---|---|
| 정의 파일 인식 | 만든 직후 `Agent(subagent_type: sdd-researcher)` 호출 | 처음에는 "Agent type not found"(세션 중 추가한 파일). 몇 분 뒤 세션이 새 타입 3개를 인식했고, 정식 타입으로 부른 researcher가 "시스템 프롬프트에 R-046 영향 범위 조사 역할 지시와 보고 형식이 있다"고 답함 → **통과** |
| researcher 품질 | 가정 작업 "`TransactionUtil.rollbackIfActive` 시그니처 변경" 조사. 메인에서 `git grep -n rollbackIfActive -- src docker pom.xml`로 대조 | 메인 grep: `src/main` 서비스 5개 파일 35곳(+ 정의 파일 2곳), `src/test` `TransactionUtilTest.java` 3곳. 에이전트: 같은 35곳·3곳을 줄 번호까지 보고, `getTransaction`만 쓰는 `TransactionLeakGuardFilterTest`·`LoginServiceImpl`은 영향 없다고 구분. 회귀 후보 B1·B2·B3·B4·F13·F2·F5·F7·F9. 이후 변경: `17-transaction-leak` 결과를 바꾼다고 판단(맞음) → **통과** |
| reviewer 품질 | 검증을 마친 커밋 `9902d12`(5단계 중간)를 리뷰 | 위반 의심 3건, 통과 8, 해당 없음 1, 확인 못 함은 따로 표시. 메인에서 확인한 결과 아래 "리뷰가 찾은 것" 2건이 실제 문제, 1건(현재 상태 문서를 5-4로 미룸)은 계획에 적힌 의도된 이월. 거짓 위반 0. `--check`는 **실패**로 보고: `규칙 위반: 02_plan/README.md가 최신이 아님` → 메인이 25번 헤더를 고치고 목록을 다시 만들지 않은 것이 맞았다(아래 재실행) |
| verifier 품질 / B1 | `mvnc -q -DskipTests package` | 판정 줄 `mvn exit=0`. 처음 `MSYS_NO_PATHCONV` 없이 실행해 `POM file C:/Program Files/Git/src/pom.xml ... does not exist`(exit 1)가 났고, README 6행대로 변수를 켜고 다시 실행해 통과. 정의 파일에 이 구분을 명시함 |
| B4 | verifier 보고와 메인 직접 실행 대조 | verifier: `[INFO] Tests run: 33, Failures: 0, Errors: 0, Skipped: 0` / `[INFO] BUILD SUCCESS`. 메인(`docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test`): `[INFO] Tests run: 33, Failures: 0, Errors: 0, Skipped: 0` / `[INFO] BUILD SUCCESS` → 같음, 기준선(33·0)과 같음 → **통과** |
| 작업 목록·규칙 | `build_index.py` 후 `--check` | `작업 27개, 다음 번호 27` / `OK` → **통과** |

시험 1차(정의 인식 전)는 general-purpose 에이전트(sonnet)에 정의 파일 본문을 읽고 따르게 해서 지시문의 품질을 봤다. 도구 제한(`tools`)과 정식 호출은 위 "정의 파일 인식" 행에서 따로 확인했다.

## 리뷰가 찾은 것 (R-046 범위 밖, 처리하지 않음)
- `src/main/webapp/WEB-INF/views/common/include/counter.jsp:24`에 `application.getRealPath(...)`가 남아 있다(실행형 WAR에서는 null). 이 JSP를 include하는 곳은 없다(메인에서 `git grep` 확인) → 쓰이지 않는 파일. 5-4 정리 대상 후보
- 보안 설정에 `/actuator/health` GET `permitAll`이 있다(5단계, Docker 헬스 체크용 의도된 예외). CLAUDE.md "비로그인 허용은 로그인·가입·아이디 찾기와 그 화면의 정적 파일뿐"(R-041) 문구에는 이 예외가 없다 → 규칙 문구 보완 후보

## 관찰
- 컨텍스트: 세 시험의 원본 출력(grep 결과, 42개 파일 diff, Maven 로그)은 메인 세션에 들어오지 않고 보고서만 들어왔다. 에이전트 사용 토큰은 researcher 약 6만, reviewer 약 10만, verifier 약 5.6만.
- 소요: researcher 38초, reviewer 97초, verifier 147초(Maven 두 번 포함). 셋을 동시에 돌렸다(verifier의 B1·B4는 DB를 쓰지 않아 가능).
- reviewer는 큰 diff(42개 파일)에서 일부 파일을 "확인 못 함"으로 남겼다. 통과로 꾸미지 않은 점은 정의대로다.

## 남은 위험
- 세션 중에 정의 파일을 새로 만들거나 고치면 바로 반영되지 않을 수 있다(이번에는 몇 분 뒤 인식). 반영되지 않으면 세션을 다시 시작한다.
- 에이전트의 Bash 제한(읽기 명령만)은 지시문으로만 건 것이다. `tools`로 Bash 자체를 막지는 않았다. 리뷰·조사에 `--check`·git 명령이 필요해서다.
- B2·DB를 바꾸는 도구(`permission/all.sh`, `browser/run.sh`)는 verifier로 아직 돌려 보지 않았다. 다음 실제 작업(5-3 Flyway)에서 처음 쓰고 백업·복원 동작을 확인한다.
