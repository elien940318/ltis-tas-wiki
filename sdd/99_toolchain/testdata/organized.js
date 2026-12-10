// 정리한 시험 데이터 (R-079, 2026-12-10 sdd 78-organized-test-data). make.js가 MODE=organized일 때 부른다. 먼저 reset.sh로 지운다.
// 공간 10개(기본공간 + 9개), 공간마다 문서 약 20건. 화면과 같은 API로 만든다.
//   PHASE=base: 템플릿 "개선 보고서", 공간 9개, 사용 안내·기능 시험·운영 매뉴얼·관리자 전용·권한 시험 1~5 문서, 게시글·댓글
//   PHASE=dev : 화면 캡처(shots.js, Playwright) → 개발자 위키에 개선 보고서 20건(devwiki/*.md). 실행 계획은 explain.sh가 /plans에 둔 결과
//   PHASE=sync: 이미 있는 개발자 위키에 빠진 요구사항별 보고서만 그 단계 아래에 쓰고, 단계·안내의 하위 목록과 단계 원문을 지금 원본대로 고친다(83, R-084).
//               문서 번호는 그대로. 캡처({{shot:}})·실행 계획({{plan:}})을 쓰는 보고서는 새로 쓰지 못한다(PHASE=dev로 전체를 다시 만든다)
// 회원·그룹은 MODE=accounts(R-075)가 만든 것을 그대로 쓴다(t09·t10은 로그인하지 않는다).
const fs = require('fs');
const path = require('path');
const D = require('./organized-data.js');
const { wikiCases } = require('./cases.js');
const R = require('./recent.js').parts;

const DOMAIN = '@taswiki.local';
const DEV_SPACE = '개발자 위키';
const TEMPLATE = '개선 보고서';

module.exports = async function organized({ sessions, admin, count, fail, Session }) {
  const phase = process.env.PHASE || 'base';
  const login = async (key) => { try { return await new Session(key.includes('@') ? key : key + DOMAIN).login(); } catch (e) { fail('로그인 ' + key, { status: 0, text: e.message }); return null; } };
  const S = { admin, user: sessions.find((s) => s.id.startsWith('user@')), tester1: sessions.find((s) => s.id.startsWith('tester1@')) };
  for (const k of ['t01.operator', 't02.devlead', 't03.opslead', 't04.dev', 't05.ops', 't06.both', 't07.viewer', 't08.staff']) S[k] = await login(k);

  const spaceList = async () => ((await admin.api('GET', '/api/spaces?scope=all')).data || []);
  const findSpace = async (name) => (await spaceList()).find((s) => s.name === name);

  /** 위키 하나. files가 있으면 글쓴이가 먼저 올린다. parentIdx는 하위 글 */
  const write = async (who, spaceIdx, doc, parentIdx) => {
    if (!who || !spaceIdx) return null;
    const up = [];
    for (const f of doc.files || []) {
      const r = await who.upload(f);
      if (!r.ok) { fail('첨부 ' + f.name, r); return null; }
      count.uploads++; up.push({ url: r.data.url, name: f.name, image: r.data.image, saveName: r.data.saveName });
    }
    const markdown = typeof doc.markdown === 'function' ? doc.markdown(up) : doc.markdown;
    const req = { title: doc.title, markdown, tags: doc.tags || [], uploads: up.map((u) => u.saveName) };
    if (parentIdx) req.parentIdx = parentIdx;
    const r = await who.api('POST', `/api/spaces/${spaceIdx}/wikis`, req);
    if (!r.ok) { fail('위키 ' + doc.title.slice(0, 40), r); return null; }
    count.wikis++; if (parentIdx) count.children++;
    return r.data.wikiIdx;
  };
  /** 목록을 차례로 쓴다. doc.parent는 같은 목록의 앞 문서 제목, doc.by는 S의 키(없으면 돌아가며) */
  const writeAll = async (spaceIdx, docs, writers) => {
    const made = {};
    for (let i = 0; i < docs.length; i++) {
      const d = docs[i];
      const who = d.by ? S[d.by] : writers[i % writers.length];
      const idx = await write(who, spaceIdx, d, d.parent ? made[d.parent] : undefined);
      if (idx) made[d.title] = idx;
    }
    return made;
  };

  // ---------- 개발자 위키 공통(PHASE=dev·sync) ----------
  // 머리 주석: title·tags·by·req·summary(단계는 key, 보고서는 stage). 단계 본문 끝의 {{children}}은 하위 목록 표
  const DEVWIKI = path.join(__dirname, 'devwiki');
  const GUIDE_TITLE = '00 개발자 위키 안내(먼저 읽기)';
  const readDoc = (file) => {
    const src = fs.readFileSync(file, 'utf8').replace(/\r\n/g, '\n');
    const meta = {}; const body = src.replace(/^<!--\s*([\s\S]*?)-->\n*/, (m, head) => { for (const l of head.split('\n')) { const i = l.indexOf(':'); if (i > 0) meta[l.slice(0, i).trim()] = l.slice(i + 1).trim(); } return ''; });
    return { meta, body };
  };
  const tagsOf = (meta) => (meta.tags || '').split(',').map((x) => x.trim()).filter(Boolean);
  const stageFiles = () => fs.readdirSync(path.join(DEVWIKI, 'stages')).filter((x) => /^\d+-.*\.md$/.test(x)).sort().map((f) => path.join(DEVWIKI, 'stages', f));
  const reportFiles = () => fs.readdirSync(DEVWIKI).filter((x) => /^r\d+-.*\.md$/.test(x)).sort().map((f) => path.join(DEVWIKI, f));
  const childTable = (children) => children.length
    ? ['| 요구사항 | 보고서 | 요약 |', '|---|---|---|', ...children.map((x) => `| ${x.req || ''} | [${x.title}](/app/wikis/${x.idx}) | ${x.summary || ''} |`)].join('\n')
    : '(하위 보고서 없음. 위 요구사항 표 참고)';
  const guideTable = (stages) => ['| 단계 | 요구사항 | 보고서 |', '|---|---|---|', ...stages.flatMap((st) => [`| **[${st.meta.title}](/app/wikis/${st.idx})** | ${st.meta.req || ''} | 하위 ${st.children.length}건 |`, ...st.children.map((x) => `| | ${x.req || ''} | [${x.title}](/app/wikis/${x.idx}) |`)])].join('\n');

  if (phase === 'dev') return devPhase();
  if (phase === 'sync') return syncPhase();

  // ---------- PHASE=base ----------
  if ((await findSpace(DEV_SPACE)) && process.env.FORCE !== '1') { console.log(`이미 "${DEV_SPACE}" 공간이 있어 멈춥니다(reset.sh로 지우거나 FORCE=1)`); process.exit(2); }

  // 회원·그룹(R-075)
  const idx = {};
  for (const k of ['t01.operator', 't02.devlead', 't03.opslead', 't04.dev', 't05.ops', 't06.both', 't07.viewer', 't08.staff']) {
    const r = await admin.api('GET', `/api/admin/users?q=${encodeURIComponent(k + DOMAIN)}`);
    const row = (r.data || []).find((u) => u.userId === k + DOMAIN);
    if (row) idx[k] = row.userIdx; else fail('회원 찾기 ' + k + '(먼저 MODE=accounts)', r);
  }
  const groups = {};
  const gl = await admin.api('GET', '/api/admin/groups');
  for (const [g, name] of [['dev', '[시험] 개발팀'], ['ops', '[시험] 운영팀']]) {
    const row = (gl.data || []).find((x) => x.name === name);
    if (!row) { fail('그룹 찾기 ' + name, gl); continue; }
    const m = await admin.api('GET', `/api/admin/groups/${row.groupIdx}/users`);
    groups[g] = { idx: row.groupIdx, members: (m.data || []).map((u) => u.userIdx) };
  }
  if (!groups.dev || !groups.ops) throw new Error('시험 그룹이 없습니다. 먼저 run.sh MODE=accounts');
  const ids = (...keys) => keys.map((k) => idx[k]).filter(Boolean);

  // 템플릿 "개선 보고서"
  const t = await admin.api('POST', '/api/markdown/templates', { name: TEMPLATE, markdown: D.reportTemplate });
  if (t.ok) { count.templates = 1; console.log(`     템플릿 ${t.data.templateIdx}: ${TEMPLATE}`); } else fail('템플릿', t);

  // 공간 9개(기본공간 1번은 이미 있다)
  const space = async (name, desc, view, edit, viewUsers, editUsers) => {
    const form = { name, description: desc, exposed: true, viewPrivacy: view.p, editPrivacy: edit.p,
      viewGroups: view.g || [], viewUsers: viewUsers || [], editGroups: edit.g || [], editUsers: editUsers || [] };
    const r = await admin.api('POST', '/api/spaces', form);
    if (!r.ok) { fail('공간 ' + name, r); return null; }
    count.spaces++; console.log(`     공간 ${r.data.spaceIdx}: ${name} (보기 ${view.p}·수정 ${edit.p})`);
    return r.data.spaceIdx;
  };
  const dev = groups.dev, ops = groups.ops;
  const SP = {
    dev: await space(DEV_SPACE, '개선 보고서(템플릿 "개선 보고서")로 정리한 요구사항별 개발 기록. 모두 보고 개발팀이 고친다',
      { p: 'ALLGROUP' }, { p: 'GROUP', g: [dev.idx] }, [], dev.members),
    feature: await space('기능 시험', '마크다운·Mermaid·코드 강조·이미지·첨부·표 붙여 넣기·이동 등 기능을 화면에서 시험하는 문서', { p: 'ALLGROUP' }, { p: 'ALLGROUP' }),
    ops: await space('운영 매뉴얼', '서버 기동·백업·복원·장애 대응 등 운영 절차. 모두 보고 운영자(t01)와 관리자만 고친다',
      { p: 'ALLGROUP' }, { p: 'USER' }, [], ids('t01.operator')),
    mgmt: await space('경영 지원 (관리자 전용)', '예산·구매·계약 등 관리자만 보는 문서. 일반 회원 목록에 나오지 않는다', { p: 'USER' }, { p: 'USER' }),
    p1: await space('[시험] 권한 1 전체 공개', '모든 회원이 보고 고친다', { p: 'ALLGROUP' }, { p: 'ALLGROUP' }),
    p2: await space('[시험] 권한 2 개발팀', '개발팀 그룹만 보고 고친다. 공간 관리자: 개발팀장', { p: 'GROUP', g: [dev.idx] }, { p: 'GROUP', g: [dev.idx] }, dev.members, dev.members),
    p3: await space('[시험] 권한 3 운영팀', '운영팀 그룹만 보고 고친다', { p: 'GROUP', g: [ops.idx] }, { p: 'GROUP', g: [ops.idx] }, ops.members, ops.members),
    p4: await space('[시험] 권한 4 지정 구성원', '열람자·개발자·운영담당이 보고, 개발자만 고친다', { p: 'USER' }, { p: 'USER' }, ids('t07.viewer', 't04.dev', 't05.ops'), ids('t04.dev')),
    p5: await space('[시험] 권한 5 전체 보기·개발팀 수정', '모두 보지만 개발팀만 고친다', { p: 'ALLGROUP' }, { p: 'GROUP', g: [dev.idx] }, [], dev.members),
  };
  if (SP.p2 && idx['t02.devlead']) {
    const r = await admin.api('PUT', `/api/admin/spaces/${SP.p2}`, { name: '[시험] 권한 2 개발팀', description: '개발팀 그룹만 보고 고친다. 공간 관리자: 개발팀장', adminIdx: idx['t02.devlead'], exposed: 'Y' });
    if (!r.ok) fail('공간 관리자 지정', r);
  }

  // 기본공간(1번): 위키 사용 안내
  await writeAll(1, D.guideDocs, [S.admin]);
  // 기능 시험
  const pickCase = (title) => wikiCases.find((c) => c.title.startsWith(title));
  const code = R.codeDocs();
  const featureDocs = [
    { title: '00 기능 시험 안내(먼저 읽기)', by: 'admin', tags: ['시험안내', '기능시험'], markdown: D.featureGuide },
    ...['Mermaid 1', 'Mermaid 7', 'GFM 기능 모음', 'HTML·스크립트 시도', '이미지 여러 장', '첨부 파일 모음', '긴 표'].map(pickCase).filter(Boolean),
    code.find((c) => c.title === '코드 강조 Java'), code.find((c) => c.title === '코드 강조 SQL'), code.find((c) => c.title.startsWith('코드 강조 diff')),
    R.pasteDocs()[0], R.zoomDoc, R.foldDoc, R.tagDoc, R.draftDoc,
    { title: '이동 시험 부모 A', by: 'user', tags: ['이동시험'], markdown: R.moveDoc('이동 시험 부모 A', '하위 글 2개(손자 글 1개 포함)가 있는 문서. 이동·삭제 확인 창의 하위 글 안내를 본다(R-066·R-051).') },
    { title: '이동 시험 A-1', by: 'user', parent: '이동 시험 부모 A', tags: ['이동시험'], markdown: R.moveDoc('이동 시험 A-1', '부모 A의 하위 글.') },
    { title: '이동 시험 A-1-가(손자 글)', by: 'user', parent: '이동 시험 A-1', tags: ['이동시험'], markdown: R.moveDoc('이동 시험 A-1-가', 'A-1의 하위 글. 부모 A를 옮기면 함께 간다.') },
    { title: '이동 시험 부모 B(옮겨 받는 자리)', by: 'user', tags: ['이동시험'], markdown: R.moveDoc('이동 시험 부모 B', '부모 A를 이 문서 아래로 옮겨 본다.') },
  ].filter(Boolean);
  await writeAll(SP.feature, featureDocs, [S.admin, S.user, S.tester1]);
  // 운영 매뉴얼, 관리자 전용
  await writeAll(SP.ops, D.opsDocs, [S.admin, S['t01.operator']]);
  await writeAll(SP.mgmt, D.themed('mgmt'), [S.admin]);
  // 권한 시험 1~5: 쓸 수 있는 사람이 돌아가며 쓴다. 1번 맨 위는 계정·권한 안내
  await writeAll(SP.p1, [{ title: '00 시험 계정과 권한 안내(먼저 읽기)', by: 'admin', tags: ['권한시험', '시험안내'], markdown: D.permissionGuide }, ...D.themed('p1')],
    [S['t08.staff'], S['t07.viewer'], S.user, S['t05.ops'], S['t04.dev']]);
  await writeAll(SP.p2, D.themed('p2'), [S['t02.devlead'], S['t04.dev'], S['t06.both']]);
  await writeAll(SP.p3, D.themed('p3'), [S['t03.opslead'], S['t05.ops'], S['t06.both']]);
  await writeAll(SP.p4, D.themed('p4'), [S['t04.dev']]);
  await writeAll(SP.p5, D.themed('p5'), [S['t04.dev'], S['t06.both'], S['t02.devlead']]);
  // 고칠 수 없는 사람이 쓰면 거절되어야 한다
  for (const [k, sp] of [['t07.viewer', SP.p4], ['t08.staff', SP.p5], ['t08.staff', SP.p2], ['user', SP.ops], ['user', SP.mgmt]]) {
    const r = await S[k].api('POST', `/api/spaces/${sp}/wikis`, { title: '쓰면 안 됨', markdown: 'x', tags: [] });
    console.log(`     거절 확인 ${k} → 공간 ${sp}: ${r.status}`);
    if (r.ok) fail('거절되어야 함 ' + k, r);
  }

  // 게시글(공간마다 3개)과 댓글(공간마다 앞 문서 2개)
  const readers = { 1: [S.user, S.tester1], [SP.dev]: [S['t04.dev'], S.user], [SP.feature]: [S.user, S.tester1], [SP.ops]: [S['t01.operator'], S.user], [SP.mgmt]: [S.admin],
    [SP.p1]: [S['t08.staff'], S.user], [SP.p2]: [S['t04.dev'], S['t02.devlead']], [SP.p3]: [S['t05.ops'], S['t03.opslead']], [SP.p4]: [S['t07.viewer'], S['t04.dev']], [SP.p5]: [S['t08.staff'], S['t06.both']] };
  for (const [sp, who] of Object.entries(readers)) {
    if (!+sp) continue;
    for (let p = 0; p < 3; p++) {
      const r = await who[p % who.length].api('POST', `/api/spaces/${sp}/posts`, { title: D.posts[p][0], text: D.posts[p][1] });
      if (r.ok) count.posts++; else fail('게시글', r);
    }
    const tree = await admin.api('GET', `/api/spaces/${sp}/wiki-tree?size=10`);
    const items = ((tree.data && (tree.data.items || tree.data)) || []).slice(0, 2);
    for (let c = 0; c < items.length; c++) {
      const r = await who[c % who.length].api('POST', `/api/wikis/${items[c].wikiIdx}/comments`, { text: D.comments[c % D.comments.length] });
      if (r.ok) count.comments++; else fail('댓글', r);
    }
  }

  // ---------- PHASE=dev ----------
  async function devPhase() {
    const devSpace = await findSpace(DEV_SPACE);
    if (!devSpace) throw new Error(`"${DEV_SPACE}" 공간이 없습니다. 먼저 PHASE=base`);
    const tree = await admin.api('GET', `/api/spaces/${devSpace.spaceIdx}/wiki-tree?size=100`);
    const existing = ((tree.data && (tree.data.items || tree.data)) || []);
    if (existing.length && process.env.FORCE !== '1') { console.log(`개발자 위키에 문서 ${existing.length}건이 이미 있어 멈춥니다(FORCE=1)`); process.exit(2); }

    // 캡처할 화면이 쓰는 문서·공간 번호
    const all = await spaceList();
    const sp = (name) => (all.find((s) => s.name === name) || {}).spaceIdx;
    const wikiOf = async (spaceName, title) => {
      const t2 = await admin.api('GET', `/api/spaces/${sp(spaceName)}/wiki-tree?size=100`);
      const flat = []; const walk = (a) => { for (const x of a || []) { flat.push(x); walk(x.children); } };
      walk((t2.data && (t2.data.items || t2.data)) || []);
      const w = flat.find((x) => String(x.title).startsWith(title)) || flat.find((x) => String(x.title).includes(title));
      if (!w) console.log(`!! 문서 못 찾음: ${spaceName} / ${title}`);
      return w && w.wikiIdx;
    };
    const ctx = {
      spaces: { feature: sp('기능 시험'), p2: sp('[시험] 권한 2 개발팀'), dev: devSpace.spaceIdx },
      wikis: {
        mermaid1: await wikiOf('기능 시험', 'Mermaid 1'), mermaid7: await wikiOf('기능 시험', 'Mermaid 7'), zoom: await wikiOf('기능 시험', '이미지 크게 보기'),
        java: await wikiOf('기능 시험', '코드 강조 Java'), diff: await wikiOf('기능 시험', '코드 강조 diff'), draft: await wikiOf('기능 시험', '임시 저장'),
        moveA: await wikiOf('기능 시험', '이동 시험 부모 A'), gfm: await wikiOf('기능 시험', 'GFM 기능 모음'),
        ops3: await wikiOf('[시험] 권한 3 운영팀', '운영담당'),
      },
    };
    console.log('     캡처 대상 ' + JSON.stringify(ctx));
    const shots = await require('./shots.js')(ctx, (id, e) => fail('캡처 ' + id, { status: 0, text: e.message }));
    console.log(`     캡처 ${Object.keys(shots).length}장`);
    if (process.env.SHOTS_OUT) for (const [id, png] of Object.entries(shots)) fs.writeFileSync(path.join(process.env.SHOTS_OUT, id + '.png'), png); // 눈으로 확인용(run.sh SHOTS_DIR)

    // 실행 계획(explain.sh 결과)
    const plans = {};
    const PD = process.env.PLANS || '/plans';
    if (fs.existsSync(PD)) for (const f of fs.readdirSync(PD).filter((x) => x.endsWith('.txt'))) plans[f.slice(0, -4)] = fs.readFileSync(path.join(PD, f), 'utf8').trim();
    console.log(`     실행 계획 ${Object.keys(plans).length}개`);

    // 개발자 위키(R-079, R-080): 맨 위는 안내와 로드맵 단계 보고서(devwiki/stages/NN-*.md),
    // 그 아래 하위 글로 요구사항별 개선 보고서(devwiki/rNNN-*.md, 머리 주석 stage가 단계 key).
    // 머리 주석: title·tags·by·req·summary(단계는 key). 본문의 {{shot:id|설명}}·{{plan:id}}, 단계 본문의 {{children}}
    const post = async ({ meta, body }, parentIdx, label) => {
      const who = S[meta.by || 'admin'] || admin;
      const used = [...new Set([...body.matchAll(/\{\{shot:([\w-]+)/g)].map((m) => m[1]))];
      const up = {};
      for (const id of used) {
        if (!shots[id]) continue;
        const r = await who.upload({ name: `${id}.png`, type: 'image/png', data: () => shots[id] });
        if (!r.ok) { fail('캡처 올리기 ' + id, r); continue; }
        count.uploads++; up[id] = r.data;
      }
      const markdown = body
        .replace(/\{\{shot:([\w-]+)\|([^}]*)\}\}/g, (m, id, cap) => up[id] ? `![${cap}](${up[id].url})\n\n*그림: ${cap}*` : `> [!WARNING]\n> 캡처 \`${id}\`를 만들지 못했습니다(시험 데이터 도구 실행 로그 확인).`)
        .replace(/\{\{plan:([\w-]+)\}\}/g, (m, id) => plans[id] ? '```text\n' + plans[id] + '\n```' : `> [!WARNING]\n> 실행 계획 \`${id}\`가 없습니다(explain.sh).`);
      const req = { title: meta.title, markdown: markdown.replace('{{children}}', '> 하위 보고서 목록은 보고서를 모두 쓴 뒤 채웁니다.'), tags: tagsOf(meta), uploads: Object.values(up).map((u) => u.saveName) };
      if (parentIdx) req.parentIdx = parentIdx;
      const r = await who.api('POST', `/api/spaces/${devSpace.spaceIdx}/wikis`, req);
      if (!r.ok) { fail(label + ' ' + meta.title, r); return null; }
      count.wikis++; if (parentIdx) count.children++;
      console.log(`     ${label} ${r.data.wikiIdx}: ${meta.title} (캡처 ${Object.keys(up).length})`);
      return { idx: r.data.wikiIdx, who, markdown, meta };
    };
    // 1) 안내(목록은 끝에 채움) 2) 단계 보고서 3) 요구사항별 보고서 4) 단계 본문의 하위 목록과 안내 목록 채움
    const guide = await post({ meta: { title: GUIDE_TITLE, tags: '개선보고서, 시험안내', by: 'admin' }, body: D.devGuide('{{children}}') }, null, '안내');
    const stages = [];
    for (const f of stageFiles()) {
      const s = await post(readDoc(f), null, '단계');
      if (s) stages.push({ ...s, key: s.meta.key, children: [] });
    }
    const reports = [];
    for (const f of reportFiles()) {
      const doc = readDoc(f);
      const st = stages.find((x) => x.key === doc.meta.stage);
      if (!st) { fail('단계 찾기 ' + f + ' ' + doc.meta.stage, { status: 0, text: '' }); continue; }
      const r = await post(doc, st.idx, '보고서');
      if (r) { st.children.push({ idx: r.idx, title: doc.meta.title, req: doc.meta.req, summary: doc.meta.summary }); reports.push(r); }
    }
    const fill = async (doc, text, reason) => {
      const r = await doc.who.api('PUT', `/api/wikis/${doc.idx}`, { title: doc.meta.title, markdown: doc.markdown.replace('{{children}}', text), tags: tagsOf(doc.meta), baseRevision: 1, editReason: reason, uploads: [] });
      if (!r.ok) fail('목록 채우기 ' + doc.meta.title, r);
    };
    for (const st of stages) await fill(st, childTable(st.children), '하위 보고서 목록');
    if (guide) {
      await fill(guide, guideTable(stages), '보고서 목록');
    }
    console.log(`     단계 ${stages.length}건, 요구사항별 보고서 ${reports.length}건`);
    const first = reports[0] || stages[0];
    const tc = first && await admin.api('POST', `/api/wikis/${first.idx}/comments`, { text: '보고서 양식은 편집 화면의 템플릿 "개선 보고서"로 불러올 수 있습니다.' });
    if (tc && tc.ok) count.comments++;
  }

  // ---------- PHASE=sync (83, R-084) ----------
  async function syncPhase() {
    const devSpace = await findSpace(DEV_SPACE);
    if (!devSpace) throw new Error(`"${DEV_SPACE}" 공간이 없습니다. 먼저 MODE=organized 전체`);
    const tree = await admin.api('GET', `/api/spaces/${devSpace.spaceIdx}/wiki-tree?size=100`);
    const roots = (tree.data && (tree.data.items || tree.data)) || [];
    const byTitle = new Map(); const walk = (a) => { for (const x of a || []) { if (!byTitle.has(x.title)) byTitle.set(x.title, x); walk(x.children); } };
    walk(roots);
    const guideNode = roots.find((x) => x.title === GUIDE_TITLE);
    if (!guideNode) throw new Error(`개발자 위키에 "${GUIDE_TITLE}"가 없습니다. 먼저 MODE=organized 전체`);
    const stages = [];
    for (const f of stageFiles()) {
      const doc = readDoc(f); const node = roots.find((x) => x.title === doc.meta.title);
      if (!node) { fail('단계 문서 없음(새 단계는 PHASE=dev로) ' + doc.meta.title, { status: 0, text: '' }); continue; }
      stages.push({ ...doc, key: doc.meta.key, idx: node.wikiIdx, children: [] });
    }
    let added = 0; let reports = 0;
    for (const f of reportFiles()) {
      const doc = readDoc(f); const st = stages.find((x) => x.key === doc.meta.stage);
      if (!st) { fail('단계 찾기 ' + path.basename(f) + ' ' + doc.meta.stage, { status: 0, text: '' }); continue; }
      let node = byTitle.get(doc.meta.title);
      if (!node) {
        if (/\{\{(shot|plan):/.test(doc.body)) { fail('캡처·실행 계획을 쓰는 보고서는 PHASE=dev로 ' + path.basename(f), { status: 0, text: '' }); continue; }
        const who = S[doc.meta.by || 'admin'] || admin;
        const r = await who.api('POST', `/api/spaces/${devSpace.spaceIdx}/wikis`, { title: doc.meta.title, markdown: doc.body, tags: tagsOf(doc.meta), uploads: [], parentIdx: st.idx });
        if (!r.ok) { fail('보고서 ' + doc.meta.title, r); continue; }
        count.wikis++; count.children++; added++;
        console.log(`     새 보고서 ${r.data.wikiIdx}: ${doc.meta.title}`);
        node = { wikiIdx: r.data.wikiIdx };
      }
      reports++;
      st.children.push({ idx: node.wikiIdx, title: doc.meta.title, req: doc.meta.req, summary: doc.meta.summary });
    }
    // 바뀐 문서만 고친다(지금 리비전 위에 새 리비전)
    let changed = 0;
    const update = async (idx, title, markdown, tags, reason) => {
      const cur = await admin.api('GET', `/api/wikis/${idx}`);
      if (!cur.ok) { fail('읽기 ' + title, cur); return; }
      if (cur.data.markdown === markdown && cur.data.title === title) return;
      const r = await admin.api('PUT', `/api/wikis/${idx}`, { title, markdown, tags, baseRevision: cur.data.revision, editReason: reason, uploads: [] });
      if (!r.ok) { fail('고치기 ' + title, r); return; }
      changed++; console.log(`     고침 ${idx}: ${title} (리비전 ${cur.data.revision} → ${r.data.revision})`);
    };
    for (const st of stages) await update(st.idx, st.meta.title, st.body.replace('{{children}}', childTable(st.children)), tagsOf(st.meta), '단계 원문·하위 보고서 목록 맞춤(PHASE=sync)');
    await update(guideNode.wikiIdx, GUIDE_TITLE, D.devGuide(guideTable(stages)), ['개선보고서', '시험안내'], '보고서 목록 맞춤(PHASE=sync)');
    console.log(`     개발자 위키 sync: 단계 ${stages.length}건, 요구사항별 보고서 ${reports}건(새로 ${added}건), 고친 문서 ${changed}건`);
  }
};
