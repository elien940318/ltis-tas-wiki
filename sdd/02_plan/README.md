# 작업 목록

> 이 파일은 `sdd/99_toolchain/tasks/build_index.py`가 만든다. 직접 고치지 않는다. 규칙은 `sdd/README.md` "문서 체계".

- 다음 작업 번호: **67**
- 번호는 섹션과 상관없는 sdd 전체 일련번호다. 섹션 폴더 안의 번호 공백은 다른 섹션이 쓴 번호다.
- 작업 기록은 작업이 끝난 시점의 기록이다. "이후 변경"에 번호가 있으면 그 작업이 결과를 바꿨다. 지금 상태는 `01_planning`을 본다.

| 번호 | 섹션 | 작업 | 요구사항 | 상태 | 이후 변경 | 기록 |
|---|---|---|---|---|---|---|
| 00 | 03_architecture | 리팩토링 기준선 (2026-11-22) | R-008 | 기준 문서 | — | [계획](03_architecture/00-refactoring-baseline.md) |
| 01 | 03_architecture | Redis 및 실시간 알림 제거 | R-001 | 완료 | 03 | [계획](03_architecture/01-remove-redis.md) · [구현](../03_build/03_architecture/01-remove-redis.md) · [검증](../04_verify/03_architecture/01-remove-redis.md) |
| 02 | 06_iac | 로컬 MySQL 컨테이너 구성 | R-003 | 완료 | 07, 21, 24 | [계획](06_iac/02-local-mysql-container.md) · [구현](../03_build/06_iac/02-local-mysql-container.md) · [검증](../04_verify/06_iac/02-local-mysql-container.md) |
| 03 | 01_feature | 알림 기능 전체 제거 | R-004 | 완료 | 24 | [계획](01_feature/03-remove-notification.md) · [구현](../03_build/01_feature/03-remove-notification.md) · [검증](../04_verify/01_feature/03-remove-notification.md) |
| 04 | 06_iac | VS Code에서 실행·디버깅 | R-005 | 완료 | 07, 21, 24 | [계획](06_iac/04-vscode-run.md) · [구현](../03_build/06_iac/04-vscode-run.md) · [검증](../04_verify/06_iac/04-vscode-run.md) |
| 05 | 01_feature | 전체공간 보기에서 공간 제목이 나오지 않는 문제 | R-006 | 완료 | — | [계획](01_feature/05-fix-space-list-title.md) · [구현](../03_build/01_feature/05-fix-space-list-title.md) · [검증](../04_verify/01_feature/05-fix-space-list-title.md) |
| 06 | 03_architecture | 리팩토링 로드맵 (개정) | R-010~R-035 | 기준 문서 | — | [계획](03_architecture/06-refactoring-roadmap.md) |
| 07 | 03_architecture | Maven 도입 | R-011 | 완료 | 21, 24, 29, 37, 48 | [계획](03_architecture/07-maven.md) · [구현](../03_build/03_architecture/07-maven.md) · [검증](../04_verify/03_architecture/07-maven.md) |
| 08 | 03_architecture | 패키지 이름 변경 | R-012 | 완료 | — | [계획](03_architecture/08-rename-package.md) · [구현](../03_build/03_architecture/08-rename-package.md) · [검증](../04_verify/03_architecture/08-rename-package.md) |
| 09 | 10_test | 단위 테스트 정리 | R-013 | 완료 | — | [계획](10_test/09-test-cleanup.md) · [구현](../03_build/10_test/09-test-cleanup.md) · [검증](../04_verify/10_test/09-test-cleanup.md) |
| 10 | 09_security | 보안 정리 (로그의 비밀번호, 매퍼 `${}`, 메일 설정 쓰기) | R-024 | 완료 | 11 | [계획](09_security/10-security-cleanup.md) · [구현](../03_build/09_security/10-security-cleanup.md) · [검증](../04_verify/09_security/10-security-cleanup.md) |
| 11 | 01_feature | 메일 기능 전체 제거, 가입 계정 관리자 승인 | R-033 | 완료 | 14, 45 | [계획](01_feature/11-remove-mail.md) · [구현](../03_build/01_feature/11-remove-mail.md) · [검증](../04_verify/01_feature/11-remove-mail.md) |
| 12 | 06_iac | 진행 현황 대시보드와 데이터 생성 도구 | R-037 | 완료 | — | [계획](06_iac/12-progress-dashboard.md) · [구현](../03_build/06_iac/12-progress-dashboard.md) · [검증](../04_verify/06_iac/12-progress-dashboard.md) |
| 13 | 06_iac | 웹 인스톨러 제거, 초기 관리자 자동 생성 | R-023 | 완료 | 24, 27 | [계획](06_iac/13-remove-web-installer.md) · [구현](../03_build/06_iac/13-remove-web-installer.md) · [검증](../04_verify/06_iac/13-remove-web-installer.md) |
| 14 | 01_feature | 승인한 회원을 기본 그룹에 넣기 | R-038 | 완료 | 24, 45 | [계획](01_feature/14-approve-default-group.md) · [구현](../03_build/01_feature/14-approve-default-group.md) · [검증](../04_verify/01_feature/14-approve-default-group.md) |
| 15 | 05_api | DWR 제거, REST API 규칙 | R-022 | 완료 | 16, 22, 23, 40, 41, 42, 43, 45, 46 | [계획](05_api/15-remove-dwr.md) · [구현](../03_build/05_api/15-remove-dwr.md) · [검증](../04_verify/05_api/15-remove-dwr.md) |
| 16 | 09_security | 보안 설정 기본 거부, 거부 시 403 | R-036 | 완료 | 18, 20, 34, 48 | [계획](09_security/16-default-deny.md) · [구현](../03_build/09_security/16-default-deny.md) · [검증](../04_verify/09_security/16-default-deny.md) |
| 17 | 03_architecture | 끝나지 않은 트랜잭션 정리 (위키 저장·회원 정보 수정 등) | R-040 | 완료 | 24, 45 | [계획](03_architecture/17-transaction-leak.md) · [구현](../03_build/03_architecture/17-transaction-leak.md) · [검증](../04_verify/03_architecture/17-transaction-leak.md) |
| 18 | 09_security | 비로그인 조회 차단 (로그인·가입·아이디 찾기만 허용) | R-041 | 완료 | 20, 41 | [계획](09_security/18-guest-read-block.md) · [구현](../03_build/09_security/18-guest-read-block.md) · [검증](../04_verify/09_security/18-guest-read-block.md) |
| 19 | 09_security | XSS 최소 조치 (사용자가 입력한 짧은 문자열의 출력 이스케이프) | R-025 | 완료 | 48 | [계획](09_security/19-xss-minimum.md) · [구현](../03_build/09_security/19-xss-minimum.md) · [검증](../04_verify/09_security/19-xss-minimum.md) |
| 20 | 01_feature | 원격 패치·확장 기능, 업체 서버용 REST, REST 예제 제거 | R-042 | 완료 | — | [계획](01_feature/20-remove-remote-patch.md) · [구현](../03_build/01_feature/20-remove-remote-patch.md) · [검증](../04_verify/01_feature/20-remove-remote-patch.md) |
| 21 | 03_architecture | Java 11 + Spring 5.3 / Security 5.7 (XML 설정 유지, Tomcat 9) | R-015 | 완료 | 22, 24, 37 | [계획](03_architecture/21-spring5-java11.md) · [구현](../03_build/03_architecture/21-spring5-java11.md) · [검증](../04_verify/03_architecture/21-spring5-java11.md) |
| 22 | 09_security | CSRF 보호 | R-026 | 완료 | 24, 34, 45, 47, 48 | [계획](09_security/22-csrf.md) · [구현](../03_build/09_security/22-csrf.md) · [검증](../04_verify/09_security/22-csrf.md) |
| 23 | 09_security | 공간 권한의 서버 검사 | R-043 | 완료 | 24, 27, 29, 34, 35, 36, 38, 39, 45, 47, 48 | [계획](09_security/23-space-permission.md) · [구현](../03_build/09_security/23-space-permission.md) · [검증](../04_verify/09_security/23-space-permission.md) |
| 24 | 03_architecture | Spring Boot 2.7.18 전환 (5단계) | R-015, R-030, R-039, R-020, R-044 | 완료 | 27, 29, 45, 48, 49, 51 | [계획](03_architecture/24-spring-boot.md) · [구현](../03_build/03_architecture/24-spring-boot.md) · [검증](../04_verify/03_architecture/24-spring-boot.md) |
| 25 | 06_iac | 서브에이전트 도입 (조사·리뷰·검증 위임) | R-046 | 완료 | — | [계획](06_iac/25-subagents.md) · [구현](../03_build/06_iac/25-subagents.md) · [검증](../04_verify/06_iac/25-subagents.md) |
| 26 | 03_architecture | sdd 문서 체계 정리 (문서 성격, 번호·섹션 규칙, 이후 변경, 작업 목록) | R-047 | 완료 | — | [계획](03_architecture/26-sdd-doc-rules.md) · [구현](../03_build/03_architecture/26-sdd-doc-rules.md) · [검증](../04_verify/03_architecture/26-sdd-doc-rules.md) |
| 27 | 09_security | 비밀번호 BCrypt 전환과 자체 계정 정리 (6단계) | R-018, R-034 | 완료 | 40, 41, 45 | [계획](09_security/27-bcrypt-account.md) · [구현](../03_build/09_security/27-bcrypt-account.md) · [검증](../04_verify/09_security/27-bcrypt-account.md) |
| 28 | 06_iac | UI 개발용 MCP(Context7·Playwright)와 로컬 Node | R-048 | 완료 | — | [계획](06_iac/28-ui-dev-mcp.md) · [구현](../03_build/06_iac/28-ui-dev-mcp.md) · [검증](../04_verify/06_iac/28-ui-dev-mcp.md) |
| 29 | 03_architecture | React 프런트엔드 기반 (7단계) | R-019 | 완료 | 34, 35, 39, 40, 41, 46, 49 | [계획](03_architecture/29-react-foundation.md) · [구현](../03_build/03_architecture/29-react-foundation.md) · [검증](../04_verify/03_architecture/29-react-foundation.md) |
| 30 | 01_feature | 마크다운 엔진과 문서 API (8단계 1/3) | R-016 | 완료 | 31, 32 | [계획](01_feature/30-markdown-engine.md) · [구현](../03_build/01_feature/30-markdown-engine.md) · [검증](../04_verify/01_feature/30-markdown-engine.md) |
| 31 | 02_screen | React 위키 화면 (8단계 2/3) | R-016, R-019 | 완료 | 32, 35, 38, 43, 47, 58, 59 | [계획](02_screen/31-markdown-wiki-screens.md) · [구현](../03_build/02_screen/31-markdown-wiki-screens.md) · [검증](../04_verify/02_screen/31-markdown-wiki-screens.md) |
| 32 | 02_screen | 마크다운 위키 첨부·템플릿·내보내기·하위 글·리비전 (8단계 3/3) | R-016, R-019 | 완료 | 34, 47, 58, 59 | [계획](02_screen/32-markdown-wiki-extras.md) · [구현](../03_build/02_screen/32-markdown-wiki-extras.md) · [검증](../04_verify/02_screen/32-markdown-wiki-extras.md) |
| 33 | 01_feature | 옛 위키 문서 변환기 (8단계 8-1) | R-017, R-016 | 완료 | 34, 47 | [계획](01_feature/33-glider-converter.md) · [구현](../03_build/01_feature/33-glider-converter.md) · [검증](../04_verify/01_feature/33-glider-converter.md) |
| 34 | 02_screen | 위키 목록 화면 React 전환과 원본 홍보 자료 제거 (9단계 9-1) | R-019, R-049, R-045, R-043 | 완료 | 35, 40, 46, 47, 56, 58 | [계획](02_screen/34-wiki-list-screens.md) · [구현](../03_build/02_screen/34-wiki-list-screens.md) · [검증](../04_verify/02_screen/34-wiki-list-screens.md) |
| 35 | 02_screen | 공간 보기 화면 React 전환 (9단계 9-2, 1/3) | R-019, R-043 | 완료 | 36, 38, 56, 57 | [계획](02_screen/35-space-view-screens.md) · [구현](../03_build/02_screen/35-space-view-screens.md) · [검증](../04_verify/02_screen/35-space-view-screens.md) |
| 36 | 02_screen | 공간 관리 화면 React 전환 (9단계 9-2, 2/3) | R-019, R-043 | 완료 | 40 | [계획](02_screen/36-space-manage-screens.md) · [구현](../03_build/02_screen/36-space-manage-screens.md) · [검증](../04_verify/02_screen/36-space-manage-screens.md) |
| 37 | 03_architecture | commons-io를 commons-fileupload 1.5에 맞춤 (공간 로고 업로드 500) | R-050 | 완료 | — | [계획](03_architecture/37-commons-io-upgrade.md) · [구현](../03_build/03_architecture/37-commons-io-upgrade.md) · [검증](../04_verify/03_architecture/37-commons-io-upgrade.md) |
| 38 | 02_screen | 공간 게시판 React 전환 (9단계 9-2, 3/3) | R-019, R-043 | 완료 | 56, 57 | [계획](02_screen/38-space-board-screens.md) · [구현](../03_build/02_screen/38-space-board-screens.md) · [검증](../04_verify/02_screen/38-space-board-screens.md) |
| 39 | 02_screen | 대시보드 React 전환 (9단계 9-3, 1/3) | R-019, R-043 | 완료 | — | [계획](02_screen/39-dashboard-screen.md) · [구현](../03_build/02_screen/39-dashboard-screen.md) · [검증](../04_verify/02_screen/39-dashboard-screen.md) |
| 40 | 02_screen | 내 정보 화면 React 전환 (9단계 9-3, 2/3) | R-019, R-043, R-034 | 완료 | 48 | [계획](02_screen/40-my-info-screens.md) · [구현](../03_build/02_screen/40-my-info-screens.md) · [검증](../04_verify/02_screen/40-my-info-screens.md) |
| 41 | 02_screen | 로그인·가입 화면 React 전환 (9단계 9-3, 3/3) | R-019, R-041, R-034, R-036 | 완료 | 42, 50, 60 | [계획](02_screen/41-login-join-screens.md) · [구현](../03_build/02_screen/41-login-join-screens.md) · [검증](../04_verify/02_screen/41-login-join-screens.md) |
| 42 | 02_screen | 관리자 기반·콘텐츠 화면 React 전환 (9단계 9-4, 1/3) | R-019, R-043, R-049 | 완료 | 43, 45, 46, 56 | [계획](02_screen/42-admin-content-screens.md) · [구현](../03_build/02_screen/42-admin-content-screens.md) · [검증](../04_verify/02_screen/42-admin-content-screens.md) |
| 43 | 01_feature | 일반 회원의 본인 위키 삭제와 삭제 플래그 | R-051, R-043 | 완료 | 44 | [계획](01_feature/43-author-wiki-delete.md) · [구현](../03_build/01_feature/43-author-wiki-delete.md) · [검증](../04_verify/01_feature/43-author-wiki-delete.md) |
| 44 | 04_data | 위키 삭제 표시를 기존 사용 여부로 되돌리고 지운 회원·시각만 남김 | R-051 | 완료 | — | [계획](04_data/44-wiki-delete-columns.md) · [구현](../03_build/04_data/44-wiki-delete-columns.md) · [검증](../04_verify/04_data/44-wiki-delete-columns.md) |
| 45 | 02_screen | 관리자 회원·그룹 화면 React 전환과 엑셀 일괄 등록 삭제 (9단계 9-4, 2/3) | R-019, R-022, R-043 | 완료 | 46, 56 | [계획](02_screen/45-admin-member-screens.md) · [구현](../03_build/02_screen/45-admin-member-screens.md) · [검증](../04_verify/02_screen/45-admin-member-screens.md) |
| 46 | 02_screen | 관리자 시스템 화면(메뉴·접근 제어) React 전환과 메뉴 기반 React 헤더 (9단계 9-4, 3/3) | R-019, R-022, R-043 | 완료 | 50 | [계획](02_screen/46-admin-system-screens.md) · [구현](../03_build/02_screen/46-admin-system-screens.md) · [검증](../04_verify/02_screen/46-admin-system-screens.md) |
| 47 | 02_screen | 옛 위키 화면·옛 태그 파서 제거와 옛 형식 문서의 React 처리 (9단계 9-5, 1/3) | R-019, R-016, R-017 | 완료 | 52 | [계획](02_screen/47-legacy-wiki-removal.md) · [구현](../03_build/02_screen/47-legacy-wiki-removal.md) · [검증](../04_verify/02_screen/47-legacy-wiki-removal.md) |
| 48 | 02_screen | JSP·SiteMesh·jQuery·태그 라이브러리 제거와 오류 화면 교체 (9단계 9-5, 2/3) | R-019, R-044, R-025, R-036 | 완료 | — | [계획](02_screen/48-jsp-sitemesh-removal.md) · [구현](../03_build/02_screen/48-jsp-sitemesh-removal.md) · [검증](../04_verify/02_screen/48-jsp-sitemesh-removal.md) |
| 49 | 03_architecture | 실행형 WAR 유지와 webapp 의존 정리 (9단계 9-5, 3/3) | R-015, R-019 | 완료 | — | [계획](03_architecture/49-war-webapp-cleanup.md) · [구현](../03_build/03_architecture/49-war-webapp-cleanup.md) · [검증](../04_verify/03_architecture/49-war-webapp-cleanup.md) |
| 50 | 02_screen | 헤더·메뉴·로그인 화면을 옛 JSP 화면 구조로 | R-052 | 완료 | 60 | [계획](02_screen/50-legacy-look-header.md) · [구현](../03_build/02_screen/50-legacy-look-header.md) · [검증](../04_verify/02_screen/50-legacy-look-header.md) |
| 51 | 06_iac | 운영용 Docker 이미지와 시크릿 분리 (10단계) | R-020, R-028 | 완료 | — | [계획](06_iac/51-production-image.md) · [구현](../03_build/06_iac/51-production-image.md) · [검증](../04_verify/06_iac/51-production-image.md) |
| 52 | 04_data | 쓰지 않는 테이블 삭제 (11단계 일부) | R-029 | 완료 | — | [계획](04_data/52-drop-unused-tables.md) · [구현](../03_build/04_data/52-drop-unused-tables.md) · [검증](../04_verify/04_data/52-drop-unused-tables.md) |
| 53 | 03_architecture | 원본 이름(GLiDER)을 metanet으로 바꾸기 | R-032 | 완료 | — | [계획](03_architecture/53-metanet-naming.md) · [구현](../03_build/03_architecture/53-metanet-naming.md) · [검증](../04_verify/03_architecture/53-metanet-naming.md) |
| 54 | 10_test | 대량 시험 데이터 도구 | R-053 | 완료 | — | [계획](10_test/54-bulk-test-data.md) · [구현](../03_build/10_test/54-bulk-test-data.md) · [검증](../04_verify/10_test/54-bulk-test-data.md) |
| 55 | 10_test | 시험 데이터의 다양한 경우 | R-053, R-054 | 완료 | — | [계획](10_test/55-varied-test-cases.md) · [구현](../03_build/10_test/55-varied-test-cases.md) · [검증](../04_verify/10_test/55-varied-test-cases.md) |
| 56 | 02_screen | 목록 화면 페이지 나눔과 한 번에 볼 개수 선택 | R-055 | 완료 | 57 | [계획](02_screen/56-list-paging.md) · [구현](../03_build/02_screen/56-list-paging.md) · [검증](../04_verify/02_screen/56-list-paging.md) |
| 57 | 02_screen | 한 번에 볼 개수: 처음 20건, 마지막으로 고른 값 하나를 모든 목록에 | R-055 | 완료 | — | [계획](02_screen/57-page-size-global.md) · [구현](../03_build/02_screen/57-page-size-global.md) · [검증](../04_verify/02_screen/57-page-size-global.md) |
| 58 | 02_screen | 위키 편집기 보기 방식과 미리보기 높이 | R-056 | 완료 | 63 | [계획](02_screen/58-editor-view-modes.md) · [구현](../03_build/02_screen/58-editor-view-modes.md) · [검증](../04_verify/02_screen/58-editor-view-modes.md) |
| 59 | 02_screen | 다이어그램 크게 보기 | R-057 | 완료 | — | [계획](02_screen/59-diagram-zoom.md) · [구현](../03_build/02_screen/59-diagram-zoom.md) · [검증](../04_verify/02_screen/59-diagram-zoom.md) |
| 60 | 02_screen | 로그인 화면 안내 자리 고정 | R-058 | 완료 | — | [계획](02_screen/60-login-message-slot.md) · [구현](../03_build/02_screen/60-login-message-slot.md) · [검증](../04_verify/02_screen/60-login-message-slot.md) |
| 63 | 02_screen | 분할 보기에서 미리보기가 편집 위치를 따라감 | R-061 | 완료 | — | [계획](02_screen/63-editor-preview-follow.md) · [구현](../03_build/02_screen/63-editor-preview-follow.md) · [검증](../04_verify/02_screen/63-editor-preview-follow.md) |
| 64 | 02_screen | 페르소나 검토의 화면 개선(임시 저장·접기 버튼·태그 자동완성·이미지 크게 보기) | R-062, R-063, R-064, R-065 | 완료 | — | [계획](02_screen/64-persona-screen-fixes.md) · [구현](../03_build/02_screen/64-persona-screen-fixes.md) · [검증](../04_verify/02_screen/64-persona-screen-fixes.md) |
| 65 | 01_feature | 위키 이동(부모 변경·공간 이동, 하위 글과 딸린 데이터 함께) | R-066 | 완료 | 66 | [계획](01_feature/65-wiki-move.md) · [구현](../03_build/01_feature/65-wiki-move.md) · [검증](../04_verify/01_feature/65-wiki-move.md) |
| 66 | 01_feature | 위키 이동 권한: 등급 3·8 그룹 관리자는 관리하는 그룹 공간의 문서도 | R-067 | 완료 | — | [계획](01_feature/66-wiki-move-group-manager.md) · [구현](../03_build/01_feature/66-wiki-move-group-manager.md) · [검증](../04_verify/01_feature/66-wiki-move-group-manager.md) |
