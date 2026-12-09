// 권한이 서로 다른 시험 계정 10개와 권한 시험 공간 (R-075, 2026-12-09 sdd 74-test-accounts). make.js가 MODE=accounts일 때 부른다.
// 화면과 같은 API로 만든다: 가입(POST /api/account/join) → 관리자 승인 → 등급·그룹·공간 권한. 비밀번호는 PASSWORD(기본 taswiki1234).
// t09는 비밀번호를 초기화해 다음 로그인 때 바꾸게 하고(임시 비밀번호는 실행 출력에만 한 번), t10은 승인하지 않는다.
const PREFIX = '[시험] 권한';
const DOMAIN = '@taswiki.local';

// 계정: 아이디 앞부분, 이름·닉네임, 등급, 그룹(dev·ops), 하는 일
const ACCOUNTS = [
  { key: 't01.operator', nick: '시험운영자', grade: 8, groups: [], role: '사이트운영자(등급 8). 지금 권한은 등급 3과 같다: 공간 만들기, 남의 위키 삭제, 잠긴 문서 수정' },
  { key: 't02.devlead', nick: '개발팀장', grade: 3, groups: ['dev'], owner: 'dev', role: '그룹관리자(등급 3). 개발팀 그룹 관리자이자 개발팀 공간의 공간 관리자(설정·가입 관리)' },
  { key: 't03.opslead', nick: '운영팀장', grade: 3, groups: ['ops'], owner: 'ops', role: '그룹관리자(등급 3). 운영팀 그룹 관리자. 운영팀 공간의 남의 문서를 옮길 수 있다' },
  { key: 't04.dev', nick: '개발자', grade: 1, groups: ['dev'], role: '일반사용자. 개발팀 회원: 개발팀 공간 보기·수정, 전체 보기 공간 수정' },
  { key: 't05.ops', nick: '운영담당', grade: 1, groups: ['ops'], role: '일반사용자. 운영팀 회원: 운영팀 공간 보기·수정' },
  { key: 't06.both', nick: '겸직자', grade: 1, groups: ['dev', 'ops'], role: '일반사용자. 두 팀 모두: 개발팀·운영팀 공간 둘 다' },
  { key: 't07.viewer', nick: '열람자', grade: 1, groups: [], role: '일반사용자. 지정 구성원 공간에서 보기만(수정 버튼 없음)' },
  { key: 't08.staff', nick: '일반사원', grade: 1, groups: [], role: '일반사용자. 기본 그룹만: 전체 공개 공간만 보이고 팀 공간은 안 보인다' },
  { key: 't09.reset', nick: '초기화대상', grade: 1, groups: [], reset: true, role: '일반사용자. 관리자가 비밀번호를 초기화: 임시 비밀번호로 로그인하면 비밀번호 변경 화면만 열린다' },
  { key: 't10.pending', nick: '승인대기', grade: 1, groups: [], pending: true, role: '가입만 하고 승인 전: 로그인하면 승인 대기 안내' },
];

module.exports = async function accounts({ sessions, admin, count, fail, Session, password }) {
  const list = await admin.api('GET', '/api/spaces?scope=all');
  const exists = (list.data || []).filter((s) => String(s.name || '').startsWith(PREFIX));
  if (exists.length && process.env.FORCE !== '1') { console.log(`이미 "${PREFIX}" 공간 ${exists.length}개가 있어 멈춥니다(FORCE=1이면 더 만듦)`); process.exit(2); }

  // 1. 가입과 승인·등급
  const idx = {};
  for (const a of ACCOUNTS) {
    const id = a.key + DOMAIN;
    const j = await admin.api('POST', '/api/account/join', { userId: id, name: a.nick, nick: a.nick, password });
    if (!j.ok && j.status !== 409) { fail('가입 ' + id, j); continue; }
    const found = await admin.api('GET', `/api/admin/users?q=${encodeURIComponent(id)}`);
    const row = (found.data || []).find((u) => u.userId === id);
    if (!row) { fail('회원 찾기 ' + id, found); continue; }
    idx[a.key] = row.userIdx;
    if (!a.pending && row.authYn !== 'Y') {
      const ap = await admin.api('POST', `/api/admin/users/${row.userIdx}/approve`);
      if (!ap.ok) fail('승인 ' + id, ap);
    }
    if (a.grade !== 1 && !a.pending) {
      const g = await admin.api('PUT', `/api/admin/users/${row.userIdx}`, { grade: a.grade, techYn: row.techYn || 'N', point: row.point || 0 });
      if (!g.ok) fail('등급 ' + id, g);
    }
    count.users = (count.users || 0) + 1;
    console.log(`     회원 ${row.userIdx}: ${id} 등급 ${a.pending ? '-(승인 전)' : a.grade}`);
  }

  // 2. 그룹(개발팀·운영팀). 그룹 관리자는 등급 3 이상이어야 하므로 등급을 바꾼 뒤 만든다
  const groups = {};
  for (const [g, name, owner] of [['dev', '[시험] 개발팀', 't02.devlead'], ['ops', '[시험] 운영팀', 't03.opslead']]) {
    const r = await admin.api('POST', '/api/admin/groups', { name, type: '0', info: '권한 시험용 그룹(R-075)', ownerIdx: idx[owner] });
    if (!r.ok) { fail('그룹 ' + name, r); continue; }
    groups[g] = { idx: r.data.groupIdx, members: ACCOUNTS.filter((a) => a.groups.includes(g) && idx[a.key]).map((a) => idx[a.key]) };
    const m = await admin.api('POST', `/api/admin/groups/${groups[g].idx}/users`, { userIdxs: groups[g].members });
    if (!m.ok) fail('그룹 회원 ' + name, m);
    console.log(`     그룹 ${groups[g].idx}: ${name}, 회원 ${groups[g].members.length}명`);
  }

  // 3. 공간: 공개 범위가 서로 다른 4개
  const space = async (suffix, desc, view, edit, viewers, editors) => {
    const form = { name: `${PREFIX} ${suffix}`, description: desc, exposed: true, viewPrivacy: view.p, editPrivacy: edit.p,
      viewGroups: view.g || [], viewUsers: viewers || [], editGroups: edit.g || [], editUsers: editors || [] };
    const r = await admin.api('POST', '/api/spaces', form);
    if (!r.ok) { fail('공간 ' + form.name, r); return null; }
    count.spaces++; console.log(`     공간 ${r.data.spaceIdx}: ${form.name} (보기 ${view.p}·수정 ${edit.p})`);
    return r.data.spaceIdx;
  };
  const dev = groups.dev, ops = groups.ops;
  if (!dev || !ops) return;
  const ids = (...keys) => keys.map((k) => idx[k]).filter(Boolean);
  const S1 = await space('1 전체 공개', '모든 회원이 보고 고친다', { p: 'ALLGROUP' }, { p: 'ALLGROUP' });
  const S2 = await space('2 개발팀', '개발팀 그룹만 보고 고친다. 공간 관리자: 개발팀장', { p: 'GROUP', g: [dev.idx] }, { p: 'GROUP', g: [dev.idx] }, dev.members, dev.members);
  const S3 = await space('3 운영팀', '운영팀 그룹만 보고 고친다', { p: 'GROUP', g: [ops.idx] }, { p: 'GROUP', g: [ops.idx] }, ops.members, ops.members);
  const S4 = await space('4 지정 구성원', '열람자·개발자·운영담당이 보고, 개발자만 고친다', { p: 'USER' }, { p: 'USER' }, ids('t07.viewer', 't04.dev', 't05.ops'), ids('t04.dev'));
  const S5 = await space('5 전체 보기·개발팀 수정', '모두 보지만 개발팀만 고친다', { p: 'ALLGROUP' }, { p: 'GROUP', g: [dev.idx] }, [], dev.members);
  if (S2) {
    const r = await admin.api('PUT', `/api/admin/spaces/${S2}`, { name: `${PREFIX} 2 개발팀`, description: '개발팀 그룹만 보고 고친다. 공간 관리자: 개발팀장', adminIdx: idx['t02.devlead'], exposed: 'Y' });
    if (!r.ok) fail('공간 관리자 지정', r); else console.log('     공간 2 관리자 → 개발팀장');
  }

  // 4. 공간마다 문서(쓸 수 있는 사람이 쓴다)
  const login = async (key) => { try { return await new Session(key + DOMAIN).login(); } catch (e) { fail('로그인 ' + key, { status: 0, text: e.message }); return null; } };
  const S = {};
  for (const k of ['t02.devlead', 't03.opslead', 't04.dev', 't05.ops', 't06.both', 't07.viewer', 't08.staff']) S[k] = await login(k);
  const write = async (who, spaceIdx, title, body, tags) => {
    if (!who || !spaceIdx) return null;
    const r = await who.api('POST', `/api/spaces/${spaceIdx}/wikis`, { title, markdown: `# ${title}\n\n${body}`, tags: tags || ['권한시험'] });
    if (!r.ok) { fail('위키 ' + title, r); return null; }
    count.wikis++; return r.data.wikiIdx;
  };
  await write(S['t08.staff'], S1, '전체 공개 — 일반사원이 쓴 글', '기본 그룹만 있는 일반사원도 쓸 수 있다.');
  await write(S['t04.dev'], S2, '개발팀 — 개발자가 쓴 글', '개발팀장(그룹·공간 관리자)은 이 글을 옮길 수 있고, 일반사원·운영담당은 이 공간을 볼 수 없다.');
  await write(S['t02.devlead'], S2, '개발팀 — 팀장 공지', '개발팀 공간 관리자가 쓴 글.');
  await write(S['t05.ops'], S3, '운영팀 — 운영담당이 쓴 글', '운영팀장은 이 글을 옮길 수 있다(R-067). 겸직자도 보고 고친다.');
  await write(S['t06.both'], S3, '운영팀 — 겸직자가 쓴 글', '두 팀에 모두 속한 회원.');
  await write(S['t04.dev'], S4, '지정 구성원 — 개발자가 쓴 글', '열람자는 보기만 하고 수정 버튼이 없다. 운영담당도 보기만.');
  await write(S['t06.both'], S5, '전체 보기·개발팀 수정 — 겸직자가 쓴 글', '일반사원은 보지만 고칠 수 없다.');
  // 고칠 수 없는 사람이 쓰면 거절되어야 한다(권한 확인)
  const denied = [['t07.viewer', S4], ['t08.staff', S5], ['t08.staff', S2]];
  for (const [k, sp] of denied) {
    const r = await S[k].api('POST', `/api/spaces/${sp}/wikis`, { title: '쓰면 안 됨', markdown: 'x', tags: [] });
    console.log(`     거절 확인 ${k} → 공간 ${sp}: ${r.status}${r.ok ? ' !! 만들어짐' : ''}`);
    if (r.ok) fail('거절되어야 함 ' + k, r);
  }

  // 5. 비밀번호 초기화(t09). 임시 비밀번호는 여기에만 한 번 나온다
  const reset = ACCOUNTS.find((a) => a.reset);
  if (idx[reset.key]) {
    const r = await admin.api('POST', `/api/admin/users/${idx[reset.key]}/password-reset`);
    if (!r.ok) fail('비밀번호 초기화', r); else console.log(`     ${reset.key}${DOMAIN} 임시 비밀번호: ${r.data.tempPassword} (한 번만 표시)`);
  }

  // 6. 안내 문서(전체 공개 공간 맨 위)
  const table = ['| 아이디 | 닉네임 | 등급 | 그룹 | 하는 일 |', '|---|---|---|---|---|',
    ...ACCOUNTS.map((a) => `| \`${a.key}${DOMAIN}\` | ${a.nick} | ${a.pending ? '승인 전' : a.grade} | ${a.groups.map((g) => (g === 'dev' ? '개발팀' : '운영팀') + (a.owner === g ? '(관리자)' : '')).join('·') || '기본 그룹'} | ${a.role} |`)].join('\n');
  const Y = '보기·수정', V = '보기만', N = '안 보임';
  const matrix = ['| 계정 | 1 전체 공개 | 2 개발팀 | 3 운영팀 | 4 지정 구성원 | 5 전체 보기·개발팀 수정 |', '|---|---|---|---|---|---|',
    `| 운영자(8) | ${Y} | ${N} | ${N} | ${N} | ${V} |`, `| 개발팀장(3) | ${Y} | ${Y}·관리 | ${N} | ${N} | ${Y} |`, `| 운영팀장(3) | ${Y} | ${N} | ${Y} | ${N} | ${V} |`,
    `| 개발자 | ${Y} | ${Y} | ${N} | ${Y} | ${Y} |`, `| 운영담당 | ${Y} | ${N} | ${Y} | ${V} | ${V} |`, `| 겸직자 | ${Y} | ${Y} | ${Y} | ${N} | ${Y} |`,
    `| 열람자 | ${Y} | ${N} | ${N} | ${V} | ${V} |`, `| 일반사원 | ${Y} | ${N} | ${N} | ${N} | ${V} |`, `| admin(9) | ${Y} | ${Y} | ${Y} | ${Y} | ${Y} |`].join('\n');
  await write(admin, S1, '00 시험 계정과 권한 안내(먼저 읽기)', ['시험 데이터 도구(`MODE=accounts`, R-075)가 만든 계정이다. 비밀번호는 모두 개발 계정과 같다(`t09.reset`은 실행할 때 나온 임시 비밀번호).', '', '## 계정', table, '', '## 공간별 권한', matrix, '',
    '- 등급 8·3은 공간 권한과 별개로 **공간 만들기**와 **남의 위키 삭제**(그 공간 수정 권한이 있을 때), 잠긴 문서 수정을 할 수 있다.',
    '- **남의 위키 옮기기**는 등급 9, 또는 자기가 관리하는 그룹 공간의 등급 3·8이다(개발팀장 → 공간 2, 운영팀장 → 공간 3).',
    '- 등급은 바꾼 뒤 **다시 로그인**해야 반영된다.', '- 그룹에서 회원을 빼면 그 그룹 공간이 바로 안 보인다(R-068). 관리자 → 그룹에서 시험한다.',
    '', '> [!NOTE]\n> 권한 규칙 전체는 `sdd/01_planning/09_security/permission-matrix.md`.'].join('\n'), ['권한시험', '시험안내']);
  console.log(`     시험 계정 ${Object.keys(idx).length}개`);
};
