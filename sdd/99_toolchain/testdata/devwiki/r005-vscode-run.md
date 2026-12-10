<!--
title: [개선 보고서] R-005 Eclipse 없이 VS Code로 실행·디버깅
tags: 개선보고서, R-005, 0단계, VSCode, 개발환경
by: admin
stage: s00
req: R-005
summary: VS Code 작업(Ctrl+Shift+B)과 F5 디버거 연결, 컴파일이 실패하면 앱을 띄우지 않음
-->
# [개선 보고서] R-005 Eclipse 없이 VS Code로 실행·디버깅

| 항목 | 내용 |
|---|---|
| 요구사항 | R-005 (2026-11-22) |
| 단계 | 0단계 출발점 |
| 커밋 | `ef56792` |
| 작업 기록 | `sdd/*/06_iac/04-vscode-run.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
원본은 Eclipse 프로젝트(`.classpath`, `.project`)였다. 팀은 VS Code를 쓴다.
### 원인
- 컨테이너 실행 스크립트가 컴파일 오류를 무시하고 Tomcat을 띄워서, 일부 클래스가 빠진 앱이 뜨고 엉뚱한 곳에서 오류가 났다.

## 2. 사용자 스토리 및 상세 요구사항
- 개발자로서, VS Code에서 실행(Ctrl+Shift+B)하고 F5로 중단점을 걸고 싶다.
- 컴파일이 실패하면 앱이 뜨지 않고 오류가 바로 보여야 한다.

```mermaid
flowchart LR
  T["tasks.json"] -->|"docker 직접 실행"| C["docker compose"] --> A["app 컨테이너"]
  L["launch.json"] -->|"JDWP localhost:8000"| A
  A -->|"javac 실패"| X["종료(exit 1)"]
```

## 3. 수용 기준
- Ctrl+Shift+B로 DB와 앱이 뜨고 준비될 때까지 기다린다.
- F5로 컨테이너 Tomcat에 디버거가 붙는다. 디버그 포트는 PC의 127.0.0.1에만 열린다.
- 컴파일 오류가 있으면 앱이 뜨지 않는다.

## 4. 검증 시나리오
1. 자바 파일에 일부러 문법 오류 → 작업 실행 → 로그에 `COMPILE FAILED`, Tomcat 시작 안 함.
2. 오류를 고치고 F5 → 컨트롤러에 건 중단점에서 멈춘다.

## 5. 기능 명세 및 설계
**개선 전** (`docker/app/run.sh`): 컴파일 결과를 `|| true`로 무시
```bash
  -d "${APP}/WEB-INF/classes" @/tmp/sources 2>&1 | grep -vE "^Note:|bootstrap class path|^warning|^[0-9]+ warnings?$" || true
```
**개선 후**
```bash
  -d "${APP}/WEB-INF/classes" @/tmp/sources > /tmp/javac.log 2>&1 || rc=$?
if [ "${rc}" -ne 0 ]; then
  echo "[glider] COMPILE FAILED (javac exit ${rc}) - Tomcat을 시작하지 않습니다."
  exit 1
fi
if [ "${GLIDER_DEBUG:-false}" = "true" ]; then
  export JPDA_ADDRESS="${JPDA_ADDRESS:-8000}" JPDA_TRANSPORT=dt_socket JPDA_SUSPEND=n
  exec /usr/local/tomcat/bin/catalina.sh jpda run
fi
```
- 이후 바뀜: Maven 빌드(R-011), 실행형 WAR의 `TASWIKI_DEBUG`(5단계).

## 6. 성능 목표 및 성공 지표
- 코드 변경 반영(`docker compose restart app`) 약 20~30초(당시). 쿼리 변경 없음.

## 7. 관련 산출물
- `README.md` "로컬 실행 (VS Code + Docker)", `.vscode/` 설정
