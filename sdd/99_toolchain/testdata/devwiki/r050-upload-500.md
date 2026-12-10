<!--
title: [개선 보고서] R-050 10KB가 넘는 로고 업로드가 500 오류
tags: 개선보고서, R-050, 업로드, 의존성
by: t02.devlead
stage: s09
req: R-050
summary: commons-io 1.4 고정 때문에 큰 업로드를 바이트로 읽으면 NoSuchMethodError. 2.11.0으로 올림
-->
# [개선 보고서] R-050 10KB가 넘는 로고 업로드가 500 오류

| 항목 | 내용 |
|---|---|
| 요구사항 | R-050 (2026-11-25 사용자 보고, 같은 날 완료) |
| 작업 기록 | `sdd/02_plan/03_architecture/37-commons-io-upgrade.md` |
| 커밋 | `61603dc` |
| 상태 | 완료 |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
- "공간을 만든 뒤 설정 화면에서 사진을 로고로 올리면 오류가 난다."(사용자 보고)

### 분석
- 앱 로그
```text
java.lang.NoSuchMethodError: 'void org.apache.commons.io.IOUtils.readFully(java.io.InputStream, byte[])'
  at org.apache.commons.fileupload.disk.DiskFileItem.get(DiskFileItem.java:313)
  ← CommonsMultipartFile.getBytes ← SpaceSettingsApiController.uploadLogo
```
- `pom.xml`이 commons-io를 **1.4로 고정**했다. commons-fileupload를 1.5로 올리면서(21) commons-io는 그대로였다. fileupload 1.5는 commons-io 2.x를 쓴다.
- 업로드가 메모리 한도(기본 10KB)를 넘으면 디스크에 쓰이고, 이 파일을 `getBytes()`로 읽을 때 2.x에만 있는 `IOUtils.readFully`를 부른다.
- 로고 업로드(36)가 처음으로 `getBytes()`를 썼다. 그때 시험 그림이 1×1 PNG(70바이트)라 메모리에서 읽혀서 드러나지 않았다. 위키 첨부는 `getInputStream()`이라 영향이 없었다.

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 공간 관리자는 **보통 크기의 사진(수십 KB~수 MB)을 공간 로고로** 올리고 싶다.

### 증상과 재현
1. 공간 설정 → 로고 → 10KB가 넘는 PNG를 고른다.
2. 개선 전: 500 오류, 로그에 `NoSuchMethodError`. 10KB 미만 그림은 성공해서 원인을 찾기 어려웠다.

{{shot:space-logo|개선 후 공간 설정 화면(로고 올리기 칸)}}

### 흐름
```mermaid
sequenceDiagram
  participant U as 공간 관리자
  participant C as SpaceSettingsApiController
  participant F as commons-fileupload 1.5
  participant IO as commons-io
  U->>C: POST /api/spaces/{n}/logo (20KB PNG)
  C->>F: getBytes()
  F->>F: 10KB 초과 → 디스크 임시 파일
  F->>IO: IOUtils.readFully()
  Note over IO: 1.4: 메서드 없음 → 500<br/>2.11.0: 정상
  IO-->>C: byte[]
  C-->>U: 200 저장
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 10KB가 넘는 로고를 올리면 200이고 로고가 바뀐다 | 권한 행렬 시험 |
| AC2 | 새 단위 테스트가 commons-io 1.4에서 실패하고 2.11.0에서 통과한다(원인 고정) | B4 |
| AC3 | 기존 업로드(위키 첨부·게시판)는 그대로 된다 | 브라우저 `markdown`·`board` |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 큰 로고
1. `admin`으로 기능 시험 공간 → 공간 설정을 연다.
2. 50KB PNG를 로고로 올린다.
- 기대 결과: "저장했습니다", 공간 메인에 로고가 보인다.

### TC2. 작은 로고(회귀)
1. 1KB PNG를 올린다.
- 기대 결과: 성공.

## 5. 기능 명세 및 설계
### 바꾼 파일
- `pom.xml`(의존성 버전), `SpaceSettingsTest`(20KB 업로드 단위 테스트)

### 전후 비교
```diff
- <dependency><groupId>commons-io</groupId><artifactId>commons-io</artifactId><version>1.4</version></dependency>
+ <dependency><groupId>commons-io</groupId><artifactId>commons-io</artifactId><version>2.11.0</version></dependency>
+ <!-- commons-fileupload 1.5가 요구하는 버전(37, 1.4면 큰 업로드의 getBytes가 NoSuchMethodError) -->
```
```java
// SpaceSettingsTest: 메모리 한도(10KB)를 넘는 파일을 getBytes()로 읽는 경로를 고정한다
byte[] big = new byte[20 * 1024];
MockMultipartFile file = new MockMultipartFile("file", "logo.png", "image/png", big);
// → commons-io 1.4에서는 NoSuchMethodError, 2.11.0에서 통과
```

## 6. 성능 목표 및 성공 지표
- 쿼리 변경 없음. 실행 계획 비교 대상이 아니다.
- 성공 지표: 10KB 초과 로고 업로드 성공률 100%, 앱 로그의 `NoSuchMethodError` 0건.

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| 의존성·업그레이드 문서 | commons-io 2.11.0과 fileupload 1.5 짝 | 반영(`01_planning/03_architecture`) |
| 사용자 매뉴얼 | 변경 없음(기능 그대로) | 해당 없음 |
