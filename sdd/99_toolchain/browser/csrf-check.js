// R-026 CSRF 브라우저 확인 (headless Chromium, Playwright). run.sh로 실행한다. 사용법은 같은 폴더의 README.md
// phase: join | main | rest | account | react | markdown | lists | spaces | spacemanage | board | dashboard | myinfo | admin | wikidelete | members | system | legacy | paging | editorview | loginlayout | persona64 | wikimove | groupaccess | tablepaste | codehighlight | darkmode | semutree   (rest·account는 환경 변수 NEWUSER, rest는 WIKI도 필요)
// 화면을 실제로 눌러서 GET 외 요청을 모두 기록한다. 403이거나 토큰(헤더 X-XSRF-TOKEN 또는 필드 _csrf)이 없는 요청 수를 마지막에 출력한다.
const fs = require('fs');
const { chromium } = require('playwright');
const B = process.env.BASE || 'http://app:8080';
const phase = process.argv[2];
const results = [];
const errors = [];
const notFound = [];
const PNG = '/tmp/csrf-check.png';
fs.writeFileSync(PNG, Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==', 'base64'));
function track(page, who) {
  page.on('dialog', d => d.accept());
  page.on('pageerror', e => errors.push(`${who} ${page.url().replace(B, '')} pageerror: ${e.message}`));
  page.on('console', m => { if (m.type() === 'error') errors.push(`${who} ${page.url().replace(B, '')} console: ${m.text()}`); });
  page.on('response', r => {
    const q = r.request();
    const m = q.method();
    // 43: 콘솔의 자원 404는 주소를 알려 주지 않아 따로 적는다
    if (r.status() === 404 && r.url().startsWith(B)) notFound.push(`${who} ${m} ${r.url().replace(B, '')}`);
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

// 41: 로그인 화면은 React(/app/login). 폼은 서버 폼 처리(POST /user/login, 필드 _csrf)로 화면을 옮겨 보낸다
async function fillLogin(page, id, pw) {
  await page.getByLabel('아이디', { exact: true }).fill(id);
  await page.getByLabel('비밀번호', { exact: true }).fill(pw);
}
const loginButton = page => page.getByRole('button', { name: '로그인', exact: true });
// 101(R-101): 로그아웃은 헤더 오른쪽 사용자 메뉴("닉네임 님 메뉴") 안의 항목이다
async function clickLogout(page) {
  await page.getByRole('button', { name: / 님 메뉴$/ }).click();
  await page.getByRole('menuitem', { name: '로그아웃' }).click();
}
// 101(R-101): 위키 보기의 부가 동작은 ⋯ 메뉴("문서 동작 더 보기") 안에 있다. 메뉴를 열고 항목을 돌려준다
async function wikiMenu(page, name) {
  await page.getByRole('button', { name: '문서 동작 더 보기' }).click();
  await page.getByRole('menuitem', { name: '리비전 기록' }).waitFor();
  return page.getByRole('menuitem', { name, exact: true });
}
async function login(page, id, pw = 'taswiki1234', to = '**/app/dashboard') {
  await page.goto(B + '/');
  await page.waitForURL('**/app/login');
  await fillLogin(page, id, pw);
  await Promise.all([page.waitForURL(to, { timeout: 15000 }), loginButton(page).click()]);
}
const atLogin = u => String(u).replace(B, '').startsWith('/app/login');
// 48: 옛 화면 스크립트(jQuery·wiki.js)는 지웠다. 화면 밖에서 보내는 요청은 React 클라이언트(client.ts)와 같게
// 보낼 때마다 쿠키 XSRF-TOKEN을 읽어 헤더 X-XSRF-TOKEN에 넣는다. React 화면(대시보드)을 연 채로 보낸다
async function appFetch(page, method, url, body) {
  if (!page.url().includes('/app/')) {
    await page.goto(B + '/app/dashboard');
    await page.waitForURL('**/app/dashboard');
  }
  return page.evaluate(async ([method, url, body]) => {
    const m = document.cookie.split('; ').find(p => p.startsWith('XSRF-TOKEN='));
    const headers = { 'Content-Type': 'application/json' };
    if (m) headers['X-XSRF-TOKEN'] = decodeURIComponent(m.substring(11));
    const r = await fetch(url, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
    return r.status + ' ' + (await r.text()).slice(0, 80);
  }, [method, url, body]);
}
const cookieToken = async ctx => ((await ctx.cookies()).find(c => c.name === 'XSRF-TOKEN') || {}).value;

(async () => {
  const browser = await chromium.launch();
  const ctx = await browser.newContext();
  const page = await ctx.newPage();
  page.setDefaultTimeout(15000);

  if (phase === 'join') {
    // 41 (2026-11-26): 로그인 전 화면은 React(/app/login, /app/join). 비로그인으로 연다
    track(page, 'guest');
    await step('비로그인: / → 로그인 화면(통계), 다른 React 화면 → 로그인 화면', async () => {
      await page.goto(B + '/');
      await page.waitForURL('**/app/login');
      const stats = await page.getByLabel('통계').innerText();
      await page.goto(B + '/app/dashboard');
      console.log('     통계 ' + JSON.stringify(stats.replace(/\s+/g, ' ')) + ', /app/dashboard → ' + page.url().replace(B, ''));
      if (!atLogin(page.url())) throw new Error('비로그인에게 다른 화면이 열림');
    });
    const fillJoin = async (id, nick) => {
      await page.goto(B + '/join');
      await page.waitForURL('**/app/join');
      await page.getByLabel(/^아이디/).fill(id);
      await page.getByLabel(/^이름/).fill('R026');
      await page.getByLabel(/^닉네임/).fill(nick);
      await page.getByLabel(/^비밀번호$|^비밀번호 \*$/).fill('taswiki1234');
      await page.getByLabel(/^비밀번호 확인/).fill('taswiki1234');
      const [res] = await Promise.all([waitRes(page, '/api/account/join'), page.getByRole('button', { name: '가입', exact: true }).click()]);
      return res.status() + ' ' + (await res.text()).slice(0, 120);
    };
    await step('가입 (React 화면, fetch POST /api/account/join)', async () => {
      console.log('     join: ' + await fillJoin('r026@taswiki.test', 'r026user'));
      await page.getByText('관리자가 승인하면').waitFor();
    });
    await step('같은 닉네임으로 가입 → 409 안내', async () => {
      console.log('     join: ' + await fillJoin('r026b@taswiki.test', 'r026user'));
      await page.getByText('이미 쓰고 있는 닉네임입니다.').waitFor();
      // 일부러 낸 409는 오류에서 뺀다
      for (let i = errors.length - 1; i >= 0; i--) if (errors[i].includes('status of 409')) errors.splice(i, 1);
    });
    await step('승인 전 계정으로 로그인 → 승인 대기 안내 (error=disabled)', async () => {
      await page.goto(B + '/app/login');
      await fillLogin(page, 'r026@taswiki.test', 'taswiki1234');
      await Promise.all([page.waitForURL('**/app/login?error=disabled'), loginButton(page).click()]);
      await page.getByText('관리자 승인을 기다리는 계정').waitFor();
    });
    await step('틀린 비밀번호 → 안내 (error=bad)', async () => {
      await fillLogin(page, 'user@taswiki.local', 'wrong-password');
      await Promise.all([page.waitForURL('**/app/login?error=bad'), loginButton(page).click()]);
      await page.getByText('아이디 또는 비밀번호가 올바르지 않습니다.').waitFor();
    });
    await step('실패 이동 주소에 바깥 주소 → 로그인 화면으로만', async () => {
      await page.evaluate(() => {
        const f = document.createElement('form');
        f.method = 'post'; f.action = '/user/login';
        const token = decodeURIComponent((document.cookie.match(/XSRF-TOKEN=([^;]+)/) || [])[1] || '');
        for (const [k, v] of [['j_username', 'user@taswiki.local'], ['j_password', 'wrong'], ['_csrf', token], ['spring-security-fail-redirect', 'https://example.invalid/']]) {
          const i = document.createElement('input'); i.name = k; i.value = v; f.appendChild(i);
        }
        document.body.appendChild(f); f.submit();
      });
      await page.waitForURL('**/app/login?error=bad');
      console.log('     이동: ' + page.url().replace(B, ''));
    });
    await step('아이디 찾기 (fetch POST /api/account/find-id)', async () => {
      await page.getByRole('button', { name: '로그인이 안되나요?' }).click(); // 50: 옛 화면의 링크 이름
      const dialog = page.getByRole('dialog');
      await dialog.getByLabel(/닉네임/).fill(process.env.FIND_NICK || 'tester');
      await dialog.locator('input[type=password]').fill('taswiki1234');
      const [res] = await Promise.all([waitRes(page, '/api/account/find-id'), dialog.getByRole('button', { name: '찾기' }).click()]);
      console.log('     find-id: ' + res.status() + ' ' + (await res.text()).slice(0, 80));
      await dialog.getByText('가입한 아이디는').waitFor();
      await page.keyboard.press('Escape');
    });
    await step('로그인 → 대시보드, 로그인한 채 /app/login → 대시보드', async () => {
      await login(page, 'user@taswiki.local');
      await page.goto(B + '/app/login');
      await page.waitForURL('**/app/dashboard');
    });
  }

  if (phase === 'main') {
    track(page, 'admin');
    await step('로그인 (React 로그인 화면 → 서버 폼 처리)', () => login(page, 'admin@taswiki.local'));
    // 2026-11-25(R-016 31)부터 새 문서는 React 작성 화면(마크다운)이다. 옛 편집기는 옛 형식 문서의 수정에 남으므로,
    // 옛 형식 문서를 옛 저장 주소로 하나 만들고(화면 AJAX) 첨부 업로드·저장은 옛 편집기의 수정 화면에서 확인한다
    // 47: 옛 위키 화면·저장 경로는 지웠다(React 위키는 markdown 단계). rest 단계가 찾는 위키(제목 r026)는 API로 만든다
    await step('위키 만들기(API) → 옛 수정 주소 /wiki/edit/{번호} → React 수정 화면', async () => {
      const res = await page.request.post(B + '/api/spaces/1/wikis', {
        headers: { 'X-XSRF-TOKEN': (await ctx.cookies()).find(c => c.name === 'XSRF-TOKEN').value },
        data: { title: 'r026 위키', markdown: 'r026 본문', tags: [] } });
      const idx = (await res.json()).data.wikiIdx;
      await page.goto(B + '/wiki/edit/' + idx);
      await page.waitForURL('**/app/wikis/' + idx + '/edit');
      await page.getByRole('textbox', { name: '본문(마크다운)' }).waitFor();
      console.log('     POST ' + res.status() + ', 이동 ' + page.url().replace(B, ''));
    });
    // 48: JSP 레이아웃의 "인맥추가" 메뉴(POST /user/addfriend)는 지웠다. 인맥은 React 내 정보의 API
    await step('인맥 추가 (React와 같은 fetch, POST /api/friends)', async () => {
      console.log('     friends: ' + await appFetch(page, 'POST', '/api/friends', { targetUserIdx: 2 }));
    });
    await step('관리자: 접근 제어 막기 (46: /admin/filter → React 화면, fetch POST)', async () => {
      await page.goto(B + '/admin/filter');
      await page.waitForURL('**/app/admin/access');
      await page.getByLabel('IP 주소').fill('10.255.255.254');
      const [res] = await Promise.all([waitRes(page, '/api/admin/access'), page.getByRole('button', { name: '막기' }).click()]);
      await page.getByRole('button', { name: '10.255.255.254 풀기' }).waitFor();
      console.log('     POST ' + res.status());
    });
    await step('관리자: 접근 제어 풀기 (확인 창, fetch DELETE)', async () => {
      await page.getByRole('button', { name: '10.255.255.254 풀기' }).click();
      const [res] = await Promise.all([waitRes(page, '/api/admin/access/'), page.getByRole('dialog', { name: '차단 풀기' }).getByRole('button', { name: '풀기' }).click()]);
      await page.getByRole('button', { name: '10.255.255.254 풀기' }).waitFor({ state: 'detached' });
      console.log('     DELETE ' + res.status());
    });
    await step('관리자: 옛 그룹 관리 주소 → React 그룹 화면 (45, 그룹 회원 넣기·빼기는 members 단계)', async () => {
      await page.goto(B + '/admin/group');
      await page.waitForURL('**/app/admin/groups');
      await page.getByRole('button', { name: '기본그룹' }).waitFor();
      console.log('     이동: ' + page.url().replace(B, ''));
    });
    // 46: 관리자 JSP 화면은 모두 없어졌다. React 관리자 화면 헤더의 로그아웃
    await step('관리자 화면 로그아웃 (React 헤더 버튼 → POST /logout, 로그인 화면으로)', async () => {
      await page.goto(B + '/app/admin');
      await Promise.all([page.waitForURL(atLogin, { timeout: 15000 }), clickLogout(page)]);
    });
    await step('옛 관리자 로그인 주소 → 로그인 화면 → 로그인 → /admin/index → /app/admin', async () => {
      await page.goto(B + '/admin/wikiadminlogin');
      await page.waitForURL('**/app/login');
      await fillLogin(page, 'admin@taswiki.local', 'taswiki1234');
      await Promise.all([page.waitForURL('**/app/dashboard', { timeout: 15000 }), loginButton(page).click()]);
      await page.goto(B + '/admin/index');
      await page.waitForURL('**/app/admin');
      console.log('     이동: ' + page.url().replace(B, ''));
    });
  }

  if (phase === 'rest') {
    const wiki = process.env.WIKI, newUser = process.env.NEWUSER;
    track(page, 'admin');
    await step('로그인', () => login(page, 'admin@taswiki.local'));
    // 47: 옛 위키 첨부 삭제·수정·댓글·되돌리기 화면은 지웠다(React는 markdown 단계)
    await step('옛 리비전 비교 주소 /wiki/diff/… → React 리비전 기록', async () => {
      await page.goto(B + '/wiki/diff/' + wiki + '/2/1');
      await page.waitForURL('**/app/wikis/' + wiki + '/revisions');
      await page.getByRole('table').first().waitFor();
      console.log('     이동 ' + page.url().replace(B, ''));
    });
    await step('관리자: 가입 승인 (45: React 회원 화면, 승인 대기 → 관리 창 승인 버튼, fetch POST)', async () => {
      await page.goto(B + '/admin/user');
      await page.waitForURL('**/app/admin/users');
      await page.getByLabel('상태').selectOption('pending');
      await page.getByRole('button', { name: '찾기' }).click();
      await page.getByRole('button', { name: 'r026@taswiki.test', exact: true }).click();
      const dialog = page.getByRole('dialog', { name: '회원 관리' });
      const [res] = await Promise.all([waitRes(page, `/api/admin/users/${newUser}/approve`), dialog.getByRole('button', { name: '승인', exact: true }).click()]);
      console.log('     approve: ' + res.status());
      await dialog.getByRole('button', { name: '비밀번호 초기화' }).waitFor();
      await page.keyboard.press('Escape');
    });
    // 48: 옛 화면 로그아웃(GliderWiki.logout)은 jQuery와 함께 지웠다. React 헤더의 로그아웃(POST /logout)
    await step('React 헤더 로그아웃 (POST) → 로그인 화면', async () => {
      await page.goto(B + '/app/dashboard');
      await Promise.all([page.waitForURL(atLogin, { timeout: 15000 }), clickLogout(page)]);
      const r = await page.goto(B + '/dashboard');
      console.log('     로그아웃 뒤 /dashboard → ' + page.url().replace(B, ''));
    });
    await step('승인된 새 회원 로그인', () => login(page, 'r026@taswiki.test'));
    await step('열려 있던 화면: 다른 탭에서 로그인해 토큰이 바뀐 뒤 AJAX', async () => {
      const page2 = await ctx.newPage();
      track(page2, 'tab2');
      await page2.goto(B + '/dashboard');
      await page.goto(B + '/app/dashboard'); // 48: React 화면(보낼 때마다 쿠키의 토큰을 읽는다)
      await page.waitForURL('**/app/dashboard');
      const before = await cookieToken(ctx);
      // 다른 탭에서 로그아웃하고 다시 로그인(토큰 교체)
      await page2.waitForURL('**/app/dashboard');
      await Promise.all([page2.waitForURL(atLogin), clickLogout(page2)]);
      await login(page2, 'r026@taswiki.test');
      const after = await cookieToken(ctx);
      const res = (await appFetch(page, 'POST', '/api/wikis/1/agree')).split(' ')[0];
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
    await step('관리자: 회원 관리 창의 비밀번호 초기화 (45: React, 확인 창, fetch POST)', async () => {
      await page.goto(B + '/app/admin/users');
      await page.getByLabel('아이디·닉네임·이름').fill('r026');
      await page.getByRole('button', { name: '찾기' }).click();
      await page.getByRole('button', { name: 'r026@taswiki.test', exact: true }).click();
      await page.getByRole('dialog', { name: '회원 관리' }).getByRole('button', { name: '비밀번호 초기화' }).click();
      const confirm = page.getByRole('dialog', { name: '비밀번호 초기화' });
      const [res] = await Promise.all([waitRes(page, `/api/admin/users/${newUser}/password-reset`), confirm.getByRole('button', { name: '초기화' }).click()]);
      const body = await res.json();
      temp = (body.data && body.data.tempPassword) || '';
      await page.locator('code[aria-label="임시 비밀번호"]').waitFor();
      const shown = await page.locator('code[aria-label="임시 비밀번호"]').textContent();
      console.log('     password-reset: ' + res.status() + ', 임시 비밀번호 ' + temp.length + '자, 창에 보임 ' + (shown === temp));
    });
    const ctx2 = await browser.newContext();
    const user = await ctx2.newPage();
    user.setDefaultTimeout(15000);
    track(user, 'reset');
    await step('임시 비밀번호로 로그인 → 변경 화면으로 이동', async () => {
      // 40: 변경 화면은 React(/app/my/password)
      await login(user, 'r026@taswiki.test', temp, '**/app/my/password');
      await user.getByText('비밀번호를 바꿔야 합니다').waitFor();
      await user.goto(B + '/dashboard');
      await user.waitForURL('**/app/my/password');
      const api = await user.evaluate(async () => (await fetch('/api/me/profile')).status);
      const blocked = await user.evaluate(async () => (await fetch('/api/dashboard')).status);
      console.log('     /dashboard → ' + user.url().replace(B, '') + ', /api/me/profile ' + api + ', /api/dashboard ' + blocked);
      if (api !== 403 || blocked !== 403) throw new Error('강제 변경 중에 다른 API가 열림');
    });
    await step('비밀번호 변경 (React 화면, fetch POST /api/me/password) → 대시보드', async () => {
      await user.getByLabel(/^현재 비밀번호/).fill(temp);
      await user.getByLabel(/^새 비밀번호$|^새 비밀번호 */).first().fill('r034newpass');
      await user.getByLabel(/새 비밀번호 확인/).fill('r034newpass');
      const [res] = await Promise.all([waitRes(user, '/api/me/password'), user.getByRole('button', { name: '변경' }).click()]);
      console.log('     password: ' + res.status()); // 바로 화면을 옮겨 본문은 읽지 않는다
      await user.waitForURL('**/app/dashboard', { timeout: 15000 });
      // 위에서 일부러 부른 API의 403(강제 변경 중)은 오류에서 뺀다
      for (let i = errors.length - 1; i >= 0; i--) if (errors[i].startsWith('reset ') && errors[i].includes('status of 403')) errors.splice(i, 1);
    });
    await step('새 비밀번호로 다시 로그인', async () => {
      // 40: React 헤더의 로그아웃 버튼(POST /logout)
      await Promise.all([user.waitForURL(atLogin), clickLogout(user)]);
      await fillLogin(user, 'r026@taswiki.test', 'r034newpass');
      await Promise.all([user.waitForURL('**/app/dashboard', { timeout: 15000 }), loginButton(user).click()]);
    });
  }

  if (phase === 'react') {
    // R-019 (2026-11-24): React 화면(/app). /user/favorite → /app/favorites, fetch로 넣은 즐겨찾기를 React에서 지움(48 전에는 JSP AJAX)(fetch + X-XSRF-TOKEN),
    // 화면 안 이동·404, 로그아웃(POST /logout), 비로그인으로 열면 로그인 뒤 원래 주소로 돌아옴. 앱이 화면 빌드를 포함해 떠 있어야 한다
    track(page, 'user');
    await step('로그인', () => login(page, 'user@taswiki.local'));
    // 48: 옛 화면 스크립트(jQuery)를 지워 React 클라이언트와 같은 fetch로 공간 즐겨찾기를 넣는다(화면에서 지우는 단계의 준비)
    await step('fetch로 공간 즐겨찾기 추가 (POST /api/spaces/1/favorite)', async () => {
      console.log('     favorite: ' + await appFetch(page, 'POST', '/api/spaces/1/favorite'));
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
      // 46: 헤더는 메뉴 데이터로 그린다(50·V11: 내 정보 › 즐겨찾기목록조회)
      await page.getByRole('navigation', { name: '주 메뉴' }).getByRole('button', { name: '내 정보' }).click();
      await page.getByRole('menuitem', { name: '즐겨찾기목록조회' }).click();
      await page.getByRole('heading', { name: '즐겨찾기 목록' }).waitFor();
      console.log('     ' + page.url().replace(B, '') + ', 새로고침 없음 ' + (await page.evaluate(() => window.__noReload === true)));
    });
    await step('로그아웃 (POST /logout) → 로그인 화면', async () => {
      await Promise.all([page.waitForURL(atLogin), clickLogout(page)]);
    });
    await step('비로그인으로 /app/favorites → 로그인 → 원래 주소로', async () => {
      await page.goto(B + '/app/favorites');
      console.log('     비로그인 → ' + page.url().replace(B, ''));
      await page.waitForURL('**/app/login');
      await fillLogin(page, 'user@taswiki.local', 'taswiki1234');
      await Promise.all([page.waitForURL('**/app/favorites', { timeout: 15000 }), loginButton(page).click()]);
      await page.getByRole('heading', { name: '즐겨찾기 목록' }).waitFor();
    });
  }

  if (phase === 'markdown') {
    // R-016 (2026-11-25, 31): React 위키 화면. 새 문서 주소 → 작성 화면, CodeMirror 입력·툴바, 미리보기(Mermaid SVG),
    // 저장 → 보기(표·알림·Mermaid, 위험한 원문이 실행되지 않음), 댓글, 즐겨찾기, 옛 주소 이동, 수정, 다른 탭 저장 뒤 409 안내
    track(page, 'user');
    let wiki = 0;
    const editor = p => p.getByRole('textbox', { name: '본문(마크다운)' });
    const preview = p => p.getByLabel('미리보기 영역');
    await step('로그인', () => login(page, 'user@taswiki.local'));
    await step('새 문서 주소 /wiki/new/1 → React 작성 화면', async () => {
      await page.goto(B + '/wiki/new/1');
      await page.waitForURL('**/app/spaces/1/wikis/new');
      await page.getByRole('heading', { name: '새 위키' }).waitFor();
    });
    await step('CodeMirror 입력과 툴바(알림 블록·Mermaid)', async () => {
      await page.getByRole('textbox', { name: '제목' }).fill('r016 브라우저 문서');
      await editor(page).click();
      await editor(page).fill('# 개요\n\n| 이름 | 값 |\n|---|---:|\n| 가 | 1 |\n\n- [x] 끝남\n\n<img src=x onerror="window.__xss=1"> <script>window.__xss=2</script>\n\n');
      await page.keyboard.press('Control+End');
      await page.getByRole('button', { name: '알림 블록' }).click();
      await page.getByRole('menuitem', { name: '경고 (WARNING)' }).click();
      await page.keyboard.press('Control+End');
      await page.getByRole('button', { name: 'Mermaid 다이어그램' }).click();
      const text = await page.locator('.cm-content').innerText();
      console.log('     원문에 알림 ' + text.includes('> [!WARNING]') + ', mermaid ' + text.includes('```mermaid'));
    });
    await step('미리보기: 표·알림·Mermaid SVG, 위험한 속성 없음', async () => {
      await preview(page).locator('.mermaid-diagram svg').waitFor();
      const r = await preview(page).evaluate(el => ({
        table: !!el.querySelector('table'), alert: !!el.querySelector('.markdown-alert-warning'),
        task: !!el.querySelector('input[type=checkbox][checked]'), onerror: el.innerHTML.includes('onerror'), script: !!el.querySelector('script'),
      }));
      console.log('     ' + JSON.stringify(r));
      if (!r.table || !r.alert || r.onerror || r.script) throw new Error('미리보기 결과가 다름');
    });
    await step('저장 → 보기 화면', async () => {
      const [res] = await Promise.all([waitRes(page, '/api/spaces/1/wikis'), page.getByRole('button', { name: '저장' }).click()]);
      wiki = (await res.json()).data.wikiIdx;
      await page.waitForURL('**/app/wikis/' + wiki);
      await page.getByRole('heading', { level: 1, name: 'r016 브라우저 문서' }).waitFor();
      await page.locator('.markdown-body .mermaid-diagram svg').waitFor();
      const xss = await page.evaluate(() => window.__xss === undefined);
      console.log('     위키 ' + wiki + ', Mermaid SVG 있음, 위험한 원문 실행 안 됨 ' + xss);
      if (!xss) throw new Error('원문 스크립트가 실행됨');
    });
    await step('댓글 쓰기·수정 (fetch POST·PUT)', async () => {
      await page.getByRole('textbox', { name: '댓글 쓰기' }).fill('<b>r016 댓글</b>');
      await Promise.all([waitRes(page, `/api/wikis/${wiki}/comments`), page.getByRole('button', { name: '댓글 등록' }).click()]);
      await page.getByText('<b>r016 댓글</b>').waitFor();
      await page.getByLabel('댓글', { exact: true }).getByRole('button', { name: '수정' }).first().click();
      await page.getByRole('textbox', { name: '댓글 수정' }).fill('r016 댓글 수정');
      await Promise.all([waitRes(page, `/api/wikis/${wiki}/comments/`), page.getByLabel('댓글', { exact: true }).getByRole('button', { name: '저장' }).click()]);
      await page.getByText('r016 댓글 수정').waitFor();
    });
    await step('즐겨찾기 (fetch POST)', async () => {
      await Promise.all([waitRes(page, `/api/wikis/${wiki}/favorite`), page.getByRole('button', { name: '즐겨찾기' }).click()]);
      await page.getByText('즐겨찾기에 넣었습니다.').waitFor();
    });
    await step('옛 주소 /wiki/{번호}·/wiki/edit/{번호} → React 화면', async () => {
      await page.goto(B + '/wiki/' + wiki);
      await page.waitForURL('**/app/wikis/' + wiki);
      await page.goto(B + '/wiki/edit/' + wiki);
      await page.waitForURL('**/app/wikis/' + wiki + '/edit');
      await page.getByRole('heading', { name: '위키 수정' }).waitFor();
    });
    await step('수정 저장 → 리비전 2', async () => {
      await editor(page).fill('# 개요\n\n수정한 본문');
      await page.getByRole('textbox', { name: '수정 사유' }).fill('r016 수정');
      await Promise.all([waitRes(page, `/api/wikis/${wiki}`), page.getByRole('button', { name: '저장' }).click()]);
      await page.waitForURL('**/app/wikis/' + wiki);
      await page.getByText(/리비전 2/).waitFor();
    });
    await step('다른 탭이 먼저 저장하면 409 안내, 쓴 내용은 남음', async () => {
      const other = await ctx.newPage();
      track(other, 'user2');
      await page.goto(B + `/app/wikis/${wiki}/edit`);
      await other.goto(B + `/app/wikis/${wiki}/edit`);
      await editor(other).fill('다른 탭의 본문');
      await Promise.all([waitRes(other, `/api/wikis/${wiki}`), other.getByRole('button', { name: '저장' }).click()]);
      await other.waitForURL('**/app/wikis/' + wiki);
      await editor(page).fill('늦게 쓴 본문');
      const [res] = await Promise.all([waitRes(page, `/api/wikis/${wiki}`), page.getByRole('button', { name: '저장' }).click()]);
      await page.getByRole('dialog', { name: '다른 사용자가 먼저 저장했습니다' }).waitFor();
      await page.getByRole('button', { name: '계속 편집' }).click();
      const kept = (await page.locator('.cm-content').innerText()).includes('늦게 쓴 본문');
      console.log('     늦은 저장 ' + res.status() + ', 쓴 내용 남음 ' + kept);
      await other.close();
    });
    // 32: 첨부(multipart fetch + CSRF 헤더), HTML 저장(Mermaid SVG·이미지 data URI), 템플릿, 하위 글, 리비전 비교·되돌리기
    await step('첨부: 이미지를 올려 본문에 넣고 저장 → 보기에서 이미지·첨부 목록', async () => {
      await page.goto(B + `/app/wikis/${wiki}/edit`);
      await page.getByRole('heading', { name: '위키 수정' }).waitFor();
      await editor(page).fill('# 첨부\n\n```mermaid\ngraph TD\n  A-->B\n```\n\n');
      await page.keyboard.press('Control+End');
      await Promise.all([waitRes(page, '/api/uploads'), page.locator('input[type=file]').setInputFiles(PNG)]);
      await page.locator('.cm-content').getByText('/api/files/').waitFor();
      const text = await page.locator('.cm-content').innerText();
      if (!/!\[csrf-check\.png\]\(\/api\/files\/[0-9-]+\.png\)/.test(text)) throw new Error('본문에 이미지 문법 없음: ' + text.slice(-80));
      await Promise.all([waitRes(page, `/api/wikis/${wiki}`), page.getByRole('button', { name: '저장' }).click()]);
      await page.waitForURL('**/app/wikis/' + wiki);
      const img = page.locator('.markdown-body img[src^="/api/files/"]');
      await img.waitFor();
      await page.waitForFunction(() => { const i = document.querySelector('.markdown-body img[src^="/api/files/"]'); return i && i.complete && i.naturalWidth > 0; });
      await page.getByLabel('첨부', { exact: true }).getByRole('link', { name: 'csrf-check.png' }).waitFor();
      console.log('     이미지 보임, 첨부 목록 있음');
    });
    await step('HTML 저장: Mermaid SVG와 이미지(data URI)가 든 파일', async () => {
      await page.locator('.markdown-body .mermaid-diagram svg').waitFor();
      const [download] = await Promise.all([page.waitForEvent('download'), (await wikiMenu(page, 'HTML 저장')).click()]);
      const html = fs.readFileSync(await download.path(), 'utf8');
      // 59: 화면 전용 "크게 보기" 버튼은 파일에 넣지 않는다
      const r = { name: download.suggestedFilename(), svg: html.includes('<svg'), dataImage: html.includes('data:image/png;base64,'), script: html.includes('<script'), zoomButton: html.includes('mermaid-zoom') };
      console.log('     ' + JSON.stringify(r));
      if (!r.svg || !r.dataImage || r.script || r.zoomButton) throw new Error('HTML 파일 내용이 다름');
    });
    await step('템플릿: 지금 본문을 템플릿으로 저장 → 넣기 → 지우기', async () => {
      await page.goto(B + '/app/spaces/1/wikis/new');
      await editor(page).fill('## r032 템플릿 본문\n');
      await page.getByRole('button', { name: '템플릿' }).click();
      const dialog = page.getByRole('dialog', { name: '템플릿' });
      await dialog.getByRole('textbox', { name: '지금 본문을 템플릿으로 저장' }).fill('r032 브라우저 템플릿');
      await Promise.all([waitRes(page, '/api/markdown/templates'), dialog.getByRole('button', { name: '템플릿으로 저장' }).click()]);
      const row = dialog.getByLabel('템플릿 r032 브라우저 템플릿');
      await row.waitFor();
      await editor(page).fill('');
      await row.getByRole('button', { name: '넣기' }).click();
      await page.locator('.cm-content').getByText('r032 템플릿 본문').waitFor();
      await page.getByRole('button', { name: '템플릿' }).click();
      await Promise.all([waitRes(page, '/api/markdown/templates/'), dialog.getByLabel('템플릿 r032 브라우저 템플릿').getByRole('button', { name: '지우기' }).click()]);
      await dialog.getByLabel('템플릿 r032 브라우저 템플릿').waitFor({ state: 'detached' });
    });
    await step('하위 글 쓰기 → 부모 아래 저장', async () => {
      await page.goto(B + '/app/wikis/' + wiki);
      await (await wikiMenu(page, '하위 글 쓰기')).click();
      await page.getByRole('heading', { name: '하위 글 쓰기' }).waitFor();
      await page.getByRole('textbox', { name: '제목' }).fill('r032 하위 글');
      await editor(page).fill('하위 글 본문');
      const [res] = await Promise.all([waitRes(page, '/api/spaces/1/wikis'), page.getByRole('button', { name: '저장', exact: true }).click()]);
      const child = (await res.json()).data.wikiIdx;
      await page.waitForURL('**/app/wikis/' + child);
      console.log('     하위 글 ' + child + ', 요청 parentIdx ' + JSON.parse(res.request().postData()).parentIdx);
    });
    await step('옛 리비전 주소 → React 리비전 기록: 비교·되돌리기', async () => {
      await page.goto(B + '/wiki/engine/' + wiki);
      await page.waitForURL('**/app/wikis/' + wiki + '/revisions');
      await page.getByLabel('리비전 비교').waitFor();
      const summary = await page.getByLabel('리비전 비교').locator('p').first().innerText();
      const row = page.getByRole('table', { name: '리비전 목록' }).getByRole('row').filter({ has: page.getByRole('cell', { name: /^1( |$)/ }) });
      await row.getByRole('button', { name: '되돌리기' }).click();
      const [res] = await Promise.all([waitRes(page, '/revisions/1/restore'), page.getByRole('dialog', { name: '리비전 되돌리기' }).getByRole('button', { name: '되돌리기' }).click()]);
      await page.waitForURL('**/app/wikis/' + wiki);
      await page.getByRole('heading', { level: 1, name: 'r016 브라우저 문서' }).waitFor();
      console.log('     ' + summary + ' / 되돌리기 ' + res.status() + ' → 리비전 ' + (await res.json()).data.revision);
    });
  }

  if (phase === 'lists') {
    // 34 (2026-11-25, R-019 9-1·R-049): 내 위키·검색·키워드·템플릿 React 화면, JSP 헤더 검색창 → React 검색, 옛 주소 이동, 하단 홍보 링크 없음
    track(page, 'user');
    let wiki = 0;
    // 41: JSP 하단 홍보 링크 확인은 main 단계(옛 편집기 화면)로 옮겼다(로그인한 JSP 첫 화면이 없어짐)
    await step('로그인', () => login(page, 'user@taswiki.local'));
    await step('시험 문서(태그 r034 브라우저) 만들기 (React 작성 화면, API)', async () => {
      const res = await page.evaluate(async () => {
        const token = decodeURIComponent((document.cookie.match(/XSRF-TOKEN=([^;]+)/) || [])[1] || '');
        const r = await fetch('/api/spaces/1/wikis', { method: 'POST', headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': token },
          body: JSON.stringify({ title: 'r034 브라우저 회의록', markdown: '목록 화면 확인', tags: ['r034 브라우저'] }) });
        return r.status + ' ' + (await r.text());
      });
      wiki = Number((res.match(/"wikiIdx":(\d+)/) || [])[1]);
      console.log('     ' + res.slice(0, 80));
    });
    // 48: JSP 헤더 검색창은 지웠다. 옛 검색 주소(/search?qry=, 북마크·옛 링크)는 React 검색으로 이동한다
    await step('옛 검색 주소 /search?qry= → React 검색 결과 → 보기', async () => {
      await page.goto(B + '/search?qry=' + encodeURIComponent('회의록'));
      await page.waitForURL('**/app/search?q=*');
      await page.getByText(/"회의록" 검색 결과/).waitFor();
      await page.getByRole('link', { name: 'r034 브라우저 회의록' }).click();
      await page.waitForURL('**/app/wikis/' + wiki);
      await page.getByRole('heading', { name: 'r034 브라우저 회의록' }).first().waitFor();
    });
    await step('React 헤더 검색창 (화면 안 이동)', async () => {
      await page.evaluate(() => { window.__noReload = true; });
      await page.getByRole('textbox', { name: '검색어 입력' }).fill('목록 화면');
      await page.getByRole('textbox', { name: '검색어 입력' }).press('Enter');
      await page.getByRole('link', { name: 'r034 브라우저 회의록' }).waitFor();
      console.log('     ' + page.url().replace(B, '') + ', 새로고침 없음 ' + (await page.evaluate(() => window.__noReload === true)));
    });
    await step('메뉴 /wiki/mywiki → React 내 위키 목록', async () => {
      await page.goto(B + '/wiki/mywiki');
      await page.waitForURL('**/app/my/wikis');
      await page.getByRole('heading', { name: '내 위키 목록' }).waitFor();
      await page.getByRole('link', { name: 'r034 브라우저 회의록' }).waitFor();
    });
    await step('키워드: /space/tag → React, 태그 고르기 → 그 태그의 위키', async () => {
      await page.goto(B + '/space/tag');
      await page.waitForURL('**/app/tags');
      await page.getByText('r034 브라우저 (1)').click();
      await page.getByRole('heading', { name: '"r034 브라우저" 키워드의 위키' }).waitFor();
      await page.getByRole('link', { name: 'r034 브라우저 회의록' }).waitFor();
      console.log('     ' + decodeURIComponent(page.url().replace(B, '')));
    });
    await step('템플릿: /template → React 작성, 저장 → 보기(서버가 그린 본문)', async () => {
      await page.goto(B + '/template');
      await page.waitForURL('**/app/templates/new');
      await page.getByRole('textbox', { name: '템플릿 이름' }).fill('r034 브라우저 템플릿');
      const editor = page.getByRole('textbox', { name: '본문(마크다운)' });
      await editor.click();
      await page.keyboard.type('## 안건\n\n- 하나');
      await page.getByLabel('미리보기 영역').getByRole('heading', { name: '안건' }).waitFor();
      const [res] = await Promise.all([waitRes(page, '/api/markdown/templates'), page.getByRole('button', { name: '저장' }).click()]);
      console.log('     templates POST: ' + res.status());
      await page.waitForURL(/\/app\/templates\/\d+$/);
      await page.getByLabel('템플릿 본문').getByRole('heading', { name: '안건' }).waitFor();
    });
    await step('템플릿: /template/list → React 목록에서 삭제 (fetch DELETE, 확인 모달)', async () => {
      await page.goto(B + '/template/list');
      await page.waitForURL('**/app/templates');
      await page.getByRole('button', { name: 'r034 브라우저 템플릿 삭제' }).click();
      const [res] = await Promise.all([waitRes(page, '/api/markdown/templates/'), page.getByRole('button', { name: '지우기' }).click()]);
      console.log('     templates DELETE: ' + res.status());
      await page.getByRole('link', { name: 'r034 브라우저 템플릿', exact: true }).waitFor({ state: 'detached' });
    });
  }

  if (phase === 'spaces') {
    // 35 (2026-11-25, R-019 9-2): 공간 목록·메인·정보 React 화면, 위키 트리 페이지(57부터 10개씩을 골라서), 403 화면의 가입 신청, 옛 주소 이동
    // 관리자가 비공개 공간(공간 만들기 API, 36. 35 때는 옛 JSP 저장 POST /space/create였다)과 공간 1의 시험 위키(맨 위 11개 + 하위 1개, API)를 만든다
    track(page, 'admin');
    const api = (p, method, body, form) => page.evaluate(async ([p, method, body, form]) => {
      const token = decodeURIComponent((document.cookie.match(/XSRF-TOKEN=([^;]+)/) || [])[1] || '');
      const headers = { 'X-XSRF-TOKEN': token, 'Content-Type': form ? 'application/x-www-form-urlencoded' : 'application/json' };
      const r = await fetch(p, { method, headers, body: form ? body : JSON.stringify(body), redirect: 'manual' });
      return { status: r.status, text: await r.text() };
    }, [p, method, body, form]);
    let privateIdx = 0;
    let firstRoot = 0;
    await step('관리자: 비공개 공간 만들기 (공간 만들기 API POST /api/spaces)', async () => {
      await login(page, 'admin@taswiki.local');
      const r = await api('/api/spaces', 'POST', { name: 'r035 비공개', description: 'r035', exposed: false, viewPrivacy: 'USER', editPrivacy: 'USER', viewUsers: [], editUsers: [] });
      const owned = JSON.parse((await api('/api/spaces?scope=owned', 'GET')).text).data;
      privateIdx = (owned.find(s => s.name === 'r035 비공개') || {}).spaceIdx || 0;
      console.log('     create ' + r.status + ', 비공개 공간 ' + privateIdx);
      if (!privateIdx) throw new Error('비공개 공간을 만들지 못함');
    });
    await step('관리자: 공간 1에 시험 위키 맨 위 11개 + 하위 1개 (API)', async () => {
      for (let i = 1; i <= 11; i++) {
        const r = await api('/api/spaces/1/wikis', 'POST', { title: `r035 문서 ${String(i).padStart(2, '0')}`, markdown: 'r035', tags: [] });
        if (i === 1) firstRoot = Number((r.text.match(/"wikiIdx":(\d+)/) || [])[1]);
      }
      // 하위 문서를 1초 넘게 뒤에 만들어 그 글타래가 가장 최근에 바뀐 묶음(1페이지 맨 위)이 되게 한다(같은 초면 번호 순)
      await page.waitForTimeout(1100);
      const c = await api('/api/spaces/1/wikis', 'POST', { title: 'r035 하위 문서', markdown: 'r035', tags: [], parentIdx: firstRoot });
      console.log('     첫 문서 ' + firstRoot + ', 하위 ' + c.status);
    });
    await step('관리자: /space/main/{비공개} → React 메인, 관리 버튼(공간 설정·가입 관리)', async () => {
      await page.goto(B + '/space/main/' + privateIdx);
      await page.waitForURL('**/app/spaces/' + privateIdx);
      await page.getByRole('heading', { name: 'r035 비공개' }).waitFor();
      await page.getByRole('link', { name: '공간 설정' }).waitFor();
      await page.getByRole('link', { name: '가입 관리' }).waitFor();
      await page.getByText('등록된 위키가 없습니다.').waitFor();
    });

    const userCtx = await browser.newContext();
    const user = await userCtx.newPage();
    user.setDefaultTimeout(15000);
    track(user, 'user');
    await step('회원: 메뉴 주소 /space → React 공간 목록, 탭 바꾸기(가입한·개설한)', async () => {
      await login(user, 'user@taswiki.local');
      await user.goto(B + '/space');
      await user.waitForURL('**/app/spaces');
      await user.getByRole('link', { name: '기본공간' }).waitFor();
      if (await user.getByRole('link', { name: 'r035 비공개' }).count()) throw new Error('볼 수 없는 공간이 목록에 있음');
      await user.getByRole('tab', { name: '개설한 공간' }).click();
      await user.getByText('개설한 공간이 없습니다.').waitFor();
      await user.getByRole('tab', { name: '전체 공간' }).click();
    });
    await step('회원: 즐겨찾기 별 (fetch POST + X-XSRF-TOKEN) → 해제 (DELETE)', async () => {
      const [r1] = await Promise.all([waitRes(user, '/api/spaces/1/favorite'), user.getByRole('button', { name: '기본공간 즐겨찾기 추가' }).click()]);
      await user.getByRole('button', { name: '기본공간 즐겨찾기 해제' }).waitFor();
      const [r2] = await Promise.all([waitRes(user, '/api/favorites/SPACE/1'), user.getByRole('button', { name: '기본공간 즐겨찾기 해제' }).click()]);
      await user.getByRole('button', { name: '기본공간 즐겨찾기 추가' }).waitFor();
      console.log('     POST ' + r1.status() + ', DELETE ' + r2.status());
    });
    await step('회원: 공간 메인 → 위키 트리(10개씩 고름, 하위 문서) → 2페이지', async () => {
      await user.getByRole('link', { name: '기본공간' }).click();
      await user.waitForURL('**/app/spaces/1');
      const tree = user.getByRole('list', { name: '위키 트리' });
      // R-081: 하위 문서는 처음에 접혀 있어 부모의 펼치기 단추를 누른다
      await user.getByRole('button', { name: 'r035 문서 01 하위 문서 펼치기' }).click();
      await tree.getByRole('link', { name: 'r035 하위 문서' }).waitFor();
      // 57: 처음 값은 20(맨 위 11개가 한 페이지)이라 10개씩을 고른다
      await user.getByRole('combobox', { name: '한 번에 볼 개수' }).selectOption('10');
      await user.getByRole('button', { name: '2페이지' }).waitFor();
      const first = await tree.getByRole('link').allTextContents();
      await user.getByRole('button', { name: '2페이지' }).click();
      await tree.getByRole('link', { name: 'r035 문서 02' }).waitFor({ state: 'detached' }).catch(() => {});
      const second = await tree.getByRole('link').allTextContents();
      console.log('     1페이지 ' + first.length + '개(하위 포함), 2페이지 ' + JSON.stringify(second));
      if (first.filter(t => /^r035 문서/.test(t)).length !== 10) throw new Error('1페이지 맨 위 문서가 10개가 아님');
    });
    await step('회원: 트리의 위키 → React 보기 → 공간 링크로 메인 복귀(화면 안 이동)', async () => {
      await user.getByRole('button', { name: '1페이지' }).click();
      await user.getByRole('list', { name: '위키 트리' }).getByRole('link', { name: 'r035 문서 01', exact: true }).waitFor();
      const expand = user.getByRole('button', { name: 'r035 문서 01 하위 문서 펼치기' });
      if (await expand.count()) await expand.click();
      await user.getByRole('link', { name: 'r035 하위 문서' }).click();
      await user.waitForURL(/\/app\/wikis\/\d+$/);
      await user.getByRole('link', { name: '기본공간' }).first().click();
      await user.waitForURL('**/app/spaces/1');
    });
    await step('회원: 공간 정보 (/space/1 → /app/spaces/1/info)', async () => {
      await user.goto(B + '/space/1');
      await user.waitForURL('**/app/spaces/1/info');
      await user.getByText('위키를 볼 수 있는 사람').waitFor();
    });
    await step('회원: 옛 주소 /space/entryList·/space/openList → 탭', async () => {
      await user.goto(B + '/space/entryList');
      await user.waitForURL('**/app/spaces?scope=joined');
      await user.goto(B + '/space/openList');
      await user.waitForURL('**/app/spaces?scope=owned');
    });
    await step('회원: 볼 수 없는 공간 → 403 안내 → 가입 신청 (fetch POST)', async () => {
      await user.goto(B + '/space/main/' + privateIdx);
      await user.waitForURL('**/app/spaces/' + privateIdx);
      await user.getByText('이 공간을 볼 권한이 없습니다').waitFor();
      if (await user.getByText('r035 비공개').count()) throw new Error('볼 수 없는 공간 이름이 보임');
      const [r] = await Promise.all([waitRes(user, '/join-requests'), user.getByRole('button', { name: '가입 신청' }).click()]);
      await user.getByText('가입 신청을 보냈습니다.').waitFor();
      console.log('     join-requests ' + r.status());
    });
    // 403 화면은 일부러 낸 것이라 오류에서 뺀다(브라우저가 실패한 자원으로 기록한다)
    for (let i = errors.length - 1; i >= 0; i--) if (errors[i].includes('status of 403')) errors.splice(i, 1);
    await userCtx.close();
  }

  if (phase === 'spacemanage') {
    // 36 (2026-11-25, R-019 9-2): 공간 만들기·설정·로고·가입 관리 React 화면, 그룹 공개 공간의 가입 승인(회원 행 인정), 옛 주소 이동
    track(page, 'admin');
    let spaceIdx = 0;
    await step('관리자: 메뉴 주소 /space/form → React 만들기, 그룹 공개(그룹 없음)·구성원 수정으로 만들기 (fetch POST)', async () => {
      await login(page, 'admin@taswiki.local');
      await page.goto(B + '/space/form');
      await page.waitForURL('**/app/spaces/new');
      await page.getByRole('textbox', { name: '공간 이름' }).fill('r036 공간');
      await page.getByRole('region', { name: '위키를 볼 수 있는 사람' }).getByRole('radio', { name: '그룹 지정' }).check();
      await page.getByRole('region', { name: '위키를 만들고 고칠 수 있는 사람' }).getByRole('radio', { name: '구성원 지정' }).check();
      const [res] = await Promise.all([waitRes(page, '/api/spaces'), page.getByRole('button', { name: '만들기' }).click()]);
      await page.waitForURL(/\/app\/spaces\/\d+\/settings$/);
      spaceIdx = Number(page.url().match(/spaces\/(\d+)\/settings/)[1]);
      console.log('     POST ' + res.status() + ', 공간 ' + spaceIdx);
    });
    await step('관리자: 설정 화면에서 로고 올리기 (multipart fetch, 토큰은 헤더)', async () => {
      await page.getByRole('region', { name: '로고' }).waitFor();
      const [res] = await Promise.all([waitRes(page, '/logo'), page.locator('input[type=file]').setInputFiles(PNG)]);
      await page.getByText('로고를 바꿨습니다.').waitFor();
      await page.waitForFunction(() => /\/resource\/real\/space\//.test(document.querySelector('img[alt="공간 로고"]')?.getAttribute('src') || ''));
      console.log('     logo ' + res.status());
    });

    const userCtx = await browser.newContext();
    const user = await userCtx.newPage();
    user.setDefaultTimeout(15000);
    track(user, 'user');
    await step('회원: 그룹 공개 공간(볼 수 없음) → 403 안내 → 가입 신청', async () => {
      await login(user, 'user@taswiki.local');
      await user.goto(B + '/app/spaces/' + spaceIdx);
      await user.getByText('이 공간을 볼 권한이 없습니다').waitFor();
      await Promise.all([waitRes(user, '/join-requests'), user.getByRole('button', { name: '가입 신청' }).click()]);
      await user.getByText('가입 신청을 보냈습니다.').waitFor();
    });
    await step('관리자: /space/joinManage/{공간} → React 가입 관리 → 승인 (fetch PUT)', async () => {
      await page.goto(B + '/space/joinManage/' + spaceIdx);
      await page.waitForURL('**/app/spaces/' + spaceIdx + '/members');
      const [res] = await Promise.all([waitRes(page, '/joins/'), page.getByRole('button', { name: 'tester 승인' }).click()]);
      await page.getByText(/가입 신청을 승인했습니다/).waitFor();
      await page.getByText('대기 중인 가입 신청이 없습니다.').waitFor();
      console.log('     PUT ' + res.status());
    });
    await step('회원: 승인 뒤 그룹 공개 공간을 본다(회원 행 인정, 36 사용자 결정)', async () => {
      await user.goto(B + '/app/spaces/' + spaceIdx);
      await user.getByRole('heading', { name: 'r036 공간' }).waitFor();
      if (await user.getByRole('link', { name: '공간 설정' }).count()) throw new Error('구성원에게 공간 설정 버튼이 보임');
    });
    await step('관리자: 메인의 공간 설정 버튼 → 이름 바꿔 저장 (fetch PUT), 그룹 밖 조회 회원에 승인한 회원', async () => {
      await page.goto(B + '/app/spaces/' + spaceIdx);
      await page.getByRole('link', { name: '공간 설정' }).click();
      await page.waitForURL('**/app/spaces/' + spaceIdx + '/settings');
      await page.getByRole('region', { name: '위키를 볼 수 있는 사람' }).getByLabel(/고른 회원/).getByText('tester', { exact: true }).waitFor();
      await page.getByRole('textbox', { name: '공간 이름' }).fill('r036 공간 바꿈');
      const [res] = await Promise.all([waitRes(page, '/api/spaces/' + spaceIdx), page.getByRole('button', { name: '저장' }).click()]);
      await page.getByText('저장했습니다.').waitFor();
      console.log('     PUT ' + res.status());
    });
    await step('관리자: 옛 주소 /space/{공간}/form → React 설정', async () => {
      await page.goto(B + '/space/' + spaceIdx + '/form');
      await page.waitForURL('**/app/spaces/' + spaceIdx + '/settings');
      await page.getByRole('heading', { name: '공간 설정' }).waitFor();
    });
    // 403 안내는 일부러 낸 것이라 오류에서 뺀다
    for (let i = errors.length - 1; i >= 0; i--) if (errors[i].includes('status of 403')) errors.splice(i, 1);
    await userCtx.close();
  }

  if (phase === 'myinfo') {
    // 40 (2026-11-25, R-019 9-3): 내 정보 React 화면(프로필·사진, 공간 초대 수락, 인맥), 옛 주소 이동(/user/profile·myspace·connection·action).
    // 관리자가 구성원 공개 공간을 만들어 회원(2번)을 초대하고, 회원을 인맥으로 추가해 둔다(API)
    track(page, 'admin');
    const api = (p, method, body) => page.evaluate(async ([p, method, body]) => {
      const token = decodeURIComponent((document.cookie.match(/XSRF-TOKEN=([^;]+)/) || [])[1] || '');
      const r = await fetch(p, { method, headers: { 'X-XSRF-TOKEN': token, 'Content-Type': 'application/json' }, body: body ? JSON.stringify(body) : undefined });
      return { status: r.status, text: await r.text() };
    }, [p, method, body]);
    let sp = 0;
    await step('관리자: 구성원 공개 공간 만들기 → 회원 초대, 회원을 인맥으로 (API)', async () => {
      await login(page, 'admin@taswiki.local');
      const s = await api('/api/spaces', 'POST', { name: 'r040 초대 공간', description: '', exposed: true, viewPrivacy: 'USER', editPrivacy: 'USER', viewUsers: [], editUsers: [] });
      sp = Number((s.text.match(/"spaceIdx":(\d+)/) || [])[1]);
      const i = await api(`/api/spaces/${sp}/invites`, 'POST', { userIdxs: [2] });
      const f = await api('/api/friends', 'POST', { targetUserIdx: 2 });
      console.log('     공간 ' + sp + ', 초대 ' + i.status + ' ' + i.text.slice(0, 60) + ', 인맥 ' + f.status);
      if (!sp) throw new Error('공간을 만들지 못함');
    });

    const userCtx = await browser.newContext();
    const user = await userCtx.newPage();
    user.setDefaultTimeout(15000);
    track(user, 'user');
    let oldNick = '';
    await step('회원: /user/profile → React 프로필, 닉네임 바꿔 저장 (fetch PUT) → 헤더 닉네임', async () => {
      await login(user, 'user@taswiki.local');
      await user.goto(B + '/user/profile');
      await user.waitForURL('**/app/my/profile');
      const nick = user.getByRole('textbox', { name: /닉네임/ });
      oldNick = await nick.inputValue();
      await nick.fill('r040닉');
      const [res] = await Promise.all([waitRes(user, '/api/me/profile'), user.getByRole('button', { name: '저장' }).click()]);
      await user.getByTestId('me-nick').getByText('r040닉').waitFor();
      console.log('     PUT ' + res.status() + ', 이전 닉네임 ' + oldNick);
    });
    await step('회원: 사진 올리기 (multipart fetch, 토큰은 헤더) → 새 사진 주소', async () => {
      const [res] = await Promise.all([waitRes(user, '/api/me/photo'), user.locator('input[type=file]').setInputFiles(PNG)]);
      await user.getByText('사진을 바꿨습니다.').waitFor();
      await user.waitForFunction(() => /\/resource\/real\/profile\/2\//.test(document.querySelector('img[alt="프로필 사진"]')?.getAttribute('src') || ''));
      console.log('     photo ' + res.status());
    });
    await step('회원: /user/myspace → React 공간 가입·초대 → 초대 수락 (fetch PUT) → 공간을 볼 수 있음', async () => {
      await user.goto(B + '/user/myspace');
      await user.waitForURL('**/app/my/spaces');
      const [res] = await Promise.all([waitRes(user, '/api/space-joins/'), user.getByRole('button', { name: 'r040 초대 공간 초대 수락' }).click()]);
      await user.getByText('초대를 수락했습니다.').waitFor();
      await user.getByRole('link', { name: 'r040 초대 공간' }).click();
      await user.waitForURL('**/app/spaces/' + sp);
      await user.getByRole('heading', { name: 'r040 초대 공간' }).waitFor();
      console.log('     PUT ' + res.status());
    });
    await step('회원: /user/connection → React 내 인맥 → 나도 추가 (POST) → 삭제 (DELETE)', async () => {
      await user.goto(B + '/user/connection');
      await user.waitForURL('**/app/my/friends');
      const toMe = user.getByRole('region', { name: '나를 추가한 인맥' });
      const addBtn = toMe.getByRole('button', { name: /인맥 추가$/ }).first();
      const label = await addBtn.getAttribute('aria-label');
      const [r1] = await Promise.all([waitRes(user, '/api/friends'), addBtn.click()]);
      await toMe.getByText('서로 인맥').first().waitFor();
      const who = label.replace(/ 인맥 추가$/, '');
      const [r2] = await Promise.all([waitRes(user, '/api/friends/'), user.getByRole('region', { name: '내가 추가한 인맥' }).getByRole('button', { name: `${who} 인맥 삭제` }).click()]);
      await toMe.getByRole('button', { name: `${who} 인맥 추가` }).waitFor();
      console.log('     POST ' + r1.status() + ', DELETE ' + r2.status() + ' (' + who + ')');
    });
    await step('회원: 옛 활동 내역 /user/action → 내 위키, 닉네임 되돌리기', async () => {
      await user.goto(B + '/user/action');
      await user.waitForURL('**/app/my/wikis');
      await user.goto(B + '/app/my/profile');
      await user.getByRole('textbox', { name: /닉네임/ }).fill(oldNick);
      await Promise.all([waitRes(user, '/api/me/profile'), user.getByRole('button', { name: '저장' }).click()]);
      await user.getByTestId('me-nick').getByText(oldNick).waitFor();
    });
    await userCtx.close();
  }

  if (phase === 'dashboard') {
    // 39 (2026-11-25, R-019 9-3): 대시보드 React 화면(상자 모두, 더 보기·접기, 위키 즐겨찾기 별, 회원 이름의 인맥 추가), 옛 주소 이동.
    // 관리자가 공간 1에 위키 6개·공지 글, 구성원 공개 비공개 공간에 위키·글을 API로 만든다. 회원(구성원 아님)의 대시보드에 비공개 것이 없어야 한다
    track(page, 'admin');
    const api = (p, method, body) => page.evaluate(async ([p, method, body]) => {
      const token = decodeURIComponent((document.cookie.match(/XSRF-TOKEN=([^;]+)/) || [])[1] || '');
      const r = await fetch(p, { method, headers: { 'X-XSRF-TOKEN': token, 'Content-Type': 'application/json' }, body: body ? JSON.stringify(body) : undefined });
      return { status: r.status, text: await r.text() };
    }, [p, method, body]);
    await step('관리자: 공간 1에 위키 6개·공지 글, 비공개 공간에 위키·글 (API)', async () => {
      await login(page, 'admin@taswiki.local');
      for (let i = 1; i <= 6; i++) await api('/api/spaces/1/wikis', 'POST', { title: `r039 위키 ${i}`, markdown: 'r039 본문 ' + i, tags: [] });
      await api('/api/spaces/1/posts', 'POST', { title: 'r039 공지', text: 'r039' });
      const s = await api('/api/spaces', 'POST', { name: 'r039 비공개', description: '', exposed: true, viewPrivacy: 'USER', editPrivacy: 'USER', viewUsers: [], editUsers: [] });
      const sp = Number((s.text.match(/"spaceIdx":(\d+)/) || [])[1]);
      const w = await api(`/api/spaces/${sp}/wikis`, 'POST', { title: 'r039 비밀 위키', markdown: 'secret', tags: [] });
      const b = await api(`/api/spaces/${sp}/posts`, 'POST', { title: 'r039 비밀 글', text: 'secret' });
      console.log('     비공개 공간 ' + sp + ', 위키 ' + w.status + ', 글 ' + b.status);
      if (!sp) throw new Error('비공개 공간을 만들지 못함');
    });

    const userCtx = await browser.newContext();
    const user = await userCtx.newPage();
    user.setDefaultTimeout(15000);
    track(user, 'user');
    await step('회원: 로그인 → /dashboard → React 대시보드, 상자 모두', async () => {
      await login(user, 'user@taswiki.local');
      await user.waitForURL('**/app/dashboard');
      for (const name of ['최근 위키 목록', '최근 생성된 공간', '전체 위키', '최근 공지사항', '최근 업데이트', '랭킹', 'Keyword 목록']) {
        await user.getByRole('region', { name }).waitFor();
      }
      await user.getByRole('region', { name: '최근 위키 목록' }).getByRole('link', { name: 'r039 위키 6' }).waitFor();
      await user.getByRole('region', { name: '최근 공지사항' }).getByRole('link', { name: 'r039 공지' }).waitFor();
      await user.getByText(/총 공간 \d+개, 위키 \d+개/).waitFor();
    });
    await step('회원: 비공개 공간의 위키·글·공간 이름이 없음(R-043)', async () => {
      await user.getByRole('region', { name: '최근 업데이트' }).getByRole('link', { name: 'r039 위키 6' }).waitFor();
      const html = await user.content();
      for (const secret of ['r039 비밀 위키', 'r039 비밀 글', 'r039 비공개']) if (html.includes(secret)) throw new Error('보이면 안 됨: ' + secret);
    });
    await step('회원: 최근 위키 더 보기(GET page=2) → 접기', async () => {
      const box = user.getByRole('region', { name: '최근 위키 목록' });
      await Promise.all([user.waitForResponse(r => r.url().includes('/api/dashboard/recent-wikis?page=2')), box.getByRole('button', { name: '더 보기', exact: true }).click()]);
      await box.getByRole('link', { name: 'r039 위키 1' }).waitFor();
      await box.getByRole('button', { name: '접기', exact: true }).click(); // 85: 제목에 "접기"가 든 위키의 별 단추 이름과 겹치지 않게 정확히
      await box.getByRole('link', { name: 'r039 위키 1' }).waitFor({ state: 'detached' });
    });
    await step('회원: 위키 즐겨찾기 별 추가 (fetch POST) → 해제 (DELETE)', async () => {
      const box = user.getByRole('region', { name: '최근 위키 목록' });
      const [r1] = await Promise.all([waitRes(user, '/favorite'), box.getByRole('button', { name: 'r039 위키 6 즐겨찾기 추가' }).click()]);
      await box.getByRole('button', { name: 'r039 위키 6 즐겨찾기 해제' }).waitFor();
      const [r2] = await Promise.all([waitRes(user, '/api/favorites/WIKI/'), box.getByRole('button', { name: 'r039 위키 6 즐겨찾기 해제' }).click()]);
      await box.getByRole('button', { name: 'r039 위키 6 즐겨찾기 추가' }).waitFor();
      console.log('     POST ' + r1.status() + ', DELETE ' + r2.status());
    });
    await step('회원: 작성자 이름 메뉴 → 인맥 추가 (fetch POST /api/friends)', async () => {
      const box = user.getByRole('region', { name: '최근 위키 목록' });
      await box.getByRole('button', { name: /메뉴$/ }).first().click();
      const [res] = await Promise.all([waitRes(user, '/api/friends'), user.getByRole('menuitem', { name: '인맥 추가' }).click()]);
      console.log('     POST ' + res.status() + ' ' + (await res.text()).slice(0, 80));
    });
    await step('회원: 공지 글 → React 게시판 보기, 헤더 로고 → 대시보드', async () => {
      await user.getByRole('region', { name: '최근 공지사항' }).getByRole('link', { name: 'r039 공지' }).click();
      await user.waitForURL(/\/app\/spaces\/1\/board\/\d+$/);
      await user.getByRole('link', { name: '지방세Wiki' }).click();
      await user.waitForURL('**/app/dashboard');
    });
    await userCtx.close();
  }

  if (phase === 'board') {
    // 38 (2026-11-25, R-019 9-2): 공간 게시판 React 화면(목록·보기·쓰기·수정·삭제·댓글), 조회수 POST, 옛 주소 이동.
    // 관리자가 공간 1에 글과 댓글을 API로 남기고, 회원(글쓴이 아님·공간 관리자 아님)은 그 글에 수정·삭제 버튼이 없어야 한다
    track(page, 'admin');
    const api = (p, method, body) => page.evaluate(async ([p, method, body]) => {
      const token = decodeURIComponent((document.cookie.match(/XSRF-TOKEN=([^;]+)/) || [])[1] || '');
      const r = await fetch(p, { method, headers: { 'X-XSRF-TOKEN': token, 'Content-Type': 'application/json' }, body: body ? JSON.stringify(body) : undefined });
      return { status: r.status, text: await r.text() };
    }, [p, method, body]);
    let adminPost = 0;
    await step('관리자: 공간 1에 글·댓글 (API)', async () => {
      await login(page, 'admin@taswiki.local');
      await page.goto(B + '/app/spaces/1');
      const r = await api('/api/spaces/1/posts', 'POST', { title: 'r038 관리자 글', text: 'r038 관리자 본문' });
      adminPost = Number((r.text.match(/"postIdx":(\d+)/) || [])[1]);
      const c = await api(`/api/spaces/1/posts/${adminPost}/comments`, 'POST', { text: 'r038 관리자 댓글' });
      console.log('     POST ' + r.status + ', 글 ' + adminPost + ', 댓글 ' + c.status);
      if (!adminPost) throw new Error('글을 만들지 못함');
    });

    const userCtx = await browser.newContext();
    const user = await userCtx.newPage();
    user.setDefaultTimeout(15000);
    track(user, 'user');
    let myPost = 0;
    await step('회원: 헤더 메뉴 주소 /space/1/board → React 목록 → 글쓰기 (fetch POST)', async () => {
      await login(user, 'user@taswiki.local');
      await user.goto(B + '/space/1/board');
      await user.waitForURL('**/app/spaces/1/board');
      await user.getByRole('table', { name: '게시글 목록' }).getByRole('link', { name: 'r038 관리자 글' }).waitFor();
      await user.getByRole('link', { name: '글쓰기' }).click();
      await user.waitForURL('**/app/spaces/1/board/new');
      await user.getByRole('textbox', { name: '제목' }).fill('r038 <b>회원 글</b>');
      await user.getByRole('textbox', { name: '본문' }).fill('첫 줄\n<script>alert(1)</script>');
      const [res] = await Promise.all([waitRes(user, '/api/spaces/1/posts'), user.getByRole('button', { name: '저장' }).click()]);
      await user.waitForURL(/\/app\/spaces\/1\/board\/\d+$/);
      myPost = Number(user.url().match(/board\/(\d+)$/)[1]);
      console.log('     POST ' + res.status() + ', 글 ' + myPost);
    });
    await step('회원: 보기(본문은 글자, 조회수 POST, 내 글이라 수정·삭제 버튼)', async () => {
      const article = user.getByRole('article', { name: '게시글' });
      await article.getByText('<script>alert(1)</script>').waitFor();
      await user.waitForResponse(r => r.url().endsWith(`/posts/${myPost}/views`)).catch(() => {});
      if (await user.locator('article script').count()) throw new Error('본문의 script가 태그로 들어감');
      await article.getByRole('link', { name: '수정' }).waitFor();
      await article.getByRole('button', { name: '삭제' }).waitFor();
    });
    await step('회원: 댓글 쓰기 (fetch POST) → 수정 (PUT)', async () => {
      await user.getByRole('textbox', { name: '댓글 쓰기' }).fill('r038 회원 댓글');
      const [r1] = await Promise.all([waitRes(user, '/comments'), user.getByRole('button', { name: '댓글 등록' }).click()]);
      const mine = user.getByLabel('댓글 tester');
      await mine.getByText('r038 회원 댓글').waitFor();
      await mine.getByRole('button', { name: '수정' }).click();
      await user.getByRole('textbox', { name: '댓글 수정' }).fill('r038 회원 댓글 고침');
      const [r2] = await Promise.all([waitRes(user, '/comments/'), mine.getByRole('button', { name: '저장' }).click()]);
      await mine.getByText('r038 회원 댓글 고침').waitFor();
      console.log('     POST ' + r1.status() + ', PUT ' + r2.status());
    });
    await step('회원: 글 수정 (옛 주소 /space/1/board/{글}/form → React 수정, fetch PUT)', async () => {
      await user.goto(B + `/space/1/board/${myPost}/form`);
      await user.waitForURL(`**/app/spaces/1/board/${myPost}/edit`);
      await user.getByRole('textbox', { name: '제목' }).fill('r038 회원 글 고침');
      const [res] = await Promise.all([waitRes(user, `/api/spaces/1/posts/${myPost}`), user.getByRole('button', { name: '저장' }).click()]);
      await user.waitForURL(`**/app/spaces/1/board/${myPost}`);
      await user.getByRole('heading', { name: 'r038 회원 글 고침' }).waitFor();
      console.log('     PUT ' + res.status());
    });
    await step('회원: 관리자 글(옛 주소 /space/1/board/{글}) → 수정·삭제 버튼 없음, 관리자 댓글도 수정 없음', async () => {
      await user.goto(B + `/space/1/board/${adminPost}`);
      await user.waitForURL(`**/app/spaces/1/board/${adminPost}`);
      const article = user.getByRole('article', { name: '게시글' });
      await article.getByText('r038 관리자 본문').waitFor();
      await user.getByText('r038 관리자 댓글').waitFor();
      if (await article.getByRole('link', { name: '수정' }).count()) throw new Error('남의 글에 수정 버튼');
      if (await user.getByRole('region', { name: '댓글' }).getByRole('button', { name: '수정' }).count()) throw new Error('남의 댓글에 수정 버튼');
    });
    await step('회원: 내 글 삭제 (fetch DELETE) → 목록, 목록에서 사라짐', async () => {
      await user.goto(B + `/app/spaces/1/board/${myPost}`);
      await user.getByRole('article', { name: '게시글' }).getByRole('button', { name: '삭제' }).click();
      const [res] = await Promise.all([waitRes(user, `/api/spaces/1/posts/${myPost}`), user.getByRole('button', { name: '지우기' }).click()]);
      await user.waitForURL('**/app/spaces/1/board');
      await user.getByRole('link', { name: 'r038 관리자 글' }).waitFor();
      if (await user.getByRole('link', { name: 'r038 회원 글 고침' }).count()) throw new Error('지운 글이 목록에 있음');
      console.log('     DELETE ' + res.status());
    });
    await step('회원: 공간 메인의 게시판 버튼(화면 안 이동), 옛 글쓰기 주소 → React 쓰기', async () => {
      await user.goto(B + '/app/spaces/1');
      await user.getByRole('link', { name: '게시판' }).click();
      await user.waitForURL('**/app/spaces/1/board');
      await user.goto(B + '/space/1/board/form');
      await user.waitForURL('**/app/spaces/1/board/new');
    });
    await userCtx.close();
  }

  if (phase === 'admin') {
    // 42 (2026-11-26, R-019 9-4): 관리자 첫 화면·공간·위키·키워드·게시판 React 화면. 시드 DB에서 실행한다
    track(page, 'admin');
    const api = (p, method, body) => page.evaluate(async ([p, method, body]) => {
      const token = decodeURIComponent((document.cookie.match(/XSRF-TOKEN=([^;]+)/) || [])[1] || '');
      const r = await fetch(p, { method, headers: { 'X-XSRF-TOKEN': token, 'Content-Type': 'application/json' }, body: body ? JSON.stringify(body) : undefined });
      return { status: r.status, text: await r.text() };
    }, [p, method, body]);
    let sp = 0;
    await step('관리자: 공간·위키(태그)·글 만들기 (API)', async () => {
      await login(page, 'admin@taswiki.local');
      const s = await api('/api/spaces', 'POST', { name: 'r042 공간', description: 'r042', exposed: true, viewPrivacy: 'ALLGROUP', editPrivacy: 'ALLGROUP', viewUsers: [], editUsers: [] });
      sp = Number((s.text.match(/"spaceIdx":(\d+)/) || [])[1]);
      const w1 = await api(`/api/spaces/${sp}/wikis`, 'POST', { title: 'r042 위키 하나', markdown: 'r042 본문', tags: ['r042tag'] });
      const w2 = await api(`/api/spaces/${sp}/wikis`, 'POST', { title: 'r042 위키 둘', markdown: 'r042 본문', tags: [] });
      const b = await api(`/api/spaces/${sp}/posts`, 'POST', { title: 'r042 글', text: '<b>r042</b> 본문' });
      console.log('     공간 ' + sp + ', 위키 ' + w1.status + '·' + w2.status + ', 글 ' + b.status);
    });
    const ctx2 = await browser.newContext();
    const user = await ctx2.newPage();
    user.setDefaultTimeout(15000);
    track(user, 'user');
    await step('일반 회원: /app/admin·관리자 API는 403', async () => {
      await login(user, 'user@taswiki.local');
      const r = await user.goto(B + '/app/admin');
      const a = await user.evaluate(async () => (await fetch('/api/admin/overview')).status);
      console.log('     /app/admin ' + r.status() + ', /api/admin/overview ' + a);
      if (r.status() !== 403 || a !== 403) throw new Error('일반 회원에게 관리자 화면이 열림');
      for (let i = errors.length - 1; i >= 0; i--) if (errors[i].startsWith('user ') && errors[i].includes('status of 403')) errors.splice(i, 1);
    });
    await step('관리자: /admin/index → 첫 화면(수·방문·최근 공간·위키), React 헤더의 관리자 링크', async () => {
      await page.goto(B + '/admin/index');
      await page.waitForURL('**/app/admin');
      const stats = await page.getByLabel('전체 통계').innerText();
      await page.getByRole('link', { name: 'r042 위키 하나' }).first().waitFor();
      const href = await page.getByRole('banner').getByRole('link', { name: '관리자' }).getAttribute('href');
      console.log('     통계 ' + JSON.stringify(stats.replace(/\s+/g, ' ')) + ', 헤더 관리자 링크 ' + href);
    });
    await step('공간: /admin/space → 찾기 → 관리 창 → 이름 바꿔 저장 (fetch PUT)', async () => {
      await page.goto(B + '/admin/space');
      await page.waitForURL('**/app/admin/spaces');
      await page.getByLabel('공간 이름').fill('r042');
      await page.getByRole('button', { name: '찾기' }).click();
      await page.getByRole('button', { name: 'r042 공간 관리' }).click();
      const dialog = page.getByRole('dialog');
      await dialog.getByText('이 공간의 위키 2개').waitFor();
      await dialog.getByLabel(/^공간 이름/).fill('r042 공간 바뀜');
      const [res] = await Promise.all([waitRes(page, `/api/admin/spaces/${sp}`), dialog.getByRole('button', { name: '저장' }).click()]);
      console.log('     PUT ' + res.status());
      await page.keyboard.press('Escape');
      await page.getByRole('button', { name: 'r042 공간 바뀜 관리' }).waitFor();
    });
    await step('위키: /admin/wiki → 제목 찾기 → 상태를 준보호로 → 하나 골라 삭제', async () => {
      await page.goto(B + '/admin/wiki');
      await page.waitForURL('**/app/admin/wikis');
      await page.getByLabel('제목').fill('r042');
      await page.getByRole('button', { name: '찾기' }).click();
      await page.getByLabel('r042 위키 하나 상태').waitFor();
      const [st] = await Promise.all([waitRes(page, '/status'), page.getByLabel('r042 위키 하나 상태').selectOption('1')]);
      await page.getByLabel('r042 위키 둘 고르기').check();
      await page.getByRole('button', { name: '선택 위키 삭제' }).click();
      const [del] = await Promise.all([waitRes(page, '/api/admin/wikis?idxs='), page.getByRole('dialog').getByRole('button', { name: '지우기' }).click()]);
      await page.getByLabel('r042 위키 둘 고르기').waitFor({ state: 'detached' });
      console.log('     상태 PUT ' + st.status() + ', 삭제 DELETE ' + del.status());
    });
    await step('키워드: /admin/keyword → r042tag 삭제', async () => {
      await page.goto(B + '/admin/keyword');
      await page.waitForURL('**/app/admin/keywords');
      await page.getByRole('button', { name: 'r042tag 삭제' }).click();
      const [res] = await Promise.all([waitRes(page, '/api/admin/keywords/'), page.getByRole('dialog').getByRole('button', { name: '지우기' }).click()]);
      await page.getByRole('button', { name: 'r042tag 삭제' }).waitFor({ state: 'detached' });
      console.log('     DELETE ' + res.status());
    });
    await step('게시판: /admin/board → 공간 골라 찾기 → 본문(글자로)', async () => {
      await page.goto(B + '/admin/board');
      await page.waitForURL('**/app/admin/posts');
      await page.getByLabel('공간').selectOption(String(sp));
      await page.getByRole('button', { name: '찾기' }).click();
      await page.getByRole('button', { name: 'r042 글' }).click();
      const text = await page.getByTestId('admin-post-text').textContent();
      console.log('     본문 ' + JSON.stringify(text));
      if (!text.includes('<b>r042</b>')) throw new Error('본문이 글자로 보이지 않음');
      await page.keyboard.press('Escape');
    });
    await step('공간 삭제 (확인 창, fetch DELETE) → 목록에서 사라짐', async () => {
      await page.goto(B + '/app/admin/spaces');
      await page.getByLabel('공간 이름').fill('r042');
      await page.getByRole('button', { name: '찾기' }).click();
      await page.getByRole('button', { name: 'r042 공간 바뀜 관리' }).click();
      await page.getByRole('dialog').getByRole('button', { name: '공간 삭제' }).click();
      const confirm = page.getByRole('dialog').filter({ hasText: '모두 지웁니다' });
      const [res] = await Promise.all([waitRes(page, `/api/admin/spaces/${sp}`), confirm.getByRole('button', { name: '지우기' }).click()]);
      await page.getByText('공간이 없습니다.').waitFor();
      console.log('     DELETE ' + res.status());
    });
  }

  if (phase === 'members') {
    // 45 (2026-11-26, R-019 9-4): 관리자 회원·그룹 화면(React). 시드 DB에서 실행한다
    track(page, 'admin');
    let nick = '';
    await step('로그인', () => login(page, 'admin@taswiki.local'));
    await step('회원: /admin/user → 찾기 → 관리 창에서 포인트 저장 (fetch PUT)', async () => {
      await page.goto(B + '/admin/user');
      await page.waitForURL('**/app/admin/users');
      await page.getByLabel('아이디·닉네임·이름').fill('user@taswiki');
      await page.getByRole('button', { name: '찾기' }).click();
      await page.getByRole('button', { name: 'user@taswiki.local', exact: true }).click();
      const dialog = page.getByRole('dialog', { name: '회원 관리' });
      await dialog.getByLabel('활동 포인트').fill('45');
      const [res] = await Promise.all([waitRes(page, '/api/admin/users/'), dialog.getByRole('button', { name: '저장' }).click()]);
      const detail = await (await page.request.get(B + '/api/admin/users?q=user@taswiki.local')).json();
      nick = detail.data[0].nick;
      console.log('     PUT ' + res.status() + ', 포인트 ' + detail.data[0].point + ', 닉네임 ' + nick);
      await page.keyboard.press('Escape');
    });
    await step('그룹: /admin/group → 그룹 만들기 창 (fetch POST)', async () => {
      await page.goto(B + '/admin/group');
      await page.waitForURL('**/app/admin/groups');
      await page.getByRole('button', { name: '그룹 만들기' }).click();
      const dialog = page.getByRole('dialog', { name: '그룹 만들기' });
      await dialog.getByLabel(/^그룹 이름/).fill('r045 그룹');
      const owner = dialog.getByLabel(/그룹 관리자/);
      const opt = owner.locator('option', { hasText: 'admin@taswiki.local' });
      await opt.waitFor({ state: 'attached' });
      await owner.selectOption(await opt.getAttribute('value'));
      const [res] = await Promise.all([waitRes(page, '/api/admin/groups'), dialog.getByRole('button', { name: '만들기' }).click()]);
      await page.getByRole('button', { name: 'r045 그룹' }).waitFor();
      console.log('     POST ' + res.status());
    });
    await step('그룹 회원 넣기 (회원 찾기 → 고른 회원 넣기, fetch POST)', async () => {
      await page.getByRole('button', { name: 'r045 그룹' }).click();
      const members = page.getByRole('region', { name: 'r045 그룹 회원' });
      await members.getByLabel('회원 찾기', { exact: true }).fill(nick);
      await members.getByRole('button', { name: '찾기' }).click();
      await members.getByRole('button', { name: nick + ' 더하기' }).click();
      const [res] = await Promise.all([waitRes(page, '/users'), members.getByRole('button', { name: '고른 회원 넣기' }).click()]);
      await members.getByLabel(nick + ' 고르기').waitFor();
      console.log('     POST ' + res.status() + ' ' + (await res.text()).slice(0, 60));
    });
    await step('그룹 회원 빼기 (fetch DELETE)', async () => {
      const members = page.getByRole('region', { name: 'r045 그룹 회원' });
      await members.getByLabel(nick + ' 고르기').check();
      const [res] = await Promise.all([waitRes(page, '/users?userIdxs='), members.getByRole('button', { name: '고른 회원 빼기' }).click()]);
      await members.getByLabel(nick + ' 고르기').waitFor({ state: 'detached' });
      console.log('     DELETE ' + res.status());
    });
    await step('그룹 지우기 (확인 창, fetch DELETE) → 목록에서 사라짐, 기본 그룹엔 지우기 없음', async () => {
      const row = page.getByRole('row').filter({ hasText: 'r045 그룹' });
      await row.getByRole('button', { name: '지우기' }).click();
      const confirm = page.getByRole('dialog', { name: '그룹 삭제' });
      const [res] = await Promise.all([waitRes(page, '/api/admin/groups/'), confirm.getByRole('button', { name: '지우기' }).click()]);
      await page.getByRole('button', { name: 'r045 그룹' }).waitFor({ state: 'detached' });
      const base = await page.getByRole('row').filter({ hasText: '기본그룹' }).getByRole('button', { name: '지우기' }).count();
      console.log('     DELETE ' + res.status() + ', 기본 그룹 지우기 버튼 ' + base);
    });
  }

  if (phase === 'legacy') {
    // 47 (2026-11-26, R-016·R-019 9-5): 옛 형식(GLIDER) 문서는 안내·원문, 수정하면 마크다운 문서(사용자 결정). GWIKI = SQL로 형식을 GLIDER로 바꾼 위키 번호
    const g = process.env.GWIKI;
    track(page, 'admin');
    await step('로그인 → 옛 주소 /wiki/{번호} → React 보기: 변환 안내·원문(글자), HTML 저장 버튼 없음', async () => {
      await login(page, 'admin@taswiki.local');
      await page.goto(B + '/wiki/' + g);
      await page.waitForURL('**/app/wikis/' + g);
      await page.getByText('변환이 필요한 문서입니다').waitFor();
      const source = await page.getByLabel('옛 형식 원문').textContent();
      const html = await (await wikiMenu(page, 'HTML 저장')).count();
      const script = await page.evaluate(() => document.querySelectorAll('article script, [aria-label="옛 형식 원문"] script').length);
      console.log('     원문 ' + JSON.stringify(source) + ', HTML 저장 버튼 ' + html + ', 원문 안 script 요소 ' + script);
      if (!source.includes('[b]') || html !== 0 || script !== 0) throw new Error('옛 형식 문서 표시가 다름');
    });
    await step('수정 → 원문이 편집기에, 안내 → 저장(fetch PUT) → 마크다운 문서로 보기', async () => {
      await page.getByRole('link', { name: '수정' }).click();
      await page.waitForURL('**/app/wikis/' + g + '/edit');
      await page.getByText('옛 형식 문서를 마크다운으로 바꿉니다').waitFor();
      const box = page.getByRole('textbox', { name: '본문(마크다운)' });
      await page.locator('.cm-content').getByText('[b]r047[/b]').waitFor();
      const before = await page.locator('.cm-content').innerText();
      await box.click();
      await box.fill('**r047 굵게**');
      const [res] = await Promise.all([waitRes(page, '/api/wikis/' + g), page.getByRole('button', { name: '저장' }).click()]);
      await page.waitForURL('**/app/wikis/' + g);
      await page.locator('strong', { hasText: 'r047 굵게' }).waitFor();
      const notice = await page.getByText('변환이 필요한 문서입니다').count();
      const format = (await (await page.request.get(B + '/api/wikis/' + g)).json()).data.format;
      console.log('     편집기 원문 ' + JSON.stringify(before) + ', PUT ' + res.status() + ', 형식 ' + format + ', 안내 ' + notice);
      if (format !== 'MARKDOWN' || notice !== 0) throw new Error('마크다운 문서가 되지 않음');
    });
    await step('리비전 기록: 옛 형식 리비전 표시(React)', async () => {
      await page.goto(B + '/wiki/engine/' + g);
      await page.waitForURL('**/app/wikis/' + g + '/revisions');
      await page.getByText('옛 형식').first().waitFor();
      console.log('     이동 ' + page.url().replace(B, ''));
    });
  }

  if (phase === 'system') {
    // 46 (2026-11-26, R-019 9-4): 헤더 메뉴는 메뉴 데이터로(사용자 결정), 메뉴 관리·접근 제어는 React. V9 뒤 시드에서 실행한다
    track(page, 'admin');
    const nav = () => page.getByRole('navigation', { name: '주 메뉴' });
    // 50 (R-052): 메뉴는 옛 이름·순서(V11). 대시보드는 로고, 관리자 링크는 헤더 둘째 줄
    // 100 (R-100): 공간생성하기·내가개설한공간은 숨김(V17). 공간 목록의 "공간 만들기" 단추·"개설한 공간" 탭으로 한다
    await step('로그인 → 헤더: 옛 메뉴(공간생성하기 없음, 공간정보 펼침에 내가개설한공간 없음 → 전체공간보기 화면 안 이동 → 공간 만들기 단추·개설한 공간 탭), 둘째 줄 관리자 링크', async () => {
      await login(page, 'admin@taswiki.local');
      await nav().getByRole('button', { name: '공간정보' }).waitFor(); // 메뉴(/api/menus)를 불러온 뒤에 읽는다
      const top = await nav().getByRole('link').allInnerTexts();
      const buttons = await nav().getByRole('button').allInnerTexts();
      const adminLink = await page.getByRole('navigation', { name: '사용자 메뉴' }).getByRole('link', { name: '관리자' }).count();
      await nav().getByRole('button', { name: '공간정보' }).click();
      await page.getByRole('menu').getByRole('menuitem').first().waitFor();
      const items = await page.getByRole('menu').getByRole('menuitem').allInnerTexts();
      await page.getByRole('menuitem', { name: '전체공간보기' }).click();
      await page.waitForURL('**/app/spaces');
      // 101: 화면이 다 그려지기 전에 세지 않도록 단추·탭을 잠깐 기다린다(없으면 아래 검사가 실패로 알린다)
      await page.getByRole('main').getByRole('link', { name: '공간 만들기' }).waitFor({ timeout: 5000 }).catch(() => {});
      await page.getByRole('tab', { name: '개설한 공간' }).waitFor({ timeout: 5000 }).catch(() => {});
      const createButton = await page.getByRole('main').getByRole('link', { name: '공간 만들기' }).count();
      const ownedTab = await page.getByRole('tab', { name: '개설한 공간' }).count();
      console.log('     맨 위 링크 ' + JSON.stringify(top) + ', 펼침 ' + JSON.stringify(buttons) + ', 둘째 줄 관리자 ' + adminLink + ', 공간정보 하위 ' + JSON.stringify(items) + ', 이동 ' + page.url().replace(B, '') + ', 공간 만들기 단추 ' + createButton + ', 개설한 공간 탭 ' + ownedTab);
      if (JSON.stringify(buttons) !== JSON.stringify(['공간정보', '위키관리', '내 정보']) || adminLink !== 1) throw new Error('옛 메뉴 구조가 아님');
      if (top.includes('공간생성하기') || items.includes('내가개설한공간')) throw new Error('숨긴 메뉴가 보임(V17)');
      if (createButton !== 1 || ownedTab !== 1) throw new Error('공간 목록에 공간 만들기 단추·개설한 공간 탭이 없음');
    });
    await step('메뉴 관리: /admin/menu → 위키 하위 메뉴 만들기 (fetch POST) → 헤더에 보임 → 이동', async () => {
      await page.goto(B + '/admin/menu');
      await page.waitForURL('**/app/admin/menus');
      await page.getByRole('button', { name: '위키관리 하위 메뉴 만들기' }).click();
      const dialog = page.getByRole('dialog', { name: '메뉴 만들기' });
      await dialog.getByLabel(/^메뉴 이름/).fill('r046 메뉴');
      await dialog.getByLabel(/^주소/).fill('/app/tags');
      await dialog.getByLabel('순서').fill('9');
      const [res] = await Promise.all([waitRes(page, '/api/admin/menus'), dialog.getByRole('button', { name: '저장' }).click()]);
      await page.getByRole('button', { name: 'r046 메뉴 고치기' }).waitFor();
      await nav().getByRole('button', { name: '위키관리' }).click();
      await page.getByRole('menuitem', { name: 'r046 메뉴' }).click();
      await page.waitForURL('**/app/tags');
      console.log('     POST ' + res.status() + ', 헤더 메뉴로 이동 ' + page.url().replace(B, ''));
    });
    await step('메뉴 숨기기 (fetch PUT) → 헤더에서 빠짐', async () => {
      await page.goto(B + '/app/admin/menus');
      await page.getByRole('button', { name: 'r046 메뉴 고치기' }).click();
      const dialog = page.getByRole('dialog', { name: '메뉴 고치기' });
      await dialog.getByLabel('헤더에 보이기').selectOption('N');
      const [res] = await Promise.all([waitRes(page, '/api/admin/menus/'), dialog.getByRole('button', { name: '저장' }).click()]);
      await dialog.waitFor({ state: 'detached' });
      await nav().getByRole('button', { name: '위키관리' }).click();
      await page.getByRole('menu').getByRole('menuitem').first().waitFor();
      const shown = await page.getByRole('menuitem', { name: 'r046 메뉴' }).count();
      await page.keyboard.press('Escape');
      console.log('     PUT ' + res.status() + ', 헤더에 숨긴 메뉴 ' + shown);
      if (shown !== 0) throw new Error('숨긴 메뉴가 헤더에 보임');
    });
    await step('메뉴 지우기 (확인 창, fetch DELETE), 하위 메뉴가 있는 메뉴는 400 안내', async () => {
      await page.getByRole('button', { name: 'r046 메뉴 지우기' }).click();
      const [res] = await Promise.all([waitRes(page, '/api/admin/menus/'), page.getByRole('dialog', { name: '메뉴 삭제' }).getByRole('button', { name: '지우기' }).click()]);
      await page.getByRole('button', { name: 'r046 메뉴 고치기' }).waitFor({ state: 'detached' });
      await page.getByRole('button', { name: '위키관리 지우기', exact: true }).click();
      const [bad] = await Promise.all([waitRes(page, '/api/admin/menus/'), page.getByRole('dialog', { name: '메뉴 삭제' }).getByRole('button', { name: '지우기' }).click()]);
      await page.getByText('하위 메뉴를 먼저 지우세요.').waitFor();
      console.log('     DELETE ' + res.status() + ', 하위가 있는 메뉴 ' + bad.status());
      for (let i = errors.length - 1; i >= 0; i--) if (errors[i].includes('status of 400')) errors.splice(i, 1);
      await page.keyboard.press('Escape');
    });
    const ctx2 = await browser.newContext();
    const user = await ctx2.newPage();
    user.setDefaultTimeout(15000);
    track(user, 'user');
    await step('일반 회원 헤더: 등급 3 메뉴(공간생성하기·내가개설한공간)·관리자 링크 없음, 메뉴 관리 API 403', async () => {
      await login(user, 'user@taswiki.local');
      const n = user.getByRole('navigation', { name: '주 메뉴' });
      await n.getByRole('button', { name: '공간정보' }).click();
      await user.getByRole('menu').getByRole('menuitem').first().waitFor();
      const items = await user.getByRole('menu').getByRole('menuitem').allInnerTexts();
      const create = await n.getByRole('link', { name: '공간생성하기' }).count();
      const admin = await user.getByRole('banner').getByRole('link', { name: '관리자' }).count();
      const api = await user.evaluate(async () => (await fetch('/api/admin/menus')).status);
      console.log('     공간정보 하위 ' + JSON.stringify(items) + ', 공간생성하기 ' + create + ', 관리자 링크 ' + admin + ', /api/admin/menus ' + api);
      if (items.includes('내가개설한공간') || create !== 0 || admin !== 0 || api !== 403) throw new Error('일반 회원에게 보이면 안 되는 메뉴');
      for (let i = errors.length - 1; i >= 0; i--) if (errors[i].startsWith('user ') && errors[i].includes('status of 403')) errors.splice(i, 1);
    });
  }

  if (phase === 'wikidelete') {
    // 43 (2026-11-26, R-051): 일반 회원이 처음 쓴 문서를 지운다. 하위 글이 있으면 확인 창이 알린다. 삭제는 플래그(행은 남음). 시드 DB에서 실행한다
    track(page, 'user');
    const api = (p, method, body) => page.evaluate(async ([p, method, body]) => {
      const token = decodeURIComponent((document.cookie.match(/XSRF-TOKEN=([^;]+)/) || [])[1] || '');
      const r = await fetch(p, { method, headers: { 'X-XSRF-TOKEN': token, 'Content-Type': 'application/json' }, body: body ? JSON.stringify(body) : undefined });
      return { status: r.status, text: await r.text() };
    }, [p, method, body]);
    let mine = 0;
    await step('회원: 공간 1에 내 글과 그 하위 글, 관리자 글 하나 (API)', async () => {
      await login(page, 'user@taswiki.local');
      const a = await api('/api/spaces/1/wikis', 'POST', { title: 'r051 내 글', markdown: 'r051 본문', tags: [] });
      mine = Number((a.text.match(/"wikiIdx":(\d+)/) || [])[1]);
      const c = await api('/api/spaces/1/wikis', 'POST', { title: 'r051 하위 글', markdown: 'x', tags: [], parentIdx: mine });
      console.log('     내 글 ' + mine + ', 하위 글 ' + c.status);
    });
    const ctx2 = await browser.newContext();
    const admin = await ctx2.newPage();
    admin.setDefaultTimeout(15000);
    track(admin, 'admin');
    let other = 0;
    await step('관리자 글은 회원 화면에 삭제 버튼 없음', async () => {
      await login(admin, 'admin@taswiki.local');
      const r = await admin.evaluate(async () => {
        const token = decodeURIComponent((document.cookie.match(/XSRF-TOKEN=([^;]+)/) || [])[1] || '');
        const x = await fetch('/api/spaces/1/wikis', { method: 'POST', headers: { 'X-XSRF-TOKEN': token, 'Content-Type': 'application/json' }, body: JSON.stringify({ title: 'r051 관리자 글', markdown: 'x', tags: [] }) });
        return x.text();
      });
      other = Number((r.match(/"wikiIdx":(\d+)/) || [])[1]);
      await page.goto(B + '/app/wikis/' + other);
      await page.getByRole('heading', { name: 'r051 관리자 글' }).waitFor();
      if (await (await wikiMenu(page, '삭제')).count()) throw new Error('남의 글에 삭제 버튼');
    });
    await step('내 글: 삭제 → 확인 창에 하위 글 안내 → 지우기 (fetch DELETE) → 공간 메인', async () => {
      await page.goto(B + '/app/wikis/' + mine);
      await page.getByRole('heading', { name: 'r051 내 글' }).waitFor();
      await (await wikiMenu(page, '삭제')).click();
      const dialog = page.getByRole('dialog');
      await dialog.getByText('하위 글이 1개 있습니다').waitFor();
      const [res] = await Promise.all([waitRes(page, '/api/wikis/' + mine + '?revision='), dialog.getByRole('button', { name: '지우기' }).click()]);
      console.log('     DELETE ' + res.status()); // 바로 화면을 옮겨 본문은 읽지 않는다
      await page.waitForURL('**/app/spaces/1');
    });
    await step('공간 트리: 지운 글은 없고 하위 글은 남음, 지운 글 주소는 없음 안내', async () => {
      await page.getByRole('link', { name: 'r051 하위 글' }).waitFor();
      const gone = await page.getByRole('link', { name: 'r051 내 글' }).count();
      const view = await page.evaluate(async (idx) => (await fetch('/api/wikis/' + idx)).status, mine);
      console.log('     트리에 지운 글 ' + gone + ', 보기 API ' + view);
      if (gone !== 0 || view !== 404) throw new Error('지운 글이 보임');
      for (let i = errors.length - 1; i >= 0; i--) if (errors[i].startsWith('user ') && errors[i].includes('status of 404')) errors.splice(i, 1);
    });
    await step('관리자: 위키 관리의 삭제된 위키에 지운 사람·시각', async () => {
      await admin.goto(B + '/app/admin/wikis');
      await admin.getByLabel('삭제된 위키').check();
      await admin.getByRole('button', { name: '찾기' }).click();
      const row = admin.getByRole('table', { name: '삭제된 위키' }).getByRole('row', { name: /r051 내 글/ });
      console.log('     ' + JSON.stringify((await row.innerText()).replace(/\s+/g, ' ')));
    });
  }

  if (phase === 'paging') {
    // 56·57 (2026-11-27, R-055): 목록 페이지 나눔과 한 번에 볼 개수. 시험 데이터(54, [시험] 공간 20개) 뒤에 실행한다(DB를 바꾸지 않음)
    // 처음은 20건이고, 어느 목록에서든 마지막으로 고른 값 하나(localStorage taswiki.pageSize)를 다른 목록이 이어 쓰는지 본다(57)
    track(page, 'admin');
    const sizeOf = () => page.getByRole('combobox', { name: '한 번에 볼 개수' });
    const stored = () => page.evaluate(() => window.localStorage.getItem('taswiki.pageSize'));
    const sizeRequests = [];
    page.on('request', (q) => { const m = q.url().match(/\/api\/spaces\/\d+\/(wiki-tree|posts)\?page=(\d+)&size=(\d+)/); if (m) sizeRequests.push(m[1] + ' page=' + m[2] + ' size=' + m[3]); });
    let test01 = 0;
    await step('로그인', () => login(page, 'admin@taswiki.local'));
    await step('전체공간보기: 처음 20개, 페이지 번호 맨 오른쪽에 개수 선택, 50개로 바꾸면 한 페이지·다시 열어도 50', async () => {
      await page.goto(B + '/app/spaces');
      const table = page.getByRole('table', { name: '공간 목록' });
      await table.waitFor();
      const total = await page.evaluate(async () => (await (await fetch('/api/spaces?scope=all')).json()).data.length);
      const rows = await table.locator('tbody tr').count();
      const right = await page.evaluate(() => {
        const n = document.querySelector('[aria-label="공간 목록 페이지"]');
        const s = document.querySelector('select[aria-label="한 번에 볼 개수"]');
        return n && s ? s.getBoundingClientRect().left >= n.getBoundingClientRect().right : null;
      });
      const first = await sizeOf().inputValue();
      console.log('     공간 ' + total + '개, 첫 페이지 ' + rows + '행, 처음 값 ' + first + '(저장 ' + (await stored()) + '), 선택 상자가 번호 오른쪽 ' + right);
      if (total <= 20) throw new Error('시험 데이터(54)가 없음: 공간 ' + total);
      if (rows !== 20 || first !== '20' || right !== true) throw new Error('처음 20개씩이 아님');
      await sizeOf().selectOption('50');
      await page.waitForFunction((n) => document.querySelectorAll('table[aria-label="공간 목록"] tbody tr').length === n, Math.min(total, 50));
      await page.reload();
      await table.waitFor();
      console.log('     50개 고름 → 다시 열기: 개수 ' + (await sizeOf().inputValue()) + ', ' + (await table.locator('tbody tr').count()) + '행, 저장 ' + (await stored()));
      if ((await sizeOf().inputValue()) !== '50' || (await stored()) !== '50') throw new Error('고른 개수를 기억하지 못함');
    });
    await step('[시험] 01 공간 번호 찾기 (API)', async () => {
      test01 = await page.evaluate(async () => {
        const r = await (await fetch('/api/spaces?scope=all')).json();
        const s = r.data.find((x) => x.name.startsWith('[시험] 01'));
        return s ? s.spaceIdx : 0;
      });
      console.log('     공간 ' + test01);
      if (!test01) throw new Error('[시험] 01 공간이 없음');
    });
    await step('내 위키목록: 공간 목록에서 고른 50을 이어 씀, 2페이지, 10개로 바꾸면 첫 페이지부터 10건', async () => {
      await page.goto(B + '/app/my/wikis');
      await page.getByRole('heading', { name: '내 위키 목록' }).waitFor();
      const count = () => page.locator('main a[href^="/app/wikis/"]').count();
      await page.locator('[aria-label="내 위키 페이지"]').waitFor();
      const carried = await sizeOf().inputValue();
      const first = await count();
      const total = await page.locator('main').getByText(/^\d+건$/).first().innerText();
      await page.getByRole('button', { name: '2페이지' }).click();
      const second = await count();
      await sizeOf().selectOption('10');
      await page.waitForFunction(() => document.querySelectorAll('main a[href^="/app/wikis/"]').length <= 10);
      const ten = await count();
      const current = await page.getByRole('button', { name: '1페이지' }).getAttribute('data-active');
      console.log('     이어 쓴 개수 ' + carried + ', 전체 ' + total + ', 1페이지 ' + first + '건, 2페이지 ' + second + '건, 10개씩 ' + ten + '건(1페이지 선택 ' + current + '), 저장 ' + (await stored()));
      if (carried !== '50' || first !== 50 || ten !== 10 || current !== 'true' || (await stored()) !== '10') throw new Error('나눔이 맞지 않음');
    });
    await step('위키 트리(서버 나눔): 내 위키에서 고른 10을 이어 씀(size=10), 20개로 바꾸면 size=20으로 첫 페이지', async () => {
      await page.goto(B + '/app/spaces/' + test01);
      const tree = page.getByRole('list', { name: '위키 트리' });
      await tree.waitFor();
      const roots = () => tree.locator(':scope > li').count();
      const before = await roots();
      await page.getByRole('button', { name: '2페이지' }).click();
      await page.waitForFunction(() => document.querySelector('button[aria-label="2페이지"][data-active="true"]'));
      await sizeOf().selectOption('20');
      await page.waitForFunction(() => document.querySelectorAll('ul[aria-label="위키 트리"] > li').length > 10);
      console.log('     맨 위 문서 10개씩 ' + before + ', 20개씩 ' + (await roots()) + ', 요청 ' + sizeRequests.filter((r) => r.startsWith('wiki-tree')).join(' / '));
      if (before !== 10 || !sizeRequests.includes('wiki-tree page=1 size=10') || !sizeRequests.includes('wiki-tree page=1 size=20')) throw new Error('트리 개수가 맞지 않음');
    });
    await step('게시판(서버 나눔): 트리에서 고른 20을 이어 씀, 10개로 바꾸면 size=10으로 첫 쪽', async () => {
      await page.goto(B + '/app/spaces/' + test01 + '/board');
      const table = page.getByRole('table', { name: '게시글 목록' });
      await table.waitFor();
      const before = await table.locator('tbody tr').count();
      await sizeOf().selectOption('10');
      await page.waitForFunction(() => document.querySelectorAll('table[aria-label="게시글 목록"] tbody tr').length === 10);
      await Promise.all([page.waitForResponse((r) => r.url().includes('/posts?page=2&size=10')), page.getByRole('button', { name: '2페이지' }).click()]);
      await page.waitForURL(/\/board\?page=2$/);
      console.log('     20개씩 ' + before + '행 → 10개씩 10행, 요청 ' + sizeRequests.filter((r) => r.startsWith('posts')).join(' / '));
      if (!sizeRequests.includes('posts page=1 size=20') || !sizeRequests.includes('posts page=1 size=10') || !sizeRequests.includes('posts page=2 size=10')) throw new Error('게시판 요청이 맞지 않음');
    });
    await step('서버는 size가 없거나 정한 값 밖이면 20 (게시판·트리 API)', async () => {
      const r = await page.evaluate(async (s) => {
        const a = await (await fetch('/api/spaces/' + s + '/posts?page=1&size=100000')).json();
        const b = await (await fetch('/api/spaces/' + s + '/wiki-tree?page=1&size=7')).json();
        const c = await (await fetch('/api/spaces/' + s + '/posts?page=1')).json();
        const d = await (await fetch('/api/spaces/' + s + '/posts?page=1&size=50')).json();
        return [a.data.pageSize, a.data.items.length, b.data.pageSize, b.data.items.length, c.data.pageSize, d.data.pageSize];
      }, test01);
      console.log('     posts size=100000 → ' + r[0] + '(' + r[1] + '건), wiki-tree size=7 → ' + r[2] + '(' + r[3] + '개), posts size 없음 → ' + r[4] + ', posts size=50 → ' + r[5]);
      if (r[0] !== 20 || r[1] > 20 || r[2] !== 20 || r[3] > 20 || r[4] !== 20 || r[5] !== 50) throw new Error('size 거름이 맞지 않음');
    });
  }

  if (phase === 'editorview') {
    // 58 (2026-11-27, R-056): 위키 편집기 보기 방식(분할·편집만·미리보기만)과 미리보기 높이 고정. 시험 데이터(55)의
    // "Mermaid 7: 다이어그램 30개(성능)" 위키 수정 화면을 연다. 저장하지 않아 DB를 바꾸지 않는다. 창 1280×720(넓은 화면)
    track(page, 'admin');
    let wiki = 0;
    // Mantine 보기 방식 선택의 라디오는 0×0으로 숨겨져 있어 글자(label)를 누르고, 선택 여부만 라디오로 읽는다
    const radio = (name) => page.getByRole('radio', { name });
    const pick = (name, scope = page) => scope.locator('[aria-label="보기 방식"] label', { hasText: name }).click();
    const box = (sel) => page.evaluate((s) => { const e = document.querySelector(s); if (!e) return null; const r = e.getBoundingClientRect(); return { w: Math.round(r.width), h: Math.round(r.height), bottom: Math.round(r.bottom), sh: e.scrollHeight, ch: e.clientHeight, shown: getComputedStyle(e.closest('[data-pane]') || e).display !== 'none' }; }, sel);
    await step('로그인', () => login(page, 'admin@taswiki.local'));
    await step('다이어그램 30개 위키 찾기 (검색 API)', async () => {
      wiki = await page.evaluate(async () => {
        const r = await (await fetch('/api/search/wikis?q=' + encodeURIComponent('다이어그램 30개'))).json();
        const w = r.data.items.find((x) => x.title.startsWith('Mermaid 7'));
        return w ? w.wikiIdx : 0;
      });
      console.log('     위키 ' + wiki);
      if (!wiki) throw new Error('시험 데이터(55)의 다이어그램 30개 위키가 없음');
    });
    await step('분할 보기(처음 값): 미리보기 아래 끝이 편집기와 같음, 안에서 스크롤, 화면이 길어지지 않음', async () => {
      await page.goto(B + '/app/wikis/' + wiki + '/edit');
      await page.locator('[aria-label="보기 방식"]').waitFor();
      await page.locator('[aria-label="미리보기 영역"] svg').first().waitFor({ timeout: 30000 });
      await page.waitForTimeout(2000);
      const ed = await box('[data-pane="editor"] .cm-editor');
      const pv = await box('[aria-label="미리보기 영역"]');
      const top = await box('[data-pane="editor"] > *');
      const pvTop = await page.evaluate(() => Math.round(document.querySelector('[aria-label="미리보기 영역"]').getBoundingClientRect().top));
      const doc = await page.evaluate(() => ({ sh: document.documentElement.scrollHeight, vh: window.innerHeight }));
      const checked = await radio('분할 보기').isChecked();
      console.log('     선택 ' + checked + ', 편집기 칸 ' + top.w + '×' + top.h + '(아래 ' + ed.bottom + '), 미리보기 ' + pv.w + '×' + pv.h + '(위 ' + pvTop + '·아래 ' + pv.bottom + ', 내용 높이 ' + pv.sh + '), 문서 높이 ' + doc.sh + '(창 ' + doc.vh + ')');
      if (!checked || Math.abs(ed.bottom - pv.bottom) > 4 || Math.abs(top.h - pv.h) > 4 || pv.sh <= pv.ch || doc.sh > doc.vh * 3) throw new Error('높이가 맞지 않음');
    });
    await step('편집만: 미리보기를 숨기고 편집기가 넓어짐', async () => {
      await pick('편집만');
      const ed = await box('[data-pane="editor"] .cm-editor');
      const pv = await box('[aria-label="미리보기 영역"]');
      console.log('     편집기 ' + ed.w + '×' + ed.h + ', 미리보기 보임 ' + pv.shown);
      if (pv.shown || ed.w < 900) throw new Error('편집만이 아님');
    });
    await step('미리보기만: 편집기를 숨기고 미리보기가 넓어짐, 다시 열어도 미리보기만', async () => {
      await pick('미리보기만');
      const ed = await box('[data-pane="editor"] .cm-editor');
      const pv = await box('[aria-label="미리보기 영역"]');
      console.log('     미리보기 ' + pv.w + '×' + pv.h + '(편집기 글 상자와 같은 60vh), 편집기 보임 ' + ed.shown);
      if (ed.shown || pv.w < 900) throw new Error('미리보기만이 아님');
      await page.reload();
      await page.locator('[aria-label="보기 방식"]').waitFor();
      const kept = await radio('미리보기만').isChecked();
      console.log('     다시 열기: 미리보기만 ' + kept + ', 저장 ' + (await page.evaluate(() => localStorage.getItem('taswiki.editorView'))));
      if (!kept) throw new Error('고른 방식을 기억하지 못함');
    });
    await step('전체 화면: 같은 보기 방식 선택이 머리줄에 있고, 분할로 되돌림', async () => {
      await page.getByRole('button', { name: '전체 화면' }).click();
      const dialog = page.getByRole('dialog', { name: '전체 화면 편집' });
      await pick('분할 보기', dialog);
      const ed = await box('[data-pane="editor"] .cm-editor');
      const pv = await box('[aria-label="미리보기 영역"]');
      console.log('     전체 화면 편집기 아래 ' + ed.bottom + ', 미리보기 ' + pv.w + '×' + pv.h + '(아래 ' + pv.bottom + ')');
      if (Math.abs(ed.bottom - pv.bottom) > 4) throw new Error('전체 화면 높이가 맞지 않음');
      await page.keyboard.press('Escape');
    });
    // 59 (R-057): 다이어그램 크게 보기. 보기 화면의 버튼, 수정 화면 미리보기의 그림 누르기
    await step('보기 화면: 다이어그램의 크게 보기 → 창 너비에 맞춘 그림, 확대 두 번이면 150%, Esc로 닫힘', async () => {
      await page.goto(B + '/app/wikis/' + wiki);
      await page.locator('.markdown-body .mermaid-diagram svg').first().waitFor({ timeout: 30000 });
      // 다이어그램은 차례로 그려진다. 그린 그림마다 버튼이 하나씩 있는지 본다
      await page.waitForTimeout(3000);
      const counts = await page.evaluate(() => [document.querySelectorAll('.markdown-body .mermaid-diagram').length, document.querySelectorAll('.markdown-body .mermaid-zoom').length]);
      const buttons = counts[1];
      const small = await page.evaluate(() => Math.round(document.querySelector('.markdown-body .mermaid-diagram svg').getBoundingClientRect().width));
      await page.getByRole('button', { name: '다이어그램 크게 보기' }).first().click();
      const dialog = page.getByRole('dialog', { name: '다이어그램 크게 보기' });
      await dialog.waitFor();
      const width = () => page.evaluate(() => Math.round(document.querySelector('[aria-label="크게 본 다이어그램"] svg').getBoundingClientRect().width));
      const fit = await width();
      await dialog.getByRole('button', { name: '확대' }).click();
      await dialog.getByRole('button', { name: '확대' }).click();
      const scale = await dialog.getByTestId('diagram-zoom-scale').innerText();
      const zoomed = await width();
      console.log('     그림 ' + counts[0] + '개·버튼 ' + buttons + '개, 본문 그림 너비 ' + small + ', 창 맞춤 ' + fit + ', ' + scale + ' ' + zoomed);
      if (buttons < 1 || buttons !== counts[0] || fit <= small || scale !== '150%' || Math.abs(zoomed - fit * 1.5) > 4) throw new Error('크게 보기가 맞지 않음');
      await page.keyboard.press('Escape');
      await dialog.waitFor({ state: 'detached' });
    });
    await step('수정 화면 미리보기: 그림을 누르면 크게 보기 창', async () => {
      await page.goto(B + '/app/wikis/' + wiki + '/edit');
      await page.locator('[aria-label="보기 방식"]').waitFor();
      await pick('분할 보기');
      const figure = page.locator('[aria-label="미리보기 영역"] .mermaid-diagram').first();
      await figure.waitFor({ timeout: 30000 });
      await figure.click();
      await page.getByRole('dialog', { name: '다이어그램 크게 보기' }).waitFor();
      console.log('     창 열림');
      await page.keyboard.press('Escape');
    });
    // 63 (2026-12-07, R-061): 분할 보기에서 미리보기가 편집기 커서를 따라감. 문서는 "## 1"~"## 30" 제목 아래 다이어그램이 하나씩 있다
    const pvSel = '[aria-label="미리보기 영역"]';
    // 편집기에서 그 제목 줄을 화면에 보이게 하고(CodeMirror는 보이는 줄만 그린다) 줄 끝을 누른다
    const clickLine = async (text) => {
      const at = await page.evaluate(async (t) => {
        const scroller = document.querySelector('[data-pane="editor"] .cm-scroller');
        scroller.scrollTop = 0;
        for (let i = 0; i < 400; i++) {
          await new Promise((r) => requestAnimationFrame(() => r()));
          const line = Array.from(scroller.querySelectorAll('.cm-line')).find((l) => l.textContent === t);
          if (line) {
            line.scrollIntoView({ block: 'center' });
            await new Promise((r) => setTimeout(r, 200));
            const r = line.getBoundingClientRect();
            return { x: Math.round(r.left + Math.min(r.width - 2, 120)), y: Math.round(r.top + r.height / 2) };
          }
          scroller.scrollTop += scroller.clientHeight * 0.8;
        }
        return null;
      }, text);
      if (!at) throw new Error('편집기에서 줄을 찾지 못함: ' + text);
      await page.mouse.click(at.x, at.y);
      await page.waitForTimeout(1500); // 부드러운 스크롤이 끝날 때까지
      return at;
    };
    // 미리보기 칸 안에서 그 제목의 위치(칸 위에서 잰 px)와 편집기 칸 안의 커서 줄 위치
    const where = (text) => page.evaluate(([sel, t]) => {
      const pv = document.querySelector(sel);
      const h = Array.from(pv.querySelectorAll('h2')).find((e) => e.textContent.trim() === t.replace(/^## /, ''));
      const line = Array.from(document.querySelectorAll('[data-pane="editor"] .cm-line')).find((l) => l.textContent === t);
      const sc = document.querySelector('[data-pane="editor"] .cm-scroller');
      return {
        scrollTop: Math.round(pv.scrollTop), max: pv.scrollHeight - pv.clientHeight, height: pv.clientHeight,
        heading: h ? Math.round(h.getBoundingClientRect().top - pv.getBoundingClientRect().top) : null,
        cursor: line ? Math.round(line.getBoundingClientRect().top - sc.getBoundingClientRect().top) : null,
      };
    }, [pvSel, text]);
    const followed = (w) => w.heading !== null && w.heading >= 0 && w.heading <= w.height && Math.abs(w.heading - w.cursor) <= 80;
    await step('따라가기: 분할 보기에서 뒤쪽 제목 줄(## 25)을 누르면 미리보기가 그 제목을 커서와 같은 높이에 보여 줌', async () => {
      await page.goto(B + '/app/wikis/' + wiki + '/edit');
      await page.locator('[aria-label="보기 방식"]').waitFor();
      await pick('분할 보기');
      await page.locator(pvSel + ' .mermaid-diagram svg').first().waitFor({ timeout: 30000 });
      await page.waitForTimeout(3000); // 다이어그램 30개가 다 그려질 때까지
      await clickLine('## 25');
      const w = await where('## 25');
      console.log('     미리보기 스크롤 ' + w.scrollTop + '/' + w.max + ', 제목 위치 ' + w.heading + '(칸 높이 ' + w.height + '), 편집기 커서 줄 위치 ' + w.cursor);
      if (w.scrollTop < w.max * 0.5 || !followed(w)) throw new Error('미리보기가 따라가지 않음');
    });
    await step('따라가기: 앞쪽 제목 줄(## 3)을 누르면 미리보기도 앞쪽으로 돌아감', async () => {
      await clickLine('## 3');
      const w = await where('## 3');
      console.log('     미리보기 스크롤 ' + w.scrollTop + '/' + w.max + ', 제목 위치 ' + w.heading + ', 편집기 커서 줄 위치 ' + w.cursor);
      if (w.scrollTop > w.max * 0.3 || !followed(w)) throw new Error('미리보기가 앞쪽으로 돌아가지 않음');
    });
    await step('따라가기: 미리보기를 직접 스크롤하면 멈추고(창 크기가 바뀌어도 되돌리지 않음), 편집기 줄을 누르면 다시 따라감', async () => {
      const pv = await page.locator(pvSel).boundingBox();
      await page.mouse.move(pv.x + pv.width / 2, pv.y + pv.height / 2);
      await page.mouse.wheel(0, 3000);
      await page.waitForTimeout(800);
      const scrolled = (await where('## 3')).scrollTop;
      // 창 너비를 바꾸면 미리보기 내용 크기가 바뀐다(따라가는 중이면 커서 쪽으로 되돌린다)
      await page.setViewportSize({ width: 1360, height: 720 });
      await page.waitForTimeout(1500);
      const after = (await where('## 3')).scrollTop;
      await page.setViewportSize({ width: 1280, height: 720 });
      await page.waitForTimeout(1000);
      console.log('     직접 스크롤 ' + scrolled + ', 창 크기 바꾼 뒤 ' + after);
      if (scrolled < 1500 || after < scrolled * 0.7) throw new Error('직접 스크롤했는데 따라가기가 되돌림');
      await clickLine('## 3');
      const w = await where('## 3');
      console.log('     다시 누른 뒤 미리보기 스크롤 ' + w.scrollTop + ', 제목 위치 ' + w.heading + ', 편집기 커서 줄 위치 ' + w.cursor);
      if (!followed(w)) throw new Error('다시 따라가지 않음');
    });
  }

  if (phase === 'loginlayout') {
    // 60 (2026-11-27, R-058): 로그인 화면의 안내 자리 고정. 안내가 없을 때·승인 대기(error=disabled)·틀림(error=bad)에서
    // 로그인 버튼 자리가 같고 회색 상자 안에 있는지 넓은 화면(1280)과 좁은 화면(800)에서 본다. 로그인하지 않아 DB를 바꾸지 않는다
    track(page, 'guest');
    const measure = (path) => async () => {
      await page.goto(B + path);
      await page.getByRole('button', { name: '로그인', exact: true }).waitFor();
      return page.evaluate(() => {
        const btn = document.querySelector('.tw-login-btn').getBoundingClientRect();
        const box = document.querySelector('.tw-box-top').getBoundingClientRect();
        const msg = document.querySelector('.tw-login-msg');
        const m = msg.getBoundingClientRect();
        return { btnTop: Math.round(btn.top), btnBottom: Math.round(btn.bottom), boxBottom: Math.round(box.bottom), msgH: Math.round(m.height), msgFits: msg.scrollHeight <= msg.clientHeight + 1, text: msg.textContent };
      });
    };
    for (const width of [1280, 800]) {
      await step(`창 ${width}: 안내 유무와 관계없이 로그인 버튼 자리가 같고 상자 안`, async () => {
        await page.setViewportSize({ width, height: 900 });
        const none = await measure('/app/login')();
        const disabled = await measure('/app/login?error=disabled')();
        const bad = await measure('/app/login?error=bad')();
        const line = (n, r) => `${n} 버튼 위 ${r.btnTop}·아래 ${r.btnBottom}/상자 아래 ${r.boxBottom}, 안내 높이 ${r.msgH} 넘침 없음 ${r.msgFits}`;
        console.log('     ' + line('없음', none) + '\n     ' + line('승인 대기', disabled) + ' "' + disabled.text + '"\n     ' + line('틀림', bad));
        const all = [none, disabled, bad];
        if (all.some((r) => r.btnTop !== none.btnTop || r.btnBottom > r.boxBottom || !r.msgFits)) throw new Error('자리가 바뀌거나 상자를 넘음');
        if (!disabled.text.includes('관리자 승인') || !bad.text.includes('올바르지 않습니다') || none.text !== '') throw new Error('안내 문구가 다름');
      });
    }
  }

  if (phase === 'persona64') {
    // 64 (2026-12-08 R-062~R-065): 페르소나 검토의 화면 개선. 회원이 공간 1에 새 위키를 쓴다(DB 백업 뒤 실행)
    track(page, 'user');
    await page.setViewportSize({ width: 1400, height: 900 });
    const editor = p => p.getByRole('textbox', { name: '본문(마크다운)' });
    const NEW = B + '/app/spaces/1/wikis/new';
    let wiki;
    await step('회원 로그인 → 새 위키', async () => {
      await login(page, 'user@taswiki.local');
      await page.goto(NEW);
      await page.getByRole('heading', { name: '새 위키' }).waitFor();
    });
    await step('태그 자동완성(R-064): 글자를 치면 기존 태그가 문서 수와 함께 제안되고, 고르면 들어감', async () => {
      const tag = page.getByPlaceholder('입력 뒤 Enter');
      await tag.click();
      await tag.fill('a');
      const options = page.getByRole('option');
      await options.first().waitFor();
      const first = (await options.first().innerText()).replace(/\s+/g, ' ');
      console.log(`     제안 ${await options.count()}개, 첫 제안 "${first}"`);
      if (!/\d+건$/.test(first)) throw new Error('문서 수가 없음');
      await options.first().click();
      await page.keyboard.press('Escape');
    });
    await step('접기 버튼(R-063): 선택한 줄을 <details>로 감싸고 "제목"을 선택 → 고쳐 쓰면 미리보기에 접기 블록', async () => {
      await page.getByRole('textbox', { name: '제목' }).fill('r064 브라우저 문서');
      await editor(page).click();
      await editor(page).fill('로그 1\n로그 2');
      await page.keyboard.press('Control+A');
      await page.getByRole('button', { name: '접기 블록' }).click();
      await page.keyboard.type('배치 로그');
      const text = await page.locator('.cm-content').innerText();
      if (!text.includes('<details><summary>배치 로그</summary>') || !text.includes('로그 2')) throw new Error('원문: ' + text.slice(0, 120));
      await page.getByLabel('미리보기 영역').locator('details summary', { hasText: '배치 로그' }).waitFor();
    });
    await step('큰 이미지 첨부(1400px 캡처)', async () => {
      await page.keyboard.press('Control+End');
      const png = await page.screenshot({ clip: { x: 0, y: 0, width: 1400, height: 600 }, scale: 'css' });
      await Promise.all([waitRes(page, '/api/uploads'), page.locator('input[type=file]').setInputFiles({ name: 'r064-capture.png', mimeType: 'image/png', buffer: png })]);
      await page.locator('.cm-content').getByText('/api/files/').waitFor();
    });
    await step('임시 저장(R-062): 저장하지 않고 다른 화면으로 갔다 다시 열면 안내 → 불러오기로 되살림', async () => {
      await page.getByTestId('draft-saved').waitFor();
      await page.goto(B + '/app/dashboard');
      await page.goto(NEW);
      const notice = page.getByRole('status', { name: /임시 저장본/ });
      await notice.waitFor();
      if ((await page.locator('.cm-content').innerText()).includes('배치 로그')) throw new Error('고르기 전에 본문이 바뀜');
      await notice.getByRole('button', { name: '불러오기' }).click();
      await page.locator('.cm-content').getByText('배치 로그').waitFor();
      const title = await page.getByRole('textbox', { name: '제목' }).inputValue();
      const tags = await page.getByPlaceholder('입력 뒤 Enter').locator('xpath=ancestor::div[contains(@class,"TagsInput")][1]').innerText().catch(() => '');
      console.log(`     되살린 제목 "${title}", 태그 칸 "${tags.replace(/\s+/g, ' ').trim()}"`);
      if (title !== 'r064 브라우저 문서') throw new Error('제목이 돌아오지 않음');
    });
    await step('저장 → 첨부가 붙고, 다시 새 위키를 열면 안내가 없음(임시 저장본 지움)', async () => {
      const [res] = await Promise.all([waitRes(page, '/api/spaces/1/wikis'), page.getByRole('button', { name: '저장', exact: true }).click()]);
      wiki = (await res.json()).data.wikiIdx;
      await page.waitForURL('**/app/wikis/' + wiki);
      await page.getByLabel('첨부', { exact: true }).getByRole('link', { name: 'r064-capture.png' }).waitFor();
      await page.goto(NEW);
      await page.getByRole('heading', { name: '새 위키' }).waitFor();
      await page.waitForTimeout(800);
      if (await page.getByRole('status', { name: /임시 저장본/ }).count()) throw new Error('저장 뒤에도 안내가 남음');
      console.log('     위키 ' + wiki);
    });
    await step('이미지 크게 보기(R-065): 본문 이미지를 누르면 창에 맞춘 크기 → 원본 100% → Esc', async () => {
      await page.goto(B + '/app/wikis/' + wiki);
      const img = page.locator('.markdown-body img[src*="/api/files/"]').first();
      await img.waitFor();
      await page.waitForFunction(() => { const i = document.querySelector('.markdown-body img[src*="/api/files/"]'); return i && i.complete && i.naturalWidth > 0; });
      const shown = await img.evaluate(i => `${Math.round(i.getBoundingClientRect().width)}px(원본 ${i.naturalWidth}px), 커서 ${getComputedStyle(i).cursor}`);
      await img.click();
      const dialog = page.getByRole('dialog', { name: '이미지 크게 보기' });
      await dialog.waitFor();
      const scale = await dialog.getByTestId('image-zoom-scale').innerText();
      const big = dialog.locator('img');
      const fitW = await big.evaluate(i => Math.round(i.getBoundingClientRect().width));
      await dialog.getByRole('button', { name: '원본 크기' }).click();
      const fullW = await big.evaluate(i => Math.round(i.getBoundingClientRect().width));
      console.log(`     본문 ${shown}, 창 처음 ${scale}·${fitW}px, 원본 ${await dialog.getByTestId('image-zoom-scale').innerText()}·${fullW}px`);
      if (!(fitW > 730 && fullW >= 1400)) throw new Error('창의 크기가 기대와 다름');
      await page.keyboard.press('Escape');
      await dialog.waitFor({ state: 'detached' });
    });
    await step('보기 화면: 접기 블록이 접힌 채 보이고, 누르면 펼쳐짐', async () => {
      const details = page.locator('.markdown-body details').first();
      if (await details.evaluate(d => d.open)) throw new Error('처음부터 펼쳐짐');
      await details.locator('summary').click();
      if (!(await details.evaluate(d => d.open))) throw new Error('펼쳐지지 않음');
    });
  }

  if (phase === 'wikimove') {
    // 65 (2026-12-08 R-066): 위키 이동. 회원이 하위 글이 있는 자기 문서를 다른 공간의 문서 아래로 옮긴다(DB 백업 뒤 실행)
    track(page, 'user');
    const api = (p, method, body) => page.evaluate(async ([p, method, body]) => {
      const token = decodeURIComponent((document.cookie.match(/XSRF-TOKEN=([^;]+)/) || [])[1] || '');
      const r = await fetch(p, { method, headers: { 'X-XSRF-TOKEN': token, 'Content-Type': 'application/json' }, body: body ? JSON.stringify(body) : undefined });
      const text = await r.text();
      let json = null;
      try { json = JSON.parse(text); } catch (e) { /* 본문이 JSON이 아님 */ }
      return { status: r.status, json, text: text.slice(0, 120) };
    }, [p, method, body]);
    const create = async (spaceIdx, title, extra = {}) => {
      const r = await api(`/api/spaces/${spaceIdx}/wikis`, 'POST', { title, markdown: title + ' 본문', tags: ['r066'], ...extra });
      if (r.status !== 200) throw new Error(`${title} ${r.status} ${r.text}`);
      return r.json.data.wikiIdx;
    };
    const find = (nodes, idx) => { for (const n of nodes) { if (n.wikiIdx === idx) return n; const c = find(n.children, idx); if (c) return c; } return null; };
    const tree = async spaceIdx => (await api(`/api/spaces/${spaceIdx}/wiki-tree?page=1&size=100`, 'GET')).json.data.items;
    let P, C, G, T, X, target;
    await step('회원: 공간 1에 문서 P ─ 하위 C ─ 하위 G, P에 댓글·즐겨찾기 (API)', async () => {
      await login(page, 'user@taswiki.local');
      P = await create(1, 'r066 옮길 문서');
      C = await create(1, 'r066 하위', { parentIdx: P });
      G = await create(1, 'r066 하위의 하위', { parentIdx: C });
      if ((await api(`/api/wikis/${P}/comments`, 'POST', { text: 'r066 댓글' })).status !== 200) throw new Error('댓글');
      if ((await api(`/api/wikis/${P}/favorite`, 'POST')).status !== 200) throw new Error('즐겨찾기');
      const spaces = (await api(`/api/wikis/${P}/move/spaces`, 'GET')).json.data;
      target = spaces.find(s => !s.current);
      if (!target) throw new Error('옮길 다른 공간이 없음');
      T = await create(target.spaceIdx, 'r066 새 부모');
      console.log(`     P ${P}, C ${C}, G ${G}, 옮길 공간 ${target.spaceIdx}(${target.name}, 후보 ${spaces.length}개), 새 부모 ${T}`);
    });
    await step('화면: 이동 → 창에 하위 글 안내 → 공간·부모 고르기 → 옮기기 → 공간 이름이 바뀜', async () => {
      await page.goto(B + '/app/wikis/' + P);
      await page.getByRole('heading', { name: 'r066 옮길 문서' }).waitFor();
      await (await wikiMenu(page, '이동')).click();
      const dialog = page.getByRole('dialog', { name: '위키 이동' });
      await dialog.getByText('하위 글 2개도 함께 옮겨집니다').waitFor();
      await dialog.getByLabel('공간', { exact: true }).first().click();
      await page.getByRole('option', { name: target.name, exact: true }).click();
      const parentBox = dialog.getByLabel('부모 문서', { exact: true }).first();
      await parentBox.click();
      await parentBox.fill('r066 새');
      await page.getByRole('option', { name: 'r066 새 부모' }).click();
      const [res] = await Promise.all([waitRes(page, `/api/wikis/${P}/move`), dialog.getByRole('button', { name: '옮기기' }).click()]);
      if (res.status() !== 200) throw new Error('이동 ' + res.status());
      await page.getByText('하위 글 2개와 함께 옮겼습니다.').waitFor();
      await page.getByRole('link', { name: target.name }).first().waitFor();
    });
    await step('새 공간 트리: 새 부모 ─ P ─ C ─ G, 원래 공간 트리에는 없음', async () => {
      const t = find(await tree(target.spaceIdx), T);
      const p = t && t.children.find(n => n.wikiIdx === P);
      const c = p && p.children.find(n => n.wikiIdx === C);
      const g = c && c.children.find(n => n.wikiIdx === G);
      if (!g) throw new Error('새 공간 트리 모양이 다름: ' + JSON.stringify(t).slice(0, 200));
      if (find(await tree(1), P) || find(await tree(1), C)) throw new Error('원래 공간에 남음');
    });
    await step('딸린 데이터: 댓글·태그·리비전·즐겨찾기가 따라감', async () => {
      const w = (await api(`/api/wikis/${P}`, 'GET')).json.data;
      const comments = (await api(`/api/wikis/${P}/comments`, 'GET')).json.data;
      const revisions = (await api(`/api/wikis/${P}/revisions`, 'GET')).json.data;
      const fav = (await api('/api/me/favorites', 'GET')).json.data.wikis.find(f => f.wikiIdx === P);
      const g = (await api(`/api/wikis/${G}`, 'GET')).json.data;
      console.log(`     공간 ${w.spaceIdx}, 댓글 ${comments.length}, 태그 ${w.tags.join(',')}, 리비전 ${revisions.length}, 즐겨찾기 공간 ${fav && fav.spaceIdx}, G 공간 ${g.spaceIdx}`);
      if (w.spaceIdx !== target.spaceIdx || g.spaceIdx !== target.spaceIdx || comments.length !== 1 || !w.tags.includes('r066') || revisions.length < 1 || !fav || fav.spaceIdx !== target.spaceIdx) throw new Error('따라가지 않은 것이 있음');
    });
    await step('막는 경우: 자기 하위 글 아래·지금 자리 400', async () => {
      const a = await api(`/api/wikis/${P}/move`, 'POST', { spaceIdx: target.spaceIdx, parentIdx: G });
      const b = await api(`/api/wikis/${P}/move`, 'POST', { spaceIdx: target.spaceIdx, parentIdx: T });
      console.log(`     하위 글 아래 ${a.status}, 지금 자리 ${b.status}`);
      if (a.status !== 400 || b.status !== 400) throw new Error('400이 아님');
    });
    await step('맨 위로: 공간 1의 맨 위로 옮기면 P가 맨 위 묶음이 되고 C·G가 그 아래', async () => {
      const r = await api(`/api/wikis/${P}/move`, 'POST', { spaceIdx: 1, parentIdx: null });
      if (r.status !== 200 || r.json.data.moved !== 3) throw new Error(r.status + ' ' + r.text);
      const roots = await tree(1);
      const p = roots.find(n => n.wikiIdx === P);
      if (!p || !find(p.children, G)) throw new Error('맨 위 묶음이 아님');
      if (find(await tree(target.spaceIdx), P)) throw new Error('옮길 공간에 남음');
    });
    const ctx2 = await browser.newContext();
    const admin = await ctx2.newPage();
    admin.setDefaultTimeout(15000);
    track(admin, 'admin');
    await step('권한: 남의 글은 이동 버튼 없음·403, 관리자는 남의 글도, 수정 권한 없는 공간으로는 403', async () => {
      await login(admin, 'admin@taswiki.local');
      const adminApi = (p, method, body) => admin.evaluate(async ([p, method, body]) => {
        const token = decodeURIComponent((document.cookie.match(/XSRF-TOKEN=([^;]+)/) || [])[1] || '');
        const r = await fetch(p, { method, headers: { 'X-XSRF-TOKEN': token, 'Content-Type': 'application/json' }, body: body ? JSON.stringify(body) : undefined });
        return { status: r.status, json: await r.json().catch(() => null) };
      }, [p, method, body]);
      const x = (await adminApi('/api/spaces/1/wikis', 'POST', { title: 'r066 관리자 글', markdown: 'x', tags: [] })).json.data.wikiIdx;
      X = x;
      const view = (await api(`/api/wikis/${x}`, 'GET')).json.data;
      const denied = await api(`/api/wikis/${x}/move`, 'POST', { spaceIdx: target.spaceIdx, parentIdx: null });
      const deniedList = await api(`/api/wikis/${x}/move/spaces`, 'GET');
      await page.goto(B + '/app/wikis/' + x);
      await page.getByRole('heading', { name: 'r066 관리자 글' }).waitFor();
      const button = await (await wikiMenu(page, '이동')).count();
      const byAdmin = await adminApi(`/api/wikis/${C}/move`, 'POST', { spaceIdx: 1, parentIdx: x });
      // 관리자는 모든 공간을 고칠 수 있다. 회원 목록에 없는 공간이 회원이 수정 권한이 없는 공간이다
      const all = (await adminApi(`/api/wikis/${x}/move/spaces`, 'GET')).json.data;
      const mine = (await api(`/api/wikis/${P}/move/spaces`, 'GET')).json.data.map(s => s.spaceIdx);
      const closed = all.find(s => !mine.includes(s.spaceIdx));
      const noEdit = closed ? (await api(`/api/wikis/${P}/move`, 'POST', { spaceIdx: closed.spaceIdx, parentIdx: null })).status : '공간 없음';
      console.log(`     남의 글 canMove ${view.canMove}, 버튼 ${button}, 이동 ${denied.status}, 후보 ${deniedList.status} / 관리자가 회원 글 이동 ${byAdmin.status} / 수정 권한 없는 공간(${closed ? closed.spaceIdx : '-'}) ${noEdit}`);
      if (view.canMove || button || denied.status !== 403 || deniedList.status !== 403 || byAdmin.status !== 200) throw new Error('권한 판정이 기대와 다름');
      if (closed && noEdit !== 403) throw new Error('수정 권한 없는 공간으로 옮겨짐');
    });
    await step('그룹 관리자(66, R-067): 등급 3 회원은 관리하는 그룹 공간의 남의 글을 옮기고, 그 밖의 남의 글·그룹을 지운 뒤에는 403', async () => {
      const adminApi = (p, method, body) => admin.evaluate(async ([p, method, body]) => {
        const token = decodeURIComponent((document.cookie.match(/XSRF-TOKEN=([^;]+)/) || [])[1] || '');
        const r = await fetch(p, { method, headers: { 'X-XSRF-TOKEN': token, 'Content-Type': 'application/json' }, body: body ? JSON.stringify(body) : undefined });
        const text = await r.text();
        let json = null;
        try { json = JSON.parse(text); } catch (e) { /* 본문이 JSON이 아님 */ }
        return { status: r.status, json, text: text.slice(0, 120) };
      }, [p, method, body]);
      const must = (r, what) => { if (r.status !== 200) throw new Error(`${what} ${r.status} ${r.text}`); return r.json.data; };
      // 관리자: 회원을 등급 3으로, 회원이 관리하는 그룹, 그 그룹에 수정 권한을 준 그룹 공개 공간, 그 공간에 관리자 글 Y
      const me = must(await api('/api/me', 'GET'), '내 정보');
      const detail = must(await adminApi(`/api/admin/users/${me.userIdx}`, 'GET'), '회원 상세');
      must(await adminApi(`/api/admin/users/${me.userIdx}`, 'PUT', { grade: 3, techYn: detail.techYn || 'N', point: detail.point || 0 }), '등급 3');
      const group = must(await adminApi('/api/admin/groups', 'POST', { name: 'r067 팀 ' + Date.now() % 100000, type: '1', info: '', ownerIdx: me.userIdx }), '그룹').groupIdx;
      const space = must(await adminApi('/api/spaces', 'POST', {
        name: 'r067 팀 공간 ' + Date.now() % 100000, description: '', exposed: true,
        viewPrivacy: 'GROUP', editPrivacy: 'GROUP', viewGroups: [group], viewUsers: [], editGroups: [group], editUsers: [],
      }), '공간').spaceIdx;
      const Y = must(await adminApi(`/api/spaces/${space}/wikis`, 'POST', { title: 'r067 팀 공간의 관리자 글', markdown: 'y', tags: [] }), 'Y').wikiIdx;
      // 회원은 다시 로그인해야 세션 등급이 3이 된다
      await page.context().clearCookies();
      await login(page, 'user@taswiki.local');
      const grade = must(await api('/api/me', 'GET'), '내 정보').grade;
      const yView = must(await api(`/api/wikis/${Y}`, 'GET'), 'Y 보기');
      await page.goto(B + '/app/wikis/' + Y);
      await page.getByRole('heading', { name: 'r067 팀 공간의 관리자 글' }).waitFor();
      const yButton = await (await wikiMenu(page, '이동')).count();
      // X: 앞 단계에서 관리자가 공간 1(그룹 공간 아님)에 쓴 글
      const xCanMove = must(await api(`/api/wikis/${X}`, 'GET'), 'X 보기').canMove;
      const xMove = (await api(`/api/wikis/${X}/move`, 'POST', { spaceIdx: space, parentIdx: null })).status;
      const yMove = await api(`/api/wikis/${Y}/move`, 'POST', { spaceIdx: 1, parentIdx: null });
      // 공간 1로 옮긴 Y는 이제 그룹 공간의 글이 아니다(공간 1은 이 그룹의 공간이 아님). 다시 팀 공간으로 옮기는 것은 403
      // 그룹을 지운 뒤의 403은 그룹 회원 행도 사용 안 함이 되므로 수정 권한이 먼저 걸릴 수 있다(어느 쪽이든 옮기지 못함)
      const yBack = (await api(`/api/wikis/${Y}/move`, 'POST', { spaceIdx: space, parentIdx: null })).status;
      // 그룹 공간에 다시 관리자 글 Z를 쓰고 그룹을 지우면(사용 안 함) 403
      const Z = must(await adminApi(`/api/spaces/${space}/wikis`, 'POST', { title: 'r067 그룹 지운 뒤', markdown: 'z', tags: [] }), 'Z').wikiIdx;
      const zBefore = must(await api(`/api/wikis/${Z}`, 'GET'), 'Z 보기').canMove;
      must(await adminApi(`/api/admin/groups/${group}`, 'DELETE'), '그룹 삭제');
      const zAfter = await api(`/api/wikis/${Z}/move/spaces`, 'GET');
      console.log(`     등급 ${grade}, 그룹 ${group}, 팀 공간 ${space} / Y canMove ${yView.canMove}, 버튼 ${yButton}, 이동 ${yMove.status} / 그룹 공간 밖 관리자 글 canMove ${xCanMove}, 이동 ${xMove} / 옮긴 Y 되돌리기 ${yBack} / 그룹 삭제 전 Z ${zBefore}, 뒤 ${zAfter.status}`);
      if (grade !== 3 || !yView.canMove || !yButton || yMove.status !== 200) throw new Error('그룹 공간의 남의 글을 옮기지 못함');
      if (xCanMove !== false || xMove !== 403 || yBack !== 403) throw new Error('그룹 공간 밖의 남의 글이 옮겨짐');
      if (zBefore !== true || zAfter.status !== 403) throw new Error('지운 그룹이 권한으로 남음');
    });
    // 403은 일부러 낸 것이라 오류에서 뺀다
    for (let i = errors.length - 1; i >= 0; i--) if (/status of (403|400)/.test(errors[i])) errors.splice(i, 1);
  }

  if (phase === 'groupaccess') {
    // 67 (2026-12-09 R-068): 그룹에서 뺀 회원·지운 그룹의 회원은 그룹 공간 권한을 잃는다(DB 백업 뒤 실행)
    track(page, 'user');
    const call = (pg, p, method, body) => pg.evaluate(async ([p, method, body]) => {
      const token = decodeURIComponent((document.cookie.match(/XSRF-TOKEN=([^;]+)/) || [])[1] || '');
      const r = await fetch(p, { method, headers: { 'X-XSRF-TOKEN': token, 'Content-Type': 'application/json' }, body: body ? JSON.stringify(body) : undefined });
      const text = await r.text();
      let json = null;
      try { json = JSON.parse(text); } catch (e) { /* 본문이 JSON이 아님 */ }
      return { status: r.status, json, text: text.slice(0, 120) };
    }, [p, method, body]);
    const must = (r, what) => { if (r.status !== 200) throw new Error(`${what} ${r.status} ${r.text}`); return r.json.data; };
    const ctx2 = await browser.newContext();
    const admin = await ctx2.newPage();
    admin.setDefaultTimeout(15000);
    track(admin, 'admin');
    const tag = String(Date.now() % 100000);
    let G, S, W, title, userIdx;
    // 회원이 지금 그 공간·위키를 쓸 수 있는지 한 줄로
    const probe = async () => {
      const wiki = await call(page, `/api/wikis/${W}`, 'GET');
      const inList = (must(await call(page, '/api/spaces?scope=all', 'GET'), '공간 목록')).some(s => s.spaceIdx === S);
      const inJoined = (must(await call(page, '/api/spaces?scope=joined', 'GET'), '들어간 공간')).some(s => s.spaceIdx === S);
      const inSearch = must(await call(page, '/api/search/wikis?q=' + encodeURIComponent(title), 'GET'), '검색').items.some(i => i.wikiIdx === W);
      const write = await call(page, `/api/spaces/${S}/wikis`, 'POST', { title: 'r068 회원 글 ' + Date.now() % 100000, markdown: 'm', tags: [] });
      return { view: wiki.status, canEdit: wiki.status === 200 ? wiki.json.data.canEdit : null, inList, inJoined, inSearch, write: write.status };
    };
    const show = p => `보기 ${p.view}, canEdit ${p.canEdit}, 공간 목록 ${p.inList}, 들어간 공간 ${p.inJoined}, 검색 ${p.inSearch}, 글쓰기 ${p.write}`;
    await step('준비: 관리자가 그룹(회원 포함)·그룹 공개 공간(조회·수정 그룹)·위키를 만든다 (API)', async () => {
      await login(page, 'user@taswiki.local');
      await login(admin, 'admin@taswiki.local');
      userIdx = must(await call(page, '/api/me', 'GET'), '회원 정보').userIdx;
      const adminIdx = must(await call(admin, '/api/me', 'GET'), '관리자 정보').userIdx;
      G = must(await call(admin, '/api/admin/groups', 'POST', { name: 'r068 팀 ' + tag, type: '1', info: '', ownerIdx: adminIdx }), '그룹').groupIdx;
      must(await call(admin, `/api/admin/groups/${G}/users`, 'POST', { userIdxs: [userIdx] }), '그룹 회원 넣기');
      S = must(await call(admin, '/api/spaces', 'POST', {
        name: 'r068 팀 공간 ' + tag, description: '', exposed: true,
        viewPrivacy: 'GROUP', editPrivacy: 'GROUP', viewGroups: [G], viewUsers: [], editGroups: [G], editUsers: [],
      }), '공간').spaceIdx;
      title = 'r068 그룹 문서 ' + tag;
      W = must(await call(admin, `/api/spaces/${S}/wikis`, 'POST', { title, markdown: 'w', tags: [] }), '위키').wikiIdx;
      console.log(`     그룹 ${G}, 공간 ${S}, 위키 ${W}, 회원 ${userIdx}`);
    });
    await step('그룹 회원: 공간 목록·검색에 나오고 보기·쓰기 가능', async () => {
      const p = await probe();
      console.log('     ' + show(p));
      if (p.view !== 200 || !p.canEdit || !p.inList || !p.inJoined || !p.inSearch || p.write !== 200) throw new Error('그룹 회원 권한이 없음');
    });
    await step('그룹에서 뺀 회원: 보기·쓰기 403, 공간 목록·검색에서 빠짐', async () => {
      must(await call(admin, `/api/admin/groups/${G}/users?userIdxs=${userIdx}`, 'DELETE'), '그룹 회원 빼기');
      const p = await probe();
      console.log('     ' + show(p));
      if (p.view !== 403 || p.inList || p.inJoined || p.inSearch || p.write !== 403) throw new Error('뺀 회원이 권한을 계속 받음');
    });
    await step('다시 넣은 회원: 권한이 돌아옴', async () => {
      must(await call(admin, `/api/admin/groups/${G}/users`, 'POST', { userIdxs: [userIdx] }), '그룹 회원 다시 넣기');
      const p = await probe();
      console.log('     ' + show(p));
      if (p.view !== 200 || !p.canEdit || !p.inList || !p.inSearch || p.write !== 200) throw new Error('다시 넣은 회원의 권한이 돌아오지 않음');
    });
    await step('지운 그룹: 회원 403, 공간 정보 구성원·설정의 고른 그룹에 지운 그룹이 없음', async () => {
      must(await call(admin, `/api/admin/groups/${G}`, 'DELETE'), '그룹 삭제');
      const p = await probe();
      const info = must(await call(admin, `/api/spaces/${S}`, 'GET'), '공간 정보');
      const settings = must(await call(admin, `/api/spaces/${S}/settings`, 'GET'), '공간 설정');
      const members = [...info.viewMembers, ...info.editMembers].filter(m => m.type === 'GROUP').length;
      const selected = settings.viewGroups.length + settings.editGroups.length;
      console.log(`     ${show(p)} / 구성원의 그룹 ${members}, 설정의 고른 그룹 ${selected}`);
      if (p.view !== 403 || p.inList || p.inSearch || p.write !== 403) throw new Error('지운 그룹의 회원이 권한을 계속 받음');
      if (members || selected) throw new Error('지운 그룹이 화면에 남음');
    });
    // 403은 일부러 낸 것이라 오류에서 뺀다
    for (let i = errors.length - 1; i >= 0; i--) if (/status of 403/.test(errors[i])) errors.splice(i, 1);
  }

  if (phase === 'tablepaste') {
    // 68 (2026-12-09 R-069): 엑셀·HTML 표 붙여 넣기 → 마크다운 표. 새 위키 작성 화면에서 붙여 넣기 사건을 보낸다.
    // 저장하지 않아 DB를 바꾸지 않는다(그림만 붙여 넣는 경우만 임시 첨부 하나를 올린다)
    track(page, 'user');
    const uploads = [];
    page.on('request', (r) => { if (r.method() === 'POST' && r.url().includes('/api/uploads')) uploads.push(r.url()); });
    const editor = page.locator('.cm-content');
    const doc = () => page.evaluate(() => Array.from(document.querySelectorAll('.cm-content .cm-line')).map((l) => l.textContent).join('\n'));
    const clear = async () => { await editor.click(); await page.keyboard.press('Control+A'); await page.keyboard.press('Delete'); };
    // 1×1 PNG(엑셀은 표 글자와 함께 그림도 클립보드에 넣는다)
    const PNG = 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==';
    const paste = (data, withImage = false) => page.evaluate(([data, withImage, png]) => {
      const el = document.querySelector('.cm-content');
      el.focus();
      const dt = new DataTransfer();
      for (const [k, v] of Object.entries(data)) dt.setData(k, v);
      if (withImage) dt.items.add(new File([Uint8Array.from(atob(png), (c) => c.charCodeAt(0))], 'image.png', { type: 'image/png' }));
      el.dispatchEvent(new ClipboardEvent('paste', { clipboardData: dt, bubbles: true, cancelable: true }));
    }, [data, withImage, PNG]);
    const TSV = 'SR\t제목\t담당\n101\t로그인 | 오류\t김\n102\t"메모\n두 줄"\t이\n';
    await step('로그인 → 새 위키 작성 화면', async () => {
      await login(page, 'user@taswiki.local');
      await page.goto(B + '/app/spaces/1/wikis/new');
      await editor.waitFor();
      await clear();
    });
    await step('엑셀 탭 텍스트(그림 함께): 업로드 없이 표, 칸 안 |·줄바꿈 처리, 미리보기에 표', async () => {
      await paste({ 'text/plain': TSV }, true);
      await page.getByText('표를 마크다운 표로 바꿨습니다.').first().waitFor();
      const d = await doc();
      console.log('     ' + JSON.stringify(d));
      const expected = '| SR | 제목 | 담당 |\n| --- | --- | --- |\n| 101 | 로그인 \\| 오류 | 김 |\n| 102 | 메모<br>두 줄 | 이 |';
      if (!d.includes(expected)) throw new Error('표가 다름');
      await page.locator('[aria-label="미리보기 영역"] table th', { hasText: '담당' }).waitFor();
      const cells = await page.locator('[aria-label="미리보기 영역"] table tbody tr').count();
      if (cells !== 2 || uploads.length) throw new Error(`미리보기 줄 ${cells}, 업로드 ${uploads.length}`);
    });
    await step('Ctrl+Z 한 번: 원래 탭 텍스트가 남음', async () => {
      await editor.click();
      await page.keyboard.press('Control+z');
      const d = await doc();
      console.log('     ' + JSON.stringify(d));
      if (d.includes('| SR') || !d.includes('SR\t제목\t담당') || !d.includes('101\t로그인 | 오류\t김')) throw new Error('원문으로 돌아가지 않음');
    });
    await step('웹 페이지 HTML 표: 표로, 표 밖 글이 섞이면 그대로', async () => {
      await clear();
      await paste({ 'text/html': '<table><tr><th>이름</th><th>값</th></tr><tr><td>가</td><td>1</td></tr></table>', 'text/plain': '이름\t값\n가\t1' });
      const a = await doc();
      await clear();
      await paste({ 'text/html': '<p>설명</p><table><tr><td>가</td><td>1</td></tr></table>', 'text/plain': '설명\n가\t1' });
      const b = await doc();
      console.log('     표만 ' + JSON.stringify(a) + ' / 글 섞임 ' + JSON.stringify(b));
      if (!a.includes('| 이름 | 값 |\n| --- | --- |\n| 가 | 1 |') || b !== '설명\n가\t1') throw new Error('HTML 표 처리가 다름');
    });
    await step('바꾸지 않음: 일반 글, 한 줄 탭 글, 코드 블록 안', async () => {
      await clear();
      await paste({ 'text/plain': '그냥 글\n두 줄' });
      const a = await doc();
      await clear();
      await paste({ 'text/plain': 'a\tb' });
      const b = await doc();
      await clear();
      await page.keyboard.type('```\n');
      await paste({ 'text/plain': 'x\ty\n1\t2' });
      const c = await doc();
      console.log('     ' + JSON.stringify([a, b, c]));
      if (a !== '그냥 글\n두 줄' || b !== 'a\tb' || !c.includes('x\ty\n1\t2') || c.includes('| x')) throw new Error('바꾸지 말아야 할 것을 바꿈');
    });
    await step('그림만 붙여 넣기: 전처럼 업로드해 그림 문법을 넣음', async () => {
      await clear();
      const [res] = await Promise.all([waitRes(page, '/api/uploads'), paste({}, true)]);
      await page.waitForFunction(() => document.querySelector('.cm-content').textContent.includes('/api/files/'));
      const d = await doc();
      console.log(`     업로드 ${res.status()}, ${JSON.stringify(d)}`);
      if (res.status() !== 200 || !d.startsWith('![')) throw new Error('그림 업로드가 되지 않음');
    });
  }

  if (phase === 'codehighlight') {
    // 69 (2026-12-09 R-070): 보기 화면 코드 강조·diff 줄 색·복사 버튼, HTML 저장에 강조가 남음(DB 백업 뒤 실행: 위키를 하나 만든다)
    track(page, 'user');
    const fence = '```';
    const md = [
      fence + 'java', '@Transactional(readOnly = true)', 'public List<WikiVo> findBySpace(int spaceIdx) {', '    // 공간의 사용 중인 위키만', '    return wikiDao.selectList("Wiki.bySpace", spaceIdx);', '}', fence, '',
      fence + 'sql', 'SELECT w.WE_WIKI_IDX AS wikiIdx', '  FROM WE_WIKI w', " WHERE w.WE_USE_YN = 'Y';", fence, '',
      fence + 'diff', '@@ -12,7 +12,8 @@ public class LoginService {', '     String id = normalize(input);', '-    if (user.getPwd().equals(pwd)) {', '+    if (passwordService.matches(pwd, user.getPwd())) {', '         return user;', fence, '',
      fence, '언어를 적지 않은 블록 <b>글자</b>', fence, '',
    ].join('\n');
    let W;
    const bg = (sel) => page.evaluate((s) => { const e = document.querySelector(s); return e ? getComputedStyle(e).backgroundColor : null; }, sel);
    await step('회원: 코드 블록 4개가 든 위키 만들기 (API) → 보기 화면', async () => {
      await login(page, 'user@taswiki.local');
      W = await page.evaluate(async (md) => {
        const token = decodeURIComponent((document.cookie.match(/XSRF-TOKEN=([^;]+)/) || [])[1] || '');
        const r = await fetch('/api/spaces/1/wikis', { method: 'POST', headers: { 'X-XSRF-TOKEN': token, 'Content-Type': 'application/json' }, body: JSON.stringify({ title: 'r070 코드 강조', markdown: md, tags: [] }) });
        return (await r.json()).data.wikiIdx;
      }, md);
      await page.goto(B + '/app/wikis/' + W);
      await page.locator('.markdown-body pre.code-block').first().waitFor();
      console.log('     위키 ' + W);
    });
    await step('Java·SQL 강조, 언어 이름, 언어 없는 블록은 글자 그대로(복사 버튼만)', async () => {
      const r = await page.evaluate(() => {
        const q = (s) => document.querySelector(s);
        const plain = document.querySelectorAll('.markdown-body pre')[3];
        return {
          javaKw: Array.from(document.querySelectorAll('.markdown-body code.language-java .hljs-keyword')).map((e) => e.textContent).join(','),
          javaType: q('.markdown-body code.language-java .hljs-type')?.textContent,
          javaStr: q('.markdown-body code.language-java .hljs-string')?.textContent,
          javaComment: q('.markdown-body code.language-java .hljs-comment')?.textContent,
          sqlKw: Array.from(document.querySelectorAll('.markdown-body code.language-sql .hljs-keyword')).map((e) => e.textContent).join(','),
          langs: Array.from(document.querySelectorAll('.markdown-body .code-lang')).map((e) => e.textContent).join(','),
          copies: document.querySelectorAll('.markdown-body .code-copy').length,
          plainSpans: plain.querySelectorAll('code span').length,
          plainText: plain.querySelector('code').textContent,
          bold: plain.querySelector('b') !== null,
          kwColor: getComputedStyle(q('.markdown-body .hljs-keyword')).color,
        };
      });
      console.log('     ' + JSON.stringify(r));
      if (r.javaKw !== 'public,return' || r.javaType !== 'int' || r.javaStr !== '"Wiki.bySpace"' || r.javaComment !== '// 공간의 사용 중인 위키만' || !r.sqlKw.includes('SELECT') || r.langs !== 'java,sql,diff'
        || r.copies !== 4 || r.plainSpans !== 0 || !r.plainText.includes('<b>글자</b>') || r.bold || r.kwColor !== 'rgb(207, 34, 46)') throw new Error('강조가 기대와 다름');
    });
    await step('diff: + 초록, - 빨강, @@ 파랑 배경, 그 밖은 배경 없음', async () => {
      const r = { add: await bg('.diff-add'), del: await bg('.diff-del'), hunk: await bg('.diff-hunk'), ctx: await bg('.diff-line:not(.diff-add):not(.diff-del):not(.diff-hunk)') };
      console.log('     ' + JSON.stringify(r));
      if (r.add !== 'rgb(218, 251, 225)' || r.del !== 'rgb(255, 235, 233)' || r.hunk !== 'rgb(221, 244, 255)' || r.ctx !== 'rgba(0, 0, 0, 0)') throw new Error('diff 줄 색이 다름');
    });
    await step('복사 버튼: 누르면 "복사됨"(http 주소라 execCommand 경로)', async () => {
      const button = page.locator('.markdown-body code.language-sql').locator('xpath=..').locator('.code-copy');
      await button.click();
      await page.waitForFunction(() => Array.from(document.querySelectorAll('.code-copy')).some((b) => b.textContent === '복사됨'));
      const secure = await page.evaluate(() => window.isSecureContext);
      console.log('     보안 컨텍스트 ' + secure + ', 버튼 "복사됨"');
    });
    await step('HTML 저장: 강조 span·diff 줄과 색 CSS가 남고, 복사 버튼·언어 이름은 없음', async () => {
      const [download] = await Promise.all([page.waitForEvent('download'), (await wikiMenu(page, 'HTML 저장')).click()]);
      const html = fs.readFileSync(await download.path(), 'utf8');
      const r = { keyword: html.includes('class="hljs-keyword"'), diff: html.includes('class="diff-line diff-add"'), css: html.includes('.diff-line.diff-add'), copy: html.includes('code-copy'), lang: html.includes('code-lang'), script: html.includes('<script') };
      console.log('     ' + JSON.stringify(r));
      if (!r.keyword || !r.diff || !r.css || r.copy || r.lang || r.script) throw new Error('내보내기가 기대와 다름');
    });
  }

  if (phase === 'darkmode') {
    // 70 (2026-12-09 R-071): 다크 모드. PC 설정이 어두운 브라우저(colorScheme dark)로 시작한다(DB 백업 뒤 실행: 위키를 하나 만든다)
    const ctxDark = await browser.newContext({ colorScheme: 'dark', viewport: { width: 1280, height: 900 } });
    const dp = await ctxDark.newPage();
    dp.setDefaultTimeout(15000);
    track(dp, 'user');
    const attr = (p) => p.evaluate(() => document.documentElement.getAttribute('data-mantine-color-scheme'));
    const style = (p, sel, prop) => p.evaluate(([s, pr]) => { const e = document.querySelector(s); return e ? getComputedStyle(e)[pr] : null; }, [sel, prop]);
    let W;
    await step('PC 설정이 어두우면 처음부터 어둡게: 바탕·헤더 색, 토글 켜짐(77 R-078 토글 스위치)', async () => {
      await login(dp, 'user@taswiki.local');
      await dp.locator('.tw-scheme[aria-checked="true"]').waitFor();
      const r = { attr: await attr(dp), body: await style(dp, 'body', 'backgroundColor'), header: await style(dp, '.tw-hd', 'backgroundColor') };
      console.log('     ' + JSON.stringify(r));
      // 101(R-101): 헤더는 한 덩어리(.tw-hd). 어두운 색은 theme.ts의 dark 색(바탕 dark-7, 헤더 dark-6)
      if (r.attr !== 'dark' || r.body !== 'rgb(13, 17, 23)' || r.header !== 'rgb(21, 27, 35)') throw new Error('어둡게 시작하지 않음');
    });
    await step('토글로 밝게 → 새로 열어도 밝게(PC 설정보다 고른 값), 다시 어둡게', async () => {
      await dp.getByRole('switch', { name: '어둡게 보기' }).click();
      await dp.locator('.tw-scheme[aria-checked="false"]').waitFor();
      const saved = await dp.evaluate(() => localStorage.getItem('taswiki-color-scheme'));
      await dp.reload();
      await dp.locator('.tw-scheme[aria-checked="false"]').waitFor();
      const r = { saved, attr: await attr(dp), body: await style(dp, 'body', 'backgroundColor'), header: await style(dp, '.tw-hd', 'backgroundColor') };
      console.log('     ' + JSON.stringify(r));
      if (saved !== 'light' || r.attr !== 'light' || r.body !== 'rgb(255, 255, 255)' || r.header !== 'rgb(246, 248, 250)') throw new Error('밝게 유지되지 않음');
      await dp.getByRole('switch', { name: '어둡게 보기' }).click();
      await dp.locator('.tw-scheme[aria-checked="true"]').waitFor();
    });
    await step('위키 보기(어둡게): 표 머리글·코드 강조·diff 어두운 색, Mermaid는 흰 바탕', async () => {
      const fence = '```';
      const md = ['| 항목 | 값 |', '| --- | --- |', '| a | 1 |', '', fence + 'java', 'public class A { String s = "x"; }', fence, '', fence + 'diff', '+추가', '-삭제', fence, '', fence + 'mermaid', 'graph TD', '  A --> B', fence, ''].join('\n');
      W = await dp.evaluate(async (md) => {
        const token = decodeURIComponent((document.cookie.match(/XSRF-TOKEN=([^;]+)/) || [])[1] || '');
        const r = await fetch('/api/spaces/1/wikis', { method: 'POST', headers: { 'X-XSRF-TOKEN': token, 'Content-Type': 'application/json' }, body: JSON.stringify({ title: 'r071 다크 모드', markdown: md, tags: [] }) });
        return (await r.json()).data.wikiIdx;
      }, md);
      await dp.goto(B + '/app/wikis/' + W);
      await dp.locator('.markdown-body .mermaid-diagram svg').waitFor({ timeout: 30000 });
      await dp.locator('.markdown-body .hljs-keyword').first().waitFor();
      const r = {
        th: await style(dp, '.markdown-body th', 'backgroundColor'),
        kw: await style(dp, '.markdown-body .hljs-keyword', 'color'),
        add: await style(dp, '.markdown-body .diff-add', 'color'),
        copy: await style(dp, '.markdown-body .code-copy', 'backgroundColor'),
        mermaid: await style(dp, '.markdown-body .mermaid-diagram', 'backgroundColor'),
      };
      console.log('     위키 ' + W + ' ' + JSON.stringify(r));
      if (r.th !== 'rgb(21, 27, 35)' || r.kw !== 'rgb(255, 123, 114)' || r.add !== 'rgb(175, 245, 180)' || r.copy !== 'rgb(21, 27, 35)' || r.mermaid !== 'rgb(255, 255, 255)') throw new Error('어두운 본문 색이 다름');
    });
    await step('인쇄 중에는 밝게, 끝나면 어둡게. HTML 저장은 밝은 색', async () => {
      const during = await dp.evaluate(() => { window.dispatchEvent(new Event('beforeprint')); return [document.documentElement.getAttribute('data-mantine-color-scheme'), getComputedStyle(document.body).backgroundColor]; });
      const after = await dp.evaluate(() => { window.dispatchEvent(new Event('afterprint')); return document.documentElement.getAttribute('data-mantine-color-scheme'); });
      const [download] = await Promise.all([dp.waitForEvent('download'), (await wikiMenu(dp, 'HTML 저장')).click()]);
      const html = fs.readFileSync(await download.path(), 'utf8');
      const r = { during, after, lightCss: html.includes('#cf222e'), darkCss: html.includes('#ff7b72') };
      console.log('     ' + JSON.stringify(r));
      if (during[0] !== 'light' || during[1] !== 'rgb(255, 255, 255)' || after !== 'dark' || !r.lightCss || r.darkCss) throw new Error('인쇄·저장이 밝지 않음');
    });
    await step('로그인 화면: 어둡게 저장해 두어도 밝게', async () => {
      const ctx3 = await browser.newContext({ colorScheme: 'dark' });
      const gp = await ctx3.newPage();
      track(gp, 'guest');
      await gp.goto(B + '/app/login');
      await gp.evaluate(() => localStorage.setItem('taswiki-color-scheme', 'dark'));
      await gp.reload();
      await gp.locator('.tw-guest').waitFor();
      const r = { attr: await attr(gp), guest: await style(gp, '.tw-guest', 'backgroundColor'), input: await gp.getByLabel('아이디', { exact: true }).evaluate((e) => getComputedStyle(e).backgroundColor) };
      console.log('     ' + JSON.stringify(r));
      await ctx3.close();
      if (r.attr !== 'light' || r.guest !== 'rgb(255, 255, 255)' || r.input !== 'rgb(255, 255, 255)') throw new Error('로그인 화면이 밝지 않음');
    });
    await ctxDark.close();
  }

  if (phase === 'semutree') {
    // 96 (2026-12-24 R-096): 대시보드 "메뉴별 위키" 트리. 개발 시드의 예시 메뉴(DEV…)를 쓴다(DB 백업 뒤 실행: 위키·공간·연결을 만든다)
    track(page, 'user');
    const json = async (pg, p, method, body) => pg.evaluate(async ([p, method, body]) => {
      const token = decodeURIComponent((document.cookie.match(/XSRF-TOKEN=([^;]+)/) || [])[1] || '');
      const r = await fetch(p, { method, headers: { 'X-XSRF-TOKEN': token, 'Content-Type': 'application/json' }, body: body === undefined ? undefined : JSON.stringify(body) });
      const text = await r.text();
      let j = null;
      try { j = JSON.parse(text); } catch (e) { /* 본문이 JSON이 아님 */ }
      return { status: r.status, json: j, text: text.slice(0, 120) };
    }, [p, method, body]);
    const must = (r, what) => { if (r.status !== 200) throw new Error(`${what} ${r.status} ${r.text}`); return r.json.data; };
    const adminCtx = await browser.newContext();
    const admin = await adminCtx.newPage();
    admin.setDefaultTimeout(15000);
    track(admin, 'admin');
    const box = () => page.getByRole('region', { name: '메뉴별 위키' });
    const leaf = (label) => box().getByText(label, { exact: true });
    let W, Z;
    await step('준비(API): 회원이 공간 1에 위키 W, 관리자가 회원이 볼 수 없는 비공개 공간에 위키 Z', async () => {
      await login(page, 'user@taswiki.local');
      W = must(await json(page, '/api/spaces/1/wikis', 'POST', { title: 'r096 메뉴 연결 위키', markdown: 'r096', tags: [] }), 'W').wikiIdx;
      await login(admin, 'admin@taswiki.local');
      const space = must(await json(admin, '/api/spaces', 'POST', { name: 'r096 비공개 ' + Date.now() % 100000, description: '', exposed: false, viewPrivacy: 'USER', editPrivacy: 'USER', viewUsers: [], editUsers: [] }), '공간').spaceIdx;
      Z = must(await json(admin, `/api/spaces/${space}/wikis`, 'POST', { title: 'r096 비공개 위키', markdown: 'z', tags: [] }), 'Z').wikiIdx;
      console.log(`     W ${W}, 비공개 공간 ${space}, Z ${Z}`);
    });
    await step('화면: 최근 생성된 공간 아래 상자, 2단계까지 펼침, 숨긴 메뉴 없음, 노드를 펼쳐 화면 메뉴까지', async () => {
      await page.goto(B + '/app/dashboard');
      await leaf('시스템A').waitFor();
      const labels = await page.getByRole('region').evaluateAll((els) => els.map((e) => e.getAttribute('aria-label')));
      if (labels.indexOf('메뉴별 위키') !== labels.indexOf('최근 생성된 공간') + 1) throw new Error('자리가 다름: ' + labels.join(','));
      if (!(await leaf('시스템B').isVisible())) throw new Error('2단계 메뉴가 안 보임');
      if (await leaf('숨긴 메뉴').count()) throw new Error('표시 안 함 메뉴가 보임');
      if (await leaf('물건관리').isVisible()) throw new Error('3단계 아래가 처음부터 펼쳐짐');
      await leaf('부서1').click();
      await leaf('물건관리').click();
      await leaf('[1002]건물물건관리').waitFor();
    });
    await step('선택 → 위키번호 저장(PUT, CSRF 헤더) → 트리에 (위키 W)', async () => {
      await leaf('[1002]건물물건관리').click();
      const menuId = await box().getByLabel('메뉴ID').inputValue();
      if (menuId !== 'DEV0001002' || (await box().getByLabel('선택메뉴명').inputValue()) !== '[1002]건물물건관리') throw new Error('선택 칸 ' + menuId);
      await box().getByLabel('위키번호').fill(String(W));
      const [res] = await Promise.all([waitRes(page, '/api/semu-menus/DEV0001002/wiki'), box().getByRole('button', { name: '저장', exact: true }).click()]);
      if (res.status() !== 200) throw new Error('저장 ' + res.status());
      await box().getByText(`(위키 ${W})`).waitFor();
    });
    await step('마우스를 올리면 전체 이름(title, 97 R-097)', async () => {
      const title = await box().getByText(/^\[1002\]건물물건관리/).first().locator('xpath=ancestor-or-self::*[@title][1]').getAttribute('title');
      if (title !== `[1002]건물물건관리 (위키 ${W})\n더블클릭하면 위키로 이동`) throw new Error('title ' + JSON.stringify(title));
    });
    await step('더블클릭 → 연결 위키 화면으로 이동', async () => {
      // 저장 뒤에는 글자가 '[1002]건물물건관리(위키 W)'가 되어 앞부분으로 찾는다
      await box().getByText(/^\[1002\]건물물건관리/).first().dblclick();
      await page.waitForURL(`**/app/wikis/${W}`);
      await page.getByRole('heading', { name: 'r096 메뉴 연결 위키' }).waitFor();
    });
    await step('상자 접기 → 다시 열어도 접힘(브라우저에 기억) → 펼치기', async () => {
      await page.goto(B + '/app/dashboard');
      await leaf('시스템A').waitFor();
      await box().getByRole('button', { name: '접기', exact: true }).click();
      await leaf('시스템A').waitFor({ state: 'hidden' });
      await page.reload();
      await box().getByRole('button', { name: '펼치기', exact: true }).waitFor();
      if (await leaf('시스템A').isVisible()) throw new Error('다시 열었는데 펼쳐짐');
      await box().getByRole('button', { name: '펼치기', exact: true }).click();
      await leaf('시스템A').waitFor();
    });
    await step('권한(R-043): 볼 수 없는 위키 Z 저장 403, 관리자는 200, 회원 목록에는 Z가 안 보임(null)', async () => {
      const denied = await json(page, '/api/semu-menus/DEV0001003/wiki', 'PUT', { wikiIdx: Z });
      const byAdmin = await json(admin, '/api/semu-menus/DEV0001003/wiki', 'PUT', { wikiIdx: Z });
      const userView = must(await json(page, '/api/semu-menus', 'GET'), '회원 목록').find((m) => m.menuId === 'DEV0001003');
      const adminView = must(await json(admin, '/api/semu-menus', 'GET'), '관리자 목록').find((m) => m.menuId === 'DEV0001003');
      console.log(`     회원 저장 ${denied.status}, 관리자 저장 ${byAdmin.status}, 회원 목록 ${userView && userView.wikiIdx}, 관리자 목록 ${adminView && adminView.wikiIdx}`);
      if (denied.status !== 403 || byAdmin.status !== 200 || !userView || userView.wikiIdx !== null || !adminView || adminView.wikiIdx !== Z) throw new Error('권한 판정이 기대와 다름');
    });
    await step('잘못된 요청: 없는 메뉴 404, 없는 위키 404, 메뉴 ID 글자 400, 연결 지우기(null) 200, 비로그인 401', async () => {
      const noMenu = await json(page, '/api/semu-menus/NOPE0000/wiki', 'PUT', { wikiIdx: W });
      const noWiki = await json(page, '/api/semu-menus/DEV0001001/wiki', 'PUT', { wikiIdx: 99999999 });
      const badId = await json(page, '/api/semu-menus/' + encodeURIComponent('A B') + '/wiki', 'PUT', { wikiIdx: W });
      const clear = await json(page, '/api/semu-menus/DEV0001002/wiki', 'PUT', { wikiIdx: null });
      const after = must(await json(page, '/api/semu-menus', 'GET'), '목록').find((m) => m.menuId === 'DEV0001002');
      const guestCtx = await browser.newContext();
      const guest = await guestCtx.newPage();
      const anon = await guest.request.get(B + '/api/semu-menus', { maxRedirects: 0 });
      await guestCtx.close();
      console.log(`     없는 메뉴 ${noMenu.status}, 없는 위키 ${noWiki.status}, 글자 ${badId.status}, 지우기 ${clear.status}(뒤 ${after && after.wikiIdx}), 비로그인 ${anon.status()}`);
      if (noMenu.status !== 404 || noWiki.status !== 404 || badId.status !== 400 || clear.status !== 200 || !after || after.wikiIdx !== null || anon.status() !== 401) throw new Error('기대와 다름');
    });
    await adminCtx.close();
  }

  if (phase === 'semutree') {
    // 잘못된 요청 시험의 403·404·400은 일부러 낸 것이라 오류에서 뺀다(브라우저가 실패한 자원으로 기록한다)
    for (let i = errors.length - 1; i >= 0; i--) if (/status of (403|404|400) /.test(errors[i]) && errors[i].includes('/app/dashboard')) errors.splice(i, 1);
  }

  if (phase === 'markdown') {
    // 충돌 시험의 409는 일부러 낸 것이라 오류에서 뺀다(브라우저가 실패한 자원으로 기록한다)
    for (let i = errors.length - 1; i >= 0; i--) if (errors[i].includes('status of 409')) errors.splice(i, 1);
  }

  console.log('\n== GET 외 요청');
  for (const r of results) console.log(`${r.status} ${r.m} ${r.url}  header=${r.header} field=${r.field} (${r.who}, ${r.xhr})`);
  const bad = results.filter(r => r.status === 403 || (!r.header && !r.field));
  console.log(`\n합계 ${results.length}, 403 또는 토큰 없음 ${bad.length}`);
  console.log('== 콘솔·페이지 오류 ' + errors.length);
  if (notFound.length) console.log('== 404 응답 ' + notFound.join(', '));
  for (const e of errors) console.log(e);
  await browser.close();
})();
