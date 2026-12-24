# 브라우저 확인 (Playwright)

화면의 JS가 보내는 요청(폼 제출, React 화면의 fetch. 48 전에는 옛 화면의 AJAX·jquery.form 업로드도)을 headless Chromium으로 실제로 눌러 확인한다. curl로는 화면 JS의 동작을 확인할 수 없어서 만들었다(R-026 CSRF, 2026-11-23).

- `csrf-check.js`: 시나리오. GET 외 요청을 모두 기록해서 응답 코드와 토큰(헤더 `X-XSRF-TOKEN` 또는 필드 `_csrf`)이 있는지 출력한다. 마지막 줄의 "403 또는 토큰 없음"이 0이어야 한다. 콘솔·페이지 오류도 함께 출력한다.
- `run.sh`: Playwright 공식 이미지(`mcr.microsoft.com/playwright`, Chromium 포함)를 compose 네트워크에 붙여 `http://app:8080`으로 접속한다. 로컬에 Node가 없어도 된다. 처음 실행할 때 이미지(약 2GB)를 내려받는다.

## 실행
앱을 띄운 상태(`docker compose --profile app up -d`)에서 저장소 루트에서 실행한다. **개발 DB에 위키·게시글·회원을 만들므로 먼저 백업하고 끝나면 되돌린다.**
```bash
docker compose exec -T mysql mysqldump -uroot -ppass --single-transaction --default-character-set=utf8 glider > backup.sql

bash sdd/99_toolchain/browser/run.sh join      # 비로그인(41, 2026-11-26 React): / → /app/login(통계), 다른 화면은 로그인 화면으로, /join → React 가입(POST /api/account/join), 같은 닉네임 409 안내, 승인 전 로그인 → 승인 대기 안내, 틀린 비밀번호 안내, 실패 이동에 바깥 주소 → 로그인 화면만, 아이디 찾기 창, 로그인 → 대시보드, 로그인한 채 /app/login → 대시보드
bash sdd/99_toolchain/browser/run.sh main      # 관리자: 로그인, 위키 만들기(API) → 옛 수정 주소 → React 수정 화면(47), 인맥 추가(fetch POST /api/friends, 48), 접근 제어 등록·삭제, 옛 그룹 주소 이동, 관리자 화면 로그아웃·로그인

# rest에는 main에서 만든 위키 번호와 join에서 가입한 회원 번호가 필요하다
docker compose exec -T mysql mysql -uroot -ppass glider -N -e "select max(we_wiki_idx) from we_wiki where we_wiki_title like 'r026%'; select we_user_idx from we_user where we_user_id='r026@taswiki.test'"
bash sdd/99_toolchain/browser/run.sh rest WIKI=<위키 번호> NEWUSER=<회원 번호>   # 옛 리비전 비교 주소 → React 리비전(47), 가입 승인, React 헤더 로그아웃(48 전에는 옛 화면의 GliderWiki.logout), 새 회원 로그인, 다른 탭에서 다시 로그인해 토큰이 바뀐 뒤 열려 있던 React 화면의 요청
bash sdd/99_toolchain/browser/run.sh account NEWUSER=<회원 번호>   # (rest 다음) 관리자 회원 상세의 비밀번호 초기화, 임시 비밀번호 로그인 → React 변경 화면(/app/my/password, 40)으로만 이동·다른 API 403, 비밀번호 변경, 새 비밀번호 로그인 (2026-11-24 R-034)
bash sdd/99_toolchain/browser/run.sh react     # React 화면(R-019): 로그인 → /user/favorite → /app/favorites, fetch로 넣은 즐겨찾기를 React에서 삭제(X-XSRF-TOKEN), 화면 안 이동·404, 로그아웃, 비로그인 접근 → 로그인 뒤 복귀 (2026-11-24)
bash sdd/99_toolchain/browser/run.sh markdown  # React 위키 화면(R-016, 2026-11-25): /wiki/new/1 → React 작성, CodeMirror 입력·툴바(알림·Mermaid), 미리보기 Mermaid SVG, 저장 → 보기(표·알림·Mermaid, 원문 스크립트 실행 안 됨), 댓글 쓰기·수정, 즐겨찾기, 옛 주소 이동, 수정 → 리비전 2, 다른 탭이 먼저 저장하면 409 안내. 32: 첨부 올리기 → 이미지 표시·첨부 목록, HTML 저장 파일(SVG·data URI), 템플릿 저장·넣기·지우기, 하위 글, 옛 리비전 주소 → 비교·되돌리기
bash sdd/99_toolchain/browser/run.sh lists     # 위키 목록 화면(34, 2026-11-25 R-019 9-1·R-049): 옛 검색 주소 /search?qry= → React 검색 → 보기, React 헤더 검색창(새로고침 없음), /wiki/mywiki → 내 위키, /space/tag → 키워드 고르기, /template → React 템플릿 작성(CodeMirror·미리보기) → 보기, /template/list → 목록에서 삭제
bash sdd/99_toolchain/browser/run.sh spaces    # 공간 보기 화면(35, 2026-11-25 R-019 9-2): 관리자가 비공개 공간(공간 만들기 API, 36 전에는 옛 POST)과 공간 1에 위키 맨 위 11개 + 하위 1개를 만듦 → 관리자 메인의 관리 버튼, 회원: /space → 목록 탭, 즐겨찾기 별 추가·해제, 위키 트리 10개·2페이지, 트리 → 보기 → 공간 링크, /space/1 → 정보, 옛 목록 주소 → 탭, 볼 수 없는 공간 403 → 가입 신청
bash sdd/99_toolchain/browser/run.sh spacemanage  # 공간 관리 화면(36, 2026-11-25 R-019 9-2): /space/form → React 만들기(그룹 공개·구성원 수정), 설정에서 로고 올리기, 회원이 403 화면에서 가입 신청 → /space/joinManage/{공간} → 승인 → 회원이 그룹 공개 공간을 봄, 메인의 설정 버튼 → 이름 바꿔 저장, /space/{공간}/form → 설정
bash sdd/99_toolchain/browser/run.sh board        # 공간 게시판(38, 2026-11-25 R-019 9-2): 관리자가 공간 1에 글·댓글(API), 회원이 /space/1/board → React 목록 → 글쓰기(본문의 태그는 글자로) → 보기(조회수 POST) → 댓글 쓰기·수정 → /space/1/board/{글}/form → 수정 → 관리자 글엔 수정·삭제 버튼 없음 → 내 글 삭제 → 메인의 게시판 버튼, /space/1/board/form → 쓰기
bash sdd/99_toolchain/browser/run.sh dashboard    # 대시보드(39, 2026-11-25 R-019 9-3): 관리자가 공간 1에 위키 6개·공지, 구성원 공개 공간에 위키·글(API) → 회원 로그인 → /app/dashboard, 상자 7개, 비공개 것이 없음, 최근 위키 더 보기·접기, 위키 별 추가·해제, 작성자 이름 메뉴의 인맥 추가, 공지 → 게시판 보기, 로고 → 대시보드
bash sdd/99_toolchain/browser/run.sh admin        # 관리자 첫 화면·콘텐츠(42, 2026-11-26 R-019 9-4): 관리자가 공간·위키(태그)·글(API) → 일반 회원 /app/admin·관리자 API 403 → /admin/index → 첫 화면·헤더 관리자 링크 → /admin/space 찾기·이름 저장 → /admin/wiki 상태·선택 삭제 → /admin/keyword 삭제 → /admin/board 본문(글자로) → 공간 삭제
bash sdd/99_toolchain/browser/run.sh wikidelete   # 본인 위키 삭제(43, 2026-11-26 R-051): 회원이 내 글·하위 글(API), 관리자 글엔 삭제 버튼 없음, 내 글 삭제 → 하위 글 안내 확인 창 → 공간 메인(트리에 하위 글만), 지운 글 보기 404, 관리자 "삭제된 위키"에 지운 사람·시각. V7 뒤 시드에서 실행
bash sdd/99_toolchain/browser/run.sh members      # 관리자 회원·그룹(45, 2026-11-26 R-019 9-4): /admin/user → 찾기 → 관리 창 포인트 저장 → /admin/group → 그룹 만들기 창 → 회원 넣기·빼기 → 그룹 지우기(기본 그룹엔 지우기 없음). 시드에서 실행. rest의 승인·account의 비밀번호 초기화도 React 회원 화면으로 바뀜
bash sdd/99_toolchain/browser/run.sh system       # 헤더 메뉴·메뉴 관리·접근 제어(46, 2026-11-26 R-019 9-4): 헤더 공간 펼침 → 전체 공간(화면 안 이동), /admin/menu → 위키 하위 메뉴 만들기 → 헤더에서 이동 → 숨기기(헤더에서 빠짐) → 지우기·하위가 있으면 400, 일반 회원 헤더에 등급 3 메뉴·관리자 링크 없음. V9 뒤 시드에서 실행. main의 접근 제어는 React 화면
bash sdd/99_toolchain/browser/run.sh legacy GWIKI=<번호>   # 옛 형식 문서(47, 2026-11-26 R-019 9-5): /wiki/{번호} → React 보기의 변환 안내·원문(글자), 수정 → 원문이 편집기에·안내 → 저장하면 마크다운 문서, /wiki/engine → React 리비전(옛 형식 표시). GWIKI는 API로 만든 위키를 SQL로 GLIDER로 바꾼 번호(시드에는 옛 형식 문서가 없다). 47부터 main은 API로 위키를 만들어 옛 수정 주소 이동만, rest는 옛 리비전 비교 주소 이동만 본다(옛 위키 화면 삭제)
bash sdd/99_toolchain/browser/run.sh paging       # 목록 페이지 나눔(56, 2026-11-27 R-055): 관리자로 전체공간보기 처음 20개·번호 오른쪽 개수 선택·50개로 바꿔 한 페이지·다시 열어도 50, 내 위키목록이 50을 이어 씀·2페이지·10개로 바꾸면 첫 페이지, [시험] 01 공간 위키 트리가 10을 이어 씀(size=10)·20개로 바꾸면 size=20, 게시판이 20을 이어 씀·10개로 바꾸면 첫 쪽과 2쪽, API의 size가 없거나 정한 값 밖이면 20(57). **시험 데이터(54, `testdata/run.sh`) 뒤에 실행**하고 DB를 바꾸지 않는다
bash sdd/99_toolchain/browser/run.sh editorview   # 위키 편집기 보기 방식(58, 2026-11-27 R-056): 시험 데이터(55)의 "Mermaid 7: 다이어그램 30개(성능)" 수정 화면에서 분할 보기의 두 칸 아래 끝·높이가 같고 미리보기가 안에서 스크롤·문서 높이가 창의 3배 이하, 편집만·미리보기만에서 한 칸이 넓어짐·다시 열어도 유지, 전체 화면의 분할 보기. 59부터 다이어그램 크게 보기도 본다(보기 화면에서 그린 그림마다 버튼, 창 맞춤 너비가 본문보다 크고 확대 두 번이면 150%, Esc, 수정 화면 미리보기의 그림 누르기). 63부터 분할 보기의 미리보기 따라가기도 본다(편집기의 "## 25"·"## 3" 줄을 누르면 미리보기의 그 제목이 칸 안에서 커서 줄과 80px 안의 높이, 미리보기를 휠로 직접 스크롤하면 창 너비를 바꿔도 되돌리지 않고, 편집기 줄을 다시 누르면 따라감). 저장하지 않아 DB를 바꾸지 않는다. Mantine 보기 방식의 라디오는 0×0으로 숨겨져 있어 글자(label)를 누른다
bash sdd/99_toolchain/browser/run.sh persona64    # 페르소나 검토 화면 개선(64, 2026-12-08 R-062~R-065): 회원이 /app/spaces/1/wikis/new에서 태그 칸에 글자를 치면 기존 태그가 "N건"과 함께 제안·고르기, 두 줄을 골라 툴바 "접기 블록" → <details> 틀·"제목" 선택 → 고쳐 쓰면 미리보기에 접기 블록, 1400px 캡처 첨부, 임시 저장 표시 뒤 대시보드로 갔다 다시 열면 안내 → 불러오기로 제목·본문 되살림, 저장 → 첨부 목록·다시 열면 안내 없음, 보기 화면 이미지 누르기 → "이미지 크게 보기" 창(창에 맞춤 → 원본 100%·Esc), 접기 블록이 접혀 있다가 누르면 펼쳐짐. **위키를 만들므로 DB를 백업하고 실행**한다
bash sdd/99_toolchain/browser/run.sh wikimove     # 위키 이동(65, 2026-12-08 R-066): 회원이 공간 1에 문서 P ─ C ─ G를 쓰고 P에 댓글·즐겨찾기를 단 뒤, 보기 화면 "이동" 창에서 다른 공간(회원이 고칠 수 있는 첫 공간)의 새 부모 아래로 옮긴다. 새 공간 트리가 새 부모 ─ P ─ C ─ G이고 원래 공간에서 사라지는지, 댓글·태그·리비전·즐겨찾기(공간 번호)가 따라가는지, 자기 하위 글 아래·지금 자리 400, 맨 위로 옮기기, 남의 글(관리자 글)은 버튼 없음·403, 관리자는 남의 글도 옮김, 회원이 고칠 수 없는 공간으로는 403. 그룹 관리자(66, 2026-12-09 R-067): 관리자가 회원을 등급 3으로 올리고 회원이 관리하는 그룹·그 그룹 공개 공간·관리자 글을 만든 뒤, 다시 로그인한 회원이 그 글을 옮기고(버튼 보임), 그룹 공간 밖의 관리자 글·옮긴 글 되돌리기·그룹을 지운 뒤의 글은 403. 위키·그룹·공간을 만들고 등급을 바꾸므로 DB를 백업한 뒤 돌리고 되돌린다. 일부러 낸 400·403은 오류에서 뺀다
bash sdd/99_toolchain/browser/run.sh groupaccess  # 그룹 권한의 사용 여부(67, 2026-12-09 R-068): 관리자가 그룹(회원 user@ 포함)·그 그룹 공개 공간(조회·수정 그룹)·위키를 만든 뒤, 회원의 보기·canEdit·공간 목록(all·joined)·검색·글쓰기를 그룹 회원일 때 → 그룹에서 뺀 뒤 → 다시 넣은 뒤 → 그룹을 지운 뒤 차례로 확인한다. 지운 그룹은 공간 정보의 구성원과 설정의 고른 그룹에서도 빠져야 한다. 그룹·공간·위키를 만들므로 DB를 백업한 뒤 돌리고 되돌린다. 일부러 낸 403은 오류에서 뺀다
bash sdd/99_toolchain/browser/run.sh tablepaste   # 표 붙여 넣기(68, 2026-12-09 R-069): 새 위키 작성 화면(공간 1)의 편집기에 클립보드 데이터(DataTransfer)를 실은 붙여 넣기 사건을 보낸다. 엑셀 탭 텍스트+그림 → 업로드 없이 표·미리보기 표, Ctrl+Z → 원문, HTML 표만 → 표·글 섞임 → 그대로, 일반 글·한 줄 탭 글·코드 블록 안 → 그대로, 그림만 → 업로드. 저장하지 않지만 그림 업로드가 임시 첨부(DB 행·파일)를 남기므로 백업한 뒤 돌리고 되돌린다
bash sdd/99_toolchain/browser/run.sh codehighlight  # 코드 강조(69, 2026-12-09 R-070): 회원이 공간 1에 Java·SQL·diff·언어 없는 코드 블록 4개가 든 위키를 만들고 보기 화면에서 강조 span(키워드·타입·문자열·주석)·키워드 색·언어 이름·복사 버튼 4개, diff 줄 배경색, 언어 없는 블록의 `<b>`가 글자인지, 복사 버튼 "복사됨"(http라 execCommand 경로), HTML 저장 파일의 강조·CSS·버튼 없음을 확인한다. 위키를 만들므로 DB를 백업한 뒤 돌리고 되돌린다
bash sdd/99_toolchain/browser/run.sh darkmode       # 다크 모드(70, 2026-12-09 R-071): PC 설정이 어두운 브라우저(`colorScheme: dark`)로 회원 로그인 → 처음부터 어둡게(바탕·헤더 색), 토글 스위치(77 R-078: `role="switch"` 이름 "어둡게 보기", `aria-checked`)로 밝게 → 새로 열어도 밝게(저장 값) → 다시 어둡게, 표·Java·diff·Mermaid가 든 위키를 만들어 어두운 본문 색과 Mermaid 흰 바탕, 인쇄 사건 동안 밝게·끝나면 어둡게, HTML 저장 파일은 밝은 색만, 새 브라우저의 로그인 화면은 어둡게 저장해도 밝게. 위키를 만들므로 DB를 백업한 뒤 돌리고 되돌린다
bash sdd/99_toolchain/browser/run.sh semutree     # 메뉴별 위키 트리(96, 2026-12-24 R-096): 개발 시드의 예시 메뉴(DEV…)로 대시보드 "최근 생성된 공간" 아래 상자·2단계까지 펼침·숨긴 메뉴 없음 → 노드 펼치기 → 메뉴 선택·위키번호 저장(PUT) → 마우스를 올리면 전체 이름(title, 97) → 더블클릭 이동 → 상자 접기(새로고침해도 기억) → 볼 수 없는 위키 저장 403(일부러 낸 403 1건)·관리자 200·회원 목록 null, 없는 메뉴·위키 404, 글자 400, 지우기, 비로그인 401
bash sdd/99_toolchain/browser/run.sh loginlayout  # 로그인 안내 자리(60, 2026-11-27 R-058): 창 1280·800에서 /app/login·?error=disabled·?error=bad의 로그인 버튼 자리가 같고 회색 상자 안, 안내가 두 줄 자리 안에 다 들어감. 로그인하지 않아 DB를 바꾸지 않는다
bash sdd/99_toolchain/browser/look.sh         # 옛 화면 비교(50, 2026-11-26 R-052): React 도입 직전 커밋을 별도 컨테이너(127.0.0.1:8081)·별도 DB(glider_old)로 띄워 같은 크기로 찍고(.playwright-mcp/look), 관리자 주 메뉴·하위 메뉴 이름·순서가 옛 화면과 같은지 판정. 끝나면 look.sh clean
bash sdd/99_toolchain/browser/run.sh myinfo       # 내 정보(40, 2026-11-25 R-019 9-3): 관리자가 구성원 공개 공간을 만들어 회원을 초대·인맥 추가(API) → 회원 /user/profile → React 프로필, 닉네임 저장·헤더 반영, 사진 올리기, /user/myspace → 초대 수락 → 공간 보기, /user/connection → 나도 추가·삭제, /user/action → 내 위키, 닉네임 되돌리기

docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider < backup.sql
```
- 로그인은 React 로그인 화면(라벨 아이디·비밀번호)으로 한다(41). 화면 밖에서 보내는 요청은 React 클라이언트와 같게 쿠키 `XSRF-TOKEN`을 헤더 `X-XSRF-TOKEN`에 넣어 `fetch`로 보낸다(`appFetch`). 48에서 JSP·jQuery·`wiki.js`를 지워 옛 스크립트를 넣던 `legacyJs`는 없어졌다
- 2026-11-26(43): 404 응답은 주소를 `== 404 응답 …`으로 따로 출력한다(콘솔 메시지에는 주소가 없다). V7(43) 뒤에는 V7을 적용한 시드 DB를 쓴다(앞의 시드를 되돌린 뒤 앱을 다시 기동하면 Flyway가 적용한다)
- 판정 예(2026-11-26 42, 시드 DB): admin 11건(OK 8), main 10건(관리자 로그인 화면 대신 일반 로그인), 그 밖은 41과 같음, 모두 "403 또는 토큰 없음 0". 콘솔 오류는 rest의 일부러 보내는 404 1건뿐
- 판정 예(2026-11-26 41, 시드 DB): join 7건(OK 8), main 10건, rest 11건, account 6건, spaces 19건, react 5건, markdown 33건, lists 7건, dashboard 16건, board 13건, spacemanage 7건, myinfo 11건 모두 "403 또는 토큰 없음 0". 콘솔 오류는 rest가 일부러 보내는 `POST /api/wikis/1/agree` 404 1건뿐
- 업로드한 파일은 데이터 폴더(앱 컨테이너 `/data/real`, 볼륨 `app-data`)에 남는다. 앱을 다시 빌드해도 남으므로 필요하면 지운다(5단계, R-030).
- compose 프로젝트 이름이 달라 네트워크 이름이 `ltis-tas-wiki_default`가 아니면 `NET=<네트워크> bash .../run.sh ...`.
- 판정 예(2026-11-24): join 3건, main 14건, rest 10건(R-019 실행 때 11건), account 6건, react 5건 모두 "403 또는 토큰 없음 0", 콘솔·페이지 오류 0. react는 앱이 화면 빌드를 포함해 떠 있어야 한다.
- 판정 예(2026-11-25, 시드 DB에서 차례로): join 3건, main 15건, rest 10건, account 6건, react 5건, markdown 19건 모두 "403 또는 토큰 없음 0", 콘솔·페이지 오류 0. markdown 단계의 일부러 낸 409(충돌 시험)는 콘솔 오류에서 뺀다.
- 판정 예(2026-11-25 35, 시드 DB): spaces 19건, main 13건, react 5건, markdown 33건, lists 7건 모두 "403 또는 토큰 없음 0". 콘솔 오류는 spaces·lists의 `/dashboard` 프로필 사진 404 1건씩(아래 예전 시험 데이터). spaces의 403은 일부러 낸 것이라 오류에서 뺀다
- 판정 예(2026-11-25 36, 시드 DB): spacemanage 7건, spaces 19건, main 13건, react 5건, markdown 33건, lists 7건 모두 "403 또는 토큰 없음 0". spacemanage 콘솔 오류 0. 다른 단계의 콘솔 오류는 `/dashboard`의 회원 2번 예전 프로필 사진 404뿐(단계 순서에 따라 건수가 다름)
- 판정 예(2026-11-25 34, 시드 DB): main 13건(옛 템플릿 작성·삭제 2건을 lists로 옮김), react 5건, markdown 33건, lists 7건 모두 "403 또는 토큰 없음 0", 콘솔·페이지 오류 0.
- 개발 DB에 파일이 없는 프로필 사진(예전 시험 데이터)이 있으면 `/dashboard`에서 콘솔 오류(자원 404)가 난다. 시드 상태 DB에서 실행하면 없다.
- main의 "인맥 추가"가 가끔 `page.goto: net::ERR_ABORTED`로 실패한다(앞 스텝 템플릿 삭제 뒤의 자동 이동과 겹침). 다시 실행하면 통과한다.

## 고칠 때
화면의 선택자(`#saveWiki`, `#okBtn` 등)에 의존한다. 화면을 React로 옮기면 그 화면의 시나리오를 새로 쓴다(2026-11-24 즐겨찾기는 react 단계, 역할·이름으로 찾는다).
