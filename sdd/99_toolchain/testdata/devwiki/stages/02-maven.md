<!--
title: [단계 보고서] 1·2단계 Maven 도입·패키지 이름 변경·단위 테스트 정리
tags: 단계보고서, 1단계, 2단계, Maven, 빌드
by: admin
key: s02
req: R-011·012·013
summary: jar 74개를 Maven 의존성으로, 표준 디렉터리·com.ltis.taswiki 패키지로, 실패하면 빌드가 멈추는 단위 테스트 16건
-->
# [단계 보고서] 1·2단계 Maven 도입·패키지 이름 변경·단위 테스트 정리

| 항목 | 내용 |
|---|---|
| 기간 | 2026-11-22 |
| 요구사항 | R-011(1단계), R-012(2단계), R-013(추가) |
| 로드맵 위치 | 요청 1(Maven). 큰 수정 전에 구조를 바꿔 뒤 diff를 깨끗하게 |
| 다음 단계 | 3단계 Boot 이전 사전 정리 |

## 1. 개선 (단계 배경 및 목적)
### 개요
빌드 도구가 없었다. `WebContent/WEB-INF/lib`의 jar 74개와 Eclipse 설정, 커밋된 빌드 산출물(`build/classes`)로 돌아갔다.
### 원인
- 라이브러리 버전·출처를 알 수 없어 업그레이드(4·5단계)를 할 수 없었다.
- 테스트 33개 중 상당수가 테스트가 아니거나(메일 발송·JDBC 연결 프로그램) 출력만 했다. 실패해도 빌드가 멈추지 않았다.

## 2. 사용자 스토리 및 상세 요구사항 (단계 전후 구조)
- 개발자로서, `mvn package` 하나로 같은 WAR를 만들고 `mvn test`가 실패하면 빌드가 멈추길 원한다.

```mermaid
flowchart LR
  subgraph 전["단계 전"]
    J["WEB-INF/lib jar 74개"] --> E["Eclipse 빌드"]
    S["src/org/gliderwiki"]
    W["WebContent/"]
  end
  subgraph 후["단계 후"]
    P["pom.xml (Maven Central)"] --> M["mvn package → WAR"]
    S2["src/main/java/com/ltis/taswiki"]
    W2["src/main/webapp"]
    T["src/test: 8클래스 16건, 실패하면 중단"]
  end
```

## 3. 수용 기준 (단계 완료 기준)
- 라이브러리 버전은 기존 jar와 같다(업그레이드는 4·5단계). 동작은 바뀌지 않는다.
- 앱 컨테이너와 검증 명령(B1 빌드, B4 테스트)이 Maven으로 돈다.

## 4. 검증 시나리오 (단계 회귀)
1. `mvn -B package` → WAR가 생긴다.
2. 앱 기동 → 로그인·위키 보기·저장이 전과 같다.
3. `mvn test` → 16건 통과. 테스트 하나를 일부러 깨면 빌드 실패.

## 5. 기능 명세 및 설계 (요구사항별 핵심)
| 요구사항 | 핵심 |
|---|---|
| R-011 | `pom.xml`(WAR, 소스·타깃 1.6), 표준 디렉터리, jar 74개 → 의존성(런타임 63 + 테스트 4), HSQL 정의·Eclipse 설정 삭제 |
| R-012 | `org.gliderwiki` → `com.ltis.taswiki`(자바 313개, XML·TLD·매퍼, 1,383줄) |
| R-013 | 테스트 33개 → 8클래스 16건, 실행 프로그램·예제 25개 삭제 |

## 6. 성능 목표 및 성공 지표
- 지표: 단위 테스트 기준선이 생겼다(16건 → 2026-12-09 자바 172건·화면 159건). 이후 모든 단계의 B4 판정이 이 기준선에서 늘어났다.

## 7. 관련 산출물
- `pom.xml`, `sdd/04_verify/10_test/README.md`(B1·B4), `README.md` 디렉터리 구조

## 하위 보고서
{{children}}
