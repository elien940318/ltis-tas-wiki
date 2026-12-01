# C5 데이터 규약

스키마·쿼리·데이터 저장 규칙이다. 컨텍스트 팩 항목 C5(R-060), 색인은 `sdd/01_planning/00_context/README.md`. 스키마 관리의 원문은 `sdd/01_planning/04_data/schema-management.md`, 옛 DB 구조는 `sdd/01_planning/04_data/legacy-db/`.

- **C5-01** **결과를 HashMap으로 받는 MyBatis 쿼리는 파생 테이블 컬럼에 별칭을 붙인다**(`a.col AS col`). MySQL 5.7의 `derived_merge` 때문에 키가 대문자가 되어 응답의 값이 비어 보인다(옛 JSP에서 겪음).
- **C5-02** **마크다운 위키 데이터(R-016).** 마크다운 원문(`WE_WIKI_TEXT`)은 서버가 고치지 않고 저장한다(원문 보존). **문서 형식 컬럼 `WE_WIKI_FORMAT`과 지운 회원·시각 `WE_DEL_USER`·`WE_DEL_DATE`(V7, R-051. 삭제 자체는 원래의 `WE_USE_YN='N'` + 보호 코드 9)는 자체 ORM 엔티티(`WeWiki`)에 넣지 않는다**(ORM이 모든 컬럼을 INSERT·UPDATE해 옛 경로가 덮어씀). `MarkdownWiki.xml`에서만 다룬다(템플릿 형식 `WE_TEMPLATE_FORMAT`도 같다, V4. 읽기만 하는 목록 쿼리 `WikiList.xml`은 예외, 2026-11-25 34). 화면에 넣는 HTML과 첨부 주소는 C6-08.
- **C5-03** **스키마는 Flyway로만 바꾼다(R-039).** 마이그레이션은 `src/main/resources/db/migration`에 있고 앱이 기동할 때 적용한다. 바꿀 때는 새 `V<N>__*.sql`을 추가하고 이미 커밋한 V 파일은 고치지 않는다. 규칙은 `sdd/01_planning/04_data/schema-management.md`.
