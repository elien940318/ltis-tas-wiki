# 04. VS Code에서 실행·디버깅 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-005 (`01_planning/01_feature/requirements.md`) |
| 상태 | 완료 (VS Code UI에서의 실제 디버깅은 미확인, 남은 위험으로 기록) |
| 이후 변경 | `07-maven`(VS Code 작업·설정), `21-spring5-java11`(Java 11), `24-spring-boot`(디버그는 `TASWIKI_DEBUG` JDWP) |
| 작성일 | 2026-11-22 |
| 기획 문서 | `01_planning/06_iac/local-dev-environment.md` (VS Code 항목 추가) |
| 구현 기록 | `03_build/06_iac/04-vscode-run.md` |
| 검증 기록 | `04_verify/06_iac/04-vscode-run.md` |

## 배경
Eclipse 없이 VS Code만으로 프로젝트를 실행하고 싶다(사용자 요청). DB와 실행 환경은 Docker로 띄운다.
`02-local-mysql-container`에서 앱 컨테이너(컴파일과 Tomcat 실행)를 이미 만들어 두었으므로, VS Code에서는 그 환경을 쓰기 쉽게 연결한다. 로컬 JDK는 필요 없다.

## 범위
**포함**
- `.vscode/tasks.json`: 실행, 코드 변경 반영(앱 재시작), 로그, 중지, DB 초기화, DB만 실행
- 원격 디버깅: 앱 컨테이너 Tomcat을 JPDA 모드로 실행(`127.0.0.1:8000`에만 공개), `.vscode/launch.json`에 attach 구성
- `.vscode/settings.json`: Java 확장이 소스(`src`)와 라이브러리(`WEB-INF/lib`, 서블릿 API)를 인식하도록 설정
- 서블릿 API jar 준비 task: Tomcat 이미지에서 `.vscode/lib/`로 복사(저장소에는 넣지 않음, `.gitignore`)
- `.vscode/extensions.json`: 권장 확장(Java 확장팩, Docker)
- `README.md`에 로컬 실행 방법 추가

**제외**
- 코드를 저장하면 바로 반영되는 핫 리로드: 앱 재시작(재컴파일, 약 30초)으로 반영한다
- 운영용 Dockerfile

## 가정
- Docker Desktop과 VS Code가 설치되어 있다(VS Code 1.147에서 확인).
- 디버깅에는 VS Code의 "Debugger for Java" 확장이 필요하다. 이 확장은 자체 JRE를 포함하므로 로컬 JDK를 따로 설치하지 않아도 된다.

## 완료 기준
- [x] tasks.json, launch.json, settings.json, extensions.json이 올바른 JSON(주석 허용)이다
- [x] 각 task의 명령을 셸에서 실행해 기대대로 동작한다(실행, 재시작으로 코드 변경 반영, 로그, 중지, 초기화)
- [x] 앱 컨테이너가 JPDA로 기동되고 호스트의 `127.0.0.1:8000`에서 JDWP 핸드셰이크에 응답한다
- [x] 디버깅 모드에서도 앱이 정상 기동되고 로그인이 된다
- [x] 서블릿 API jar 준비 task가 `.vscode/lib/`에 jar를 만든다

## 회귀 범위 (`02_plan/10_test/regression_verification.md` 기준)
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1, B2 | 실행 스크립트(`docker/app/run.sh`)와 compose를 수정함 |
| ✅ | F1, S1 | 디버깅 모드에서 로그인과 레이아웃 확인 |
| ⛔ | 그 밖의 S·F·D | 앱 코드와 데이터를 바꾸지 않음 |

## 실행 체크리스트
- [x] 1. compose와 run.sh에 JPDA 옵션 추가
- [x] 2. .vscode 파일 작성, .gitignore
- [x] 3. 검증
- [x] 4. README, sdd 기록
- [x] 5. 커밋(한글)·푸시

## 현재 메모
- 기존 `run.sh`는 컴파일 에러를 무시하고 일부 클래스만으로 Tomcat을 띄웠다. 코드를 수정하며 쓰는 환경이므로, 컴파일에 실패하면 종료하도록 바꿨다.
- 준비 판단은 포트 대신 HTTP 200으로 한다. Tomcat 7은 웹앱 배포 전에 포트를 열기 때문이다(검증 중 발견).
- VS Code의 기본 작업 셸은 Windows PowerShell 5.1이라 `&&`를 쓸 수 없다. 그래서 모든 작업을 `type: process`로 docker를 직접 실행하게 만들고, 여러 단계는 `dependsOn`(sequence)으로 연결했다.

## 검증 방법
`04_verify/06_iac/04-vscode-run.md`에 기록한다.
