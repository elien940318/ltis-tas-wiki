// 표 붙여 넣기 (68, R-069 페르소나 검토 D6). 엑셀(탭으로 나뉜 텍스트)·웹 페이지(HTML 표)를 마크다운 표로 바꾼다.
// 표일 때만 바꾼다. 일반 글·한 줄짜리 탭 글·칸 수가 다른 탭 글(탭 들여쓰기 코드)·표 밖 글이 섞인 HTML은 null.

/** 클립보드의 HTML·텍스트가 표면 마크다운 표 글자, 아니면 null. HTML 표를 먼저 본다 */
export function tableFromClipboard(html: string | null | undefined, text: string | null | undefined): string | null {
  const fromHtml = html ? rowsFromHtml(html) : null;
  if (fromHtml) return toMarkdownTable(fromHtml);
  const fromText = text ? rowsFromTsv(text) : null;
  return fromText ? toMarkdownTable(fromText) : null;
}

/** 첫 줄을 머리글로 한 마크다운 표. 칸 앞뒤 공백 정리, `|` → `\|`, 줄바꿈 → `<br>` */
export function toMarkdownTable(rows: string[][]): string {
  const width = Math.max(...rows.map((r) => r.length));
  const cell = (v: string | undefined) =>
    (v ?? '')
      .replace(/\r\n?/g, '\n')
      .split('\n')
      .map((line) => line.trim())
      .join('<br>')
      .replace(/^(<br>)+|(<br>)+$/g, '')
      .replace(/\|/g, '\\|');
  const line = (r: string[]) => '| ' + Array.from({ length: width }, (_, i) => cell(r[i])).join(' | ') + ' |';
  const [head, ...body] = rows;
  return [line(head), '| ' + Array.from({ length: width }, () => '---').join(' | ') + ' |', ...body.map(line)].join('\n');
}

/**
 * 탭으로 나뉜 텍스트(엑셀 복사)의 칸. 큰따옴표로 감싼 칸은 안의 탭·줄바꿈을 그대로 두고 `""`는 `"` 하나다(엑셀 규칙).
 * 줄이 2개 이상이고 모든 줄의 칸 수가 같고 2칸 이상일 때만 표로 본다. 아니면 null
 */
export function rowsFromTsv(text: string): string[][] | null {
  if (!text.includes('\t')) return null;
  const rows: string[][] = [];
  let row: string[] = [];
  let cell = '';
  let i = 0;
  const src = text.replace(/\r\n?/g, '\n');
  let atCellStart = true;
  while (i < src.length) {
    const ch = src[i];
    if (atCellStart && ch === '"') {
      // 따옴표로 감싼 칸: 닫는 따옴표(뒤가 탭·줄바꿈·끝)까지
      let j = i + 1;
      let value = '';
      let closed = false;
      while (j < src.length) {
        if (src[j] === '"') {
          if (src[j + 1] === '"') {
            value += '"';
            j += 2;
            continue;
          }
          const next = src[j + 1];
          if (next === undefined || next === '\t' || next === '\n') {
            closed = true;
            j += 1;
            break;
          }
        }
        value += src[j];
        j += 1;
      }
      if (closed) {
        cell = value;
        i = j;
        atCellStart = false;
        continue;
      }
      // 닫히지 않은 따옴표는 글자 그대로
    }
    if (ch === '\t') {
      row.push(cell);
      cell = '';
      atCellStart = true;
    } else if (ch === '\n') {
      row.push(cell);
      rows.push(row);
      row = [];
      cell = '';
      atCellStart = true;
    } else {
      cell += ch;
      atCellStart = false;
    }
    i += 1;
  }
  if (cell !== '' || row.length > 0) {
    row.push(cell);
    rows.push(row);
  }
  // 끝의 빈 줄(엑셀은 마지막에 줄바꿈을 붙인다)
  while (rows.length > 0 && rows[rows.length - 1].every((c) => c.trim() === '')) rows.pop();
  if (rows.length < 2) return null;
  const width = rows[0].length;
  if (width < 2 || rows.some((r) => r.length !== width)) return null;
  return rows;
}

const BLOCK = new Set(['P', 'DIV', 'LI', 'UL', 'OL', 'H1', 'H2', 'H3', 'H4', 'H5', 'H6', 'PRE', 'BLOCKQUOTE']);

/** 칸의 글자. `<br>`과 블록 경계는 줄바꿈, 그 밖의 공백(HTML 줄바꿈 포함)은 하나로 */
function cellText(node: Node): string {
  let out = '';
  node.childNodes.forEach((child) => {
    if (child.nodeType === Node.TEXT_NODE) {
      out += (child.textContent ?? '').replace(/\s+/g, ' ');
    } else if (child.nodeType === Node.ELEMENT_NODE) {
      const el = child as Element;
      if (el.tagName === 'BR') {
        out += '\n';
      } else if (el.tagName === 'STYLE' || el.tagName === 'SCRIPT') {
        // 엑셀 HTML의 스타일 등은 글자가 아니다
      } else if (BLOCK.has(el.tagName)) {
        out += '\n' + cellText(el) + '\n';
      } else {
        out += cellText(el);
      }
    }
  });
  return out.replace(/ *\n */g, '\n').replace(/\n{2,}/g, '\n');
}

const squash = (s: string) => s.replace(/\s+/g, '');

/** HTML 표 하나의 칸. 본문 글자가 그 표의 글자뿐이 아니면(표 앞뒤에 글이 있으면) null */
export function rowsFromHtml(html: string): string[][] | null {
  if (!/<table[\s>]/i.test(html)) return null;
  // DOMParser로 만든 문서는 스크립트를 실행하지 않고 그림도 불러오지 않는다
  const doc = new DOMParser().parseFromString(html, 'text/html');
  doc.querySelectorAll('style, script').forEach((e) => e.remove());
  const tables = doc.querySelectorAll('table');
  if (tables.length !== 1) return null;
  const table = tables[0];
  if (table.querySelector('table')) return null;
  if (squash(doc.body.textContent ?? '') !== squash(table.textContent ?? '')) return null;
  const rows: string[][] = [];
  table.querySelectorAll('tr').forEach((tr) => {
    const row: string[] = [];
    tr.querySelectorAll('th, td').forEach((td) => {
      row.push(cellText(td).trim());
      const span = Number((td as HTMLTableCellElement).colSpan) || 1;
      for (let k = 1; k < Math.min(span, 50); k++) row.push('');
    });
    if (row.length > 0) rows.push(row);
  });
  if (rows.length === 0 || Math.max(...rows.map((r) => r.length)) < 1) return null;
  // 칸이 하나뿐인 한 줄은 표가 아니라 글자에 가깝다
  if (rows.length === 1 && rows[0].length < 2) return null;
  return rows;
}

/** pos가 울타리 코드 블록(``` 또는 ~~~) 안이면 true */
export function inCodeBlock(doc: string, pos: number): boolean {
  const lines = doc.slice(0, pos).split('\n');
  lines.pop(); // 커서가 있는 줄은 아직 울타리를 열거나 닫지 않는다
  let fence: string | null = null;
  for (const line of lines) {
    const m = /^ {0,3}(`{3,}|~{3,})/.exec(line);
    if (!m) continue;
    if (fence === null) fence = m[1];
    else if (m[1][0] === fence[0] && m[1].length >= fence.length && /^ {0,3}[`~]+\s*$/.test(line)) fence = null;
  }
  return fence !== null;
}
