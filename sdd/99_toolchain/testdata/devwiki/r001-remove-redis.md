<!--
title: [개선 보고서] R-001 Redis와 실시간 알림 팝업 제거
tags: 개선보고서, R-001, 0단계, Redis, 정리
by: admin
stage: s00
req: R-001
summary: 외부 socket.io 서버에 기대던 Redis 실시간 알림을 지워 요청 지연(최대 2초)과 외부 의존을 없앰
-->
# [개선 보고서] R-001 Redis와 실시간 알림 팝업 제거

| 항목 | 내용 |
|---|---|
| 요구사항 | R-001 (2026-11-22) |
| 단계 | 0단계 출발점 |
| 커밋 | `6d92ce1` (26개 파일, 4,237줄 삭제) |
| 작업 기록 | `sdd/{02_plan,03_build,04_verify}/03_architecture/01-remove-redis.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
알림이 생기면 서버가 Redis 채널로 메시지를 발행하고, 외부 socket.io 서버가 브라우저에 팝업을 띄우는 구조였다. 사내에는 Redis도 socket.io 서버도 없다.
### 원인
- 발행 코드가 요청 처리 중에 동기로 Redis에 연결해서, Redis가 없으면 연결 시간 초과(최대 2초)만큼 저장이 늦어졌다.
- 실패는 `catch`에서 debug 로그로만 남아 원인을 알기 어려웠다.

## 2. 사용자 스토리 및 상세 요구사항
- 사용자로서, 공감·즐겨찾기·인맥 추가를 누르면 바로 끝나길 원한다.
- 운영자로서, 위키 하나를 띄우려고 Redis·socket.io를 따로 운영하고 싶지 않다.

```mermaid
sequenceDiagram
  participant U as 사용자
  participant A as 앱
  participant R as Redis(없음)
  U->>A: 공감 누름
  A->>A: 알림 행 저장
  A->>R: PUBLISH(채널 암호화)
  Note over A,R: 연결 실패까지 최대 2초 대기
  A-->>U: 응답(늦음)
```

## 3. 수용 기준
- Redis 설정·빈·jar(`jedis`, `spring-data-redis`)가 없고 앱이 Redis 없이 기동한다.
- 알림을 만들던 동작(공감·즐겨찾기·인맥·가입·초대)의 원래 기능은 그대로다.

## 4. 검증 시나리오
### 4-1 지연 사라짐
1. 위키 보기에서 공감을 누른다 → 즉시 수가 늘어난다.
2. 즐겨찾기 추가 → 즉시 목록에 생긴다.
### 4-2 남은 참조 없음
1. 소스에서 `redis`·`NotificationComponent`를 검색 → 없다.

## 5. 기능 명세 및 설계
**개선 전** (`NotificationComponent.sendNotification`, 지운 코드)
```java
public void sendNotification(Integer userIdx, String message) throws Throwable {
    try {
        redisTemplate.convertAndSend(simpleAesStringCipherManager.encrypt(String.format("A_%d", userIdx)), message);
        logger.debug("alarm send success!!");
    } catch (Exception e) {
        logger.debug("alarm send fail!!");
    }
}
```
**개선 전** (`CommonServiceImpl`, 지운 호출)
```java
// 실시간 알림추가
if (we_login_user_idx != we_target_user_idx) {
    notificationComponent.sendNotification(we_target_user_idx, alermText);
}
```
**개선 후**: 발행 블록, `realNotiView`·`changeRealTimeView`(실시간 팝업 설정), `applicationContext-redis.xml`, `redis.properties`, `alarm.key`를 지웠다. 알림 행 저장은 이 작업에서 남겼다가 R-004에서 모두 지웠다.

## 6. 성능 목표 및 성공 지표
- 알림을 만드는 요청의 외부 대기 0(전: Redis 연결 시간 초과까지). 쿼리 변경은 없어 실행 계획 비교는 해당 없음.

## 7. 관련 산출물
- `runtime-architecture.md` 구성 요소에서 Redis 삭제
- 이어진 작업: R-004 알림 기능 전체 제거
