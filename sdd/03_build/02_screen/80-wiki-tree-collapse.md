# 80. 공간 위키 목록의 하위 문서 접기 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-081 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/80-wiki-tree-collapse.md` |
| 검증 기록 | `04_verify/02_screen/80-wiki-tree-collapse.md` |
| 작성일 | 2026-12-10 |

## 결과 요약
| 파일 | 내용 |
|---|---|
| `frontend/src/pages/SpaceMainPage.tsx` | `TreeItem`에 펼침 상태(`useState(false)`). 하위 문서가 있으면 제목 앞 `ActionIcon`(▸/▾, 이름 "{제목} 하위 문서 펼치기/접기", `aria-expanded`, 펼쳤을 때 `aria-controls`)과 제목 뒤 "하위 N건"(바로 아래 단계 개수). 하위 목록 `ul`은 펼쳤을 때만 그린다(이름 "{제목} 하위 문서"). 하위가 없는 항목은 단추 자리만큼 빈 칸(22px)으로 제목 줄을 맞춘다. 파일 머리 주석에 80 한 줄 |
| `frontend/src/pages/SpacePages.test.tsx` | 메인 사례에 처음엔 하위·손자 링크가 없음, "하위 1건", 하위가 없는 문서엔 단추 없음, 펼치면 바로 아래 단계만, 손자는 그 아래 단추로, 접으면 다시 사라짐을 추가 |
| 기획 문서 | 용어집 "위키 트리"(고른 개수 단위·하위 접힘), `runtime-architecture.md` 화면 표의 공간 메인 행 |
| 35 기록 | 02_plan·03_build 헤더 `이후 변경`에 80 |

- API(`/api/spaces/{idx}/wiki-tree`)·서비스·DB는 바꾸지 않았다. 서버는 전처럼 맨 위 문서마다 하위 전체를 내려 주고 화면이 보여 줄지만 정한다.
- 펼친 상태는 저장하지 않는다(페이지를 옮기거나 다시 열면 접힘, 사용자에게 설명한 대로).
- 새 파일·클래스가 없어 코드 목록(`code-index.md`)은 바뀌지 않는다. 기능의 화면~DB 경로도 같아 기능 지도는 그대로다.
