<!--
title: [개선 보고서] R-053 대량 시험 데이터 도구
tags: 개선보고서, R-053, 시험데이터, 도구
by: admin
stage: s14
req: R-053
summary: 화면과 같은 API로 공간 20·위키 700·게시글 300·댓글 200과 다양한 경우(Mermaid·경계값·첨부)를 만드는 도구. 이모지 저장 결함(R-054)을 찾음
-->
# [개선 보고서] R-053 대량 시험 데이터 도구

| 항목 | 내용 |
|---|---|
| 요구사항 | R-053 (2026-11-27) |
| 단계 | (로드맵 밖) 유지보수·시험 데이터 |
| 커밋 | `e9126a2`, `aa772d3` |
| 작업 기록 | `sdd/*/10_test/54-bulk-test-data.md`, `55-varied-test-cases.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
목록 페이지·검색·권한 목록 쿼리를 시험하려면 문서가 많아야 하는데 개발 DB에는 손으로 만든 몇 건뿐이었다.
### 원인
- DB에 직접 넣으면 파생 데이터(태그·요약·리비전·권한 행)가 화면에서 만든 것과 달라진다.

## 2. 사용자 스토리 및 상세 요구사항
- 개발자로서, 명령 하나로 실제 화면이 만드는 것과 같은 데이터를 많이 만들고 싶다.
- 공간마다 약 50개(위키 35·게시글 15), 하위 글, 댓글, 글쓴이 여럿.

```mermaid
sequenceDiagram
  participant M as make.js(Playwright 이미지의 Node)
  participant A as 앱(/user/login, /api)
  M->>A: 로그인 폼 + CSRF(쿠키 직접 관리)
  M->>A: POST /api/spaces
  M->>A: POST /api/spaces/{s}/wikis (parentIdx로 하위 글)
  M->>A: POST /api/uploads (multipart, 첨부)
  M->>A: POST /api/spaces/{s}/posts, /api/wikis/{w}/comments
```

## 3. 수용 기준
- 공간 20·위키 700(하위 글 200)·게시글 300·댓글 200.
- 다양한 경우: Mermaid 17종(틀린 문법 섞임), 본문 약 198,000자, 표 300행, 코드 2,000줄, 제목 200자, 태그 20개, 첨부 15개(PNG·GIF·BMP·PDF·ZIP).

## 4. 검증 시나리오
1. 실행 전 DB 백업 → 공간 1개로 작게 실행해 확인 → 되돌리고 전체 실행.
2. `MODE=cases` → 위키 20개 중 18개 성공. 실패 2건(+게시글·댓글 각 1건)은 이모지 → 500.

## 5. 기능 명세 및 설계
- `sdd/99_toolchain/testdata/make.js`(실행), `files.js`(PNG·PDF·ZIP을 코드로 생성, 외부 파일 없음), `cases.js`(경우 모음), `run.sh`(compose 네트워크에서 실행, `이름=값` 인자).
- 찾은 결함: 이모지(4바이트)가 든 제목·본문 저장이 `Incorrect string value`로 500 → R-054 등록. DB 문자셋 `utf8` 문제라 사용자 결정으로 지원하지 않기로(폐기, 알려진 제약에 기록).

## 6. 성능 목표 및 성공 지표
- 이 데이터로 목록 쿼리의 실행 계획을 보게 됨(R-045·R-068 보고서의 측정).

## 7. 관련 산출물
- `sdd/99_toolchain/testdata/README.md`, 알려진 제약 `08_nonfunctional/known-issues.md`
