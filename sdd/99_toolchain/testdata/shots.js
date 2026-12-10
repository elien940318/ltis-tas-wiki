// 개선 보고서용 화면 캡처 (R-079, organized.js PHASE=dev). run.sh가 설치한 playwright로 headless Chromium을 띄운다.
// 화면 조작은 브라우저 확인 도구(99_toolchain/browser/csrf-check.js)의 단계와 같은 선택자를 쓴다. 저장하지 않는 조작만 한다.
// 돌려주는 값: { 캡처 id: PNG Buffer }. 실패한 캡처는 onFail(id, 오류)로 알리고 빠진다.
const { chromium } = require('playwright');
const B = process.env.BASE || 'http://app:8080';
const PW = process.env.PASSWORD || 'taswiki1234';

module.exports = async function shots(ctx, onFail) {
  const browser = await chromium.launch();
  const out = {};
  const pages = {};
  const W = ctx.wikis, SP = ctx.spaces;
  /** 회원별 로그인한 페이지(한 번 로그인하고 다시 쓴다) */
  async function as(id) {
    if (pages[id]) return pages[id];
    const c = await browser.newContext({ viewport: { width: 1280, height: 800 }, locale: 'ko-KR', colorScheme: 'light' });
    const p = await c.newPage();
    if (id !== 'guest') {
      await p.goto(B + '/app/login');
      await p.getByLabel('아이디', { exact: true }).fill(id + '@taswiki.local');
      await p.getByLabel('비밀번호', { exact: true }).fill(PW);
      await Promise.all([p.waitForURL('**/app/dashboard', { timeout: 20000 }), p.getByRole('button', { name: '로그인', exact: true }).click()]);
    }
    pages[id] = p; return p;
  }
  const settle = (p, ms = 700) => p.waitForLoadState('networkidle').catch(() => {}).then(() => p.waitForTimeout(ms));
  const view = async (p, wiki) => { await p.goto(B + '/app/wikis/' + wiki); await p.locator('.markdown-body').first().waitFor(); await settle(p); };
  const shot = async (id, fn) => {
    try { out[id] = await fn(); console.log('     캡처 ' + id); }
    catch (e) { onFail(id, e); }
  };
  const page = (p, opt = {}) => p.screenshot({ type: 'png', ...opt });

  // 로그인 화면(R-058 틀림 안내, R-076 시험 계정 목록)
  await shot('login-error', async () => { const p = await as('guest'); await p.goto(B + '/app/login?error=bad'); await p.getByRole('button', { name: '로그인', exact: true }).waitFor(); await settle(p); return page(p); });
  await shot('login-accounts', async () => { const p = await as('guest'); await p.goto(B + '/app/login'); await p.locator('.tw-dev-accounts').waitFor(); await settle(p); return page(p, { fullPage: true }); });

  // 키워드(R-045), 내 위키 목록 페이지 나눔(R-055), 공간 설정 로고(R-050)
  await shot('tags', async () => { const p = await as('user'); await p.goto(B + '/app/tags'); await settle(p, 1200); return page(p); });
  await shot('paging', async () => {
    const p = await as('admin'); await p.goto(B + '/app/my/wikis'); await settle(p, 1200);
    await p.evaluate(() => window.scrollTo(0, document.body.scrollHeight)); await p.waitForTimeout(300); return page(p);
  });
  await shot('space-logo', async () => { const p = await as('admin'); await p.goto(B + `/app/spaces/${SP.feature}/settings`); await settle(p, 1200); return page(p, { fullPage: true }); });

  // 편집기: 보기 방식·미리보기 높이(R-056), 다이어그램 크게 보기(R-057)
  await shot('editor-split', async () => {
    const p = await as('admin'); await p.goto(B + `/app/wikis/${W.mermaid7}/edit`);
    await p.locator('[aria-label="미리보기 영역"] svg').first().waitFor({ timeout: 30000 }); await settle(p, 2000); return page(p);
  });
  await shot('diagram-zoom', async () => {
    const p = await as('admin'); await view(p, W.mermaid1);
    await p.locator('.markdown-body svg').first().waitFor({ timeout: 20000 });
    await p.getByRole('button', { name: '다이어그램 크게 보기' }).first().click();
    await p.getByRole('dialog', { name: '다이어그램 크게 보기' }).waitFor(); await settle(p);
    const png = await page(p); await p.keyboard.press('Escape'); return png;
  });

  // 새 위키 화면: 태그 자동완성(R-064), 접기 블록(R-063), 표 붙여 넣기(R-069)
  // 앞 캡처가 남긴 임시 저장본 안내가 있으면 버린다(R-062)
  const fresh = async (p) => {
    await p.goto(B + `/app/spaces/${SP.feature}/wikis/new`); await p.getByRole('heading', { name: '새 위키' }).waitFor(); await settle(p);
    const notice = p.getByRole('status', { name: /임시 저장본/ });
    if (await notice.count()) { await notice.getByRole('button', { name: '버리기' }).click(); await notice.waitFor({ state: 'detached' }).catch(() => {}); }
  };
  await shot('tag-suggest', async () => {
    const p = await as('user'); await fresh(p);
    await p.getByRole('textbox', { name: '제목' }).fill('태그 자동완성 확인');
    const tag = p.getByPlaceholder('입력 뒤 Enter'); await tag.click(); await tag.fill('코드');
    await p.getByRole('option').first().waitFor(); await p.waitForTimeout(300);
    const png = await page(p); await p.keyboard.press('Escape'); return png;
  });
  await shot('fold', async () => {
    const p = await as('user'); await fresh(p);
    await p.getByRole('textbox', { name: '제목' }).fill('접기 블록 확인');
    const ed = p.getByRole('textbox', { name: '본문(마크다운)' }); await ed.click(); await ed.fill('## 배포 로그\n\n2026-12-09 10:00 배포 시작\n2026-12-09 10:05 배포 끝');
    await p.keyboard.press('Control+A'); await p.getByRole('button', { name: '접기 블록' }).click(); await p.keyboard.type('배포 로그 펼치기');
    await p.getByLabel('미리보기 영역').locator('details summary').first().waitFor(); await settle(p, 800); return page(p);
  });
  await shot('table-paste', async () => {
    const p = await as('user'); await fresh(p);
    await p.getByRole('textbox', { name: '제목' }).fill('표 붙여 넣기 확인');
    await p.locator('.cm-content').click();
    await p.evaluate(() => {
      const el = document.querySelector('.cm-content'); el.focus();
      const dt = new DataTransfer(); dt.setData('text/plain', 'SR\t제목\t담당\t상태\n101\t로그인 오류\t김개발\t완료\n102\t목록 느림\t이화면\t진행\n103\t첨부 이름 깨짐\t박운영\t예정\n');
      el.dispatchEvent(new ClipboardEvent('paste', { clipboardData: dt, bubbles: true, cancelable: true }));
    });
    await p.getByLabel('미리보기 영역').locator('table').first().waitFor(); await settle(p, 800); return page(p);
  });

  // 임시 저장 안내(R-062): 고친 뒤 나갔다 다시 열기 → 안내 캡처 → 버리기
  await shot('draft', async () => {
    const p = await as('user'); await p.goto(B + `/app/wikis/${W.draft}/edit`); await p.locator('.cm-content').waitFor(); await settle(p);
    await p.locator('.cm-content').click(); await p.keyboard.press('Control+End'); await p.keyboard.type('\n임시 저장 시험으로 덧붙인 줄');
    await p.getByTestId('draft-saved').waitFor({ timeout: 15000 });
    await p.goto(B + '/app/dashboard'); await p.goto(B + `/app/wikis/${W.draft}/edit`);
    const notice = p.getByRole('status', { name: /임시 저장본/ }); await notice.waitFor(); await settle(p);
    const png = await page(p);
    const discard = notice.getByRole('button', { name: '버리기' }); if (await discard.count()) await discard.click();
    return png;
  });

  // 보기 화면: 이미지 크게 보기(R-065), 코드 강조(R-070), 다크 모드(R-071·R-078), 문서 동작(R-077)
  await shot('image-zoom', async () => {
    const p = await as('user'); await view(p, W.zoom);
    const img = p.locator('.markdown-body img[src*="/api/files/"]').first(); await img.waitFor();
    await p.waitForFunction(() => { const i = document.querySelector('.markdown-body img[src*="/api/files/"]'); return i && i.complete && i.naturalWidth > 0; });
    await img.click(); await p.getByRole('dialog', { name: '이미지 크게 보기' }).waitFor(); await settle(p);
    const png = await page(p); await p.keyboard.press('Escape'); return png;
  });
  await shot('code-java', async () => { const p = await as('user'); await view(p, W.java); await p.locator('.markdown-body pre code').first().waitFor(); return page(p); });
  await shot('wiki-actions', async () => { const p = await as('user'); await view(p, W.gfm); return page(p, { clip: { x: 0, y: 0, width: 1280, height: 420 } }); });
  await shot('header-light', async () => { const p = await as('user'); await view(p, W.diff); return page(p, { clip: { x: 0, y: 0, width: 1280, height: 130 } }); });
  await shot('dark-diff', async () => {
    const p = await as('user'); await view(p, W.diff);
    const sw = p.locator('.tw-scheme'); if ((await sw.getAttribute('aria-checked')) !== 'true') await sw.click();
    await p.waitForTimeout(600); return page(p);
  });
  await shot('header-dark', async () => { const p = await as('user'); return page(p, { clip: { x: 0, y: 0, width: 1280, height: 130 } }); });
  try { const sw = (await as('user')).locator('.tw-scheme'); if ((await sw.getAttribute('aria-checked')) === 'true') await sw.click(); } catch (e) { /* 다음 캡처는 밝게 다시 연다 */ }

  // 이동 대화상자(R-066), 삭제 확인 창의 하위 글 안내(R-051)
  await shot('move-dialog', async () => {
    const p = await as('user'); await view(p, W.moveA);
    await p.getByRole('button', { name: '이동', exact: true }).click();
    const d = p.getByRole('dialog', { name: '위키 이동' }); await d.waitFor(); await settle(p, 500);
    const png = await page(p); await p.keyboard.press('Escape'); return png;
  });
  await shot('delete-confirm', async () => {
    const p = await as('user'); await view(p, W.moveA);
    await p.getByLabel('문서 동작').getByRole('button', { name: '삭제', exact: true }).click();
    const d = p.getByRole('dialog', { name: '위키 삭제' }); await d.waitFor(); await settle(p, 500);
    const png = await page(p); await p.keyboard.press('Escape'); return png;
  });

  // 그룹 관리자의 이동 버튼(R-067): 운영팀장이 운영담당의 문서를 본다
  await shot('group-manager-move', async () => { const p = await as('t03.opslead'); await view(p, W.ops3); return page(p, { clip: { x: 0, y: 0, width: 1280, height: 420 } }); });
  // 그룹 공간을 볼 수 없는 회원(R-068): 일반사원이 개발팀 공간을 연다
  await shot('group-denied', async () => { const p = await as('t08.staff'); await p.goto(B + `/app/spaces/${SP.p2}`); await settle(p, 1200); return page(p); });
  await shot('group-allowed', async () => { const p = await as('t04.dev'); await p.goto(B + `/app/spaces/${SP.p2}`); await settle(p, 1200); return page(p); });

  await browser.close();
  return out;
};
