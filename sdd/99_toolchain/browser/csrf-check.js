// R-026 CSRF 브라우저 확인 (headless Chromium, Playwright). run.sh로 실행한다. 사용법은 같은 폴더의 README.md
// phase: join | main | rest | account | react   (rest·account는 환경 변수 NEWUSER, rest는 WIKI도 필요)
// 화면을 실제로 눌러서 GET 외 요청을 모두 기록한다. 403이거나 토큰(헤더 X-XSRF-TOKEN 또는 필드 _csrf)이 없는 요청 수를 마지막에 출력한다.
const fs = require('fs');
const { chromium } = require('playwright');
const B = process.env.BASE || 'http://app:8080';
const phase = process.argv[2];
const results = [];
const errors = [];
const PNG = '/tmp/csrf-check.png';
fs.writeFileSync(PNG, Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==', 'base64'));
function track(page, who) {
  page.on('dialog', d => d.accept());
  page.on('pageerror', e => errors.push(`${who} ${page.url().replace(B, '')} pageerror: ${e.message}`));
  page.on('console', m => { if (m.type() === 'error') errors.push(`${who} ${page.url().replace(B, '')} console: ${m.text()}`); });
  page.on('response', r => {
    const q = r.request();
    const m = q.method();
    if (m === 'GET' || !r.url().startsWith(B)) return;
    let body = '';
    try { body = q.postData() || ''; } catch (e) { body = '(binary)'; }
    const field = /(^|&)_csrf=/.test(body) || body.includes('name="_csrf"');
    results.push({ who, m, url: r.url().replace(B, ''), status: r.status(), header: !!q.headers()['x-xsrf-token'], field, xhr: q.resourceType() });
  });
}

async function step(name, fn) {
  try { await fn(); console.log('OK   ' + name); }
  catch (e) { console.log('FAIL ' + name + ' :: ' + String(e.message).split('\n')[0]); }
}
const okBtn = page => page.locator('#okBtn').last().click();
const waitRes = (page, part) => page.waitForResponse(r => r.url().includes(part) && r.request().method() !== 'GET', { timeout: 15000 });

async function login(page, id) {
  await page.goto(B + '/');
  await page.fill('#j_username', id);
  await page.fill('#j_password', 'taswiki1234');
  await Promise.all([page.waitForURL('**/dashboard', { timeout: 15000 }), page.click('#loginBtn')]);
}

(async () => {
  const browser = await chromium.launch();
  const ctx = await browser.newContext();
  const page = await ctx.newPage();
  page.setDefaultTimeout(15000);

  if (phase === 'join') {
    track(page, 'guest');
    await step('가입 (AJAX, 비로그인)', async () => {
      await page.goto(B + '/join');
      await page.fill('#we_user_id', 'r026@taswiki.test');
      await Promise.all([waitRes(page, '/checkUesrId'), page.press('#we_user_id', 'Tab')]);
      await page.fill('#we_user_name', 'R026');
      await page.fill('#we_user_nick', 'r026user');
      await Promise.all([waitRes(page, '/checkUesrNick'), page.press('#we_user_nick', 'Tab')]);
      await page.fill('#we_user_pwd', 'taswiki1234');
      await page.fill('#userPassCheck', 'taswiki1234');
      const [res] = await Promise.all([waitRes(page, '/registUser'), page.click('#joinBtn')]);
      console.log('     registUser: ' + (await res.text()).slice(0, 120));
    });
  }

  if (phase === 'main') {
    track(page, 'admin');
    await step('로그인 (폼 + jQuery submit)', () => login(page, 'admin@taswiki.local'));
    await step('위키 작성: 첨부 업로드 (jquery.form XHR multipart)', async () => {
      await page.goto(B + '/wiki/new/1');
      await page.fill('#we_wiki_title', 'r026 csrf 확인');
      await page.fill('#wikiEditor', 'r026 본문입니다');
      const [res] = await Promise.all([waitRes(page, '/wiki/fileUpload'), page.setInputFiles('#file', PNG)]);
      console.log('     fileUpload: ' + res.status());
      await page.waitForSelector('[id^=display_items_]');
    });
    await step('위키 작성: 저장 (AJAX)', async () => {
      await page.click('#saveWiki');
      const [res] = await Promise.all([waitRes(page, '/wiki/new'), okBtn(page)]);
      console.log('     wiki/new: ' + (await res.text()).slice(0, 160));
    });
    await step('프로필: 사진 업로드 + 저장 (multipart XHR 두 번)', async () => {
      await page.goto(B + '/user/profile');
      await Promise.all([waitRes(page, '/user/profileUpload'), page.setInputFiles('#file', PNG)]);
      await okBtn(page);
      await page.waitForTimeout(500);
      const thumb = await page.getAttribute('#preImg', 'src');
      const tr = await page.request.get(B + thumb);
      console.log('     미리보기 ' + thumb + ' → ' + tr.status());
      const [res] = await Promise.all([waitRes(page, '/user/updateUserProfile'), page.click('#saveBtn')]);
      console.log('     updateUserProfile: ' + res.status() + ' ' + (await res.text()).slice(0, 100));
    });
    await step('게시글 작성 (form:form, 네이티브 submit)', async () => {
      await page.goto(B + '/space/1/board/form');
      await page.fill('#we_bbs_title', 'r026 게시글');
      await page.fill('#noSpam', await page.inputValue('#randomKey'));
      await page.fill('#we_bbs_text', 'r026 게시글 본문');
      const [res] = await Promise.all([waitRes(page, '/board/create'), page.click('button[type=submit]')]);
      console.log('     board/create: ' + res.status());
      await page.waitForLoadState();
    });
    await step('템플릿 작성 (AJAX)', async () => {
      await page.goto(B + '/template');
      await page.fill('#we_wiki_title', 'r026 템플릿');
      await page.fill('#wikiEditor', 'r026 템플릿 본문');
      await page.click('#saveWiki');
      const [res] = await Promise.all([waitRes(page, '/template/new/save'), okBtn(page)]);
      console.log('     template/new/save: ' + res.status());
    });
    await step('템플릿 삭제 (GET → POST로 바꾼 곳)', async () => {
      await page.goto(B + '/template/list');
      const link = page.locator('a[name=deleteTemp]').first();
      await link.click();
      const [res] = await Promise.all([waitRes(page, '/template/delete/'), okBtn(page)]);
      console.log('     template/delete: ' + res.status());
    });
    await step('인맥 추가 (GET → POST, default 레이아웃 함수)', async () => {
      await page.goto(B + '/user/connection');
      await page.evaluate(() => addUserListInFriend(2));
      const [res] = await Promise.all([waitRes(page, '/user/addfriend'), okBtn(page)]);
      console.log('     addfriend: ' + res.status() + ' ' + (await res.text()).slice(0, 80));
    });
    await step('관리자: 접근 제어 등록 (버튼 submit → 핸들러가 this.submit())', async () => {
      await page.goto(B + '/admin/filter');
      await page.fill('#targetIp', '10.255.255.254');
      await Promise.all([waitRes(page, '/admin/filter/create'), page.click('#filter button[type=submit]')]);
      await page.waitForLoadState();
    });
    await step('관리자: 접근 제어 삭제 (JS로 만든 폼, jQuery submit)', async () => {
      await page.goto(B + '/admin/filter');
      const row = page.locator('tr', { hasText: '10.255.255.254' }).locator('.deleteIp');
      await Promise.all([waitRes(page, '/admin/filter/delete'), row.first().click()]);
      await page.waitForLoadState();
    });
    await step('관리자: 그룹 회원 추가 (GET → POST)', async () => {
      await page.goto(B + '/admin/group');
      await page.evaluate(() => { $('input[name=groupAllCheck][value=1]').prop('disabled', false).prop('checked', true); checkedGroupName = '기본그룹'; });
      const [res] = await Promise.all([waitRes(page, '/admin/group/adduser'), page.evaluate(() => addUserListInGroup('2'))]);
      console.log('     adduser: ' + res.status() + ' ' + (await res.text()).slice(0, 80));
    });
    await step('관리자 화면 로그아웃 (헤더 링크 → POST, 관리자 로그인으로 이동)', async () => {
      await page.goto(B + '/admin/index');
      await Promise.all([page.waitForURL('**/admin/wikiadminlogin', { timeout: 15000 }), page.click('text=로그아웃')]);
    });
    await step('관리자 로그인 화면으로 다시 로그인 (form:form)', async () => {
      await page.fill('#j_username', 'admin@taswiki.local');
      await page.fill('#j_password', 'taswiki1234');
      await Promise.all([page.waitForURL(u => !String(u).includes('wikiadminlogin'), { timeout: 15000 }), page.click('#loginBtn')]);
      console.log('     이동: ' + page.url().replace(B, ''));
    });
  }

  if (phase === 'rest') {
    const wiki = process.env.WIKI, newUser = process.env.NEWUSER;
    track(page, 'admin');
    await step('로그인', () => login(page, 'admin@taswiki.local'));
    await step('첨부 삭제 (GET → POST, 수정 화면)', async () => {
      await page.goto(B + '/wiki/edit/' + wiki);
      await page.locator('a[href^="javascript:removeFile"]').first().click();
      const [res] = await Promise.all([waitRes(page, '/wiki/removeFile'), okBtn(page)]);
      console.log('     removeFile: ' + res.status() + ' ' + (await res.text()).slice(0, 80));
    });
    await step('위키 수정 저장 (AJAX)', async () => {
      await page.goto(B + '/wiki/edit/' + wiki);
      await page.fill('#wikiEditor', 'r026 본문 수정');
      await page.fill('#weEditText', 'r026 수정');
      await page.click('#saveWiki');
      const [res] = await Promise.all([waitRes(page, '/wiki/edit'), okBtn(page)]);
      console.log('     wiki/edit: ' + (await res.text()).slice(0, 120));
    });
    await step('위키 댓글 (form:form, confirm 뒤 jQuery submit)', async () => {
      await page.goto(B + '/wiki/' + wiki);
      await page.fill('#we_bbs_text', 'r026 댓글');
      if (await page.locator('#noSpam').count()) await page.fill('#noSpam', await page.inputValue('#randomKey'));
      await page.click('#commentInsert');
      await Promise.all([waitRes(page, '/insertComment'), okBtn(page)]);
      await page.waitForLoadState();
    });
    await step('리비전 되돌리기 ($.form.get → $.form.post)', async () => {
      await page.goto(B + '/wiki/diff/' + wiki + '/2/1');
      await page.click('#replace');
      await Promise.all([page.waitForURL('**/wiki/engine/' + wiki, { timeout: 15000 }), okBtn(page)]);
    });
    await step('관리자: 가입 승인 (관리자 화면 AJAX)', async () => {
      await page.goto(B + '/admin/user');
      const res = await page.evaluate(async (idx) => new Promise(ok => $.ajax({ type: 'POST', url: '/admin/user/approve', data: { weUserIdx: idx }, dataType: 'json', complete: x => ok(x.status + ' ' + x.responseText.slice(0, 80)) })), newUser);
      console.log('     approve: ' + res);
    });
    await step('첫 화면 로그아웃 버튼 (POST)', async () => {
      await page.goto(B + '/index');
      await Promise.all([page.waitForURL(u => String(u).replace(B, '') === '/', { timeout: 15000 }), page.click('button[title=로그아웃]')]);
      const r = await page.goto(B + '/dashboard');
      console.log('     로그아웃 뒤 /dashboard → ' + page.url().replace(B, ''));
    });
    await step('승인된 새 회원 로그인', () => login(page, 'r026@taswiki.test'));
    await step('열려 있던 화면: 다른 탭에서 로그인해 토큰이 바뀐 뒤 AJAX', async () => {
      const page2 = await ctx.newPage();
      track(page2, 'tab2');
      await page2.goto(B + '/dashboard');
      await page.goto(B + '/user/profile');
      const before = await page.evaluate(() => GliderWiki.Csrf.token());
      // 다른 탭에서 다시 로그인(토큰 교체)
      await page2.goto(B + '/');
      await page2.evaluate(() => GliderWiki.logout());
      await page2.waitForURL(u => String(u).replace(B, '') === '/');
      await login(page2, 'r026@taswiki.test');
      const after = await page.evaluate(() => GliderWiki.Csrf.token());
      const res = await page.evaluate(() => new Promise(ok => $.ajax({ type: 'POST', url: '/api/wikis/1/agree', complete: x => ok(x.status) })));
      console.log('     토큰 바뀜: ' + (before !== after) + ', 예전 화면의 AJAX: ' + res);
    });
  }

  if (phase === 'account') {
    // R-034 (2026-11-24): 관리자 비밀번호 초기화(회원 상세 버튼) → 임시 비밀번호로 로그인 → 변경 화면으로만 이동 → 변경 → 새 비밀번호로 로그인.
    // rest 다음에 실행한다(NEWUSER = join에서 가입하고 rest에서 승인한 회원)
    const newUser = process.env.NEWUSER;
    let temp = '';
    track(page, 'admin');
    await step('로그인', () => login(page, 'admin@taswiki.local'));
    await step('관리자: 회원 상세의 비밀번호 초기화 버튼 (AJAX, confirm·prompt)', async () => {
      await page.goto(B + '/admin/user');
      await page.evaluate(idx => userDetailData('userId_' + idx, idx), newUser);
      await page.locator('#we_user_pwd_reset').waitFor();
      const [res] = await Promise.all([waitRes(page, '/admin/user/resetPassword'), page.click('#we_user_pwd_reset')]);
      const body = await res.json();
      temp = body.tempPassword || '';
      console.log('     resetPassword: ' + res.status() + ' ' + body.result + ', 임시 비밀번호 ' + temp.length + '자');
    });
    const ctx2 = await browser.newContext();
    const user = await ctx2.newPage();
    user.setDefaultTimeout(15000);
    track(user, 'reset');
    await step('임시 비밀번호로 로그인 → 변경 화면으로 이동', async () => {
      await user.goto(B + '/');
      await user.fill('#j_username', 'r026@taswiki.test');
      await user.fill('#j_password', temp);
      await Promise.all([user.waitForURL('**/user/password', { timeout: 15000 }), user.click('#loginBtn')]);
      await user.goto(B + '/dashboard');
      console.log('     /dashboard → ' + user.url().replace(B, '') + ', 안내 ' + (await user.locator('#resetNotice').count()));
    });
    await step('비밀번호 변경 (AJAX)', async () => {
      await user.fill('#currentPassword', temp);
      await user.fill('#newPassword', 'r034newpass');
      await user.fill('#newPasswordCheck', 'r034newpass');
      const [res] = await Promise.all([waitRes(user, '/user/password'), user.click('#changePasswordBtn')]);
      console.log('     password: ' + (await res.text()).slice(0, 60));
      await Promise.all([user.waitForURL('**/dashboard', { timeout: 15000 }), okBtn(user)]);
    });
    await step('새 비밀번호로 다시 로그인', async () => {
      await user.evaluate(() => GliderWiki.logout());
      await user.waitForURL(u => String(u).replace(B, '') === '/');
      await user.fill('#j_username', 'r026@taswiki.test');
      await user.fill('#j_password', 'r034newpass');
      await Promise.all([user.waitForURL('**/dashboard', { timeout: 15000 }), user.click('#loginBtn')]);
    });
  }

  if (phase === 'react') {
    // R-019 (2026-11-24): React 화면(/app). /user/favorite → /app/favorites, 기존 JSP AJAX로 넣은 즐겨찾기를 React에서 지움(fetch + X-XSRF-TOKEN),
    // 화면 안 이동·404, 로그아웃(POST /logout), 비로그인으로 열면 로그인 뒤 원래 주소로 돌아옴. 앱이 화면 빌드를 포함해 떠 있어야 한다
    track(page, 'user');
    await step('로그인', () => login(page, 'user@taswiki.local'));
    await step('JSP 화면의 AJAX로 공간 즐겨찾기 추가', async () => {
      const res = await page.evaluate(() => new Promise(ok => $.ajax({ type: 'POST', url: '/space/addFavorite',
        data: { favoriteType: 'SPACE', spaceIdx: 1, wikiIdx: 0 }, complete: x => ok(x.status + ' ' + x.responseText) })));
      console.log('     addFavorite: ' + res);
    });
    await step('/user/favorite → React 화면 /app/favorites', async () => {
      await page.goto(B + '/user/favorite');
      await page.waitForURL('**/app/favorites');
      await page.getByRole('heading', { name: '즐겨찾기 목록' }).waitFor();
      const spaces = await page.getByRole('region', { name: '공간 목록' }).getByRole('link').allTextContents();
      console.log('     닉네임 ' + (await page.getByTestId('me-nick').textContent()) + ', 공간 ' + JSON.stringify(spaces));
    });
    await step('React에서 공간 즐겨찾기 삭제 (fetch DELETE, 확인 모달)', async () => {
      const region = page.getByRole('region', { name: '공간 목록' });
      await region.getByRole('button', { name: '삭제' }).first().click();
      const [res] = await Promise.all([waitRes(page, '/api/favorites/SPACE/'), page.getByRole('button', { name: '지우기' }).click()]);
      console.log('     delete: ' + res.status() + ' ' + (await res.text()));
      await region.getByText('즐겨찾기한 공간 목록이 없습니다.').waitFor();
    });
    await step('화면 안 이동(새로고침 없음)과 없는 주소', async () => {
      await page.goto(B + '/app/no-such-page');
      await page.getByRole('heading', { name: '화면을 찾을 수 없습니다' }).waitFor();
      await page.evaluate(() => { window.__noReload = true; });
      await page.getByRole('link', { name: '내 즐겨찾기' }).click();
      await page.getByRole('heading', { name: '즐겨찾기 목록' }).waitFor();
      console.log('     ' + page.url().replace(B, '') + ', 새로고침 없음 ' + (await page.evaluate(() => window.__noReload === true)));
    });
    await step('로그아웃 (POST /logout) → 로그인 화면', async () => {
      await Promise.all([page.waitForURL(u => String(u).replace(B, '') === '/'), page.getByRole('button', { name: '로그아웃' }).click()]);
    });
    await step('비로그인으로 /app/favorites → 로그인 → 원래 주소로', async () => {
      await page.goto(B + '/app/favorites');
      console.log('     비로그인 → ' + page.url().replace(B, ''));
      await page.fill('#j_username', 'user@taswiki.local');
      await page.fill('#j_password', 'taswiki1234');
      await Promise.all([page.waitForURL('**/app/favorites', { timeout: 15000 }), page.click('#loginBtn')]);
      await page.getByRole('heading', { name: '즐겨찾기 목록' }).waitFor();
    });
  }

  console.log('\n== GET 외 요청');
  for (const r of results) console.log(`${r.status} ${r.m} ${r.url}  header=${r.header} field=${r.field} (${r.who}, ${r.xhr})`);
  const bad = results.filter(r => r.status === 403 || (!r.header && !r.field));
  console.log(`\n합계 ${results.length}, 403 또는 토큰 없음 ${bad.length}`);
  console.log('== 콘솔·페이지 오류 ' + errors.length);
  for (const e of errors) console.log(e);
  await browser.close();
})();
