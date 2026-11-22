# 04. VS Code에서 실행·디버깅 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-005 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/06_iac/04-vscode-run.md` |
| 구현 | `03_build/06_iac/04-vscode-run.md` |
| 검증일 | 2026-11-22 |
| 환경 | Windows 11, VS Code 1.147, Docker Desktop 29.9.3 |
| 배포 | **배포하지 않음** (로컬 개발 환경 작업) |

## 회귀 범위
B1, B2, F1, S1을 확인했다. 앱 코드와 데이터는 바꾸지 않았다.

## 결과
| 항목 | 결과 | 근거 |
|---|---|---|
| JSON 형식 | ✅ | `.vscode/*.json` 4개를 주석 제거 후 파싱. tasks 10개, `dependsOn` 참조 누락 0, launch의 `preLaunchTask`가 실제 작업 이름과 일치 |
| 실행 (glider:up → glider:wait) | ✅ | app 컨테이너를 디버그 설정으로 재생성, "Glider 준비 완료" 출력 |
| 디버그 모드 기동 (B2) | ✅ | 로그 `[glider] debug mode: JPDA listening on 8000`, `Listening for transport dt_socket at address: 8000`, `Server startup` |
| JDWP 핸드셰이크 | ✅ | 호스트에서 `127.0.0.1:8000`으로 `JDWP-Handshake`를 보내면 같은 문자열이 돌아옴. 포트 매핑 `127.0.0.1:8000->8000` |
| 로그인·레이아웃 (F1, S1) | ✅ | 디버그 모드에서 `POST /user/login` 302, `/dashboard` 200 |
| 준비 판단 방식 | ✅ (수정함) | 처음에는 포트 열림으로 판단했다. 로그 순서(`Initializing ProtocolHandler` → `Deploying web application` → `Starting ProtocolHandler`)를 보면 포트가 배포보다 먼저 열려서, HTTP 200으로 판단하도록 바꿨다 |
| 코드 변경 반영 (B1) | ✅ | `MainController.dashboard`에 로그 한 줄 추가 → restart → wait 23초 → `/dashboard` 호출 시 추가한 로그가 출력됨. 확인 후 원복 |
| 컴파일 실패 처리 | ✅ | 문법 오류 파일 추가 → restart → 로그에 `Broken.java:1: error: illegal start of expression`, `COMPILE FAILED (javac exit 1)`. 컨테이너 `Exited (1)`, 대기 단계 실패(exit 137). 확인 후 원복하고 정상 기동 확인 |
| 로그 보기 / 중지 / DB만 실행 / DB 초기화 | ✅ | `logs -f`가 로그를 계속 출력함. `down` 후 컨테이너 0개, 볼륨 `glider_mysql-data` 유지. `up -d mysql` 기동. `down -v` 후 볼륨 삭제됨. 이어서 "실행"으로 다시 띄워 HTTP 200 확인 |
| 서블릿 API jar 준비 | ✅ | VS Code와 같은 Windows 경로(`C:\workspace\glider/.vscode/lib`)로 실행 → `servlet-api.jar`, `jsp-api.jar`, `el-api.jar` 생성, git에서 무시됨 |
| 원복 확인 | ✅ | 테스트 후 `git status`에 `src` 변경 없음 |

## 직접 확인하지 못한 것
- VS Code UI에서 작업 실행, `F5` 디버거 연결, 중단점에서 멈추는 것: 이 환경에는 Java·Docker 확장이 설치되어 있지 않고 GUI를 조작할 수 없다. 작업 명령은 셸에서 같은 인자로 실행해 확인했고, 디버거 쪽은 JDWP 핸드셰이크로 포트가 디버거를 받을 준비가 됐는지까지 확인했다.
- Java 확장에서 이 프로젝트를 열었을 때 편집기 오류 표시: 확인하지 않았다.

## 남은 위험
- 중단점 위치 매핑: 컨테이너에서 컴파일한 class 파일의 소스 경로와 `sourcePaths: src`가 맞아야 한다. 패키지 구조가 그대로이므로 맞을 것으로 보이지만 실제 중단점으로 확인하지는 않았다.
- 코드 변경을 반영하려면 매번 전체를 재컴파일하고 재기동한다(약 20~30초).
