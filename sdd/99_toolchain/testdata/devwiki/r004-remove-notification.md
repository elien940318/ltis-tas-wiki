<!--
title: [개선 보고서] R-004 알림 기능 전체 제거
tags: 개선보고서, R-004, 0단계, 알림, 정리
by: admin
stage: s00
req: R-004
summary: 알림 저장·배지·알림 목록·수신 설정을 지우고 원래 기능(저장·공감·즐겨찾기)은 그대로 둠
-->
# [개선 보고서] R-004 알림 기능 전체 제거

| 항목 | 내용 |
|---|---|
| 요구사항 | R-004 (2026-11-22) |
| 단계 | 0단계 출발점 |
| 커밋 | `5b29ab4`, `d281a9a` |
| 작업 기록 | `sdd/*/01_feature/03-remove-notification.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
R-001로 실시간 팝업을 지운 뒤에도 알림은 DB에 쌓이고 하단 배지·`/user/alarm` 목록으로만 보였다. 사용자 요청으로 알림 기능 자체를 지웠다.
### 원인
- 알림 호출이 위키 저장·수정, 공감, 즐겨찾기, 인맥, 공간 가입·초대 곳곳에 섞여 있어 기능을 고칠 때마다 함께 손봐야 했다.
- 알림 때문에만 하는 조회(위키·회원 정보)가 요청마다 더 돌았다.

## 2. 사용자 스토리 및 상세 요구사항
- 사용자로서, 쓰지 않는 알림 배지·메뉴를 보지 않길 원한다.
- 개발자로서, 업무 코드에 알림 호출이 섞이지 않길 원한다.

```mermaid
flowchart LR
  W["위키 저장"] --> S["저장"]
  W -.지움.-> AL["알림 행 넣기 - 공간 관리자에게"]
  AL -.지움.-> B["하단 배지 / 알람관리"]
```

## 3. 수용 기준
- 하단 알림 바, "내 정보 > 알람관리", `/user/alarm`, `/noti/newNotiCount`가 없다(404).
- 위키 저장·공감·즐겨찾기·인맥·가입·초대의 원래 결과(저장, 포인트)는 같다.

## 4. 검증 시나리오
1. 위키를 새로 쓰고 다른 계정으로 수정 → 저장된다, 알림 행이 늘지 않는다.
2. `/user/alarm` 주소 → 404.
3. 화면 하단 → 알림 바가 없다.

## 5. 기능 명세 및 설계
**개선 전** (`WikiController` 위키 저장, 지운 코드)
```java
logger.debug("### 알람 추가 시작");
int count = commonService.requestAlarmInfo(loginUser.getWeUserIdx(), loginUser.getWeUserNick(),
        SystemConst.SPACE_NEW_POST, weSpace.getWe_ins_user(), insertWikiIdx, weSpace.getWe_space_idx());
logger.debug("### 알람 추가 끝 : {} ", count);
```
**개선 후**: 호출 블록과 알림에만 쓰던 조회를 지웠다. 자바 13개 파일(`Notification*`, `UserAlarm*`, `WeAlarmInfo` 등), JSP 3개, `notification.js`, 알림 종류 상수 8개를 지웠다.
- 테이블(`WE_ALARM_INFO` 등)은 남겼다. 11단계(R-029)에서도 사용자 결정으로 남겼다.

## 6. 성능 목표 및 성공 지표
- 위키 저장 1건당 알림용 조회·INSERT 2~3개가 줄었다. 따로 실행 계획을 비교하지는 않았다(쿼리를 지운 변경).

## 7. 관련 산출물
- 회귀 기준 `sdd/02_plan/10_test/regression_verification.md`(알림 항목 삭제), 메뉴 데이터(알람관리 숨김, 뒤에 Flyway V1에 포함)
