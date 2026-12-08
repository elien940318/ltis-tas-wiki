// 편집기 툴바 명령 (R-016, 31). 원문에 마크다운 문법을 넣는 순수 함수.
// 편집기(CodeMirror)와 떨어뜨려 단위 테스트한다. 원문의 나머지 부분은 건드리지 않는다(원문 보존).

/** 원문과 선택 영역(문자 위치) */
export interface EditorState {
  doc: string;
  from: number;
  to: number;
}

/** [from, to)를 insert로 바꾸고 선택을 [selFrom, selTo)로 */
export interface Edit {
  from: number;
  to: number;
  insert: string;
  selFrom: number;
  selTo: number;
}

/** 선택한 글자를 감싼다. 선택이 없으면 placeholder를 넣고 그것을 선택한다 */
export function wrap(state: EditorState, before: string, after: string, placeholder: string): Edit {
  const selected = state.doc.slice(state.from, state.to);
  const inner = selected.length > 0 ? selected : placeholder;
  const start = state.from + before.length;
  return {
    from: state.from,
    to: state.to,
    insert: before + inner + after,
    selFrom: start,
    selTo: start + inner.length,
  };
}

/** 링크: 선택한 글자를 링크 글자로, 주소 자리를 선택한다 */
export function link(state: EditorState): Edit {
  const selected = state.doc.slice(state.from, state.to);
  const text = selected.length > 0 ? selected : '링크 글자';
  const url = 'https://';
  const insert = `[${text}](${url})`;
  const urlStart = state.from + text.length + 3;
  return { from: state.from, to: state.to, insert, selFrom: urlStart, selTo: urlStart + url.length };
}

function lineRange(state: EditorState): { start: number; end: number } {
  const start = state.from === 0 ? 0 : state.doc.lastIndexOf('\n', state.from - 1) + 1;
  // 선택이 줄바꿈 바로 뒤에서 끝나면 그 다음 줄은 넣지 않는다
  const last = state.to > state.from && state.doc[state.to - 1] === '\n' ? state.to - 1 : state.to;
  const nl = state.doc.indexOf('\n', last);
  const end = nl === -1 ? state.doc.length : nl;
  return { start, end };
}

/**
 * 선택한 줄마다 앞에 붙인다. replace가 있으면 줄 앞의 그 패턴을 먼저 지운다(제목 수준 바꾸기).
 * prefix는 줄 번호(0부터)를 받는 함수일 수 있다(번호 목록).
 */
export function prefixLines(state: EditorState, prefix: string | ((index: number) => string), replace?: RegExp): Edit {
  const { start, end } = lineRange(state);
  const lines = state.doc.slice(start, end).split('\n');
  const changed = lines.map((line, i) => {
    const body = replace ? line.replace(replace, '') : line;
    return (typeof prefix === 'function' ? prefix(i) : prefix) + body;
  });
  const insert = changed.join('\n');
  return { from: start, to: end, insert, selFrom: start, selTo: start + insert.length };
}

/** 제목 수준 1~6. 이미 제목이면 수준만 바꾼다 */
export function heading(state: EditorState, level: number): Edit {
  return prefixLines(state, '#'.repeat(level) + ' ', /^#{1,6}\s+/);
}

/**
 * 블록(표·코드 블록·알림 등)을 커서 자리에 넣는다. 앞뒤가 빈 줄이 되게 줄바꿈을 더한다.
 * select는 블록 안에서 선택할 글자(처음 나오는 것).
 */
export function insertBlock(state: EditorState, block: string, select?: string): Edit {
  const before = state.doc.slice(0, state.from);
  const after = state.doc.slice(state.to);
  const lead = before.length === 0 || before.endsWith('\n\n') ? '' : before.endsWith('\n') ? '\n' : '\n\n';
  const trail = after.length === 0 || after.startsWith('\n\n') ? '\n' : after.startsWith('\n') ? '\n' : '\n\n';
  const insert = lead + block + trail;
  const blockStart = state.from + lead.length;
  const at = select ? block.indexOf(select) : -1;
  if (at >= 0) {
    return { from: state.from, to: state.to, insert, selFrom: blockStart + at, selTo: blockStart + at + select!.length };
  }
  const caret = blockStart + block.length;
  return { from: state.from, to: state.to, insert, selFrom: caret, selTo: caret };
}

/** 선택한 줄을 코드 블록으로 감싼다. 선택이 없으면 빈 코드 블록 */
export function codeBlock(state: EditorState): Edit {
  const selected = state.doc.slice(state.from, state.to);
  return insertBlock({ ...state }, '```\n' + (selected || '코드') + '\n```', selected ? undefined : '코드');
}

export const ALERT_TYPES = [
  { type: 'NOTE', label: '참고' },
  { type: 'TIP', label: '팁' },
  { type: 'IMPORTANT', label: '중요' },
  { type: 'WARNING', label: '경고' },
  { type: 'CAUTION', label: '주의' },
] as const;

export function alertBlock(state: EditorState, type: string): Edit {
  return insertBlock(state, `> [!${type}]\n> 내용`, '내용');
}

/**
 * 접기 블록(64, R-063). 표준 HTML `<details>`(서버 새니타이저가 허용)로 넣고 "제목"을 선택한다.
 * 선택한 글이 있으면 내용으로 감싼다. 안의 마크다운이 그려지도록 앞뒤에 빈 줄을 둔다.
 * `</details>` 뒤에도 늘 빈 줄을 남긴다. HTML 블록은 빈 줄까지 이어져서, 바로 다음 줄에 쓴 마크다운(첨부 이미지 등)이
 * 그려지지 않고 글자로 남기 때문이다(64 브라우저 확인에서 발견)
 */
export function detailsBlock(state: EditorState): Edit {
  const selected = state.doc.slice(state.from, state.to);
  return insertBlock(state, `<details><summary>제목</summary>\n\n${selected || '내용'}\n\n</details>\n`, '제목');
}

export const TABLE_TEMPLATE = '| 제목 | 제목 |\n| --- | --- |\n| 내용 | 내용 |';

export const MERMAID_TEMPLATE = '```mermaid\nflowchart TD\n    시작 --> 처리\n    처리 --> 끝\n```';

/** 첨부를 본문 문법으로(32). 이미지는 ![이름](주소), 그 밖은 [이름](주소). 이름의 [ ] \ 는 이스케이프한다 */
export function attachmentMarkdown(name: string, url: string, image: boolean): string {
  const label = name.replace(/[\\[\]]/g, (c) => '\\' + c).replace(/[\r\n]+/g, ' ');
  // 주소는 서버가 만든 /api/files/{저장 이름}이지만, 괄호·공백이 섞여도 깨지지 않게 꺾쇠로 감싼다
  const target = /[\s()<>]/.test(url) ? `<${url.replace(/[<>]/g, encodeURIComponent)}>` : url;
  return `${image ? '!' : ''}[${label}](${target})`;
}

/** 커서 자리(선택이 있으면 그 자리)에 글자를 넣고 커서를 그 뒤로 */
export function insertText(state: EditorState, text: string): Edit {
  const end = state.from + text.length;
  return { from: state.from, to: state.to, insert: text, selFrom: end, selTo: end };
}
