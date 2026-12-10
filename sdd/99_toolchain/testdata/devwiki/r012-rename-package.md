<!--
title: [개선 보고서] R-012 Java 패키지 이름 변경(com.ltis.taswiki)
tags: 개선보고서, R-012, 2단계, 패키지
by: admin
stage: s02
req: R-012
summary: org.gliderwiki를 com.ltis.taswiki로. 기계적 변경이라 큰 수정 전에 해서 뒤 diff를 깨끗하게
-->
# [개선 보고서] R-012 Java 패키지 이름 변경(com.ltis.taswiki)

| 항목 | 내용 |
|---|---|
| 요구사항 | R-012 (2026-11-22) |
| 단계 | 2단계 |
| 커밋 | `bf6be7a` |
| 작업 기록 | `sdd/*/03_architecture/08-rename-package.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
패키지가 원본 이름(`org.gliderwiki`)이었다. 저장소 이름에 맞춰 바꾸기로 했다.
### 원인
패키지 이름 변경은 거의 모든 파일을 건드린다. 4·5단계 같은 큰 수정 뒤에 하면 diff가 섞여 리뷰할 수 없다.

## 2. 사용자 스토리 및 상세 요구사항
- 개발자로서, 패키지 이름만 바뀐 커밋을 따로 두고 싶다(동작 변경 없음).
- 줄바꿈(CRLF)을 바꾸지 않는다.

```mermaid
flowchart LR
  A["org.gliderwiki.*"] -->|"git mv + perl -pi"| B["com.ltis.taswiki.*"]
  B --> X["XML component-scan, 매퍼 별칭 29, TLD, log4j"]
```

## 3. 수용 기준
- 자바·XML·TLD·매퍼·로거 이름의 패키지가 모두 바뀌고 기동·테스트가 전과 같다.
- 파일마다 추가·삭제 줄 수가 같다(줄바꿈 변화 없음).

## 4. 검증 시나리오
1. `mvn test` → 전과 같은 결과.
2. 앱 기동 → 로그인·위키 저장.
3. `git diff --stat` → 파일마다 +N/-N이 같다.

## 5. 기능 명세 및 설계
**개선 전**
```java
package org.gliderwiki.web.space.service;
```
**개선 후**
```java
package com.ltis.taswiki.web.space.service;
```
- 바꾸지 않은 것: 클래스 이름(`Gliderwiki*` → R-032에서 `Metanet*`), DB 이름 `glider`, 원본 출처 표기.

## 6. 성능 목표 및 성공 지표
- 해당 없음(이름 변경). 1,383줄 치환, 줄바꿈 변화 0.

## 7. 관련 산출물
- `runtime-architecture.md` 스택 표, `README.md`, `CLAUDE.md`
