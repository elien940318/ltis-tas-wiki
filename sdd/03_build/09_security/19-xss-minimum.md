# 19. XSS 최소 조치 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-025 (3단계 몫) |
| 계획 | `02_plan/09_security/19-xss-minimum.md` |
| 검증 | `04_verify/09_security/19-xss-minimum.md` |
| 구현일 | 2026-11-23 |
| 이후 변경 | `48-jsp-sitemesh-removal`(JSP·`gf:js`·`wiki.js`의 이스케이프 도우미 삭제, 화면은 React) |

## 공통 도우미
| 파일 | 내용 |
|---|---|
| `framework/util/GliderWikiFunctions.escapeJs` | JS 문자열 리터럴용 이스케이프. `\` → `\\`, 줄바꿈·탭 → `\n`·`\r`·`\t`, `'` `"` `<` `>` `&` `/` `=` `` ` `` U+2028·U+2029·제어 문자 → `\uXXXX`. 결과에 HTML 특수 문자가 없어서 속성 안에서도 안전하다 |
| `tld/gliderwiki-function.tld` | EL 함수 `gf:js` |
| `resource/glider/common/wiki.js` | 기존 `GliderWiki.Utils.escapeHtml`을 보강: `undefined`·숫자도 처리(전에는 `undefined`에서 오류) |
| 테스트 | `GliderWikiFunctionsTest`에 2건(따옴표·HTML 특수 문자·`</script>`·역슬래시, 한글·null) |

## JSP·태그 파일 (46개 파일, 149곳)
- 일괄 변환 규칙(스크립트로 적용 후 diff 검토): 대상 필드를 바로 출력하는 `${…}`
  - HTML 본문·속성 → `${fn:escapeXml(…)}` (142곳)
  - `'` 바로 뒤(JS 문자열) → `${gf:js(…)}` (6곳: 첨부 내려받기 3, HTML로 저장, 관리자 그룹 회원 보기, 공간 설정의 관리자 닉네임)
  - `gf:cut(…)`, `gf:cutAndRemoveTag(…)`은 바깥을 감쌈, `fn:replace(값, lf, "<br/>")`은 `fn:replace(fn:escapeXml(값), …)`
  - `<c:…>`, `<form:…>`, 커스텀 태그(`<common:…>`, `<space:…>`)의 속성 값은 건드리지 않음
- 대상 필드: 닉네임·이름·아이디(`we_user_nick`, `weUserNick`, `we_ins_name`, `we_space_admin_nick` 등), 위키 제목·수정 메모·본문 원문(textarea), 태그, 공간 이름·설명, 그룹 이름·설명, 홈페이지, 게시글 제목·본문, 댓글, 첨부 파일 이름, 템플릿 이름, 메뉴 이름·주소, 검색어(`wiki_text`), 페이지 제목(`title`)
- 수작업: `wikilist.tag`의 `list.title`, `space/main.jsp`·`space/show.jsp`의 `spaceInfo.spaceDesc`(필드 이름이 목록에 없던 것), 헤더의 `'${requestURI}'` → `gf:js`
- 태그 파일 5개와 `error/INFO.jsp`에 `fn` taglib 선언 추가(다른 JSP는 `tags.jspf` 또는 관리자 헤더로 이미 선언됨)
- **되돌린 것**: 위키 목차 제목(`we_summary_title`, 12곳). 파서가 `"`를 `&#34;`로 저장하고 본문 앵커 `id`와 같은 값을 써서, 이스케이프하면 `&#34;`가 글자로 보이고 목차 링크가 깨진다. 위키 본문과 같은 출처라 본문과 함께 8단계에서 다룬다.

## 템플릿 목록 (`wiki/form.jsp`)
- `var rtnObj = eval('${template}');` → `var rtnObj = ${empty template ? 'undefined' : template};` (`json-lib`의 JSON을 그대로 대입. `/`를 `\/`로 써서 `</script>`가 생기지 않는다)
- 목록을 그릴 때 템플릿 이름을 `GliderWiki.Utils.escapeHtml`로

## JS 조립 코드 (62곳)
`"+obj.field+"` 형태에서 대상 필드를 `GliderWiki.Utils.escapeHtml(…)`로 감쌌다(스크립트로 적용 후 검토).

| 파일 | 곳 | 화면 |
|---|---|---|
| `resource/glider/main/mainService.js` | 8 | 메인 "더보기"(최근 위키·공간·게시글·업데이트) |
| `resource/glider/space/spaceService.js` | 2 | 공간 메인 "더보기" |
| `resource/libs/plugin/jquery-user-list-layer.js` | 12 | 사용자 선택 창(공간 권한) |
| `resource/libs/plugin/jquery-group-info-layer.js` | 11 | 그룹 선택 창 |
| `resource/libs/plugin/jquery-group-user-layer.js` | 4 | 그룹 회원 창 |
| `resource/libs/plugin/jquery-profile.js` | 3 | 프로필 창(이메일·닉네임·홈페이지) |
| `wiki/form.jsp` | 1 | 템플릿 목록 |
| 관리자 `userMgr`·`spaceMgr`·`wikiMgr`·`groupMgr`·`keywordMgr` | 7·7·3·2·2 | 회원·공간·위키·그룹·키워드 상세·목록 |

## 서버 메시지
- `LoginServiceImpl.findUserId`: 아이디 찾기 결과 메시지(화면이 HTML로 넣음)의 아이디를 `HtmlUtils.htmlEscape`로

## 문서
`runtime-architecture.md`("출력 이스케이프" 절), `CLAUDE.md`(꼭 지킬 것, 테스트 기준선 24건), `sdd/README.md`(기준선), 회귀 기준 F14, 검증 시나리오 F14·B4(24건)
