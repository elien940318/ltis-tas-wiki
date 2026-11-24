# 04. VS Code에서 실행·디버깅 — 구현 요약

| 항목 | 내용 |
|---|---|
| 요구사항 | R-005 (`01_planning/01_feature/requirements.md`) |
| 이후 변경 | `07-maven`(VS Code 작업·설정), `21-spring5-java11`(Java 11), `24-spring-boot`(디버그는 `TASWIKI_DEBUG` JDWP) |
| 계획 | `02_plan/06_iac/04-vscode-run.md` |
| 일자 | 2026-11-22 |
| 앱 코드 변경 | 없음 |

## 사용법
README의 "로컬 실행 (VS Code + Docker)" 표를 본다. 요약하면 이렇다.
- `Ctrl+Shift+B`: 실행 (DB + 앱, 준비될 때까지 대기)
- `F5`: 실행한 뒤 컨테이너 Tomcat에 디버거 연결 (Debugger for Java 확장 필요)
- 작업 "TAS Wiki: 코드 변경 반영 (앱 재시작)": Java·JSP·설정을 바꾼 뒤 실행 (재컴파일, 약 20~30초)

## 구조
```
VS Code
 ├─ tasks.json ──(docker 직접 실행, 셸 무관)──▶ docker compose (mysql, app)
 └─ launch.json ──JDWP attach localhost:8000──▶ app 컨테이너의 Tomcat (catalina.sh jpda run)
                                                  └─ /src(저장소, 읽기 전용)를 시작할 때마다 컴파일·배포
```

## 추가·변경한 파일
| 파일 | 내용 |
|---|---|
| `.vscode/tasks.json` (신규) | 사용자 작업 7개(실행, 코드 변경 반영, 로그, 중지, DB 초기화, DB만 실행, 서블릿 API jar 준비)와 내부 단계 3개(up, restart, wait). 모두 `type: process`로 docker를 직접 실행 |
| `.vscode/launch.json` (신규) | Java attach `localhost:8000`, `sourcePaths: src`. 하나는 실행 작업을 먼저 돌리고(`preLaunchTask`), 하나는 연결만 함 |
| `.vscode/settings.json` (신규) | Java 확장용: `java.project.sourcePaths=src`, `referencedLibraries=WEB-INF/lib/**/*.jar, .vscode/lib/*.jar`, `outputPath=build/vscode`(gitignore 대상) |
| `.vscode/extensions.json` (신규) | 권장 확장: `vscjava.vscode-java-pack`, `ms-azuretools.vscode-docker` |
| `docker/app/run.sh` | ① 컴파일에 실패하면 에러를 출력하고 종료(exit 1). 이전에는 실패해도 무시하고 Tomcat을 띄웠음 ② `GLIDER_DEBUG=true`이면 `catalina.sh jpda run`(JPDA 8000, suspend=n) |
| `docker-compose.yml` | app에 `GLIDER_DEBUG`(기본 true)와 `127.0.0.1:${DEBUG_PORT:-8000}:8000` 포트 추가, 사용법 주석 |
| `.gitignore` | `.vscode/lib/` (Tomcat 이미지에서 복사한 서블릿 API jar) |
| `README.md` | 로컬 실행 방법 |

## 설계 메모
- **준비 판단**: 대기 단계(`taswiki:wait`)는 컨테이너 안에서 `curl http://127.0.0.1:8080/`이 200을 돌려줄 때까지 기다린다. Tomcat 7은 웹앱을 배포하기 전에 포트를 먼저 열기 때문에(`Initializing ProtocolHandler` → `Deploying` → `Starting`) 포트 열림만으로는 판단할 수 없다.
- **코드 변경 반영**: `docker compose restart app`을 하면 컨테이너 명령(`run.sh`)이 다시 실행되어 `WebContent` 복사, 전체 컴파일, 배포를 처음부터 한다. 핫 리로드는 없다.
- **보안**: 디버거 포트는 호스트의 `127.0.0.1`에만 공개한다. 앱 포트 8080은 기존과 같이 모든 인터페이스에 공개된다.
- **Java 확장**: 편집기의 코드 탐색과 자동완성용이다. Java 확장은 자체 JRE로 동작하고, 실제 컴파일은 컨테이너에서 Java 1.6 타깃으로 한다.

## 이후 변경 (2026-11-22, `03_architecture/07-maven`)
- "서블릿 API jar 준비" 작업을 없애고 "단위 테스트 (mvn test)" 작업을 추가했다. 서블릿·JSP API는 `pom.xml`의 `provided` 의존성으로 Java 확장이 인식한다.
- `.vscode/settings.json`의 `java.project.sourcePaths`·`referencedLibraries`를 지웠다. Java 확장이 `pom.xml`로 프로젝트를 불러온다. `launch.json`의 `sourcePaths`는 `src/main/java`.
- 디버그 환경변수 `GLIDER_DEBUG` → `TASWIKI_DEBUG`, 로그 접두어 `[glider]` → `[taswiki]`. 컴파일 실패 메시지는 `[taswiki] BUILD FAILED`.
- 코드 변경 반영은 `run.sh`가 Maven 빌드부터 다시 한다(의존성은 캐시되어 약 30초).
