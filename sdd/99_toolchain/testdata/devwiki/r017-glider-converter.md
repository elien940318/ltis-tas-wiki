<!--
title: [개선 보고서] R-017 옛 위키 문서를 마크다운으로 바꾸는 변환기
tags: 개선보고서, R-017, 8단계, 변환기, DB
by: admin
stage: s08
req: R-017
summary: 앱과 분리된 실행 jar(converter/)로 사내 DB의 GLIDER 문서를 report → convert, 원문은 WE_GLIDER_BACKUP에 남김
-->
# [개선 보고서] R-017 옛 위키 문서를 마크다운으로 바꾸는 변환기

| 항목 | 내용 |
|---|---|
| 요구사항 | R-017 (2026-11-25, 요청 3 + "다른 환경의 문서도 변환할 수 있어야") |
| 단계 | 8-1 |
| 커밋 | `93a2d35` |
| 작업 기록 | `sdd/*/01_feature/33-glider-converter.md`, 사용법 `converter/README.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
사내에는 옛 태그로 쓴 문서가 있다. 새 서비스로 옮길 때 마크다운으로 바꿔야 한다.
### 원인
- 앱 안에서 변환하면 앱이 옛 파서를 계속 들고 있어야 한다.
- 다른 환경(사내 DB)에서도 돌릴 수 있어야 해서 앱과 분리된 도구로 만들었다.

## 2. 사용자 스토리 및 상세 요구사항
- 운영자로서, 먼저 시험 실행으로 무엇이 바뀌고 무엇을 무시하는지 보고, 그다음 변환하고, 문제가 있으면 되돌리고 싶다.
- 다시 실행해도 안전해야 한다(형식이 `GLIDER`인 행만).

```mermaid
flowchart LR
  A["새 서비스를 사내 DB에 연결해 기동(V2~V5)"] --> R["converter report"] --> C["converter convert"] --> X["앱에서 확인"]
  C -->|"원문·옛 HTML"| B[("WE_GLIDER_BACKUP")]
  X -.문제.-> RS["converter restore"]
```

## 3. 수용 기준
- `GLIDER` 행만 바꾸고 원문을 백업한다. 파생 데이터·첨부 주소·리비전 번호는 바꾸지 않는다.
- 앱의 `MarkdownRenderer`·`MarkdownHtmlPolicy` 소스를 함께 컴파일한다(같은 결과). 이 파일들은 다른 앱 클래스에 의존하지 않는다.

## 4. 검증 시나리오
1. `bash sdd/99_toolchain/converter/run.sh build` → 단위 테스트 13건 통과.
2. 시험 DB에 `report` → 보고서 → `convert` → 앱에서 문서 확인 → `restore` → 원래대로(F20, `check.sh`).

## 5. 기능 명세 및 설계
**개선 전 → 후** (변환 규칙 예, `GliderToMarkdownTest`)
```text
[@:http://x.com/a_b|사이트] [@:https://y.com] [!|/resource/real/1/20261124/a.png|그림][!s|100|50][!]
→ [사이트](http://x.com/a_b) <https://y.com> ![그림](/resource/real/1/20261124/a.png)
   (이미지 크기 [!s|100|50]은 대응 없음 → 무시 1건으로 보고)

**굵은 //기울임//**  →  **굵은 *기울임***
```
- 순서: 줄바꿈 정리 → `[syntax]`(코드)·`[%]`(그래프 → Mermaid `pie`·`xychart`)를 자리 표시로 빼기 → 대응 없는 서식(색·배경·글꼴·크기·정렬)의 태그만 지우기 → 나머지 변환.
- 개발 DB의 옛 문서는 시험용이라 변환하지 않고 지웠다(2026-11-25 사용자 결정). 변환기는 사내 구축 때 실제 데이터에 쓴다.

## 6. 성능 목표 및 성공 지표
- 한 번에 한 행씩 트랜잭션. 사내 데이터 규모(수천 건)에서 분 단위 목표. 개발 DB에서는 시험 데이터로만 확인했다.

## 7. 관련 산출물
- `converter/README.md`, `CLAUDE.md` 변환기 규칙(V5보다 앞의 백업을 V5 뒤에 되돌리지 않음), `sdd/99_toolchain/converter/`
