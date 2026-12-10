# 81. 템플릿 수정 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-082 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/81-template-edit.md` |
| 구현 | `03_build/02_screen/81-template-edit.md` |
| 환경 | 로컬(Windows 11, Docker, 개발 MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-12-10 |

## 회귀 범위
- B4(자바·화면 전체), B2(다시 빌드·기동), 템플릿 고치기 API(`markdown/template-edit.sh`), 수정 화면 눈으로(진단용).
- 제외: `permission/all.sh` 전체와 `markdown/api.sh`. 두 도구는 시드 상태 DB 백업을 전제로 위키·회원을 만드는데, 개발 DB에는 남기기로 한 시험 데이터(R-079·R-080)가 있다. `write.sh`에 더한 2행과 같은 요청(남 403·자기 200)은 `template-edit.sh`가 확인한다. 기존 템플릿 API(목록·보기·만들기·지우기)도 `template-edit.sh`가 함께 부른다.

## 결과
| 확인 | 명령·방법 | 결과 |
|---|---|---|
| B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test` (Git Bash는 `MSYS_NO_PATHCONV=1`) | `Tests run: 175, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  23 passed (23)`, `Tests  162 passed (162)`, `BUILD SUCCESS` (자바 +3 `MarkdownTemplateServiceTest`, 화면 +3) |
| B2 | `docker compose restart app` | `Started TasWikiApplication`, `/actuator/health` `{"status":"UP"}` |
| 고치기 API | `bash sdd/99_toolchain/markdown/template-edit.sh` | `OK` 19줄, `!!` 0. 예: `OK 작성자 고치기 (200)`, `OK 남(등급 1)의 고치기 (403)`, `OK 403 뒤 DB 그대로 (r082 고침)`, `OK 관리자(등급 9) 고치기 (200)`, `OK 빈 이름 400 (400)`, `OK 빈 본문 400 (400)`, `OK 없는 템플릿 404 (404)`, `OK 로그인 없이(CSRF 토큰은 있음) 401 (401)`, `OK CSRF 토큰 없이 403 (403)`, `OK 목록: 남 canEdit false`, `OK 지운 템플릿 고치기 404 (404)`, `OK 시험 템플릿을 DB에서 지움 (0)` |
| 눈으로 | Playwright MCP, 관리자로 템플릿 목록 → "개선 보고서 수정"(진단용, 증거 아님) | `/app/templates/3/edit`에 이름 "개선 보고서"·원문·미리보기가 채워져 열림. 저장하지 않고 나옴(DB 3번 `we_upd_date` 비어 있음) |

- 작업 목록 `build_index.py --check`, 코드 목록 `build_codemap.py --check`: 커밋 직전 `OK`.

## 완료 기준 판정
| AC | 판정 | 근거 |
|---|---|---|
| R-082-AC1 | 통과 | 화면 테스트(수정 화면 저장·보기로 이동), `template-edit.sh`(작성자·관리자 200, DB 값), 브라우저 |
| R-082-AC2 | 통과 | `template-edit.sh`(403·404·400), `MarkdownTemplateServiceTest` |
| R-082-AC3 | 통과 | 화면 테스트(남의 템플릿 목록·보기에 단추 없음, 수정 주소는 안내만) |
| R-082-AC4 | 통과 | 기존 템플릿 화면 테스트, `template-edit.sh`의 만들기·목록·보기·지우기 |
| R-082-AC5 | 통과 | B4, `--check` 2개 |

## 남은 위험
- 리비전이 없어 두 사람(작성자와 관리자)이 동시에 고치면 나중 저장이 이긴다.
- `permission/all.sh` 전체는 돌리지 않았다. README의 기대값 110(108 + 81의 2행)은 다음에 시드 상태 DB에서 확인한다.

## 배포
- 배포 환경이 없어 배포하지 않음.
