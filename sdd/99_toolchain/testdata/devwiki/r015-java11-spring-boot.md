<!--
title: [개선 보고서] R-015 Java 11 + Spring 5.3 → Spring Boot 2.7.18 전환
tags: 개선보고서, R-015, 4단계, 5단계, Spring, Boot
by: admin
stage: s04
req: R-015
summary: 4단계에 Java 11·Spring 5.3·Security 5.7(XML·외장 Tomcat 유지), 5단계에 Boot 2.7.18 실행형 WAR(XML은 @ImportResource)
-->
# [개선 보고서] R-015 Java 11 + Spring 5.3 → Spring Boot 2.7.18 전환

| 항목 | 내용 |
|---|---|
| 요구사항 | R-015 (2026-11-23 4단계, 2026-11-24 5단계, 사용자 요청 2) |
| 단계 | 4단계(이 보고서) + 5단계(Boot 기동) |
| 커밋 | `c15b4ac`·`0ad379e`(4단계), `9902d12`, `689e709`, `76e8219`(5단계) |
| 작업 기록 | `sdd/*/03_architecture/21-spring5-java11.md`, `24-spring-boot.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
처음 요청은 "Java 11 + Spring Boot 2.4.5"였다. 조사 결과 Java 11에서 쓸 수 있는 마지막 2.x인 2.7.18로 정했다(R-010).
### 원인 (그냥 올라가지 않던 것)
- mybatis-spring 1.2부터 `SqlSessionDaoSupport`가 `SqlSessionFactory`를 스스로 주입하지 않아 DAO 22개가 빈 세션이 됐다.
- MyBatis 3.3부터 Date와 `''` 비교가 예외다(`month != ''`).
- 커넥터 5.1.49 + JDK 11이 MySQL 5.7의 TLS를 거부했고, 밀리초를 보내면 DATETIME이 반올림돼 가입 직후 조회가 행을 못 찾았다.
- (5단계) 커넥터 8은 DATETIME을 `LocalDateTime`으로 돌려줘 JSP `fmt:formatDate`가 500이었다.

## 2. 사용자 스토리 및 상세 요구사항
- 운영자로서, 지원되는 런타임에서 돌고 Docker로 `java -jar` 하나로 띄우길 원한다.
- 한 번에 바꾸지 않는다: 4단계는 버전만, 5단계는 Boot 기동.

```mermaid
flowchart LR
  A["Spring 3.0.5 / Java 1.6 / Tomcat 7"] -->|"4단계"| B["Spring 5.3.39 / Security 5.7.14 / Java 11 / 외장 Tomcat 9"]
  B -->|"5단계"| C["Boot 2.7.18 실행형 WAR, 내장 Tomcat 9, XML은 @ImportResource"]
  C -->|"49 사용자 결정"| D["외장 Tomcat 배포도 유지"]
```

## 3. 수용 기준
- (4) JDK 11·Tomcat 9에서 기존 기능 동작, 단위 테스트 통과.
- (5) `java -jar`로 기동, 로그 `Started TasWikiApplication`, `/actuator/health` UP.

## 4. 검증 시나리오
1. 앱 컨테이너 재시작 → `Started TasWikiApplication` → `/actuator/health` → `{"status":"UP"}`.
2. 가입 → 승인 → 로그인(밀리초 반올림 문제 재발 없음).
3. 공간 메인·가입 관리(날짜 표시) → 500 없음.

## 5. 기능 명세 및 설계
| | 전 | 후 |
|---|---|---|
| Java | 소스·타깃 1.6 | `maven.compiler.release=11` |
| Spring / Security | 3.0.5 / 3.0.5 | 5.3.39 / 5.7.14 |
| MyBatis / mybatis-spring | 3.0.6 / 1.0.2 | 3.5.16 / 2.1.2 |
| Jackson | codehaus 1.9.3 | fasterxml 2.15.4 |
| 실행 | 외장 Tomcat 7 | Boot 2.7.18 실행형 WAR(내장 Tomcat 9) |

**개선 후** (DAO 공통 부모, 4단계 새 파일)
```java
/** mybatis-spring 1.0은 SqlSessionDaoSupport가 스스로 자동 주입했지만 1.2부터는 하지 않는다(R-015). */
public abstract class AutowiredSqlSessionDaoSupport extends SqlSessionDaoSupport {
    @Override
    @Autowired
    public void setSqlSessionFactory(SqlSessionFactory sqlSessionFactory) {
        super.setSqlSessionFactory(sqlSessionFactory);
    }
}
```
**개선 후** (5단계 시작 클래스 요지)
```java
@SpringBootConfiguration
@EnableAutoConfiguration(exclude = { ... })
@ImportResource({
        "classpath:spring/applicationContext/applicationContext-global-settings.xml",
        "classpath:spring/applicationContext/applicationContext-servlet.xml",
        "classpath:spring/security/applicationContext-web-security.xml" })
@Import(TasWikiWebConfig.class)
public class TasWikiApplication extends SpringBootServletInitializer { ... }
```
- BOM 순서로 4단계 버전(Boot 기본보다 높음)을 지켰다. log4j 1.x → logback, DBCP → HikariCP, 커넥터 8.

## 6. 성능 목표 및 성공 지표
- 목표: 전과 같은 응답. 커넥션 풀이 DBCP → HikariCP로 바뀌었다(Boot 기본). 별도 부하 측정은 하지 않았다(사내 규모).
- 보류: Java 17 + Boot 3(R-031, 2026-12-07 사용자 결정). 2.x는 무료 지원이 끝나 운영 전에 다시 판단한다.

## 7. 관련 산출물
- `runtime-architecture.md` "Spring Boot 구성", `06_iac/dependencies.md`(버전 고정 이유), `docker/app/Dockerfile`
