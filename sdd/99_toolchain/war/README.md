# 외장 Tomcat 배포 확인

2026-11-26(49) 사용자 결정으로 실행형 WAR(`java -jar`, Docker)와 함께 **외장 Tomcat 배포(`webapps/ROOT.war`)를 유지**한다. 개발 환경은 내장 Tomcat만 쓰므로 외장 배포가 깨져도 드러나지 않는다. 이 도구로 확인한다.

```bash
bash sdd/99_toolchain/war/external-tomcat.sh
```
- 앱 이미지(Tomcat 9 + JDK 11 + Maven) 안에서 WAR를 빌드해 Tomcat에 올리고, 개발 DB(compose의 `mysql`)에 붙여 curl로 본다. 실행 중인 앱 컨테이너와 포트가 겹치지 않는다. 개발 DB의 데이터를 바꾸지 않는다(로그인 기록만 남는다).
- 확인: WAR 안 화면 파일 위치(`WEB-INF/classes/app/`, WAR 루트 `app/` 없음, JSP 없음), 헬스, 로그인 화면·화면 파일(비로그인), 로그인 → 대시보드·`/api/me`, 오류 화면(HTML·JSON), CSRF 403, `WEB-INF` 직접 열기 404, ERROR·SEVERE 로그 0.
- 판정: 마지막 줄 `합계 OK 14, !! 0`(2026-11-26 49 기준).
- 외장 Tomcat에서는 `application.yml`의 `server.*`(포트·인코딩·세션 추적 등) 중 내장 Tomcat 전용 설정이 적용되지 않는다. 포트·커넥터는 Tomcat의 `server.xml`이 정한다.
