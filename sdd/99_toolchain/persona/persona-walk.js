// 페르소나 시나리오 둘러보기(2026-12-08): 시스템관리자(admin) · 개발자(user) · 운영담당자(새로 가입)
// run.sh로 실행한다. 단계마다 OK/FAIL, 관찰(OBS) 줄과 화면 캡처(/out/NN-이름.png)를 남긴다. 결과 정리는 sdd/01_planning/01_feature/persona-review-2026-12.md
const { chromium } = require('playwright');
const B = 'http://app:8080';
let shot = 0;
const log = (s) => console.log(s);
const obs = (who, s) => log(`OBS  [${who}] ${s}`);
async function step(name, fn) {
  try { await fn(); log('OK   ' + name); } catch (e) { log('FAIL ' + name + ' :: ' + String(e.message).split('\n')[0]); }
}
async function cap(page, name, full = true) {
  shot += 1;
  const f = `/out/${String(shot).padStart(2, '0')}-${name}.png`;
  await page.waitForTimeout(400);
  await page.screenshot({ path: f, fullPage: full });
  log('SHOT ' + f);
}
const waitRes = (page, part) => page.waitForResponse((r) => r.url().includes(part) && r.request().method() !== 'GET', { timeout: 15000 });
async function login(page, id) {
  await page.goto(B + '/');
  await page.waitForURL('**/app/login');
  await page.getByLabel('아이디', { exact: true }).fill(id);
  await page.getByLabel('비밀번호', { exact: true }).fill('taswiki1234');
  await Promise.all([page.waitForURL('**/app/dashboard', { timeout: 15000 }), page.getByRole('button', { name: '로그인', exact: true }).click()]);
}
const editor = (p) => p.getByRole('textbox', { name: '본문(마크다운)' });
const errors = [];
function track(page, who) {
  page.on('dialog', (d) => { obs(who, `브라우저 대화상자: ${d.type()} "${d.message()}"`); d.accept(); });
  page.on('pageerror', (e) => errors.push(`${who} pageerror ${e.message}`));
  page.on('console', (m) => { if (m.type() === 'error') errors.push(`${who} console ${m.text()}`); });
}

const SR_BODY = `## 1. 요청 내용
- SR 번호: SR-2026-0153
- 업무: 체납 > 가산금
- 화면: LTX-DLQ-0210 (체납 가산금 조회)
- 요청: 분납 중인 건의 중가산금이 실제보다 1개월 많게 계산됨

## 2. 분석
원인은 기준일 비교에서 납부일 당일을 포함한 것이다.

\`\`\`mermaid
sequenceDiagram
  participant U as 담당자 화면
  participant S as DlqAddTaxService
  participant D as TB_DELQ_ADDTAX
  U->>S: 가산금 조회(과세번호)
  S->>D: 분납 이력 조회
  D-->>S: 납부일 목록
  S-->>U: 중가산금(오류: +1개월)
\`\`\`

## 3. 설계·개발
\`\`\`java
public int monthsBetween(LocalDate from, LocalDate to) {
    // 납부일 당일은 포함하지 않는다
    return (int) ChronoUnit.MONTHS.between(from, to.minusDays(1));
}
\`\`\`

\`\`\`diff
- return (int) ChronoUnit.MONTHS.between(from, to);
+ return (int) ChronoUnit.MONTHS.between(from, to.minusDays(1));
\`\`\`

\`\`\`sql
SELECT TAX_NO, PAY_DT, ADD_TAX_AMT FROM TB_DELQ_ADDTAX WHERE TAX_NO = :taxNo;
\`\`\`

## 4. 테스트
| 케이스 | 입력 | 기대 | 결과 |
|---|---|---|---|
| TC-01 | 분납 3회 | 중가산 2개월 | 통과 |
| TC-02 | 완납 | 중가산 0 | 통과 |

<details><summary>배치 로그 (증적)</summary>

\`\`\`
2026-12-08 09:00:01 INFO  DlqAddTaxBatch start
2026-12-08 09:00:07 INFO  processed=1532 changed=12
\`\`\`
</details>

관련 화면 문서: (링크를 걸려면 위키 번호가 필요)
`;

(async () => {
  const browser = await chromium.launch();
  const mk = async (who) => { const ctx = await browser.newContext({ viewport: { width: 1400, height: 900 } }); const p = await ctx.newPage(); p.setDefaultTimeout(15000); track(p, who); return { ctx, p }; };
  const { p: admin } = await mk('관리자');
  const { p: dev } = await mk('개발자');
  const { p: ops } = await mk('운영');
  const sp = {};

  // ───────── 운영담당자: 가입 (승인 전) ─────────
  await step('운영: 가입 신청', async () => {
    await ops.goto(B + '/app/join');
    await ops.getByLabel(/^아이디/).fill('ops@taswiki.test');
    await ops.getByLabel(/^이름/).fill('김운영');
    await ops.getByLabel(/^닉네임/).fill('운영담당');
    await ops.getByLabel(/^비밀번호$|^비밀번호 \*$/).fill('taswiki1234');
    await ops.getByLabel(/^비밀번호 확인/).fill('taswiki1234');
    await Promise.all([waitRes(ops, '/api/account/join'), ops.getByRole('button', { name: '가입', exact: true }).click()]);
    await ops.getByText('관리자가 승인하면').waitFor();
    await cap(ops, '운영-가입완료', false);
  });

  // ───────── 시스템관리자 ─────────
  await step('관리자: 로그인 → 대시보드 영역 확인', async () => {
    await login(admin, 'admin@taswiki.local');
    await admin.waitForTimeout(800);
    const titles = await admin.locator('main').getByRole('heading').allInnerTexts();
    obs('관리자', '대시보드 제목들: ' + titles.join(' / '));
    await cap(admin, '관리자-대시보드');
  });
  await step('관리자: 관리자 첫 화면', async () => {
    await admin.goto(B + '/app/admin');
    await admin.getByLabel('관리자 메뉴').waitFor();
    obs('관리자', '관리자 메뉴: ' + (await admin.getByLabel('관리자 메뉴').innerText()).replace(/\s+/g, ' '));
    await cap(admin, '관리자-첫화면');
  });
  for (const [key, name, desc] of [['levy', '[부과] 화면별 업무 문서', '부과 업무 화면별 기능·테이블·주의사항'], ['sr', '[체납] SR 조치 이력', '체납 업무 SR의 분석-설계-개발-테스트 기록'], ['ops', '[공통] 운영 노하우', '운영 중 겪은 일, 장애 대응, 기능 개선 팁']]) {
    await step(`관리자: 공간 만들기 ${name}`, async () => {
      await admin.goto(B + '/app/spaces/new');
      await admin.getByRole('textbox', { name: '공간 이름' }).fill(name);
      await admin.getByRole('textbox', { name: '설명' }).fill(desc);
      const [res] = await Promise.all([waitRes(admin, '/api/spaces'), admin.getByRole('button', { name: '만들기' }).click()]);
      sp[key] = (await res.json()).data.spaceIdx;
      if (key === 'levy') await cap(admin, '관리자-공간만들기결과', false);
    });
  }
  log('     공간 번호 ' + JSON.stringify(sp));
  await step('관리자: 공간 목록에서 분류가 있는지', async () => {
    await admin.goto(B + '/app/spaces');
    await admin.waitForTimeout(800);
    const combos = await admin.locator('main select, main [role=combobox], main [role=tab]').allInnerTexts();
    obs('관리자', '공간 목록 화면의 탭·선택 상자: ' + (combos.join(' / ') || '없음'));
    await cap(admin, '관리자-공간목록');
  });
  await step('관리자: 그룹 만들기(체납팀)', async () => {
    await admin.goto(B + '/app/admin/groups');
    await admin.getByRole('button', { name: '그룹 만들기' }).click();
    const d = admin.getByRole('dialog');
    await d.getByLabel('그룹 이름').fill('체납팀');
    obs('관리자', '그룹 관리자 후보: ' + (await d.getByLabel('그룹 관리자').locator('option').allInnerTexts()).join(' / '));
    await d.getByLabel('그룹 관리자').selectOption({ index: 1 });
    await cap(admin, '관리자-그룹만들기창', false);
    const btns = await d.getByRole('button').allInnerTexts();
    obs('관리자', '그룹 만들기 창 버튼: ' + btns.join(' / '));
    await Promise.all([admin.waitForResponse((r) => r.url().endsWith('/api/admin/groups') && r.request().method() === 'POST'), d.getByRole('button', { name: '만들기' }).click()]);
  });
  await step('관리자: 가입 승인(운영담당)', async () => {
    await admin.goto(B + '/app/admin/users');
    await admin.getByLabel('아이디·닉네임·이름').fill('ops@');
    await admin.getByRole('button', { name: '찾기' }).click();
    await admin.getByRole('button', { name: 'ops@taswiki.test', exact: true }).click();
    const d = admin.getByRole('dialog', { name: '회원 관리' });
    await cap(admin, '관리자-회원관리창', false);
    obs('관리자', '회원 관리 창 내용: ' + (await d.innerText()).replace(/\s+/g, ' ').slice(0, 300));
    await Promise.all([waitRes(admin, '/approve'), d.getByRole('button', { name: '승인', exact: true }).click()]);
  });
  await step('관리자: SR 조치 보고서 템플릿 만들기', async () => {
    await admin.goto(B + '/app/templates/new');
    await admin.getByLabel('템플릿 이름').fill('SR 조치 보고서');
    await editor(admin).fill('## 1. 요청 내용\n- SR 번호:\n- 업무:\n- 화면:\n\n## 2. 분석\n\n## 3. 설계·개발\n\n## 4. 테스트\n| 케이스 | 입력 | 기대 | 결과 |\n|---|---|---|---|\n|  |  |  |  |\n');
    await Promise.all([waitRes(admin, '/api/markdown/templates'), admin.getByRole('button', { name: '저장' }).click()]);
    await admin.waitForTimeout(800);
    const btns = await admin.locator('main').getByRole('button').allInnerTexts();
    const links = await admin.locator('main').getByRole('link').allInnerTexts();
    obs('관리자', `템플릿 보기 화면 버튼: ${btns.join(' / ')} · 링크: ${links.join(' / ')}`);
    await cap(admin, '관리자-템플릿보기');
  });

  // ───────── 개발자 ─────────
  let srWiki, levyWiki;
  await step('개발자: 부과 공간에 화면 문서 하나(링크 대상)', async () => {
    await login(dev, 'user@taswiki.local');
    await dev.goto(`${B}/app/spaces/${sp.levy}/wikis/new`);
    await dev.getByRole('textbox', { name: '제목' }).fill('LTX-LEV-0101 재산세 부과 화면');
    await editor(dev).fill('## 화면 개요\n재산세 정기분 부과 대상을 조회한다.\n\n## 주요 테이블\n- TB_LEVY_PROP\n');
    const [res] = await Promise.all([waitRes(dev, `/api/spaces/${sp.levy}/wikis`), dev.getByRole('button', { name: '저장', exact: true }).click()]);
    levyWiki = (await res.json()).data.wikiIdx;
  });
  await step('개발자: SR 공간 새 위키 → 템플릿 넣기', async () => {
    await dev.goto(`${B}/app/spaces/${sp.sr}/wikis/new`);
    await dev.getByRole('heading', { name: '새 위키' }).waitFor();
    await dev.getByRole('button', { name: '템플릿' }).click();
    const d = dev.getByRole('dialog', { name: '템플릿' });
    const rows = await d.getByLabel(/^템플릿 /).count();
    obs('개발자', `템플릿 창의 템플릿 수 ${rows}(공간과 상관없이 전체 목록)`);
    await cap(dev, '개발자-템플릿창', false);
    await d.getByLabel('템플릿 SR 조치 보고서').getByRole('button', { name: '넣기' }).click();
    await dev.locator('.cm-content').getByText('SR 번호').waitFor();
  });
  await step('개발자: 본문 작성(Mermaid·코드·diff·표·접기)과 캡처 이미지 첨부 → 저장', async () => {
    await dev.getByRole('textbox', { name: '제목' }).fill('SR-2026-0153 체납 가산금 계산 오류');
    const tag = dev.getByPlaceholder('입력 뒤 Enter');
    for (const t of ['SR', '체납', '가산금']) { await tag.fill(t); await tag.press('Enter'); }
    await editor(dev).fill(SR_BODY);
    await dev.keyboard.press('Control+End');
    const png = await admin.screenshot({ clip: { x: 0, y: 0, width: 1400, height: 700 } }); // 1400px 캡처를 증적 이미지로
    await Promise.all([waitRes(dev, '/api/uploads'), dev.locator('input[type=file]').setInputFiles({ name: 'evidence-capture.png', mimeType: 'image/png', buffer: png })]);
    await dev.locator('.cm-content').getByText('/api/files/').waitFor();
    await cap(dev, '개발자-편집화면', false);
    const [res] = await Promise.all([waitRes(dev, `/api/spaces/${sp.sr}/wikis`), dev.getByRole('button', { name: '저장', exact: true }).click()]);
    srWiki = (await res.json()).data.wikiIdx;
    await dev.waitForURL('**/app/wikis/' + srWiki);
    await dev.locator('.mermaid-diagram svg').first().waitFor();
  });
  await step('개발자: 보기 화면 - 코드 강조·diff 색·이미지 크기·접기', async () => {
    await dev.reload();
    await dev.locator('main pre code').nth(2).waitFor();
    await dev.locator('main img[src*="/api/files/"]').waitFor();
    const r = await dev.evaluate(() => {
      const art = document.querySelector('main');
      const codes = [...art.querySelectorAll('pre code')];
      const spans = codes.reduce((n, c) => n + c.querySelectorAll('span').length, 0);
      const diff = codes.find((c) => /language-diff/.test(c.className));
      const img = art.querySelector('img[src*="/api/files/"]');
      const box = art.getBoundingClientRect();
      return {
        codeBlocks: codes.length, classes: codes.map((c) => c.className || '(없음)').join(','), coloredSpans: spans,
        diffColor: diff ? getComputedStyle(diff).color : '없음',
        img: img ? `${Math.round(img.getBoundingClientRect().width)}px(원본 ${img.naturalWidth}px, 본문 ${Math.round(box.width)}px), 감싼 링크 ${img.closest('a') ? '있음' : '없음'}` : '없음',
        details: art.querySelectorAll('details').length,
        headingsWithId: [...art.querySelectorAll('h2[id]')].length,
        headingLinks: art.querySelectorAll('h2 a, h2 button').length,
      };
    });
    obs('개발자', `코드 블록 ${r.codeBlocks}개, class=${r.classes}, 강조 span ${r.coloredSpans}개, diff 글자색 ${r.diffColor}`);
    obs('개발자', `증적 이미지 표시 너비 ${r.img}`);
    obs('개발자', `접기 블록 ${r.details}개, id 있는 h2 ${r.headingsWithId}개, 제목 옆 링크·버튼 ${r.headingLinks}개`);
    const zoomBtns = await dev.getByRole('button', { name: /크게 보기/ }).count();
    obs('개발자', `크게 보기 버튼 ${zoomBtns}개(다이어그램 1개뿐이면 이미지는 없음)`);
    const actions = await dev.getByLabel('문서 동작').innerText();
    obs('개발자', '문서 동작: ' + actions.replace(/\s+/g, ' '));
    await cap(dev, '개발자-보기화면');
  });
  await step('개발자: 링크 툴바가 위키 검색을 돕는지', async () => {
    await dev.goto(`${B}/app/wikis/${srWiki}/edit`);
    await dev.getByRole('heading', { name: '위키 수정' }).waitFor();
    await editor(dev).click();
    await dev.keyboard.press('Control+End');
    await dev.keyboard.type('\n재산세 화면');
    await dev.keyboard.press('Shift+Home');
    await dev.getByRole('button', { name: '링크' }).click();
    await dev.waitForTimeout(400);
    const dialogs = await dev.getByRole('dialog').count();
    const line = (await dev.locator('.cm-activeLine').innerText().catch(() => '')).trim();
    obs('개발자', `링크 버튼 뒤: 대화상자 ${dialogs}개, 현재 줄 "${line}"`);
  });
  await step('개발자: 저장하지 않고 나가기 → 다시 열면 내용이 남는지(임시 저장)', async () => {
    await dev.keyboard.type('\n작성 중이던 테스트 결과 메모');
    const leave = dev.goto(B + '/app/dashboard');
    await leave;
    await dev.goto(`${B}/app/wikis/${srWiki}/edit`);
    await dev.getByRole('heading', { name: '위키 수정' }).waitFor();
    const kept = (await dev.locator('.cm-content').innerText()).includes('작성 중이던 테스트 결과 메모');
    obs('개발자', `다시 연 편집기에 작성 중이던 내용 ${kept ? '남아 있음' : '없음(유실)'}`);
  });
  await step('개발자: 엑셀 표 붙여넣기', async () => {
    await editor(dev).click();
    await dev.keyboard.press('Control+End');
    await dev.evaluate(() => {
      const el = document.querySelector('.cm-content');
      const dt = new DataTransfer();
      dt.setData('text/plain', '케이스\t입력\t결과\nTC-03\t체납 1건\t통과\n');
      dt.setData('text/html', '<table><tr><td>케이스</td><td>입력</td><td>결과</td></tr><tr><td>TC-03</td><td>체납 1건</td><td>통과</td></tr></table>');
      el.dispatchEvent(new ClipboardEvent('paste', { clipboardData: dt, bubbles: true, cancelable: true }));
    });
    await dev.waitForTimeout(300);
    const txt = await dev.locator('.cm-content').innerText();
    const tail = txt.slice(txt.indexOf('TC-03') - 20, txt.indexOf('TC-03') + 30).replace(/\n/g, '⏎');
    obs('개발자', `붙여넣은 결과: ${txt.includes('| TC-03') ? '마크다운 표' : '탭 글자 그대로'} "${tail}"`);
  });
  await step('개발자: 테이블명 검색', async () => {
    await dev.goto(`${B}/app/search?q=TB_DELQ_ADDTAX`);
    await dev.waitForTimeout(1200);
    const marks = await dev.locator('main mark').count();
    const filters = await dev.locator('main select, main [role=combobox], main input[type=checkbox]').count();
    obs('개발자', `검색 결과: ${(await dev.locator('main').innerText()).replace(/\s+/g, ' ').slice(0, 200)}`);
    obs('개발자', `강조(mark) ${marks}개, 필터 입력 ${filters}개`);
    await cap(dev, '개발자-검색');
  });

  // ───────── 운영담당자 ─────────
  let postIdx;
  await step('운영: 승인 뒤 로그인 → 대시보드', async () => {
    await login(ops, 'ops@taswiki.test');
    await ops.waitForTimeout(800);
    await cap(ops, '운영-대시보드');
  });
  await step('운영: SR 공간 게시판에 요청 글', async () => {
    await ops.goto(`${B}/app/spaces/${sp.sr}/board/new`);
    await ops.getByRole('textbox', { name: '제목' }).fill('[요청] 분납 건 중가산금 과다 계산 확인 요청');
    await ops.getByRole('textbox', { name: '본문' }).fill('민원: 분납 3회 납부자 중가산금이 1개월 많게 나옴\n과세번호: 2026-11-000123\n담당 개발자 확인 부탁드립니다.');
    const [res] = await Promise.all([waitRes(ops, `/api/spaces/${sp.sr}/posts`), ops.getByRole('button', { name: '저장' }).click()]);
    postIdx = (await res.json()).data?.postIdx;
    await ops.waitForTimeout(800);
    const fields = await ops.locator('main').innerText();
    obs('운영', '게시글 화면(상태·담당자 칸 여부): ' + fields.replace(/\s+/g, ' ').slice(0, 200));
    await cap(ops, '운영-요청글', false);
  });
  await step('운영: 개발자 문서에 @멘션 댓글, 즐겨찾기', async () => {
    await ops.goto(`${B}/app/wikis/${srWiki}`);
    await ops.getByRole('textbox', { name: '댓글 쓰기' }).fill('@사용자 운영 반영 일정 알려주세요.');
    await Promise.all([waitRes(ops, `/api/wikis/${srWiki}/comments`), ops.getByRole('button', { name: '댓글 등록' }).click()]);
    await ops.getByText('@사용자 운영 반영 일정').waitFor();
    const asLink = await ops.getByRole('link', { name: /@사용자/ }).count();
    obs('운영', `@멘션이 링크·강조로 바뀌는지: ${asLink ? '예' : '아니오(글자 그대로)'}`);
    await Promise.all([waitRes(ops, `/api/wikis/${srWiki}/favorite`), ops.getByRole('button', { name: '즐겨찾기' }).click()]);
    const shareBtn = await ops.getByRole('button', { name: /링크|주소|공유/ }).count();
    obs('운영', `링크 복사·공유 버튼 ${shareBtn}개`);
    await cap(ops, '운영-댓글', false);
  });
  await step('개발자: 대시보드에서 멘션·댓글을 알 수 있는지', async () => {
    await dev.goto(B + '/app/dashboard');
    await dev.waitForTimeout(800);
    const t = await dev.locator('main').innerText();
    obs('개발자', `대시보드에 댓글·멘션 표시: ${/@사용자|댓글/.test(t) ? '있음' : '없음'}`);
  });
  await step('개발자: 문서 수정(테스트 결과 추가) → 운영의 즐겨찾기에서 변경 표시', async () => {
    await dev.goto(`${B}/app/wikis/${srWiki}/edit`);
    await editor(dev).click();
    await dev.keyboard.press('Control+End');
    await dev.keyboard.type('\n\n## 5. 운영 반영\n2026-12-10 야간 배포 예정');
    await dev.getByRole('textbox', { name: '수정 사유' }).fill('운영 반영 일정 추가');
    await Promise.all([waitRes(dev, `/api/wikis/${srWiki}`), dev.getByRole('button', { name: '저장', exact: true }).click()]);
    await ops.goto(B + '/app/favorites');
    await ops.waitForTimeout(800);
    const t = (await ops.locator('main').innerText()).replace(/\s+/g, ' ');
    obs('운영', '즐겨찾기 화면: ' + t.slice(0, 220));
    await cap(ops, '운영-즐겨찾기', false);
  });
  await step('운영: 운영 노하우 공간에 장애 대응 기록 작성', async () => {
    await ops.goto(`${B}/app/spaces/${sp.ops}/wikis/new`);
    const status = await ops.getByRole('heading', { name: '새 위키' }).count();
    await ops.getByRole('textbox', { name: '제목' }).fill('2026-12-08 체납 배치 지연 대응 기록');
    await editor(ops).fill('## 상황\n09:00 가산금 배치가 40분 지연됨\n\n## 조치\n1. 배치 서버 디스크 확인\n2. 로그 정리 후 재기동\n\n## 재발 방지\n- 로그 보관 주기 30일로 변경\n');
    const [res] = await Promise.all([waitRes(ops, `/api/spaces/${sp.ops}/wikis`), ops.getByRole('button', { name: '저장', exact: true }).click()]);
    const w = (await res.json()).data.wikiIdx;
    await ops.waitForURL('**/app/wikis/' + w);
    const href = await ops.getByLabel('목차').getByRole('link').first().getAttribute('href').catch(() => null);
    obs('운영', `목차 첫 링크 href=${href}, 링크 복사 버튼 ${await ops.getByRole('button', { name: /링크|주소|공유/ }).count()}개`);
    obs('운영', '문서 상태(작성 중·확정) 표시: ' + ((await ops.getByText(/확정|작성 중|검토/).count()) ? '있음' : '없음') + `, 새 위키 화면 ${status}`);
    await cap(ops, '운영-장애기록');
  });
  await step('관리자: 공간 메인(SR) 위키 트리와 목록', async () => {
    await admin.goto(`${B}/app/spaces/${sp.sr}`);
    await admin.waitForTimeout(800);
    obs('관리자', 'SR 공간 메인: ' + (await admin.locator('main').innerText()).replace(/\s+/g, ' ').slice(0, 260));
    await cap(admin, '관리자-SR공간');
  });
  await step('관리자: 위키 수정 화면에서 부모·공간 바꾸기가 되는지', async () => {
    await admin.goto(`${B}/app/wikis/${srWiki}/edit`);
    await admin.getByRole('heading', { name: '위키 수정' }).waitFor();
    const moveCtl = await admin.getByRole('combobox').count() + await admin.getByRole('button', { name: /이동|옮기/ }).count();
    obs('관리자', `이동·부모 선택 컨트롤 ${moveCtl}개`);
  });

  log('---- 오류 ' + errors.length);
  errors.forEach((e) => log('ERR  ' + e));
  log(`IDS sp=${JSON.stringify(sp)} srWiki=${srWiki} levyWiki=${levyWiki} post=${postIdx}`);
  await browser.close();
})().catch((e) => { console.error(e); process.exit(1); });
