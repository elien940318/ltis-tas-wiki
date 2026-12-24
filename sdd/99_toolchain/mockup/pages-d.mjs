// D안 전체 화면 시안 생성기 (101, R-101) -> out/d-<번호>-<화면>.html (+ 다크는 -dark). 사용법은 같은 폴더 README.md
import fs from 'node:fs';
import path from 'node:path';
const d = path.dirname(new URL(import.meta.url).pathname.replace(/^\/([A-Z]:)/, '$1'));
const rd = (f) => fs.readFileSync(path.join(d, f), 'utf8');
const icons = Object.fromEntries(rd('icons.txt').split(/\r?\n/).filter((l) => l.includes('|')).map((l) => [l.slice(0, l.indexOf('|')), l.slice(l.indexOf('|') + 1)]));
const sprite = '<svg style="display:none">' + Object.entries(icons).map(([k, p]) => `<symbol id="i-${k}" viewBox="0 0 24 24"><path d="${p}"/></symbol>`).join('') + '</svg>';
const css = rd('mock.css') + rd('d.css') + rd('d2.css');

// ---------- 부품 ----------
const I = (k, c = '') => `{i:${k}${c ? ' ' + c : ''}}`;
const btn = (t, k = '', ic = '') => `<button class="btn ${k}">${ic ? I(ic, 's') : ''}${t}</button>`;
const badge = (t, k = '') => `<span class="badge ${k}">${t}</span>`;
const st = (t, k) => `<span class="st ${k}">${t}</span>`;
const inp = (v, ph = false, extra = '') => `<div class="inp ${ph ? 'ph' : ''} ${extra}">${v}</div>`;
const sel = (v, w = '') => `<div class="inp sel" style="${w ? 'width:' + w : ''}">${v}</div>`;
const fld = (label, ctl, help = '', req = false) => `<div class="fld"><b>${label}${req ? '<em>*</em>' : ''}</b>${ctl}${help ? `<small>${help}</small>` : ''}</div>`;
const radio = (opts, on) => `<div class="radio">${opts.map((o) => `<span class="${o === on ? 'on' : ''}">${o}</span>`).join('')}</div>`;
const card = (title, right, inner, style = '') => `<section class="card" style="${style}">${title !== null ? `<div class="ch"><h2>${title}</h2>${right ? `<div style="margin-left:auto;display:flex;gap:8px;align-items:center">${right}</div>` : ''}</div>` : ''}${inner}</section>`;
const table = (cols, rows) => `<table class="tbl"><thead><tr>${cols.map((c) => `<th class="${c.endsWith('>') ? 'r' : ''}">${c.replace(/>$/, '')}</th>`).join('')}</tr></thead><tbody>${rows.map((r) => `<tr>${r.map((c, i) => `<td class="${cols[i].endsWith('>') ? 'r m' : ''}">${c}</td>`).join('')}</tr>`).join('')}</tbody></table>`;
const pager = (txt = '전체 48건') => `<div class="pager"><span>${txt}</span>${sel('20개씩', '96px').replace('class="inp sel"', 'class="inp sel" ')}<b></b>${btn(I('left', 's'), 'g')}${btn('1', 'on')}${btn('2')}${btn('3')}${btn(I('right', 's'), 'g')}</div>`;
const phd = (title, desc = '', act = '', crumb = '') => `${crumb ? `<div class="crumb">${crumb}</div>` : ''}<div class="phd"><div><h1>${title}</h1>${desc ? `<p>${desc}</p>` : ''}</div>${act ? `<div class="act">${act}</div>` : ''}</div>`;
const m = (t) => `<span class="m">${t}</span>`;
const lk = (t) => `<a class="lk" href="#">${t}</a>`;
const av = (t) => `<span class="av" style="width:22px;height:22px;font-size:10px;display:inline-grid;vertical-align:middle;margin-right:6px">${t}</span>`;
const star = (on) => `<span class="star ${on ? 'on' : ''}" style="display:inline-grid">${I('star', 's')}</span>`;
const sidenav = (items, on) => `<nav class="sidenav">${items.map((x) => (x.startsWith('#') ? `<div class="lab">${x.slice(1)}</div>` : `<a href="#" class="${x.split('|')[1] === on ? 'on' : ''}">${I(x.split('|')[0])}${x.split('|')[1]}</a>`)).join('')}</nav>`;
const myNav = (on) => sidenav(['#내 정보', 'user|프로필', 'key|비밀번호', 'users|공간 가입·초대', 'users|내 인맥', 'folder|내 그룹', '#내 문서', 'file|내 위키', 'star|즐겨찾기'], on);
const adminNav = (on) => sidenav(['#관리자', 'columns|첫 화면', '#콘텐츠', 'folder|공간', 'file|위키', 'board|게시판', 'template|키워드', '#회원', 'user|회원', 'users|그룹', '#시스템', 'list|메뉴', 'shield|접근 제어'], on);
const spaceHead = (tab) => `<div class="crumb">${I('folder', 's')}공간 목록 ›</div>
<div style="display:flex;align-items:center;gap:14px;margin-bottom:12px"><div style="width:48px;height:48px;border-radius:10px;background:linear-gradient(135deg,#2b9ad6,#0f6a9c);color:#fff;display:grid;place-items:center;font-size:20px;font-weight:800">기</div>
<div style="flex:1"><div style="display:flex;align-items:center;gap:8px"><h1 style="margin:0;font-size:21px">기본공간</h1>${star(true)}${badge(I('globe', 's') + ' 전체 공개', 'g')}</div><div style="color:var(--mute);margin-top:2px">metanet 위키 기본 공간입니다. 위키의 사용방법과 작성방법, 사이트 운영정책을 설명합니다.</div></div>${btn('새 위키', 'p', 'plus')}</div>
<div class="ul">${[['file', '위키'], ['board', '게시판'], ['info', '공간 정보']].map(([i, t]) => `<a href="#" class="${t === tab ? 'on' : ''}">${I(i, 's')}${t}</a>`).join('')}<div class="sp"></div>${[['users', '가입 관리'], ['settings', '공간 설정']].map(([i, t]) => `<a href="#" class="${t === tab ? 'on' : ''}">${I(i, 's')}${t}</a>`).join('')}</div>`;

// ---------- 화면 ----------
const P = [];
const add = (id, nav, h, body, opt = {}) => P.push({ id, nav, h, body, ...opt });

add('01-login', '', 760, null, { guest: true, raw: `
<div style="min-height:100vh;display:grid;grid-template-columns:1fr 1fr;background:var(--card)">
 <div style="background:linear-gradient(160deg,#157eb7,#0b4f78);color:#fff;padding:56px 64px;display:flex;flex-direction:column">
  <div class="logo" style="color:#fff"><span class="mk" style="background:#fff;color:#157eb7;border-radius:50%">W</span>지방세Wiki</div>
  <div style="margin-top:auto"><div style="font-size:30px;font-weight:800;letter-spacing:-.8px;line-height:1.35">함께 쓰고 나누는<br>사내 위키</div><div style="opacity:.8;margin-top:10px">계정이 없으면 가입 신청 뒤 관리자 승인을 받아 쓸 수 있습니다.</div>
  <div style="display:flex;gap:28px;margin-top:36px;opacity:.9"><div><b style="font-size:22px">290</b><div style="font-size:12px;opacity:.8">위키</div></div><div><b style="font-size:22px">11</b><div style="font-size:12px;opacity:.8">공간</div></div><div><b style="font-size:22px">15</b><div style="font-size:12px;opacity:.8">회원</div></div></div></div>
 </div>
 <div style="display:grid;place-items:center"><div style="width:360px">
  <h1 style="margin:0 0 4px;font-size:24px">로그인</h1><p style="margin:0 0 24px;color:var(--mute)">지방세Wiki 계정으로 로그인하세요.</p>
  ${fld('아이디', inp('admin@taswiki.local'))}${fld('비밀번호', inp('••••••••••' + '<span style="margin-left:auto;color:var(--mute)">' + I('eye', 's') + '</span>'))}
  <div style="height:38px;margin:-6px 0 6px;color:var(--danger);font-size:12.5px;display:flex;align-items:center;gap:6px">${I('info', 's')}아이디 또는 비밀번호가 맞지 않습니다.</div>
  <div style="display:flex;gap:18px;margin-bottom:16px;color:var(--ink2)"><span class="chk">아이디 저장</span><span style="display:flex;align-items:center;gap:8px"><span class="ck" style="width:16px;height:16px;border:1.5px solid var(--bd2);border-radius:4px"></span>자동 로그인</span></div>
  <button class="btn p" style="width:100%;height:40px;justify-content:center;font-size:14.5px">로그인</button>
  <div style="display:flex;justify-content:space-between;margin-top:16px;font-size:13px;color:var(--ink2)"><a href="#">로그인이 안 되나요?</a><a href="#" style="color:var(--brand)">가입 신청 →</a></div>
  <div style="margin-top:28px;padding:10px 12px;border:1px dashed #e2a400;border-radius:6px;color:#8a6a00;font-size:12px;background:#fffbea">개발 환경 전용: 시험 계정 13개 보기 ▾ (누르면 표가 펼쳐짐)</div>
 </div></div>
</div>` });

add('02-dashboard', 'dash', 1000, 'DASH');
add('02-dashboard', 'dash', 1000, 'DASH', { dark: true });
add('03-wikiview', 'wiki', 760, 'VIEW');
add('03-wikiview', 'wiki', 760, 'VIEW', { dark: true });

add('04-wikiedit', 'wiki', 900, `
<div style="position:sticky;top:0;z-index:9;margin:-28px -20px 18px;padding:10px 20px;background:var(--card);border-bottom:1px solid var(--bd);display:flex;align-items:center;gap:10px">
 ${btn(I('left'), 'g sq')}<div><div style="font-weight:700">위키 수정</div><div class="m" style="color:var(--mute);font-size:12px">기본공간 › 개발자 위키</div></div>
 <span class="st ok" style="margin-left:12px;color:var(--mute)">이 브라우저에 임시 저장됨 · 14:52</span><div class="sp"></div>
 ${btn('템플릿', 'g', 'template')}${btn('전체 화면', 'g', 'max')}<div class="vbar"></div>${btn('취소')}${btn('저장 <kbd>Ctrl S</kbd>', 'p', 'check')}
</div>
<div style="display:grid;grid-template-columns:1fr 300px;gap:16px">
 ${fld('제목', inp('00 개발자 위키 안내(먼저 읽기)'), '', true)}${fld('부모 위키', sel('(맨 위)'))}
</div>
${fld('태그', `<div class="inp"><span class="tag">개선보고서 ${I('x', 's')}</span><span class="tag">시험안내 ${I('x', 's')}</span><span style="color:var(--mute)">입력 뒤 Enter (기존 태그를 제안합니다)</span></div>`)}
<section class="card" style="overflow:hidden">
 <div style="display:flex;align-items:center;gap:1px;padding:5px 8px;background:var(--sub);border-bottom:1px solid var(--bd)">
  ${['bold', 'italic', 'strike', 'heading'].map((k) => btn(I(k), 'g sq')).join('')}<div class="vbar" style="margin:0 4px"></div>${['link', 'code', 'codeblock', 'quote'].map((k) => btn(I(k), 'g sq')).join('')}<div class="vbar" style="margin:0 4px"></div>${['list', 'listnum', 'task', 'table'].map((k) => btn(I(k), 'g sq')).join('')}<div class="vbar" style="margin:0 4px"></div>${['info', 'diagram', 'fold', 'hr'].map((k) => btn(I(k), 'g sq')).join('')}${btn('첨부', 'g', 'clip')}
  <div class="sp"></div><div class="seg"><span class="on">분할</span><span>편집</span><span>미리보기</span></div>
 </div>
 <div style="display:grid;grid-template-columns:1fr 1fr;height:420px">
  <div style="border-right:1px solid var(--bd);padding:12px 0;font:13px/1.9 Consolas,monospace;color:var(--ink2)">${['<b style="color:var(--brand-ink)"># 개발자 위키 안내</b>', '', '원본(GLiDER Wiki)에서 지금까지의 리팩토링을', '<b>**로드맵 단계별 보고서**</b>(맨 위)와 그 아래 …', '', '<b style="color:var(--brand-ink)">## 읽는 순서</b>', '1. 단계 보고서(0단계부터)에서 그 단계의 배경…', '2. 위키 트리에서 단계 아래 하위 글을 펼쳐…'].map((t, i) => `<div><span style="display:inline-block;width:36px;text-align:right;color:var(--mute);opacity:.6;margin-right:14px">${i + 1}</span>${t}</div>`).join('')}</div>
  <div class="md" style="padding:16px 22px"><h1 style="font-size:22px">개발자 위키 안내</h1><p>원본(GLiDER Wiki)에서 지금까지의 리팩토링을 <b>로드맵 단계별 보고서</b>(맨 위)와 그 아래 <b>요구사항별 개선 보고서</b>(하위 글)로 남기는 공간입니다.</p><h2>읽는 순서</h2><ol><li>단계 보고서(0단계부터)에서 그 단계의 배경을 봅니다.</li></ol></div>
 </div>
 <div style="display:flex;gap:16px;padding:6px 14px;border-top:1px solid var(--bd);background:var(--sub);color:var(--mute);font-size:12px"><span>마크다운</span><span>줄 6 · 칸 1</span><span>글자 3,412</span><div class="sp"></div><span>이미지는 끌어 놓거나 붙여 넣기</span></div>
</section>
<div style="margin-top:16px">${fld('수정 사유', inp('무엇을 고쳤는지 적어 두면 리비전 기록에 남습니다', true))}</div>`);

add('05-revisions', 'wiki', 900, `${phd('리비전 기록', '00 개발자 위키 안내(먼저 읽기)', btn('위키로 돌아가기', '', 'left'), `기본공간 ${I('chev', 's')} 개발자 위키 ${I('chev', 's')} 00 개발자 위키 안내`)}
<div style="display:grid;grid-template-columns:500px 1fr;gap:16px;align-items:start">
${card('리비전 목록', `<span class="m" style="color:var(--mute);font-size:12px">두 개를 골라 비교</span>`, table(['', '리비전', '수정한 사람', '날짜', ''], [
  ['<span class="ck on"></span>', '<b>r3</b> ' + badge('현재', 'b'), av('A') + 'ADMIN', m('12-10 14:38'), ''],
  ['<span class="ck on"></span>', '<b>r2</b><div class="m" style="color:var(--mute)">보고서 목록 추가</div>', av('A') + 'ADMIN', m('12-10 11:02'), btn('되돌리기', 'sm')],
  ['<span class="ck"></span>', '<b>r1</b><div class="m" style="color:var(--mute)">처음 작성</div>', av('A') + 'ADMIN', m('12-09 17:20'), btn('되돌리기', 'sm')]]))}
${card('리비전 비교 · r2 → r3', `${st('+4줄', 'ok')}${st('-1줄', 'no')}<div class="seg"><span class="on">줄 단위</span><span>나란히</span></div>`, `<div class="diff" style="padding:8px 0">
<div>  # 개발자 위키 안내</div><div> </div><div class="d">- 원본에서 지금까지의 리팩토링을 단계별로 남기는 공간입니다.</div><div class="a">+ 원본(GLiDER Wiki)에서 지금까지의 리팩토링을 **로드맵 단계별 보고서**(맨 위)와</div><div class="a">+ 그 아래 **요구사항(R-NNN)별 개선 보고서**(하위 글)로 남기는 공간입니다.</div><div> </div><div>  ## 읽는 순서</div><div>  1. 단계 보고서(0단계부터)에서 …</div><div class="a">+ ## 보고서 목록</div><div class="a">+ - [0단계] 기준선</div></div>`)}
</div>`);

add('06-spaces', 'spaces', 820, `${phd('공간 목록', '볼 수 있는 공간 11개', btn('공간 만들기', 'p', 'plus'))}
<div class="ul"><a class="on" href="#">전체 공간 <span class="n">11</span></a><a href="#">가입한 공간 <span class="n">4</span></a><a href="#">개설한 공간 <span class="n">9</span></a></div>
${card(null, '', `<div class="filter">${inp(I('search', 's') + '공간 이름으로 찾기', true).replace('class="inp', 'style="width:300px" class="inp')}<div class="sp"></div><span style="color:var(--mute);font-size:12.5px">정렬</span>${sel('만든 날 최신순', '150px')}</div>` +
 table(['공간', '공개 범위', '관리자', '위키>', '만든 날>', ''], [
  ['<span class="av" style="border-radius:6px;width:24px;height:24px;display:inline-grid;vertical-align:middle;margin-right:8px">r</span>' + lk('r039 비공개'), badge('구성원 공개', 'b'), 'ADMIN', '1', '2026-12-14', star()],
  ['<span class="av" style="border-radius:6px;width:24px;height:24px;display:inline-grid;vertical-align:middle;margin-right:8px">시</span>' + lk('[시험] 권한 5 전체 보기·개발팀 수정'), badge('전체 공개', 'g'), 'ADMIN', '20', '2026-12-10', star()],
  ['<span class="av" style="border-radius:6px;width:24px;height:24px;display:inline-grid;vertical-align:middle;margin-right:8px">시</span>' + lk('[시험] 권한 4 지정 구성원'), badge('구성원 공개', 'b'), 'ADMIN', '20', '2026-12-10', star(true)],
  ['<span class="av" style="border-radius:6px;width:24px;height:24px;display:inline-grid;vertical-align:middle;margin-right:8px">시</span>' + lk('[시험] 권한 3 운영팀'), badge('그룹 공개'), 'ADMIN', '20', '2026-12-10', star()],
  ['<span class="av" style="border-radius:6px;width:24px;height:24px;display:inline-grid;vertical-align:middle;margin-right:8px">시</span>' + lk('[시험] 권한 2 개발팀'), badge('그룹 공개'), '개발팀장', '20', '2026-12-10', star()],
  ['<span class="av" style="border-radius:6px;width:24px;height:24px;display:inline-grid;vertical-align:middle;margin-right:8px">경</span>' + lk('경영 지원 (관리자 전용)'), badge('구성원 공개', 'b'), 'ADMIN', '20', '2026-12-10', star()],
  ['<span class="av" style="border-radius:6px;width:24px;height:24px;display:inline-grid;vertical-align:middle;margin-right:8px">개</span>' + lk('개발자 위키'), badge('전체 공개', 'g'), 'ADMIN', '91', '2026-12-10', star(true)]]) + pager('전체 11건'))}`);

add('07-spacemain', 'spaces', 760, `${spaceHead('위키')}
${card('위키 트리', `<span class="m" style="color:var(--mute);font-size:12.5px">글타래 10개 · 문서 48개</span>${btn('모두 펼치기', 'g sm')}`, table(['제목', '작성자', '수정일>', '조회>'], [
  [I('chev', 's') + ' ' + I('file', 's') + ' ' + lk('사용 안내'), 'ADMIN', '2026-12-10', '132'],
  ['<span style="padding-left:26px"></span>' + I('file', 's') + ' 위키 작성 방법', 'ADMIN', '2026-12-09', '88'],
  ['<span style="padding-left:26px"></span>' + I('file', 's') + ' 마크다운 문법 모음', '튼튼이', '2026-12-08', '61'],
  [I('chev', 's') + ' ' + I('file', 's') + ' ' + lk('사이트 운영 정책'), 'ADMIN', '2026-12-02', '45'],
  [I('chev', 's') + ' ' + I('file', 's') + ' ' + lk('자주 묻는 질문'), 'tester1', '2026-11-28', '39']]) + pager('글타래 10개'))}`);

const spaceForm = (title, isNew) => `${isNew ? phd('공간 만들기', '공간을 만들면 만든 사람이 관리자가 됩니다.') : spaceHead('공간 설정')}
<div class="fsec"><div><h3>기본 정보</h3><p>공간 목록과 대시보드에 보이는 이름과 설명입니다.</p></div><div>${fld('공간 이름', inp(isNew ? '' : '기본공간', isNew), '', true)}${fld('설명', inp(isNew ? '' : 'metanet 위키 기본 공간입니다. 위키의 사용방법과 작성방법, 사이트 운영정책을 설명합니다.', false, 'ta'))}<span class="chk">대시보드에 이 공간의 업데이트 정보를 전체 사용자에게 보여 줌</span></div></div>
<div class="fsec"><div><h3>위키를 볼 수 있는 사람</h3><p>그룹·구성원을 고르면 그 사람만 이 공간의 위키·게시판을 봅니다.</p></div><div>${radio(['전체 사용자', '그룹 지정', '구성원 지정'], '전체 사용자')}</div></div>
<div class="fsec"><div><h3>위키를 만들고 고칠 수 있는 사람</h3><p>볼 수 있는 사람 가운데에서 고릅니다.</p></div><div>${radio(['전체 사용자', '그룹 지정', '구성원 지정'], '그룹 지정')}<div style="margin-top:10px">${inp('<span class="tag">개발팀 ' + I('x', 's') + '</span><span class="tag">운영팀 ' + I('x', 's') + '</span><span style="color:var(--mute)">그룹 이름 입력</span>')}</div></div></div>
${isNew ? '' : `<div class="fsec"><div><h3>로고</h3><p>png·jpg·gif, 2MB까지</p></div><div style="display:flex;align-items:center;gap:14px"><div style="width:56px;height:56px;border-radius:10px;background:linear-gradient(135deg,#2b9ad6,#0f6a9c);color:#fff;display:grid;place-items:center;font-size:22px;font-weight:800">기</div>${btn('그림 바꾸기', '', 'download')}${btn('지우기', 'g')}</div></div>`}
<div class="savebar">${isNew ? '' : '<span>바뀐 항목 2개</span>'}<div class="sp"></div>${btn('취소')}${btn(isNew ? '만들기' : '저장', 'p', 'check')}</div>`;
add('08-spacesettings', 'spaces', 1000, spaceForm('', false));
add('08-spacesettings', 'spaces', 1000, spaceForm('', false), { dark: true });
add('09-spacenew', 'space', 820, spaceForm('', true));

add('10-spacemembers', 'spaces', 760, `${spaceHead('가입 관리')}
<div class="callout">${I('info')}<div><b>전체 공개 공간입니다.</b> 누구나 볼 수 있어 가입 신청·초대가 필요 없습니다.</div></div>
<div class="grid" style="grid-template-columns:1fr 1fr">
${card('가입 신청', badge('대기 1'), table(['회원', '신청한 날', ''], [[av('개') + '개발자', m('2026-12-20'), btn('승인', 'sm p') + ' ' + btn('거절', 'sm dg')]]))}
${card('초대', '', `<div class="filter">${inp(I('search', 's') + '초대할 회원 (닉네임·이름)', true).replace('class="inp', 'style="flex:1" class="inp')}${btn('초대', 'p')}</div>` + table(['보낸 초대', '보낸 날', '상태'], [[av('튼') + '튼튼이', m('2026-11-23 19:46'), st('수락', 'ok')], [av('t') + 'tester1', m('2026-12-01 10:12'), st('대기', 'wait')]]))}
</div>`);

add('11-board', 'spaces', 760, `${spaceHead('게시판')}
${card(null, '', `<div class="filter"><b>게시글</b><span class="m" style="color:var(--mute)">5건</span><div class="sp"></div>${btn('글쓰기', 'p', 'edit')}</div>` + table(['제목', '작성자', '쓴 날>', '조회>'], [
  [lk('r039 공지') + ' ' + `<span class="m" style="color:var(--mute)">${I('msg', 's')} 2</span>`, av('A') + 'ADMIN', '2026-12-14', '0'],
  [lk('r039 공지'), av('A') + 'ADMIN', '2026-12-14', '1'],
  [lk('자료 올렸습니다') + ' ' + `<span class="m" style="color:var(--mute)">${I('clip', 's')}</span>`, av('튼') + '튼튼이', '2026-12-10', '0'],
  [lk('문의드립니다'), av('t') + 'tester1', '2026-12-10', '0'],
  [lk('이번 주 일정 공유드립니다'), av('튼') + '튼튼이', '2026-12-10', '0']]) + pager('전체 5건'))}`);

add('12-myprofile', 'my', 900, `<div class="withside">${myNav('프로필')}<div>${phd('프로필', '다른 회원에게 보이는 내 정보입니다.')}
<div class="fsec"><div><h3>사진</h3><p>png·jpg·gif, 2MB까지</p></div><div style="display:flex;align-items:center;gap:14px"><span class="av" style="width:64px;height:64px;font-size:24px">A</span>${btn('사진 올리기', '', 'download')}${btn('지우기', 'g')}</div></div>
<div class="fsec"><div><h3>회원 정보</h3><p>아이디는 바꿀 수 없습니다.</p></div><div>${fld('아이디', inp('admin@taswiki.local', true))}<div style="display:grid;grid-template-columns:1fr 1fr;gap:16px">${fld('이름', inp('어드민'), '', true)}${fld('닉네임', inp('ADMIN'), '', true)}</div>${fld('사이트', inp('http://localhost'))}</div></div>
<div class="savebar"><div class="sp"></div>${btn('저장', 'p', 'check')}</div>
${card('회원 탈퇴', '', `<div style="display:flex;align-items:center;gap:16px;padding:14px 16px"><div style="flex:1;color:var(--ink2)">탈퇴하면 이 닉네임으로 다시 로그인할 수 없습니다. 쓴 위키는 남습니다.</div>${btn('회원 탈퇴', 'dg')}</div>`).replace('class="card"', 'class="card danger"')}
</div></div>`);

add('13-mywikis', 'wiki', 820, `<div class="withside">${myNav('내 위키')}<div>${phd('내 위키 목록', '내가 쓰거나 고친 위키 148건')}
${card(null, '', `<div class="filter">${inp(I('search', 's') + '제목으로 찾기', true).replace('class="inp', 'style="width:260px" class="inp')}<div class="sp"></div><div class="seg"><span class="on">공간별</span><span>최신순</span></div></div>` +
 [['r039 비공개', [['r039 비밀 위키', 'r1', '0', '12-14 10:40']]], ['[시험] 권한 1 전체 공개', [['00 시험 계정과 권한 안내(먼저 읽기)', 'r1', '0', '12-10 10:41']]], ['개발자 위키', [['[개선 보고서] R-083 그룹 관리자의 그룹 회원 관리', 'r1', '0', '12-10 14:37'], ['[개선 보고서] R-082 템플릿 수정 기능', 'r1', '0', '12-10 14:37'], ['[개선 보고서] R-081 공간 위키 목록의 하위 문서 접기', 'r1', '0', '12-10 14:37']]]]
  .map(([s, rows]) => `<div style="padding:8px 16px;background:var(--sub);border-bottom:1px solid var(--bd);font-weight:700;font-size:12.5px;display:flex;gap:8px;align-items:center">${I('folder', 's')}${s}<span class="m" style="color:var(--mute);font-weight:500">${rows.length}</span></div>` + rows.map((r) => `<div class="row">${I('file', 's')}<span class="t">${r[0]}</span><span class="m">${r[1]} · 조회 ${r[2]} · ${r[3]}</span></div>`).join('')).join('') + pager('전체 148건'))}
</div></div>`);

add('14-search', '', 760, `${phd('위키 검색', '')}
<div style="display:flex;gap:8px;margin:-4px 0 16px">${inp(I('search') + '<b>r034</b>').replace('class="inp', 'style="flex:1;height:40px;font-size:15px" class="inp')}<button class="btn p" style="height:40px">검색</button></div>
<div class="ul"><a class="on" href="#">위키 <span class="n">6</span></a><a href="#">태그 <span class="n">2</span></a></div>
${card(null, '', `<div style="padding:8px 16px;background:var(--sub);border-bottom:1px solid var(--bd);font-weight:700;font-size:12.5px">${I('folder', 's')} 기본공간</div>` + [['<mark>r034</mark> 본문 문서', '이 본문에 회의록이 있다. <mark>r034</mark> 검색 시험용 문서입니다…', '조회 1 · 12-14 11:14'], ['<mark>r034</mark> 회의록 100%', '본문에는 검색어가 없다 …', '조회 0 · 12-14 11:14'], ['<mark>r034</mark> 본문 문서', '이 본문에 회의록이 있다 …', '조회 0 · 12-14 11:13']].map((r) => `<div class="row" style="display:block"><div style="display:flex;gap:8px"><a class="lk" style="color:var(--brand);font-weight:600">${r[0]}</a><span class="sp"></span><span class="m">튼튼이 · ${r[2]}</span></div><div style="color:var(--ink2);font-size:13px;margin-top:2px">${r[1]}</div></div>`).join('') + pager('검색 결과 6건'))}`);

add('15-tags', 'wiki', 700, `${phd('키워드 목록', '태그 911개 · 많이 쓴 순', `<div class="seg"><span class="on">많이 쓴 순</span><span>가나다순</span></div>`)}
${inp(I('search', 's') + '키워드 찾기', true).replace('class="inp', 'style="width:300px;margin-bottom:16px" class="inp')}
<div>${[['권한시험', 100], ['개선보고서', 76], ['가이드', 30], ['절차', 30], ['회의', 30], ['보고서', 29], ['운영', 24], ['보안', 21], ['개발팀', 20], ['경영지원', 20], ['관리자전용', 20], ['사용안내', 20], ['운영팀', 20], ['지정구성원', 20], ['표준', 20], ['전체공개', 19], ['화면', 16], ['단계보고서', 15], ['편집기', 14], ['작업체계', 11], ['3단계', 10], ['SQL', 10], ['DB', 8], ['계정', 8], ['권한', 8], ['정리', 8], ['Flyway', 7], ['0단계', 6], ['시험데이터', 6], ['Docker', 5], ['mermaid', 4], ['React', 4], ['다크모드', 4], ['마크다운', 4], ['Spring', 3], ['CSRF', 1]].map(([t, n]) => `<span class="chip" style="${n > 25 ? 'font-weight:700;color:var(--ink)' : ''}">#${t}<b>${n}</b></span>`).join('')}</div>`);

add('16-templates', 'wiki', 640, `${phd('템플릿 목록', '위키를 쓸 때 편집 화면의 "템플릿" 메뉴에서 골라 본문에 넣습니다.', btn('새 템플릿', 'p', 'plus'))}
${card(null, '', table(['이름', '작성자', '작성일', ''], [[I('template', 's') + ' ' + lk('개선 보고서'), av('A') + 'ADMIN', m('2026-12-10 10:41'), `<div style="display:flex;gap:6px;justify-content:flex-end">${btn('수정', 'sm', 'edit')}${btn(I('trash', 's'), 'sm dg')}</div>`], [I('template', 's') + ' ' + lk('회의록'), av('튼') + '튼튼이', m('2026-12-08 09:12'), `<div style="display:flex;gap:6px;justify-content:flex-end">${btn('수정', 'sm', 'edit')}${btn(I('trash', 's'), 'sm dg')}</div>`]]))}`);

add('17-admin', 'admin', 860, `<div class="withside">${adminNav('첫 화면')}<div>${phd('관리자', '사이트 전체 현황')}
<div class="stats"><div><small>방문(전체/오늘)</small><b>913</b> <span style="color:var(--mute)">/ 36</span></div><div><small>회원</small><b>15</b></div><div><small>그룹</small><b>4</b></div><div><small>공간</small><b>11</b></div><div><small>위키</small><b>290</b></div><div><small>태그</small><b>911</b></div></div>
${card('최근 30일 개설된 공간', `<a class="more" href="#">공간 관리 ${I('right', 's')}</a>`, table(['번호', '공간', '관리자', '개설일>'], [['61', lk('r039 비공개'), 'ADMIN', '2026-12-14'], ['60', lk('[시험] 권한 5 전체 보기·개발팀 수정'), 'ADMIN', '2026-12-10'], ['59', lk('[시험] 권한 4 지정 구성원'), 'ADMIN', '2026-12-10'], ['58', lk('[시험] 권한 3 운영팀'), 'ADMIN', '2026-12-10'], ['57', lk('[시험] 권한 2 개발팀'), '개발팀장', '2026-12-10']]))}
</div></div>`);
add('17-admin', 'admin', 860, P[P.length - 1].body, { dark: true });

add('18-adminusers', 'admin', 900, `<div class="withside">${adminNav('회원')}<div>${phd('회원', '회원 15명 · 승인 대기 2명')}
${card(null, '', `<div class="filter">${inp(I('search', 's') + '아이디·닉네임·이름', true).replace('class="inp', 'style="width:240px" class="inp')}${sel('등급: 전체', '130px')}${sel('그룹: 전체', '130px')}${sel('상태: 탈퇴 제외', '150px')}<div class="sp"></div><span class="m" style="color:var(--mute)">2명 선택</span>${btn('승인', 'sm p')}</div>` +
 table(['<span class="ck"></span>', '아이디', '닉네임 / 이름', '등급', '가입일', '포인트>', '상태', ''], [
  ['<span class="ck on"></span>', lk('r026@taswiki.test'), 'r026user <span class="m" style="color:var(--mute)">R026</span>', '일반사용자', m('2026-12-14'), '0', st('승인 대기', 'wait'), btn(I('dots'), 'g sq')],
  ['<span class="ck on"></span>', lk('t10.pending@taswiki.local'), '승인대기 <span class="m" style="color:var(--mute)">승인대기</span>', '일반사용자', m('2026-12-09'), '0', st('승인 대기', 'wait'), btn(I('dots'), 'g sq')],
  ['<span class="ck"></span>', lk('t09.reset@taswiki.local'), '초기화대상', '일반사용자', m('2026-12-09'), '0', st('비밀번호 변경 필요', 'b'), btn(I('dots'), 'g sq')],
  ['<span class="ck"></span>', lk('t08.staff@taswiki.local'), '일반사원', '일반사용자', m('2026-12-09'), '100', st('정상', 'ok'), btn(I('dots'), 'g sq')],
  ['<span class="ck"></span>', lk('t03.opslead@taswiki.local'), '운영팀장', '그룹관리자', m('2026-12-09'), '210', st('정상', 'ok'), btn(I('dots'), 'g sq')],
  ['<span class="ck"></span>', lk('t02.devlead@taswiki.local'), '개발팀장', '그룹관리자', m('2026-12-09'), '540', st('정상', 'ok'), btn(I('dots'), 'g sq')],
  ['<span class="ck"></span>', lk('old.user@taswiki.local'), '옛회원', '일반사용자', m('2026-11-20'), '30', st('탈퇴', 'no'), btn(I('dots'), 'g sq')]]) + pager('전체 15명'))}
</div></div>`);
add('18-adminusers', 'admin', 900, P[P.length - 1].body, { dark: true });

add('19-adminmenus', 'admin', 900, `<div class="withside">${adminNav('메뉴')}<div>${phd('헤더 메뉴', '모든 화면의 머리 메뉴입니다. 하위 메뉴가 있는 메뉴는 펼침 메뉴가 됩니다. 로고·검색·관리자 링크는 고정입니다.', btn('맨 위 메뉴 만들기', 'p', 'plus'))}
${card(null, '', table(['메뉴', '주소', '순서>', '보이는 등급', ''], [
  ['<b>공간생성하기</b> ' + badge('숨김'), m('/app/spaces/new'), '1', '그룹관리자', btn(I('dots'), 'g sq')],
  ['<b>대시보드</b>', m('/app/dashboard'), '1', '일반사용자', btn(I('dots'), 'g sq')],
  [I('chev', 's') + ' <b>공간정보</b>', m('없음'), '2', '모두', btn('하위 메뉴', 'sm', 'plus') + ' ' + btn(I('dots'), 'g sq')],
  ['<span style="padding-left:22px;color:var(--mute)">└</span> 전체공간보기', m('/app/spaces'), '1', '모두', btn(I('dots'), 'g sq')],
  ['<span style="padding-left:22px;color:var(--mute)">└</span> 내가개설한공간 ' + badge('숨김'), m('/app/spaces?scope=owned'), '2', '그룹관리자', btn(I('dots'), 'g sq')],
  ['<span style="padding-left:22px;color:var(--mute)">└</span> 키워드 목록조회', m('/app/tags'), '3', '모두', btn(I('dots'), 'g sq')],
  [I('chev', 's') + ' <b>위키관리</b>', m('없음'), '3', '모두', btn('하위 메뉴', 'sm', 'plus') + ' ' + btn(I('dots'), 'g sq')],
  ['<span style="padding-left:22px;color:var(--mute)">└</span> 내 위키목록', m('/app/my/wikis'), '1', '일반사용자', btn(I('dots'), 'g sq')],
  ['<span style="padding-left:22px;color:var(--mute)">└</span> 템플릿 목록조회', m('/app/templates'), '4', '일반사용자', btn(I('dots'), 'g sq')],
  [I('chev', 's') + ' <b>내 정보</b>', m('없음'), '4', '모두', btn('하위 메뉴', 'sm', 'plus') + ' ' + btn(I('dots'), 'g sq')]]))}
<div class="menu" style="position:absolute;top:410px;right:max(20px,calc((100vw - 1160px)/2 + 20px));width:170px"><a class="it hv">${I('edit')}고치기</a><a class="it">${I('eye')}숨기기</a><div class="sep"></div><a class="it dg">${I('trash')}지우기</a></div>
</div></div>`);

add('20-notfound', '', 560, `<div style="display:grid;place-items:center;text-align:center;padding:80px 0"><div style="color:var(--mute)">${I('search', 'xl')}</div><div style="font-size:56px;font-weight:800;color:var(--bd2);letter-spacing:-2px;margin-top:8px">404</div><h1 style="margin:4px 0 6px;font-size:22px">화면을 찾을 수 없습니다</h1><p style="color:var(--mute);margin:0 0 20px">주소를 확인하세요. 옛 주소는 새 주소로 바꿔 연결합니다.</p><div style="display:flex;gap:8px;justify-content:center">${btn('이전 화면', '', 'left')}${btn('대시보드로 가기', 'p')}</div></div>`);

// ---------- 대시보드·위키 보기 본문은 기존 시안 재사용 ----------
const reuse = (f) => rd(f).replace(/<span class="note"[^>]*><\/span>\r?\n?/g, '').replace(/<div class="menu" style="top:56px[\s\S]*?<\/div>\r?\n(?=<main)/, '').replace('{HEADER}', '');

fs.mkdirSync(path.join(d, 'out'), { recursive: true });
const list = [];
for (const p of P) {
  let body;
  if (p.raw) body = p.raw;
  else {
    const inner = p.body === 'DASH' ? reuse('dashboard.html') : p.body === 'VIEW' ? reuse('wikiview.html') : `<main class="main">${p.body}</main>`;
    body = rd('header-d.html') + inner;
  }
  if (p.dark) body = body.replace('{i:moon}', '{i:sun}');
  body = body.replace(/\{nav:(\w+)\}/g, (_, n) => (n === p.nav ? 'on' : ''));
  body = body.replace(/\{i:([\w ]+)\}/g, (_, s) => {
    const [k, ...cls] = s.split(' ');
    if (!icons[k]) throw new Error('아이콘 없음: ' + k);
    return `<svg class="${['i', ...cls].join(' ')}"><use href="#i-${k}"/></svg>`;
  });
  const name = `d-${p.id}${p.dark ? '-dark' : ''}`;
  fs.writeFileSync(path.join(d, 'out', name + '.html'), `<!DOCTYPE html><html lang="ko"><head><meta charset="utf-8"><style>${css}</style></head><body class="vd ${p.dark ? 'dark' : ''}">${sprite}${body}</body></html>`);
  list.push([name, p.h]);
}
fs.writeFileSync(path.join(d, 'out', 'd-list.json'), JSON.stringify(list));
console.log(list.length + '장');
