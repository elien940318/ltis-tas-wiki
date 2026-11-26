// 다양한 경우의 시험 위키·게시글 (R-053, 2026-11-27). make.js가 [시험] 공간에 나눠 넣는다.
// 위키 하나 = { title, tags, files: [{ name, type, data }], markdown: (up) => 문자열 }. up[i]는 files[i]를 올린 결과({ url, name, image }).
// 앱의 경계: 본문 200,000자, 제목 200자, 태그 30자·20개, 첨부 10MB·한 번에 50개·허용 확장자(csv·svg 불가), 게시글 본문 20,000자, 댓글 1,000자.
const F = require('./files.js');
const fence = (lang, body) => '```' + lang + '\n' + body.trim() + '\n```';
const MAX = 200000;

const MERMAID = {
  flowchart: `flowchart TD
  subgraph 접수
    A([요청 접수]) --> B{긴급?}
  end
  B -- 예 --> C[당일 처리]
  B -- 아니오 --> D[주간 계획]
  C --> E[(DB 기록)]
  D --> E
  E --> F>완료 알림]
  classDef hot fill:#fdd,stroke:#c33
  class C hot`,
  sequence: `sequenceDiagram
  autonumber
  actor 사용자
  participant 화면
  participant API
  participant DB
  사용자->>화면: 위키 저장
  화면->>API: PUT /api/wikis/1
  activate API
  API->>DB: UPDATE we_wiki
  DB-->>API: 1행
  alt 리비전 충돌
    API-->>화면: 409
  else 성공
    API-->>화면: 200
  end
  deactivate API
  Note over 화면,API: CSRF 헤더 포함`,
  state: `stateDiagram-v2
  [*] --> 작성중
  작성중 --> 검토중: 제출
  검토중 --> 작성중: 반려
  검토중 --> 게시됨: 승인
  게시됨 --> 보관됨: 1년 경과
  보관됨 --> [*]`,
  class: `classDiagram
  class Wiki {
    +Long idx
    +String title
    +int revision
    +save()
  }
  class Space {
    +Long idx
    +String name
  }
  class Comment
  Space "1" --> "*" Wiki : 포함
  Wiki "1" --> "*" Comment : 댓글
  Wiki <|-- MarkdownWiki`,
  er: `erDiagram
  WE_SPACE ||--o{ WE_WIKI : contains
  WE_WIKI ||--o{ WE_WIKI_COMMENT : has
  WE_USER ||--o{ WE_WIKI : writes
  WE_WIKI {
    int WE_WIKI_IDX PK
    varchar WE_WIKI_TITLE
    int WE_SPACE_IDX FK
  }`,
  // 요구사항·요소 이름은 영문 식별자만 된다(한글 이름은 Lexical error). 설명 글은 따옴표 안에 한글
  requirement: `requirementDiagram
  requirement login_req {
    id: R1
    text: "아이디와 비밀번호로 로그인한다"
    risk: high
    verifymethod: test
  }
  element login_screen {
    type: "화면"
  }
  login_screen - satisfies -> login_req`,
  gantt: `gantt
  title 리팩토링 일정
  dateFormat YYYY-MM-DD
  section 기반
  Maven 도입 :done, a1, 2026-11-22, 1d
  Spring Boot :done, a2, after a1, 2d
  section 화면
  React 전환 :active, b1, 2026-11-24, 3d
  JSP 제거 : b2, after b1, 2d`,
  pie: `pie showData
  title 문서 형식
  "마크다운" : 680
  "옛 형식" : 20`,
  xychart: `xychart-beta
  title "월별 문서 수"
  x-axis ["1월", "2월", "3월", "4월", "5월", "6월"]
  y-axis "문서" 0 --> 300
  bar [40, 80, 120, 160, 220, 280]
  line [30, 70, 110, 170, 210, 290]`,
  quadrant: `quadrantChart
  title 작업 우선순위
  x-axis 쉬움 --> 어려움
  y-axis 덜 중요 --> 중요
  quadrant-1 계획
  quadrant-2 바로 하기
  quadrant-3 미루기
  quadrant-4 맡기기
  보안 패치: [0.3, 0.9]
  문서 정리: [0.2, 0.3]
  Boot 3 전환: [0.9, 0.7]`,
  journey: `journey
  title 신입의 첫날
  section 오전
    계정 받기: 5: 신입, 관리자
    위키 둘러보기: 4: 신입
  section 오후
    첫 문서 쓰기: 3: 신입
    리뷰 받기: 4: 신입, 선배`,
  git: `gitGraph
  commit id: "기준선"
  branch feature
  checkout feature
  commit id: "React 화면"
  commit id: "테스트"
  checkout main
  merge feature
  commit id: "릴리스"`,
  mindmap: `mindmap
  root((TAS Wiki))
    화면
      React
      Mantine
    서버
      Spring Boot
      MyBatis
    운영
      Docker
      Flyway`,
  timeline: `timeline
  title 단계별 진행
  2026-11-22 : Maven 도입 : 패키지 이름 변경
  2026-11-24 : Spring Boot : React 기반
  2026-11-26 : JSP 제거 : 운영 이미지`,
  // 산키의 CSV 이름은 한글을 받지 않는다(Parse error). 영문 이름으로 쓴다
  sankey: `sankey-beta

Request,Dev,40
Request,Ops,25
Dev,Done,35
Dev,Hold,5
Ops,Done,25`,
  block: `block-beta
  columns 3
  화면 API DB
  space:3
  화면 --> API
  API --> DB`,
  kanban: `kanban
  할일
    a1[문서 정리]
  진행
    a2[운영 이미지]
  완료
    a3[JSP 제거]`,
};

const longDoc = () => {
  const parts = ['# 아주 긴 문서', '', '본문 최대 길이(200,000자) 가까이 채운 문서다. 목차 제목이 많고 문단이 길다.', ''];
  let i = 1, s = parts.join('\n');
  while (true) {
    const sec = `\n## ${i}. 반복 절 ${i}\n\n` + `이 절은 긴 문서 시험용이다. 위키는 원문을 그대로 저장하고 읽을 때마다 다시 그린다. `.repeat(12) + `\n\n- 항목 ${i}-1\n- 항목 ${i}-2\n\n| 열1 | 열2 |\n|---|---|\n| ${i} | 값 |\n`;
    if (s.length + sec.length > MAX - 2000) break;
    s += sec; i++;
  }
  return s + '\n\n> 끝.\n';
};

const wikiCases = [
  { title: 'Mermaid 1: 흐름·순서·상태', tags: ['mermaid', '다이어그램'], markdown: () => ['# 흐름·순서·상태', '## 순서도(flowchart)', fence('mermaid', MERMAID.flowchart), '## 시퀀스(sequenceDiagram)', fence('mermaid', MERMAID.sequence), '## 상태(stateDiagram-v2)', fence('mermaid', MERMAID.state)].join('\n\n') },
  { title: 'Mermaid 2: 구조(클래스·ER·요구사항)', tags: ['mermaid', '설계'], markdown: () => ['# 구조 다이어그램', '## 클래스', fence('mermaid', MERMAID.class), '## ER', fence('mermaid', MERMAID.er), '## 요구사항', fence('mermaid', MERMAID.requirement)].join('\n\n') },
  { title: 'Mermaid 3: 일정·통계(간트·파이·XY·사분면)', tags: ['mermaid', '일정'], markdown: () => ['# 일정·통계', '## 간트', fence('mermaid', MERMAID.gantt), '## 파이', fence('mermaid', MERMAID.pie), '## XY 차트', fence('mermaid', MERMAID.xychart), '## 사분면', fence('mermaid', MERMAID.quadrant)].join('\n\n') },
  { title: 'Mermaid 4: 여정·Git·마인드맵·타임라인', tags: ['mermaid'], markdown: () => ['# 기타 다이어그램', '## 사용자 여정', fence('mermaid', MERMAID.journey), '## Git 그래프', fence('mermaid', MERMAID.git), '## 마인드맵', fence('mermaid', MERMAID.mindmap), '## 타임라인', fence('mermaid', MERMAID.timeline)].join('\n\n') },
  { title: 'Mermaid 5: 실험 기능(산키·블록·칸반)', tags: ['mermaid', '실험'], markdown: () => ['# 실험 기능 다이어그램', '버전에 따라 그려지지 않을 수 있다(그때는 원문과 오류 안내).', '## 산키', fence('mermaid', MERMAID.sankey), '## 블록', fence('mermaid', MERMAID.block), '## 칸반', fence('mermaid', MERMAID.kanban)].join('\n\n') },
  { title: 'Mermaid 6: 틀린 문법이 섞인 문서', tags: ['mermaid', '오류'], markdown: () => ['# 틀린 다이어그램', '정상 블록과 틀린 블록이 섞여 있다. 틀린 블록은 원문과 오류 안내가 남아야 한다.', fence('mermaid', 'graph LR\n  A --> B'), fence('mermaid', 'flowchart TD\n  A -->> -> B ]]['), fence('mermaid', 'sequenceDiagram\n  가->>나: 안녕'), fence('mermaid', '없는다이어그램\n  x')].join('\n\n') },
  { title: 'Mermaid 7: 다이어그램 30개(성능)', tags: ['mermaid', '성능'], markdown: () => '# 다이어그램 30개\n\n' + Array.from({ length: 30 }, (_, i) => `## ${i + 1}\n\n` + fence('mermaid', Object.values(MERMAID)[i % 14])).join('\n\n') },
  { title: '아주 긴 문서(본문 최대 길이 가까이)', tags: ['긴문서', '성능'], markdown: longDoc },
  { title: '긴 표(300행·10열)', tags: ['긴문서', '표'], markdown: () => '# 긴 표\n\n| ' + Array.from({ length: 10 }, (_, i) => `열${i + 1}`).join(' | ') + ' |\n|' + '---|'.repeat(10) + '\n' + Array.from({ length: 300 }, (_, r) => '| ' + Array.from({ length: 10 }, (_, c) => c === 0 ? String(r + 1) : `값 ${r + 1}-${c + 1}`).join(' | ') + ' |').join('\n') },
  { title: '긴 코드 블록(2,000줄)', tags: ['긴문서', '코드'], markdown: () => '# 긴 코드\n\n' + fence('java', Array.from({ length: 2000 }, (_, i) => `    int value${i} = compute(${i}); // ${i}번째 줄`).join('\n')) + '\n\n' + fence('sql', 'SELECT w.WE_WIKI_IDX, w.WE_WIKI_TITLE\n  FROM WE_WIKI w\n WHERE w.WE_USE_YN = \'Y\'\n ORDER BY w.WE_UPD_DATE DESC;') },
  { title: '공백 없는 긴 줄(줄바꿈 처리)', tags: ['긴문서', '레이아웃'], markdown: () => '# 긴 줄\n\n' + '가나다라마바사아자차카타파하'.repeat(700) + '\n\n' + 'https://example.com/' + 'very-long-path-segment-'.repeat(80) + '\n\n`' + 'x'.repeat(3000) + '`' },
  { title: '제목 최대 길이 ' + '가'.repeat(200 - 9 - 1) + '끝', tags: ['경계값'], markdown: () => '# 제목 200자\n\n제목이 200자(최대)인 문서다. 목록·트리·탭에서 말줄임이 되는지 본다.' },
  { title: '태그 20개(최대)와 긴 태그', tags: ['태그1', '태그2', '태그3', '태그4', '태그5', '태그6', '태그7', '태그8', '태그9', '태그10', '태그11', '태그12', '태그13', '태그14', '태그15', 'C++', 'C#', 'Node.js', '태그-하이픈_밑줄', '서른자태그' + '가'.repeat(25)], markdown: () => '# 태그 20개\n\n태그 개수(20)와 길이(30자) 최대값, 특수 문자가 든 태그(C++, C#, Node.js).' },
  { title: '특수문자·이모지 😀🚀 & "따옴표" \'작은\' <b>꺾쇠</b> \\ / | # % ?', tags: ['특수문자', '😀'], markdown: () => ['# 특수문자·이모지', '', '이모지: 😀 😂 🥲 👍🏽 👨‍👩‍👧‍👦 🏳️‍🌈 🇰🇷 ❤️‍🔥', '한자·일본어: 漢字 テスト ひらがな カタカナ', '여러 언어: Привет · مرحبا (RTL) · שלום · नमस्ते · สวัสดี · Ελληνικά', '결합 문자: é (e+́), 한글 자모 분리 한', '보이지 않는 문자: [​] 영폭 공백, [ ] 줄바꿈 없는 공백', '수학·기호: ∑ ∫ √ ≠ ≤ ≥ ∞ ° ± × ÷ → ⇒ ★ ☆ ♠ ♥ ©️ ®️ ™', '전각: ＡＢＣ　１２３　！？', '마크다운 특수문자 이스케이프: \\* \\_ \\` \\# \\[ \\] \\| \\\\', 'HTML 엔티티: &amp; &lt; &gt; &quot; &#39; &#x1F600; &copy;', '', '| 파이프 \\| 가 든 칸 | 백틱 `a|b` | 이모지 🎉 |', '|---|---|---|', '| a \\| b | `x|y` | 🍕 |'].join('\n') },
  { title: 'HTML·스크립트 시도(새니타이저 확인)', tags: ['보안', 'xss'], markdown: () => ['# 위험한 입력', '아래는 글자로 남거나 지워져야 하고 실행되면 안 된다.', '<script>alert("xss1")</script>', '<img src=x onerror="alert(\'xss2\')">', '<a href="javascript:alert(3)">자바스크립트 링크</a>', '[마크다운 자바스크립트 링크](javascript:alert(4))', '<iframe src="https://example.com"></iframe>', '<svg onload="alert(5)"><circle r="10"/></svg>', '<div style="position:fixed;top:0;left:0;width:100%;height:100%;background:red">덮기 시도</div>', '<style>body{display:none}</style>', '![데이터 주소 이미지](data:image/png;base64,iVBORw0KGgo=)', '<details><summary>허용되는 접기</summary>안의 글자</details>', '<!-- 주석 -->', '<form action="https://example.com"><input name="pw"></form>'].join('\n\n') },
  { title: 'GFM 기능 모음(작업 목록·각주·알림·중첩)', tags: ['마크다운', 'gfm'], markdown: () => ['# 제목 1', '## 제목 2', '### 제목 3', '#### 제목 4', '##### 제목 5', '###### 제목 6', '', '**굵게** *기울임* ***둘 다*** ~~취소선~~ `인라인 코드` ``백틱 ` 포함``', '', '- [x] 끝난 일', '- [ ] 남은 일', '  - [ ] 하위 할 일', '', '1. 하나', '   1. 하나-하나', '      - 셋째 단계', '        - 넷째 단계', '          - 다섯째 단계', '2. 둘', '', '각주 사용[^1], 두 번째 각주[^긴각주].', '', '[^1]: 첫 각주.', '[^긴각주]: 이름이 있는 각주.', '', '> [!NOTE]\n> 참고 알림', '', '> [!TIP]\n> 팁 알림', '', '> [!IMPORTANT]\n> 중요 알림', '', '> [!WARNING]\n> 경고 알림', '', '> [!CAUTION]\n> 주의 알림', '', '> 인용\n>> 중첩 인용\n>>> 세 번 중첩', '', '| 왼쪽 | 가운데 | 오른쪽 |\n|:---|:---:|---:|\n| a | b | c |', '', '자동 링크 https://github.com 과 www.example.com', '', '---', '', '<details><summary>접기</summary>\n\n펼친 내용\n\n</details>'].join('\n') },
];

// 첨부·이미지가 있는 경우 (파일은 실행할 때 만든다)
wikiCases.push(
  { title: '이미지 여러 장(크기·형식·투명)', tags: ['이미지', '첨부'], files: [
      { name: '작은그림.png', type: 'image/png', data: () => F.gradient(64, 64) },
      { name: '큰그림-2400x1600.png', type: 'image/png', data: () => F.gradient(2400, 1600) },
      { name: '가로로긴그림.png', type: 'image/png', data: () => F.checker(3000, 200, 25) },
      { name: '세로로긴그림.png', type: 'image/png', data: () => F.checker(200, 2500, 25) },
      { name: '투명.png', type: 'image/png', data: () => F.transparent(400, 400) },
      { name: '한점.gif', type: 'image/gif', data: () => F.gif() },
      { name: '비트맵.bmp', type: 'image/bmp', data: () => F.bmp(320, 200) },
    ], markdown: (u) => ['# 이미지 여러 장', ...u.map((f) => `## ${f.name}\n\n![${f.name}](${f.url})`), '## 표 안의 이미지', `| 그림 | 설명 |\n|---|---|\n| ![작은](${u[0].url}) | 표 칸 안 |`, '## 없는 이미지(깨진 링크)', '![없는 그림](/api/files/r053-없는그림.png)'].join('\n\n') },
  { title: '첨부 파일 모음(문서·압축·HTML)', tags: ['첨부'], files: [
      { name: '보고서 (최종) v2.txt', type: 'text/plain', data: () => Buffer.from('시험 첨부\n한글·특수문자 😀 & <b>\n'.repeat(50), 'utf8') },
      { name: '안내문.pdf', type: 'application/pdf', data: () => F.pdf('TAS Wiki test attachment') },
      { name: '묶음.zip', type: 'application/zip', data: () => F.zip([['안의파일.txt', Buffer.from('zip 안의 글\n')], ['폴더/둘째.txt', Buffer.from('second\n')]]) },
      { name: '열면안되는.html', type: 'text/html', data: () => Buffer.from('<html><body><script>alert("html 첨부")</script>내려받기만 되어야 한다</body></html>') },
      { name: '설정.xml', type: 'application/xml', data: () => Buffer.from('<?xml version="1.0" encoding="UTF-8"?>\n<config><name>시험</name></config>\n') },
      { name: 'script.js', type: 'text/javascript', data: () => Buffer.from('console.log("내려받기만");\n') },
      { name: '아주긴파일이름_' + '가'.repeat(60) + '.txt', type: 'text/plain', data: () => Buffer.from('긴 이름(50자로 잘림)\n') },
    ], markdown: (u) => ['# 첨부 파일 모음', '각 파일은 내려받기로 열려야 한다(HTML·JS는 화면에서 실행되면 안 됨).', ...u.map((f) => `- [${f.name}](${f.url})`)].join('\n') },
  { title: '큰 첨부(약 9MB)', tags: ['첨부', '성능'], files: [{ name: '큰파일-9MB.zip', type: 'application/zip', data: () => F.zip([['data.bin', F.bytes(9 * 1024 * 1024)]]) }], markdown: (u) => `# 큰 첨부\n\n최대(10MB) 가까운 파일: [${u[0].name}](${u[0].url})` },
  { title: '모든 것 섞기(그림·첨부·다이어그램·특수문자)', tags: ['종합', 'mermaid', '첨부'], files: [
      { name: '섞기-그림.png', type: 'image/png', data: () => F.checker(600, 300, 30) },
      { name: '섞기-문서.pdf', type: 'application/pdf', data: () => F.pdf('Mixed case') },
    ], markdown: (u) => ['# 모든 것 섞기 🎯', `![그림](${u[0].url})`, fence('mermaid', MERMAID.sequence), `> [!WARNING]\n> 첨부: [${u[1].name}](${u[1].url}) · 특수문자 <>&"' · 각주[^a]`, '- [ ] 확인하기', '| 항목 | 값 |\n|---|---|\n| 이모지 | 😀 |', fence('json', '{ "키": "값", "숫자": 1 }'), '[^a]: 섞기 각주.'].join('\n\n') },
);

const postCases = [
  { title: '게시글 본문 최대 길이(20,000자)', text: () => ('긴 게시글 본문 시험. '.repeat(2000)).slice(0, 20000) },
  { title: '게시글 특수문자 😀 <script>alert(1)</script> & "따옴표"', text: () => '본문은 글자로만 보여야 한다.\n<script>alert("post")</script>\n<img src=x onerror=alert(1)>\n이모지 👍🏽 · 줄바꿈\n\n\n세 줄 띄움\n\t탭 들여쓰기\n**마크다운은 글자 그대로**' },
  { title: '제목 최대 ' + '나'.repeat(200 - 6), text: () => '제목 200자 게시글.' },
];
const commentCases = ['댓글 최대 길이 ' + '다'.repeat(1000 - 9), '<b>꺾쇠</b> & <script>alert("comment")</script> 😀', '여러\n줄\n댓글'];

module.exports = { wikiCases, postCases, commentCases };
