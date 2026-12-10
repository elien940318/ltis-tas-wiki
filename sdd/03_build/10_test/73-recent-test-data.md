# 73. 최근 개선 시험 문서(시험 데이터 `MODE=recent`) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-074 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/10_test/73-recent-test-data.md` |
| 검증 기록 | `04_verify/10_test/73-recent-test-data.md` |
| 작성일 | 2026-12-09 |
| 이후 변경 | 78-organized-test-data(R-079: 개발 DB의 `[시험] 최근 개선` 공간을 지우고 `MODE=organized`로 다시 만듦. 문서 일부는 `기능 시험` 공간으로 옮겨 씀, `recent.js`가 `parts`를 내보냄) |

## 결과 요약
| 파일 | 내용 |
|---|---|
| `sdd/99_toolchain/testdata/recent.js`(새) | 최근 개선 시험 묶음. tester1 등급 3, 시험 그룹(관리자 tester1, 회원 user·tester1), 공간 4개, 문서 58개, 댓글·리비전·즐겨찾기 |
| `sdd/99_toolchain/testdata/make.js` | `MODE=recent`면 `recent.js`만 부르고 합계를 낸다 |
| `sdd/99_toolchain/testdata/README.md` | "최근 개선 시험 묶음" 절(실행, 공간·문서 표) |

## 만드는 문서
- 공간 A(모두 보기·수정): 맨 위 `00 최근 개선 시험 안내`(기능·요구사항 표와 문서 링크 모음)
  - 묶음 "코드 강조(R-070)" 아래: 언어 11종(java·sql·xml·html·javascript·typescript·json·yaml·bash·properties·python), 별칭(js·ts·yml·sh·shell·console·py·대문자), diff, 강조 안 되는 경우(go·kotlin·언어 없음·빈 블록·들여쓰기 코드), 섞기(목록·인용·표 안, 긴 줄, 꺾쇠)
  - 묶음 "다크 모드(R-071)" 아래: 본문 요소 모음(알림 5종·표·코드·diff·Mermaid·투명 PNG·접기·각주), 인쇄·HTML 저장
  - 묶음 "표 붙여 넣기(R-069)" 아래: 엑셀 형식 탭 원본(파이프·따옴표 줄바꿈·빈 칸), 화면 표(HTML) 원본, 코드 블록 안 붙여 넣기
  - 묶음 "SR 변경 내역" 아래 12개: SR 표·diff·언어별 코드·접기 테스트 로그, 태그 `SR`·`SR-2026`·`Release`/`release`(대소문자 다른 옛 데이터 상황)
  - 이미지 크게 보기(2400×1600·세로·가로·작은·링크 그림·표 안), 접기 블록(로그 40줄·open·표·중첩·다이어그램), 태그 자동완성, 임시 저장 방법
  - 이동 시험 트리: 부모 A(user) → A-1(첨부 2·댓글 2·리비전 3·즐겨찾기 2)·A-2 → 손자 글 3(작성자 섞음), 부모 B(admin) → B-1, 혼자 있는 문서(user), 남의 문서(admin)
- 공간 B(모두 수정): 부모 C → C-1(다른 공간으로 옮기기)
- 공간 C(admin만 수정): 안내 1(옮길 공간 권한이 없으면 실패)
- 공간 D(시험 그룹 공개): user 문서 + 하위 글(tester1이 옮길 수 있음), tester1 문서, 시험 방법 표(R-067·R-068)
- 글쓴이는 admin·user·tester1을 돌아가며 쓴다. 이미 `[시험] 최근 개선` 공간이 있으면 멈춘다(`FORCE=1`).

## 함께 한 일
- 문서 최신화: 로드맵 진행 현황에 "(로드맵 밖) 운영 준비·사용성 개선" 행, 페르소나 검토에 A2·D6·O7·D3 반영 표시와 변경 이력, 다음 번호 안내를 대장·작업 목록으로.
- 앱을 최신 커밋으로 다시 빌드·기동(`docker compose restart app`).
- Docker 정리: 쓰지 않는 익명 볼륨 22개(모두 0B)와 빌드 캐시 1.5GB를 지웠다. 이미지 6개는 남겼다(앱·MySQL 사용 중, playwright·python·maven·tomcat은 시험·문서·운영 빌드 도구가 씀).
