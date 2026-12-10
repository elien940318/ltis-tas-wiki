<!--
title: [개선 보고서] R-072 코드 지도(한 줄 설명·자동 코드 목록·기능 지도)
tags: 개선보고서, R-072, 문서, 코드지도, 유지보수
by: admin
stage: s14
req: R-072
summary: 모든 클래스·패키지·매퍼·화면 파일에 한 줄 설명, 스크립트가 만드는 code-index.md와 --check, 옛 구조·지울 후보 표시, 기능별 화면~DB 경로 code-map.md
-->
# [개선 보고서] R-072 코드 지도(한 줄 설명·자동 코드 목록·기능 지도)

| 항목 | 내용 |
|---|---|
| 요구사항 | R-072 (2026-12-09) |
| 단계 | (로드맵 밖) 유지보수 |
| 커밋 | `9a4ac02` |
| 작업 기록 | `sdd/*/03_architecture/71-code-map.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
원본에서 온 클래스 대부분에 설명이 없거나(`@FileName`·`@author` 머리 주석만), 영문·낡은 설명(옛 JSP 언급)이었다.
### 원인
- 어떤 클래스가 원본 방식(인터페이스+Impl, 자체 ORM)이고 어떤 것이 아무 데서도 쓰이지 않는지 알 길이 없었다.

## 2. 사용자 스토리 및 상세 요구사항
- 유지보수 담당자로서, 기능 하나의 화면 → API → 서비스 → DAO·매퍼 → 테이블 → 권한을 한 줄로 따라가고 싶다.
- 새 코드에도 설명이 빠지지 않게 검사가 있어야 한다.

```mermaid
flowchart LR
  J["자바 Javadoc 첫 문장"] --> B["build_codemap.py"]
  P["package-info.java"] --> B
  X["매퍼 XML 첫 주석"] --> B
  F["화면 파일 첫 주석"] --> B
  B --> I["code-index.md(자동)"]
  B --> K["--check: 설명 누락·목록 불일치면 실패"]
  H["code-map.md(손으로): 기능 약 30개의 경로"]
```

## 3. 수용 기준
- 클래스 267·패키지 63·매퍼 19·화면 파일 58 모두 설명.
- 상태 표시: `[옛 구조]` 101, `[지울 후보]` 35.
- 동작 변경 없음(주석·`package-info.java`만).

## 4. 검증 시나리오
1. `build_codemap.py --check` → 통과.
2. 설명 하나를 지우고 `--check` → 실패.
3. B4 단위 테스트 통과(주석만이지만 컴파일 확인).

## 5. 기능 명세 및 설계
**개선 전** (`FtpFileUploader.java`, 클래스 설명 없음)
```java
import com.ltis.taswiki.framework.exception.FtpException;

public class FtpFileUploader {
```
**개선 후** (커밋 `9a4ac02`)
```java
import com.ltis.taswiki.framework.exception.FtpException;

/**
 * [지울 후보] FTP 업로드 도우미. 쓰는 곳이 없다.
 */
public class FtpFileUploader {
```
- 지울 후보 판정: 클래스 이름이 `src/main`의 다른 자바·XML에 나오지 않음(컨트롤러·`*Impl`·Boot 부품 제외).
- CLAUDE.md "작업 방식"에 새 파일 설명 규칙과 `--check`를 넣었다.

## 6. 성능 목표 및 성공 지표
- 해당 없음(문서). 지표: 설명이 빠진 클래스 0.

## 7. 관련 산출물
- `sdd/01_planning/03_architecture/code-index.md`, `code-map.md`, `sdd/99_toolchain/codemap/README.md`
