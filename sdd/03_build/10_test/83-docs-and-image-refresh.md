# 83. 문서 최신화와 운영 이미지 다시 만들기 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-084 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/10_test/83-docs-and-image-refresh.md` |
| 검증 | `04_verify/10_test/83-docs-and-image-refresh.md` |
| 날짜 | 2026-12-10 |

## 바꾼 것
- 기준선
  - `CLAUDE.md`: 단위 테스트 기준선을 82 값(자바 179건·화면 165건, 실패 0)으로.
  - `sdd/04_verify/10_test/README.md`: B4 판정 기준을 같은 값으로, 이력에 82·81을 더함.
- 개발자 위키 원본(`sdd/99_toolchain/testdata/devwiki/`)
  - 새 보고서 3건(7개 항목 양식): `r081-wiki-tree-collapse.md`(s12), `r082-template-edit.md`(s12), `r083-group-manager-members.md`(s13). 보고서는 72건에서 75건이 됐다.
  - 단계 보고서 `stages/12-ux-editor.md`(R-081·R-082: 요구사항 줄, 기간, Mermaid 노드, 핵심 표, 시나리오 6·7), `stages/13-move-permission.md`(R-083: 요구사항 줄, 기간, Mermaid 노드, 핵심 표, 사용자 이야기, 시나리오 5).
- 도구(`sdd/99_toolchain/testdata/`)
  - `organized.js`: 단계·보고서 파일 읽기와 하위 목록 표 만들기를 공통 함수(`readDoc`·`tagsOf`·`stageFiles`·`reportFiles`·`childTable`·`guideTable`)로 빼고 `PHASE=dev`가 이를 쓰게 했다. 새 `PHASE=sync`(`syncPhase`)는 이미 있는 개발자 위키에서 제목이 없는 보고서만 그 단계 아래 하위 글로 쓰고, 단계 보고서(원본 본문 포함)와 안내 문서의 하위 목록을 지금 트리로 다시 채운다. 내용이 같은 문서는 건너뛰고, 고칠 때는 현재 리비전으로 PUT한다. 캡처·실행 계획 표지(`{{shot:}}`·`{{plan:}}`)와 없는 단계는 실패로 센다.
  - `organized-data.js`: 개발자 안내에 4단계(`PHASE=sync`)와 템플릿 수정 안내.
  - `run.sh`: `MODE=organized PHASE=sync`이면 node 컨테이너 하나로 `syncPhase`만 돌리고 끝낸다.
  - `README.md`: `PHASE=sync` 사용법, 보고서 수 75건.
- 앞 작업 헤더: `02_plan`·`03_build/10_test/79-refactoring-history-wiki.md`에 `이후 변경`(83) 행.
- 개발 DB: `PHASE=sync`로 반영. 새 문서 1463·1464·1465, 고친 문서 1388·1389·1375. 기존 문서 번호는 그대로다.
- 스모크 도구 `sdd/99_toolchain/prod/smoke.sh`: Flyway 최신 버전의 기대값을 고정값(V13, R-077의 V14 뒤로 낡음)에서 마이그레이션 폴더의 마지막 V로 바꿨다.
- 운영 이미지: `bash docker/prod/build.sh`로 다시 만들고 `docker image prune -f`로 이름이 떨어진 옛 이미지만 지웠다. 레지스트리에는 올리지 않았다(사용자 결정 "로컬 빌드만").

## 앱 코드
- 바꾸지 않았다.
