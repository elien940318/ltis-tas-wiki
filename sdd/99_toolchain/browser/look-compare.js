// 옛 JSP 화면(old)과 지금 React 화면(new) 비교 (R-052, 2026-11-26 50). look.sh가 실행한다.
// 같은 크기(1280x860)로 로그인·대시보드·공간·내 정보 화면과 주 메뉴 펼침을 찍어 /out에 둔다(진단용 그림).
// 판정: 관리자 계정으로 주 메뉴 이름과 하위 메뉴 이름·순서가 옛 화면과 같은지 비교한다.
const { chromium } = require('playwright');
const targets = {
  old: { base: process.env.OLD_BASE || 'http://taswiki-oldui:8080', login: '/index', home: '/dashboard', menu: 'a[name="head_menu"]',
    sub: '.layer-navi a', pages: [['dashboard', '/dashboard'], ['spaces', '/space'], ['space1', '/space/main/1'], ['profile', '/user/profile']] },
  new: { base: process.env.NEW_BASE || 'http://app:8080', login: '/app/login', home: '/app/dashboard', menu: 'nav[aria-label="주 메뉴"] .tw-item',
    sub: '[role="menu"] [role="menuitem"]', pages: [['dashboard', '/app/dashboard'], ['spaces', '/app/spaces'], ['space1', '/app/spaces/1'], ['profile', '/app/my/profile']] },
};
async function login(page, ctx, t, id) {
  await page.goto(t.base + '/');
  const tok = (await ctx.cookies()).find(c => c.name === 'XSRF-TOKEN');
  await page.request.post(t.base + '/user/login', { form: { j_username: id, j_password: 'taswiki1234', _csrf: tok ? tok.value : '' }, maxRedirects: 0 });
}
(async () => {
  const browser = await chromium.launch();
  const menus = {};
  for (const [name, t] of Object.entries(targets)) {
    // 일반 회원 화면
    let ctx = await browser.newContext({ viewport: { width: 1280, height: 860 }, locale: 'ko-KR' });
    let page = await ctx.newPage();
    await page.goto(t.base + t.login); await page.waitForTimeout(1200);
    await page.screenshot({ path: `/out/${name}-login.png`, fullPage: true });
    await login(page, ctx, t, 'user@taswiki.local');
    for (const [p, url] of t.pages) {
      await page.goto(t.base + url); await page.waitForTimeout(1500);
      await page.screenshot({ path: `/out/${name}-${p}.png`, fullPage: true });
    }
    await ctx.close();
    // 관리자: 주 메뉴와 하위 메뉴
    ctx = await browser.newContext({ viewport: { width: 1280, height: 860 }, locale: 'ko-KR' });
    page = await ctx.newPage();
    await login(page, ctx, t, 'admin@taswiki.local');
    await page.goto(t.base + t.home); await page.waitForTimeout(1500);
    const items = await page.$$(t.menu);
    menus[name] = [];
    for (let i = 0; i < items.length; i++) {
      const label = (await items[i].innerText()).trim();
      await page.mouse.move(5, 300); await page.waitForTimeout(400);
      await items[i].hover(); await page.waitForTimeout(1000);
      const subs = (await page.$$eval(t.sub, els => els.filter(e => e.offsetParent !== null).map(e => e.innerText.trim()))).filter(Boolean);
      menus[name].push(subs.length ? `${label}(${subs.join('·')})` : label);
      await page.screenshot({ path: `/out/${name}-menu${i}.png`, clip: { x: 0, y: 0, width: 1280, height: 360 } });
    }
    await ctx.close();
  }
  await browser.close();
  console.log('옛 메뉴: ' + menus.old.join(' | '));
  console.log('새 메뉴: ' + menus.new.join(' | '));
  const same = JSON.stringify(menus.old) === JSON.stringify(menus.new);
  console.log((same ? 'OK' : '!!') + ' 주 메뉴·하위 메뉴 이름과 순서가 옛 화면과 ' + (same ? '같다' : '다르다'));
  console.log('그림: /out의 old-*.png·new-*.png (login, dashboard, spaces, space1, profile, menu0~)');
})().catch(e => { console.error(e); process.exit(1); });
