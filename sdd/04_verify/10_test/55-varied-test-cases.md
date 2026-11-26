# 55. 시험 데이터의 다양한 경우 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-053, R-054 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/10_test/55-varied-test-cases.md` |
| 구현 | `03_build/10_test/55-varied-test-cases.md` |
| 환경 | 로컬(Windows 11, Docker, MySQL 5.7 `utf8`, 개발 DB V13, Playwright 1.49.1 Chromium). **배포하지 않음** |
| 날짜 | 2026-11-27 |

## DB
- 실행 전 개발 DB를 백업했다(`backup55pre.sql`, 54의 시험 데이터 포함). 다양한 경우는 개발 DB에 남겨 두었다.

## 결과
| 확인 | 결과 |
|---|---|
| `run.sh MODE=cases` | `합계 … 게시글 2, 댓글 2, 다양한 경우 20(첨부 17), 실패 4`. 실패 4건은 이모지가 든 위키 2·게시글 1·댓글 1. 앱 로그 `Incorrect string value: '\xF0\x9F\x98\x80…' for column 'WE_WIKI_TITLE'`(`WE_WIKI_TEXT`·`WE_BBS_TITLE`도). DB `utf8`·`utf8_general_ci` → **R-054로 등록** |
| Mermaid(브라우저, 예시 수정 뒤) | ✅ 724 그림 3·오류 0, 725 그림 3·오류 0, 726 그림 4·오류 0, 727 그림 4·오류 0, 728 그림 3·오류 0, 730 그림 30·오류 0. 729(틀린 문법 섞임)는 그림 2·오류 안내 2(의도) |
| 이미지·보안(브라우저) | ✅ 739 이미지 `ok×8, broken×1`(없는 그림은 의도). 737(HTML·스크립트) script·iframe 요소 0, 대화상자(alert) 0, 페이지 오류 0 |
| 긴 문서 | ✅ 731 본문 글자 192,655자가 그려짐(약 4초 안에 열림) |
| 첨부 응답 머리글 | ✅ 이미지 7개는 `inline` + `image/*`. 나머지 8개(txt·pdf·zip·html·xml·js·긴 이름 txt·9MB zip)는 `attachment` + `application/octet-stream`. 50자를 넘는 이름은 잘려 저장됨 |
