// 대량 시험 데이터 만들기 (R-053, 2026-11-27 sdd 54-bulk-test-data). run.sh가 Playwright 이미지의 Node로 실행한다.
// 화면과 같은 API로 만든다(위키 트리·태그·리비전·대시보드 수 같은 파생 데이터가 실제와 같게).
// 공간 SPACES개(기본 20), 공간마다 위키 WIKIS개(기본 35, 그중 CHILDREN개는 하위 글) + 게시글 POSTS개(기본 15), 위키 댓글 COMMENTS개(기본 10).
// 같은 SEED면 같은 내용이다. 이미 [시험] 공간이 있으면 멈춘다(FORCE=1이면 그래도 더 만든다).
// 다양한 경우(cases.js: 여러 Mermaid, 긴 문서, 특수문자, 첨부·이미지)도 공간에 나눠 넣는다(CASES=0이면 뺌).
// MODE=cases면 기본 데이터는 만들지 않고, 이미 있는 [시험] 공간에 다양한 경우만 더한다.
// MODE=recent면 최근 개선(R-062~R-071) 시험 공간 4개와 문서를 만든다(recent.js, R-074).
// MODE=accounts면 권한이 서로 다른 시험 계정 10개·그룹 2개·공간 5개를 만든다(accounts.js, R-075).
// MODE=organized면 정리한 시험 데이터(공간 10개·공간마다 약 20건·개선 보고서 20건)를 만든다(organized.js, R-079). PHASE=base|dev, run.sh가 차례로 부른다.
const BASE = process.env.BASE || 'http://app:8080';
const N = { spaces: +(process.env.SPACES || 20), wikis: +(process.env.WIKIS || 35), children: +(process.env.CHILDREN || 10),
  posts: +(process.env.POSTS || 15), comments: +(process.env.COMMENTS || 10) };
const PASSWORD = process.env.PASSWORD || 'taswiki1234';
const USERS = (process.env.USERS || 'admin@taswiki.local,user@taswiki.local,tester1@taswiki.local').split(',');

// 씨앗이 있는 난수(mulberry32)
let seed = +(process.env.SEED || 20261127);
function rnd() { seed |= 0; seed = (seed + 0x6D2B79F5) | 0; let t = Math.imul(seed ^ (seed >>> 15), 1 | seed); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; }
const pick = (a) => a[Math.floor(rnd() * a.length)];
const pickN = (a, n) => { const c = [...a]; const out = []; while (out.length < n && c.length) out.push(c.splice(Math.floor(rnd() * c.length), 1)[0]); return out; };

// 로그인 세션(쿠키를 직접 들고 다닌다)
class Session {
  constructor(id) { this.id = id; this.jar = {}; }
  keep(res) { for (const c of res.headers.getSetCookie ? res.headers.getSetCookie() : []) { const [kv] = c.split(';'); const i = kv.indexOf('='); this.jar[kv.slice(0, i)] = kv.slice(i + 1); } }
  cookie() { return Object.entries(this.jar).map(([k, v]) => k + '=' + v).join('; '); }
  token() { return decodeURIComponent(this.jar['XSRF-TOKEN'] || ''); }
  async login() {
    this.keep(await fetch(BASE + '/', { redirect: 'manual' }));
    const body = new URLSearchParams({ j_username: this.id, j_password: PASSWORD, _csrf: this.token() });
    const res = await fetch(BASE + '/user/login', { method: 'POST', redirect: 'manual', body, headers: { cookie: this.cookie(), 'content-type': 'application/x-www-form-urlencoded' } });
    this.keep(res);
    const me = await this.api('GET', '/api/me');
    if (!me.ok) throw new Error('로그인 실패 ' + this.id + ' ' + me.status);
    this.me = me.data; return this;
  }
  /** 첨부 올리기(POST /api/uploads, multipart). 결과는 { url, name, image, saveName } */
  async upload(file) {
    const form = new FormData();
    form.append('file', new Blob([file.data()], { type: file.type }), file.name);
    const res = await fetch(BASE + '/api/uploads', { method: 'POST', body: form, headers: { cookie: this.cookie(), 'X-XSRF-TOKEN': this.token(), accept: 'application/json' } });
    this.keep(res);
    const text = await res.text(); let json = null; try { json = JSON.parse(text); } catch (e) { /* 본문 없음 */ }
    return { ok: res.ok, status: res.status, data: json && json.data, error: json && json.error, text };
  }
  async api(method, path, body) {
    const headers = { cookie: this.cookie(), accept: 'application/json' };
    if (method !== 'GET') { headers['X-XSRF-TOKEN'] = this.token(); headers['content-type'] = 'application/json'; }
    const res = await fetch(BASE + path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
    this.keep(res);
    const text = await res.text(); let json = null; try { json = JSON.parse(text); } catch (e) { /* 본문 없음 */ }
    return { ok: res.ok, status: res.status, data: json && json.data, error: json && json.error, text };
  }
}

// 공간 주제와 글감
const THEMES = [
  ['개발팀 위키', '백엔드·프런트엔드 개발 규칙과 설계 문서'], ['인프라 운영', '서버·네트워크·배포 운영 절차'], ['보안 정책', '사내 보안 규정과 점검 결과'],
  ['QA 테스트', '시험 계획·시나리오·결함 기록'], ['디자인 가이드', 'UI 컴포넌트와 화면 설계 기준'], ['기획 문서', '서비스 기획서와 요구사항'],
  ['영업 자료', '제안서·고객사 소개 자료'], ['인사·총무', '인사 제도와 총무 안내'], ['신입 온보딩', '입사 첫 주 안내와 체크리스트'],
  ['API 문서', 'REST API 명세와 예제'], ['데이터 분석', '지표 정의와 분석 보고서'], ['모바일 앱', 'Android·iOS 앱 개발 메모'],
  ['프런트엔드', 'React 화면 개발 가이드'], ['DBA', 'DB 스키마·튜닝·백업 기록'], ['고객 지원', '자주 묻는 질문과 처리 절차'],
  ['릴리스 노트', '버전별 변경 사항'], ['회의록', '주간·월간 회의 기록'], ['교육 자료', '사내 교육 강의 자료'],
  ['경영 지원', '예산·구매·계약 절차'], ['사내 공지', '전사 공지와 행사 안내'],
];
const TOPICS = ['소개', '작업 절차', '체크리스트', '용어 정리', '자주 묻는 질문', '설계 원칙', '장애 대응', '점검 결과', '회의 메모', '개선 제안',
  '업무 분장', '일정 계획', '도구 사용법', '환경 설정', '문제 해결 기록', '참고 자료', '사례 정리', '규칙과 예외', '변경 이력', '담당자 안내'];
const TAGS = ['가이드', '절차', '정책', '회의', '보고서', '개발', '운영', '보안', '교육', '공지', '체크리스트', '설계', '장애', '배포', 'DB', '화면', 'API', '분석'];
const WORDS = ['요청을 받으면 담당자가 먼저 확인한다', '변경 사항은 위키에 기록한다', '문제가 생기면 즉시 공유한다', '주간 회의에서 진행 상황을 점검한다',
  '권한이 필요한 작업은 관리자 승인을 받는다', '결과는 표로 정리해 남긴다', '예외 상황은 별도 문서로 관리한다', '관련 문서를 함께 링크한다',
  '처리 기한을 넘기면 다시 일정을 잡는다', '반복되는 문의는 자주 묻는 질문에 추가한다'];
const POST_TITLES = ['일정 공유드립니다', '문의드립니다', '자료 올렸습니다', '회의 결과 정리', '검토 부탁드립니다', '변경 사항 안내', '오늘 작업 메모', '도움 요청', '참고 링크 모음', '다음 주 계획'];

function body(space, title, n) {
  const lines = [`# ${title}`, '', `${space} 공간의 시험용 문서입니다(${n}번째).`, '', '## 요약'];
  for (const w of pickN(WORDS, 3)) lines.push(`- ${w}.`);
  lines.push('', '## 상세', '', '| 항목 | 담당 | 상태 |', '|---|---|---|');
  for (let i = 1; i <= 3; i++) lines.push(`| ${pick(TOPICS)} ${i} | ${pick(['기획', '개발', '운영', 'QA'])} | ${pick(['완료', '진행', '예정'])} |`);
  if (rnd() < 0.3) lines.push('', '```bash', `echo "${space} 점검"`, 'docker compose ps', '```');
  if (rnd() < 0.15) lines.push('', '```mermaid', 'flowchart LR', '  A[요청] --> B[검토] --> C[처리] --> D[완료]', '```');
  lines.push('', `> 이 문서는 시험 데이터 도구(R-053)가 만들었습니다.`);
  return lines.join('\n');
}

(async () => {
  const sessions = [];
  for (const id of USERS) { try { sessions.push(await new Session(id).login()); } catch (e) { console.log('!! ' + e.message); } }
  const admin = sessions.find((s) => s.me && s.me.admin);
  if (!admin) throw new Error('관리자 로그인이 필요합니다');
  const existing = await admin.api('GET', '/api/spaces?scope=all');
  const already = (existing.data || []).filter((s) => String(s.name || '').startsWith('[시험]')).length;
  const count = { spaces: 0, wikis: 0, children: 0, posts: 0, comments: 0, cases: 0, uploads: 0, fail: 0 };
  const fail = (what, r) => { count.fail++; console.log(`!! ${what} ${r.status} ${(r.error && r.error.message) || r.text.slice(0, 80)}`); };
  const made = [];
  if (process.env.MODE === 'accounts') {
    // 권한이 서로 다른 시험 계정 10개와 권한 시험 공간(accounts.js, R-075)
    await require('./accounts.js')({ sessions, admin, count, fail, Session, password: PASSWORD });
    report(count);
  }
  if (process.env.MODE === 'organized') {
    // 정리한 시험 데이터(organized.js, R-079). 먼저 reset.sh로 지우고, 회원·그룹은 MODE=accounts가 만든 것을 쓴다
    await require('./organized.js')({ sessions, admin, count, fail, Session });
    report(count);
  }
  if (process.env.MODE === 'recent') {
    // 최근 개선(R-062~R-071) 시험 묶음만 만든다(recent.js, R-074). 기본 데이터·다양한 경우와 상관없다
    await require('./recent.js')({ sessions, admin, count, fail });
    report(count);
  }
  if (process.env.MODE === 'cases') {
    // 이미 있는 [시험] 공간에 다양한 경우만 더한다. 이름의 번호로 공개 범위를 안다(17·18 관리자만 수정, 19·20 관리자만 보기)
    for (const s of (existing.data || []).filter((x) => String(x.name || '').startsWith('[시험]'))) {
      const no = +(String(s.name).match(/\[시험\] (\d+)/) || [0, 0])[1];
      made.push({ idx: s.spaceIdx, name: s.name, writers: no >= 17 ? [admin] : sessions, viewers: no >= 19 ? [admin] : sessions });
    }
    made.sort((a, b) => a.idx - b.idx);
    await addCases(made, sessions, admin, count, fail);
    report(count);
  }
  if (already && process.env.FORCE !== '1') { console.log(`이미 [시험] 공간 ${already}개가 있어 멈춥니다(FORCE=1이면 더 만듦)`); process.exit(2); }

  for (let i = 0; i < N.spaces; i++) {
    const [theme, desc] = THEMES[i % THEMES.length];
    // 공개 범위: 0~15 모두 보기·수정, 16·17 모두 보기·관리자만 수정, 18·19 관리자만 보기
    const restrictedEdit = i === 16 || i === 17, privateView = i >= 18;
    const form = { name: `[시험] ${String(i + 1).padStart(2, '0')} ${theme}`, description: `${desc} (시험 데이터)`, exposed: true,
      viewPrivacy: privateView ? 'USER' : 'ALLGROUP', editPrivacy: restrictedEdit || privateView ? 'USER' : 'ALLGROUP',
      viewGroups: [], viewUsers: [], editGroups: [], editUsers: [] };
    const sp = await admin.api('POST', '/api/spaces', form);
    if (!sp.ok) { fail('공간 ' + form.name, sp); continue; }
    count.spaces++;
    const spaceIdx = sp.data.spaceIdx;
    const writers = restrictedEdit || privateView ? [admin] : sessions;
    const viewers = privateView ? [admin] : sessions;
    made.push({ idx: spaceIdx, name: form.name, writers, viewers });
    const tops = [];
    for (let w = 0; w < N.wikis; w++) {
      const child = w >= N.wikis - N.children && tops.length > 0;
      const author = writers[w % writers.length];
      const title = `${theme} ${pick(TOPICS)} ${String(w + 1).padStart(2, '0')}`;
      const req = { title, markdown: body(theme, title, w + 1), tags: pickN(TAGS, 2 + Math.floor(rnd() * 2)) };
      if (child) req.parentIdx = pick(tops.slice(0, 5));
      const r = await author.api('POST', `/api/spaces/${spaceIdx}/wikis`, req);
      if (!r.ok) { fail('위키 ' + title, r); continue; }
      count.wikis++; if (child) count.children++; else tops.push(r.data.wikiIdx);
      if (w < N.comments) {
        const c = await pick(viewers).api('POST', `/api/wikis/${r.data.wikiIdx}/comments`, { text: `${pick(WORDS)}. 확인했습니다.` });
        if (c.ok) count.comments++; else fail('댓글', c);
      }
    }
    for (let p = 0; p < N.posts; p++) {
      const author = viewers[p % viewers.length];
      const r = await author.api('POST', `/api/spaces/${spaceIdx}/posts`, { title: `[${theme}] ${pick(POST_TITLES)} ${p + 1}`, text: `${pick(WORDS)}.\n${pick(WORDS)}.\n(시험 데이터)` });
      if (r.ok) count.posts++; else fail('게시글', r);
    }
    console.log(`     ${form.name}: 공간 ${spaceIdx}, 보기 ${form.viewPrivacy}·수정 ${form.editPrivacy}`);
  }
  if (process.env.CASES !== '0') await addCases(made, sessions, admin, count, fail);
  report(count);
})().catch((e) => { console.error('!! ' + e.message); process.exit(1); });

/** 다양한 경우(cases.js)를 공간에 차례로 나눠 넣는다. 첨부는 글쓴이가 올려야 붙일 수 있다 */
async function addCases(spaces, sessions, admin, count, fail) {
  const { wikiCases, postCases, commentCases } = require('./cases.js');
  if (!spaces.length) return;
  const caseWikis = [];
  for (let k = 0; k < wikiCases.length; k++) {
    const c = wikiCases[k], sp = spaces[k % spaces.length], author = sp.writers[k % sp.writers.length];
    const up = [];
    for (const f of c.files || []) {
      const r = await author.upload(f);
      if (!r.ok) { fail('첨부 ' + f.name, r); continue; }
      count.uploads++; up.push({ url: r.data.url, name: f.name, image: r.data.image, saveName: r.data.saveName });
    }
    if ((c.files || []).length !== up.length) continue;
    const r = await author.api('POST', `/api/spaces/${sp.idx}/wikis`, { title: c.title, markdown: c.markdown(up), tags: c.tags, uploads: up.map((u) => u.saveName) });
    if (!r.ok) { fail('경우 위키 ' + c.title.slice(0, 40), r); continue; }
    count.cases++; caseWikis.push({ idx: r.data.wikiIdx, sp });
    console.log(`     경우 ${k + 1}: ${sp.name} ← ${c.title.slice(0, 50)}${up.length ? ' (첨부 ' + up.length + ')' : ''}`);
  }
  for (let k = 0; k < commentCases.length && k < caseWikis.length; k++) {
    const w = caseWikis[k];
    const r = await w.sp.viewers[k % w.sp.viewers.length].api('POST', `/api/wikis/${w.idx}/comments`, { text: commentCases[k] });
    if (r.ok) count.comments++; else fail('경우 댓글', r);
  }
  for (let k = 0; k < postCases.length; k++) {
    const sp = spaces[k % spaces.length];
    const r = await sp.viewers[k % sp.viewers.length].api('POST', `/api/spaces/${sp.idx}/posts`, { title: postCases[k].title, text: postCases[k].text() });
    if (r.ok) { count.posts++; count.cases++; } else fail('경우 게시글', r);
  }
}

function report(count) {
  console.log(`합계 공간 ${count.spaces}, 위키 ${count.wikis}(하위 글 ${count.children}), 게시글 ${count.posts}, 댓글 ${count.comments}, 다양한 경우 ${count.cases}(첨부 ${count.uploads})${count.templates ? ', 템플릿 ' + count.templates : ''}, 실패 ${count.fail}`);
  process.exit(count.fail ? 1 : 0);
}
