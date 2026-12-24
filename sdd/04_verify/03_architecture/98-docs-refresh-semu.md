# 98. 문서·사용 방법 최신화 (R-093~R-097 반영) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-098 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/98-docs-refresh-semu.md` |
| 구현 | `03_build/03_architecture/98-docs-refresh-semu.md` |
| 환경 | 로컬(Windows 11, Git Bash, Docker `python:3-alpine`). **배포하지 않음** |
| 날짜 | 2026-12-24 |

## 회귀 범위
- 문서만 바뀌어 빌드·단위 테스트·기동은 해당 없음(코드·설정 변경 없음. 마지막 B4는 97: 자바 195·화면 173 실패 0).

## 작업 목록·코드 목록
```
작업 97개, 다음 번호 99
OK
클래스 311, 매퍼 48, 화면 61, 문제 0
OK
```

## 링크·경로
- README의 상대 링크 대상이 모두 있다(없는 것 0개).
- 고친 `01_planning` 문서 4개(관리자 안내·권한 표·운영 절차·알려진 제약)에 적은 sdd 문서 경로가 모두 있다(없는 것 0개).
- 운영 절차의 장 번호가 바뀌어(정기 점검 8장 → 9장) 다른 문서의 참조를 찾았다. 번호로 가리킨 곳은 없다(`dependencies.md`는 "정기 점검"이라는 이름으로 가리킨다).

## 줄바꿈
- CRLF 파일 `README.md`·`runtime-architecture.md`는 CRLF를 유지했고 diff에는 고친 줄만 나온다(README 9줄 추가·6줄 삭제, runtime-architecture 4줄 추가·3줄 삭제).

## 저장소에 넣지 않은 것
- 사내 주소·사내 메뉴 데이터는 넣지 않았다(예시 메뉴는 지어낸 이름, 명령은 `<사내 DB 주소>` 같은 자리 표시).
