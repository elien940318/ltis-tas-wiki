# 34. 위키 목록 화면 React 전환과 원본 홍보 자료 제거 (9단계 9-1) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-049, R-045, R-043 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 9단계 9-1 (`06-refactoring-roadmap.md` 4장, 진행 현황) |
| 상태 | 완료 (2026-11-25) |
| 선행 작업 | `32-markdown-wiki-extras`(마크다운 템플릿 API), `31-markdown-wiki-screens`(React 위키 화면), `29-react-foundation`(React 기반) |
| 작성일 | 2026-11-25 |
| 구현 기록 | `03_build/02_screen/34-wiki-list-screens.md` |
| 검증 기록 | `04_verify/02_screen/34-wiki-list-screens.md` |
| 이후 변경 | `35-space-view-screens`(목록 화면의 공간 이름 링크를 React 공간 메인으로, 권한 행렬 목록 실측의 옛 공간 목록 행을 새 API로), `40-my-info-screens`(활동 내역 `/user/action`을 내 위키로 이동), `46-admin-system-screens`(헤더 메뉴를 메뉴 데이터로, V9로 기본 메뉴를 React 주소로), `47-legacy-wiki-removal`(즐겨찾기 위키 링크를 React로, 옛 위키 화면 삭제), `56-list-paging`(내 위키·검색·키워드·템플릿 목록을 화면에서 20건씩 나누고 개수 선택), `58-editor-view-modes`(새 템플릿 미리보기 높이 고정), `81-template-edit`(템플릿 수정 화면 `/app/templates/:idx/edit`, 목록·보기의 수정 단추, 새 템플릿 화면을 수정과 같이 씀) |

## 사용자 결정 (2026-11-25, 9단계 시작 때)
- 9단계는 하위 작업으로 나눈다: **9-1 위키 나머지**(이 작업) → 9-2 공간 → 9-3 사용자 → 9-4 관리자 → 9-5 JSP·SiteMesh·jQuery·옛 태그 파서 제거와 실행형 JAR. 이번에는 9-1만
- 옛 태그 문서: 9-5에서 옛 파서를 지우므로 **사내 구축 때 변환기 실행을 필수 절차로** 한다
- **원본 홍보 자료는 모두 삭제**, 원본 저작권 줄도 **모두 삭제**. 나머지 원본 기능은 하위 작업마다 확인
- 시험용 주소 6개 삭제: `/calendar`, `/upload`, `/sysinfo`, `/list`, `/syntax`, `/wiki/list/{공간}`
- 옛 템플릿 화면은 **React 화면으로 대체**(옛 주소는 이동)
- 위키 검색은 **제목+본문**

## 범위
### A. 새 API (`/api/**`, camelCase 전용 VO, 회원 번호는 세션)
여러 공간을 가로지르는 목록이라 쿼리마다 `SpaceManage.viewableSpace` 조각을 넣는다(R-043). 새 매퍼 `WikiList.xml`, DAO `WikiListDao`, 컨트롤러 `WikiListApiController`.
- `GET /api/me/wikis`: 내가 만든 사용 중인 위키(옛 `/wiki/mywiki`). 옛 쿼리(`MemberManage.getMyWikiLogAction`)는 공간 권한을 보지 않아 **권한을 잃은 비공개 공간의 내 글 제목·공간 이름이 보였다**(즐겨찾기와 같은 문제, 29). 항목: `wikiIdx, spaceIdx, spaceName, title, format, revision, viewCount, agreeCount, createdAt`
- `GET /api/search/wikis?q=`: 제목 또는 본문에 검색어가 있는 사용 중인 위키, 최대 200건(`truncated`로 더 있는지). 검색어는 앞뒤 공백을 빼고 1~100자(아니면 400). LIKE 특수 문자(`%`, `_`, `\`)는 이스케이프한다(옛 검색은 그대로 넣어 `%`가 모두 맞음). 항목: `wikiIdx, spaceIdx, spaceName, title, format, authorNick, viewCount, updatedAt`
- `GET /api/tags`: 키워드 목록(태그·문서 수, 많은 순 100개). **지금 리비전의 태그**(`we_wiki_tag.we_wiki_revision = we_wiki.we_wiki_revision`, `we_use_yn='Y'`), 사용 중인 위키, 볼 수 있는 공간만 센다. 옛 화면은 최근 한 달·모든 리비전 행을 세고 공간 권한을 보지 않았다(R-045 상세)
- `GET /api/tags/wikis?tag=`: 그 태그가 지금 리비전에 붙은 위키(검색과 같은 항목). 태그는 경로가 아니라 쿼리 값으로 받는다(`/`·`.`이 들어간 태그)
- 템플릿 목록 API(`GET /api/markdown/templates`)에 `createdAt` 추가

### B. React 화면 (`frontend/`)
- `/app/my/wikis` 내 위키 목록(공간별로 묶음), `/app/search?q=` 검색 결과(공간별), `/app/tags`·`/app/tags?tag=` 키워드 목록과 그 태그의 위키
- `/app/templates` 목록(작성자·날짜·지우기), `/app/templates/:templateIdx` 보기(서버 렌더링 미리보기 API로 그린 html, `MarkdownView`), `/app/templates/new` 작성(이름 + CodeMirror 편집기 + 미리보기, 편집기 때문에 지연 로딩)
- 위키 링크: 마크다운 문서는 화면 안 이동(`/app/wikis/{번호}`), 옛 형식은 `/wiki/{번호}`(JSP). 공간 링크는 아직 JSP(`/space/main/{번호}`, 9-2)
- 공통 레이아웃: 검색창(제출하면 `/app/search?q=`), 메뉴에 내 위키·키워드·템플릿 추가

### C. 옛 주소 이동 (메뉴 `we_menu`와 JSP 링크가 옛 주소를 쓴다)
| 옛 주소 | 새 주소 |
|---|---|
| `GET /wiki/mywiki` | `/app/my/wikis` |
| `GET /search?qry=X` (JSP 헤더 검색창) | `/app/search?q=X` (UTF-8 퍼센트 인코딩) |
| `GET /space/tag`, `/space/tag/{태그}` | `/app/tags`, `/app/tags?tag=태그` |
| `GET /template`, `/template/list`, `/template/view/{번호}` | `/app/templates/new`, `/app/templates`, `/app/templates/{번호}` |

옛 JSP(`wiki/mywiki.jsp`, `searchWiki.jsp`, `tag/Tag.jsp`, `wiki/template/list.jsp`·`view.jsp`·`tempform.jsp`)와 컨트롤러의 화면 메서드는 지운다. **옛 템플릿 저장·삭제·불러오기(`POST /template/new/save`, `POST /template/delete/{번호}`, `GET /template/call/{번호}`)는 9-5까지 남긴다**: 옛 편집기가 불러오기를 쓰고, 변환기 검증(F20 `converter/check.sh`)과 권한 행렬이 저장·삭제로 옛 템플릿 표본을 만든다.

### D. 시험용 주소 삭제 (R-049)
- `CommonController`의 `/list`, `/sysinfo`, `/upload`, `/syntax`, `/calendar`와 JSP `list.jsp`·`sysinfo.jsp`·`temp/syntax.jsp`(`/sysinfo`·`/list`는 관리자 전용이었다. 보안 설정의 그 규칙도 지운다)
- `WikiController.list`(`/wiki/list/{공간}`)와 `wiki/list.jsp`
- 지운 주소는 404(기본 거부라 비로그인은 로그인 화면)

### E. 원본 홍보 자료 삭제 (R-049)
- 하단(`default_footer.jsp`): GLiDER Wiki 소개·사용메뉴얼(외부 링크)·라이센스 정책·기술지원 및 교육, 저작권 줄, 팝업 플러그인 스크립트. "홈으로"는 남김
- 비로그인 헤더(`guest_header.jsp`)의 같은 메뉴, 비로그인 하단(`guest_footer.jsp`)·관리자 하단(`adminFooter.jsp`)의 저작권 줄과 주석 처리된 홍보 메뉴
- 첫 화면(`index.jsp`)의 About GLiDER Wiki 상자(외부 링크 5개)와 팝업 함수, 헤더(`default_header.jsp`)의 팝업 스크립트·이벤트
- 팝업 플러그인 `jquery-about-glider.js`·`jquery-glider-license.js`·`jquery-glider-support.js` 삭제
- 화면 제목·로고의 원본 이름(`GLiDERWiki`, `::Enterprise OpenSource Wiki – GLiDER™`, 관리자 `GLiDERWiki™ Admin mode`·`Web Installer`) → TAS Wiki
- Flyway `V6__remove_promo_menus.sql`: 쓰이지 않는 시스템 메뉴(종류 `S`) 중 홍보 메뉴 7개(`Wiki란`, `GLiDER소개`, `라이센스정책`, `다운로드`, `Wiki 100% 활용하기`, `Wiki 버전정보`, `후원하기`)를 지운다. `둘러보기`(`/dashboard`)는 남긴다. 이름과 종류로 지워 사내 DB(원본과 같은 기본 데이터)에서도 같다
- 소스 파일의 라이선스 헤더, `LICENSE`, Java 패키지·클래스 이름(R-032), JS 객체 이름 `GliderWiki`는 그대로

### F. 도구·문서
- `99_toolchain/permission`: `lists.sh`의 옛 목록 경로를 새 API로(`/api/me/wikis`, `/api/search/wikis`, `/api/tags`, `/api/tags/wikis`), `read.sh`의 `/wiki/list/2` 행 삭제(새 API는 읽기만이라 `write.sh`는 그대로, 권한은 `lists.sh`로 본다)
- `99_toolchain/browser`: 새 단계 `lists`(헤더 검색창 → 검색 결과, 내 위키, 키워드, 템플릿 작성·보기·지우기, 옛 주소 이동, 하단 홍보 링크 없음). `main` 단계의 옛 템플릿 화면 시나리오와 `/wiki/list/1` 이동은 뺀다
- `99_toolchain/markdown/api.sh`: 옛 템플릿 목록 화면 확인 → 이동 확인으로
- 문서: `runtime-architecture.md`(React 화면 목록, 지운 주소, 구축 때 변환기 필수), `api-conventions.md`(새 API), `schema-management.md`(V6), `regression_verification.md`(F21 추가, F6에서 `/upload` 제외), `converter/README`(구축 때 필수), 대장·로드맵

## 제외
- 공간 메인·공간 목록·게시판(9-2), 대시보드·내 정보(9-3, 대시보드의 태그 구름 링크는 이동으로 동작), 관리자(9-4)
- 옛 형식 문서의 보기·편집기·태그 파서·옛 템플릿 저장 경로(9-5)
- 헤더 메뉴 "위키마크업활용"(옛 태그 도움말, 옛 편집기와 함께 9-5)

## 가정
- 키워드는 마크다운 저장(30)이 지금 리비전 태그를 `Y`로 넣는다. 옛 저장 경로의 `N` 행(R-045)은 지금 리비전 기준으로 세면 빠지는데, 옛 저장 경로는 9-5에서 사라지고 변환기는 태그 행을 바꾸지 않는다
- 검색은 `LIKE`(색인 없음). 사내 문서 수(수천 건 이하)에서는 충분하다고 보고, 느리면 전문 검색을 따로 검토한다

## 완료 기준
- `mvn test` 실패 0(자바: 검색어 검사·LIKE 이스케이프·옛 주소 인코딩 / 화면: 내 위키·검색·키워드·템플릿 화면)
- 권한 없는 회원에게 비공개 공간의 제목·공간 이름·태그가 새 API 어디에도 없다(`lists.sh`)
- 옛 주소 7개가 새 화면으로 이동하고, 지운 시험 주소 6개는 404
- 화면(JSP·React)에 GLiDER 홍보 링크·저작권 줄이 없다(B3 grep), 시스템 홍보 메뉴 7개가 DB에 없다(V6)
- 브라우저 `lists` 단계와 기존 단계 통과, 콘솔 오류 0
- `build_index.py --check`

## 체크리스트
- [x] 1. 서버: 새 API·매퍼, 옛 주소 이동, 시험 주소·옛 화면 삭제, V6, 단위 테스트
- [x] 2. 화면: 내 위키·검색·키워드·템플릿, 레이아웃 검색창·메뉴, 화면 테스트
- [x] 3. 홍보 자료 삭제(JSP·플러그인)
- [x] 4. 도구(권한 행렬·브라우저·api.sh)
- [x] 5. 검증
- [x] 6. 문서·대장, 커밋

## 회귀 범위 (`10_test/regression_verification.md`)
| ID | 이유 |
|---|---|
| B1·B2·B4 | 새 API·마이그레이션·화면, 컨트롤러 메서드 삭제 |
| B3 | 지운 주소·JSP·플러그인과 홍보 문구 참조 0, `getRealPath` 금지 |
| S1·S2·S3·S4 | 공통 헤더·하단(홍보 링크 삭제), 비로그인 헤더, 콘솔 오류 |
| F1 | 첫 화면(`index.jsp`)의 About 상자 삭제 뒤 로그인 |
| F2·F19 | 위키 보기·작성(목록에서 들어가는 화면), 템플릿 불러오기 |
| F5 | 내 정보 메뉴(내 위키 목록 이동) |
| F6 | 업로드(`/upload` 삭제, `/tempupload`·`/api/uploads`는 그대로) |
| F11·F12·F15·F16 | 새 API 401·JSON·CSRF·공간 권한 |
| F18 | React 화면 이동·로그인 복귀 |
| F20 | 변환기 검증이 쓰는 옛 템플릿 저장 경로(남김) |

## 현재 메모
- 2026-11-25: 시작. 조사 결과 내 위키 목록과 키워드 목록에 공간 권한 조각이 없음(R-043 규칙 위반), `/upload`는 로그인한 누구나 파일을 저장하는 원본 시험 코드
- 2026-11-25: 구현·검증 완료. 검증에서 찾아 범위에 넣은 것: 지운 `/sysinfo`·`/list`의 보안 규칙(남아서 403), 아직 JSP인 대시보드 태그 구름(옛 `getTagList`)과 `/user/action`(옛 `getMyWikiLogAction`)의 공간 권한 누락(권한 행렬 목록 실측), 대시보드 태그 구름 링크 인코딩, 변환기 확인 스크립트의 Flyway 버전 고정. 시작 때 `/sysinfo`를 "로그인한 누구에게나"라고 적은 것은 틀렸다(보안 설정상 관리자 전용)
