<!--
title: [단계 보고서] 4단계 Java 11·Spring 5.3·Security 5.7, CSRF와 공간 권한 검사
tags: 단계보고서, 4단계, Spring, 보안
by: admin
key: s04
req: R-042·015·026·043
summary: Spring 3.0 → 5.3, Security 3.0 → 5.7, Java 1.6 → 11(XML 설정·외장 Tomcat 9 유지), CSRF를 켜고 공간 권한을 서버에서 검사
-->
# [단계 보고서] 4단계 Java 11·Spring 5.3·Security 5.7, CSRF와 공간 권한 검사

| 항목 | 내용 |
|---|---|
| 기간 | 2026-11-23 |
| 요구사항 | R-042(원격 패치 제거) → R-015(4단계 몫) → R-026(CSRF), 추가 R-043(공간 권한) |
| 로드맵 위치 | 요청 2(Boot)를 둘로 나눈 앞쪽. Spring 3에서 Boot로 한 번에 가지 않음 |
| 다음 단계 | 5단계 Spring Boot 2.7.18 |

## 1. 개선 (단계 배경 및 목적)
### 개요
라이브러리를 7~10년 뛰어 올렸다. 설정 방식(XML)과 배포 방식(외장 Tomcat)은 그대로 두고 버전만 바꿔, 문제가 생기면 원인이 버전에 있게 했다.
### 원인
- Spring 3.0은 Java 8 바이트코드도 읽지 못해 Java 1.6에 묶여 있었다.
- Security 5는 CSRF를 기본으로 켠다. 원본은 꺼 두었고 GET으로 상태를 바꾸는 곳이 있었다.
- CSRF 조사 중, 공간 권한을 화면이 보낸 값으로 판단하고 회원 1번을 관리자로 보는 코드를 찾았다(R-043).

## 2. 사용자 스토리 및 상세 요구사항 (단계 전후 구조)
- 운영자로서, 지원되는 Java·Spring에서 돌기를 원한다.
- 사용자로서, 다른 사이트가 내 이름으로 요청을 보내지 못하고, 권한 없는 공간의 글을 주소만 알아서 볼 수 없길 원한다.

```mermaid
flowchart LR
  subgraph 전["단계 전"]
    J6["Java 1.6 / Tomcat 7"] --- S3["Spring 3.0.5 / Security 3.0.5 / MyBatis 3.0.6 / Jackson 1"]
    C0["CSRF 꺼짐"]
    P0["공간 권한: 화면 값·회원 1번"]
  end
  subgraph 후["단계 후"]
    J11["Java 11 / Tomcat 9"] --- S5["Spring 5.3.39 / Security 5.7.14 / MyBatis 3.5.16 / Jackson 2.15"]
    C1["CSRF: 쿠키 토큰 + 헤더"]
    P1["SpacePermissionService: 서버가 대상의 공간을 찾아 검사"]
  end
```

## 3. 수용 기준 (단계 완료 기준)
- JDK 11·Tomcat 9에서 기동하고 기존 기능이 동작한다(단위 테스트, 회귀 F 시나리오).
- GET 외 요청은 CSRF 토큰이 없으면 403. 로그아웃은 POST.
- 공간·위키·게시판·첨부·댓글의 조회·수정·관리를 서버가 검사한다.

## 4. 검증 시나리오 (단계 회귀)
1. 토큰 없이 curl로 위키 저장 POST → 403. 화면에서 저장 → 성공.
2. 권한 없는 공간의 위키 번호로 직접 접근 → 403.
3. 로그인·가입·위키 저장·첨부·관리자 화면 → 전과 같다.

## 5. 기능 명세 및 설계 (요구사항별 핵심)
| 요구사항 | 핵심 |
|---|---|
| R-042 | 원격 패치·확장 기능·업체 서버용 REST(`/service/*`)·예제 코드와 HttpClient·rome·jdom 삭제 |
| R-015(4) | 의존성 업그레이드, 핸들러 매핑 교체, `AutowiredSqlSessionDaoSupport`, `log4j.xml` 클래스패스, JDBC 옵션 |
| R-026 | `CookieCsrfTokenRepository`, 화면 공통 처리(헤더·폼 숨은 필드), GET으로 상태를 바꾸던 5곳과 로그아웃을 POST로 |
| R-043 | `SpacePermissionService`(canView·canEdit·canManage), 목록 거르기 조각 `viewableSpace`, 게시글·댓글 작성자 확인 |

## 6. 성능 목표 및 성공 지표
- 성능 목표는 "전과 같은 응답"이었다. 목록 쿼리에 권한 조각(하위 쿼리)이 붙었다. 그 영향은 R-045·R-068 보고서의 실행 계획에 있다.

## 7. 관련 산출물
- `runtime-architecture.md`, `api-conventions.md`(CSRF), 권한 표 `09_security/permission-matrix.md`(R-073), `CLAUDE.md` CSRF·공간 권한 규칙

## 하위 보고서
{{children}}
