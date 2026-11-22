# 런타임 아키텍처 (현재 기준)

최종 갱신: 2026-11-22 (Redis 제거 반영 — `02_plan/03_architecture/01-remove-redis.md`)

## 스택
| 항목 | 버전·구성 | 근거 |
|---|---|---|
| 언어 | Java 1.6 소스 레벨 | `.settings/org.eclipse.wst.common.project.facet.core.xml` |
| 서블릿 컨테이너 | Tomcat 7, Servlet 3.0 | 같은 파일 |
| 프레임워크 | Spring 3.0.5, Spring Security 3.0.5, MyBatis 3.0.6, DWR, SiteMesh 2.4 | `WebContent/WEB-INF/lib` |
| 빌드 | 빌드 도구 없음. Eclipse WTP 프로젝트, jar는 `WEB-INF/lib`에 직접 포함 | `.classpath` |
| 컨텍스트 경로 | Eclipse 설정은 `NightHawk`, JSP는 `/resource/...` 같은 절대 경로를 쓰므로 ROOT 배포를 전제로 함 | `.settings/org.eclipse.wst.common.component` |

> Spring 3.0.x는 Java 8 바이트코드를 읽지 못한다. 런타임 JDK는 8까지 쓸 수 있지만 컴파일은 `-target 1.6`(또는 1.7)로 해야 한다.

## 런타임 구성 요소
```
[브라우저] ──HTTP──▶ [Tomcat 7 + Glider 앱] ──JDBC──▶ [MySQL]
                            │
                            ├─SMTP(465)──▶ Gmail (메일 발송, 인스톨 완료 확인 메일 포함)
                            └─HTTP──▶ gliderwiki.org REST (인스톨 시 설치 정보 등록, 실패해도 진행)
```

| 구성 요소 | 필수 여부 | 설정 |
|---|---|---|
| MySQL (5.x 권장, 커넥터 5.1.21) | 필수 | `WEB-INF/spring/properties/jdbc/jdbc.properties` |
| Gmail SMTP | 메일 기능과 인스톨 완료에 필요 | `WEB-INF/spring/properties/config/mail.properties` |
| gliderwiki.org REST | 선택 (인스톨 시 실패하면 `-4`로 넘어감) | `InstallController.REST_SERVER_URL` |
| ~~Redis~~ | **제거됨** (2026-11-22) | — |

## 알림
- 알림은 `CommonServiceImpl.requestAlarmInfo()`에서 `WE_ALARM_INFO`에 저장한다.
- 사용자는 하단 배지(`/noti/newNotiCount`, 페이지를 불러올 때 1회 조회)와 목록(`/user/alarm`)으로 확인한다.
- 실시간 푸시는 없다. 다시 필요해지면 Spring을 업그레이드한 뒤 SSE나 WebSocket으로 앱 안에서 구현한다(외부 중계 서버는 두지 않음).

## 설정·데이터의 위치 (Docker 대응 시 주의)
- 웹 인스톨러가 런타임에 `getRealPath()`로 webapp 안의 properties 파일(`jdbc.properties`, `init.properties`, `config.properties`)을 직접 수정한다.
- 업로드 파일은 webapp 안의 `/resource/temp`, `/resource/real`에 저장된다.
- 그래서 WAR(압축된 상태)로 배포하면 동작하지 않을 수 있다. 컨테이너로 운영할 때는 이 경로들을 볼륨으로 빼거나 외부 경로로 옮겨야 한다. (향후 리팩토링 대상)

## 로컬 개발 환경
- `docker-compose.yml`로 MySQL(과 선택적으로 앱)을 띄운다. 자세한 내용은 `01_planning/06_iac/local-dev-environment.md`를 참고한다.

## 알려진 기술 부채
- `@Async`를 쓰는 코드가 있지만 `<task:annotation-driven/>`이 없어서 실제로는 동기 실행된다.
- 메일 비밀번호, `we.active.key` 같은 시크릿이 properties 파일에 커밋되어 있다.
- `build/classes`(Eclipse 빌드 산출물)가 저장소에 커밋되어 있다.
- **위키나 공간 정보가 없는 알림은 저장되지 않는다** (2026-11-22 로컬 MySQL 검증 중 발견). DDL 네 개(`table_definition_*.sql`, `1.table_create.sql`) 모두 `WE_ALARM_INFO.WE_WIKI_IDX`와 `WE_SPACE_IDX`를 `NOT NULL`로 정의한다. 그런데 인맥 추가(`WIKI_ADD_FRIEND`)는 둘 다 null로, 공간 가입·초대(`SPACE_JOIN`, `SPACE_INVITE`)는 위키를 null로 넣는다. insert 예외는 `requestAlarmInfo()`가 삼켜서, 인맥 추가 자체는 성공하고 알림만 사라진다. 스키마나 코드를 고쳐야 하는 별도 작업이다.
- 인스톨러의 `GET /admin/install/dropTables`는 `install.status=N`인 동안 인증 없이 테이블을 전부 삭제할 수 있다.
