<!--
title: [개선 보고서] R-023 웹 인스톨러 제거와 초기 관리자 자동 생성
tags: 개선보고서, R-023, 3단계, 보안, 운영
by: admin
stage: s03
req: R-023
summary: 인증 없이 테이블을 지우던 웹 인스톨러를 없애고, 회원이 0명이면 환경 변수로 초기 관리자를 만듦
-->
# [개선 보고서] R-023 웹 인스톨러 제거와 초기 관리자 자동 생성

| 항목 | 내용 |
|---|---|
| 요구사항 | R-023 (2026-11-23, Flyway는 R-039로 분리) |
| 단계 | 3단계 |
| 커밋 | `77ac2d9` |
| 작업 기록 | `sdd/*/06_iac/13-remove-web-installer.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
원본은 첫 실행 때 웹 화면(`/admin/install`)으로 DB 접속 정보를 받아 테이블을 만들고 properties 파일을 썼다.
### 원인
- 저장소 상태 그대로 `install.status=N`이라 인스톨러가 열려 있었고, 보안 필터 밖(`filters="none"`)이었다.
- `GET /admin/install/dropTables`가 인증 없이 모든 테이블을 지울 수 있었다.
- 실행 중 파일 쓰기는 컨테이너(읽기 전용 이미지)와 맞지 않는다.

## 2. 사용자 스토리 및 상세 요구사항
- 운영자로서, 새 DB에 앱을 처음 띄우면 관리자 계정이 자동으로 생기길 원한다.
- 누구도 웹으로 테이블을 지울 수 없어야 한다.

```mermaid
flowchart TB
  S["앱 기동"] --> C{"we_user 행 수 = 0?"}
  C -->|"예"| E{"TASWIKI_ADMIN_ID / PASSWORD 있음?"}
  E -->|"예"| A["관리자(1번, 등급 9) 생성"]
  E -->|"아니오"| W["경고 로그, 기동은 계속"]
  C -->|"아니오"| N["아무것도 안 함"]
```

## 3. 수용 기준
- `/admin/install` 관련 주소가 404다. `init.properties`·인스톨러 SQL 실행 코드가 없다.
- 빈 DB + 환경 변수 → 관리자 생성. 로그에는 아이디와 변수 이름만 남는다(비밀번호 없음).

## 4. 검증 시나리오
1. `/admin/install/dropTables` → 404.
2. 빈 DB에 환경 변수를 주고 기동 → 그 아이디로 로그인, 관리자 메뉴가 보인다.
3. 변수 없이 기동 → 경고 로그, 앱은 뜬다.

## 5. 기능 명세 및 설계
**개선 전** (`InstallController`, 지운 코드)
```java
@RequestMapping(value="/admin/install/dropTables", method = RequestMethod.GET)
public ModelAndView dropTables(HttpServletRequest request, ...) throws Throwable {
    ...
    int result = singleDao.dropTables(this.getJdbcUrl(), this.getJdbcId(), this.getJdbcPassword(), this.getJdbcSchema(), createTable.getAllTables());
```
**개선 후**: `install/InitialAdminCreator`(`@PostConstruct`)가 `SELECT COUNT(*) FROM we_user`가 0이면 환경 변수로 관리자를 넣는다. 어떤 경우에도 기동을 막지 않는다. 스키마는 5단계 Flyway(R-039), 비밀번호는 6단계 BCrypt(R-018)로 이어졌다.

## 6. 성능 목표 및 성공 지표
- 기동 때 쿼리 1개(`COUNT(*)`). 지표: 인증 없는 DB 변경 주소 0.

## 7. 관련 산출물
- `sdd/01_planning/04_data/schema-management.md`(새 DB 준비), 운영 절차서
