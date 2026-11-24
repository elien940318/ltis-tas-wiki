# 브라우저 확인 (Playwright)

화면의 JS가 보내는 요청(폼 제출, AJAX, jquery.form 업로드)을 headless Chromium으로 실제로 눌러 확인한다. curl로는 화면 JS의 동작을 확인할 수 없어서 만들었다(R-026 CSRF, 2026-11-23).

- `csrf-check.js`: 시나리오. GET 외 요청을 모두 기록해서 응답 코드와 토큰(헤더 `X-XSRF-TOKEN` 또는 필드 `_csrf`)이 있는지 출력한다. 마지막 줄의 "403 또는 토큰 없음"이 0이어야 한다. 콘솔·페이지 오류도 함께 출력한다.
- `run.sh`: Playwright 공식 이미지(`mcr.microsoft.com/playwright`, Chromium 포함)를 compose 네트워크에 붙여 `http://app:8080`으로 접속한다. 로컬에 Node가 없어도 된다. 처음 실행할 때 이미지(약 2GB)를 내려받는다.

## 실행
앱을 띄운 상태(`docker compose --profile app up -d`)에서 저장소 루트에서 실행한다. **개발 DB에 위키·게시글·회원을 만들므로 먼저 백업하고 끝나면 되돌린다.**
```bash
docker compose exec -T mysql mysqldump -uroot -ppass --single-transaction --default-character-set=utf8 glider > backup.sql

bash sdd/99_toolchain/browser/run.sh join      # 비로그인: 가입 화면(아이디·닉네임 중복 확인, 가입 신청)
bash sdd/99_toolchain/browser/run.sh main      # 관리자: 로그인, 위키 작성·첨부 업로드, 프로필 사진·저장, 게시글, 템플릿 작성·삭제, 인맥 추가, 접근 제어 등록·삭제, 그룹 회원 추가, 관리자 화면 로그아웃·로그인

# rest에는 main에서 만든 위키 번호와 join에서 가입한 회원 번호가 필요하다
docker compose exec -T mysql mysql -uroot -ppass glider -N -e "select max(we_wiki_idx) from we_wiki where we_wiki_title like 'r026%'; select we_user_idx from we_user where we_user_id='r026@taswiki.test'"
bash sdd/99_toolchain/browser/run.sh rest WIKI=<위키 번호> NEWUSER=<회원 번호>   # 첨부 삭제, 위키 수정, 댓글, 리비전 되돌리기, 가입 승인, 첫 화면 로그아웃, 새 회원 로그인, 토큰이 바뀐 뒤 열려 있던 화면의 AJAX
bash sdd/99_toolchain/browser/run.sh account NEWUSER=<회원 번호>   # (rest 다음) 관리자 회원 상세의 비밀번호 초기화, 임시 비밀번호 로그인 → 변경 화면으로만 이동, 비밀번호 변경, 새 비밀번호 로그인 (2026-11-24 R-034)

docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider < backup.sql
```
- 업로드한 파일은 데이터 폴더(앱 컨테이너 `/data/real`, 볼륨 `app-data`)에 남는다. 앱을 다시 빌드해도 남으므로 필요하면 지운다(5단계, R-030).
- compose 프로젝트 이름이 달라 네트워크 이름이 `ltis-tas-wiki_default`가 아니면 `NET=<네트워크> bash .../run.sh ...`.
- 판정 예(2026-11-24): join 3건, main 14건, rest 10건, account 6건 모두 "403 또는 토큰 없음 0", 콘솔·페이지 오류 0.

## 고칠 때
화면의 선택자(`#saveWiki`, `#okBtn` 등)에 의존한다. 화면을 React로 옮기면(7단계) 시나리오를 새로 쓴다.
