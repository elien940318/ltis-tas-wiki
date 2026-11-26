# 원본 DB 참고 파일 (옛 GliderWiki)

원본 코드베이스가 `src/main/webapp/WEB-INF/databases`에 두던 파일이다. 앱은 이 파일을 쓰지 않는다. 2026-11-26 49에서 webapp 폴더를 정리하며 참고용으로 옮겼다(사용자 결정).

- **스키마의 기준은 Flyway**(`src/main/resources/db/migration`, 규칙은 `../schema-management.md`)다. 아래 파일은 원본 시점의 구조라 지금 스키마와 다르다(V1 이후의 컬럼·테이블 변경이 없다).
- `erd/*.erm`: ERMaster(Eclipse 플러그인) ERD. 영역별 5개(COMMON·INFRA·SPACE·USER·WIKI).
- `reference/mysql_info.sql`: DB 만들기·테이블 목록 조회 같은 원본 메모.
- `reference/wiki_database_add_user_grant.sql`: 원본의 DB 계정 만들기 예시. 계정·비밀번호(`glider`)는 예시이고 이 앱의 설정이 아니다. **운영 DB에 그대로 쓰지 않는다**(모든 권한·약한 비밀번호).
- `reference/WIKI_정렬쿼리.sql`: 원본의 위키 정렬 쿼리 메모.
