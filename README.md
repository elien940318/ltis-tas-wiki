## GLiDER Wiki™ 

======

### OpenSource Wiki - Glider Wiki for Community Version 

###  GLiDER™ Wiki is free software, available under the terms of a GPL3.0 license.
###  Please refer to the site for more details (http://www.gnu.org/licenses/gpl-3.0.html) or attached license file
###  Source Code https://github.com/gliderwiki/glider.git
###  if you want to ask us something, please feedback through website http://www.gliderwiki.org 

# http://www.gliderwiki.org

@Members

이남희 (Q u i c K)

김용훈 (bluepoet)

손지성 (songanji)

신재근 (jaeger)

---

## 로컬 실행 (VS Code + Docker)

Eclipse나 로컬 JDK 없이 실행할 수 있습니다. 컴파일과 Tomcat은 Docker 컨테이너에서 돌아갑니다.

**준비물**: Docker Desktop, VS Code (디버깅하려면 VS Code 권장 확장 "Extension Pack for Java" 설치)

| 하고 싶은 것 | VS Code | 터미널 |
|---|---|---|
| 실행 (DB + 앱) | `Ctrl+Shift+B` 또는 작업 "Glider: 실행 (DB + 앱)" | `docker compose --profile app up -d` |
| 실행 + 디버거 연결 | `F5` ("Glider: 디버거 연결") | — |
| 코드 변경 반영 (재컴파일, 약 30초) | 작업 "Glider: 코드 변경 반영 (앱 재시작)" | `docker compose restart app` |
| 로그 보기 | 작업 "Glider: 로그 보기" | `docker compose logs -f app` |
| 중지 (DB 데이터 유지) | 작업 "Glider: 중지" | `docker compose --profile app down` |
| DB 초기화 (데이터 삭제) | 작업 "Glider: DB 초기화 (데이터 삭제)" | `docker compose --profile app down -v` |

작업은 `Ctrl+Shift+P` → `Tasks: Run Task`에서 고릅니다.

- 접속: http://localhost:8080
- 개발 계정 (로컬 전용): `admin@glider.local` / `user@glider.local`, 비밀번호 `glider1234`
- DB: `localhost:3306`, `root` / `pass`, DB `glider`
- 디버거 포트: `localhost:8000` (이 PC에서만 접근 가능). 끄려면 `GLIDER_DEBUG=false`
- 컴파일 에러가 나면 앱이 시작되지 않습니다. "Glider: 로그 보기"에서 에러 위치를 확인하세요.
- 편집기에서 `javax.servlet` 빨간 줄이 보이면 작업 "Glider: 서블릿 API jar 준비 (Java 확장용)"를 한 번 실행하세요.

자세한 내용: `sdd/01_planning/06_iac/local-dev-environment.md`, `sdd/03_build/06_iac/04-vscode-run.md`


