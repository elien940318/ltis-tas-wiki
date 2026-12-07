// 분할 보기에서 미리보기가 편집 위치를 따라감 (R-061, 63).
// 미리보기 HTML에는 원문 줄 번호가 없어서, 원문과 미리보기의 기준점을 순서로 짝짓고 그 사이를 비례로 옮긴다.
// - 제목: 원문의 제목 줄 ↔ 미리보기 h1~h6 위쪽
// - 코드·다이어그램 블록: 펜스 여는 줄 ↔ 블록 위쪽, 닫는 줄 다음 ↔ 블록 아래쪽(pre, 그려진 .mermaid-block)
// 종류별 개수가 다르면(인용·목록 안의 제목, 들여쓰기 코드 등) 그 종류는 쓰지 않는다. 문서 처음과 끝은 늘 기준점이다.

/** 원문의 기준점. 줄 번호는 0부터 */
export interface SourceAnchors {
  lineCount: number;
  headings: number[];
  /** end는 닫는 펜스 줄(닫지 않았으면 마지막 줄) */
  blocks: { start: number; end: number }[];
}

/** 미리보기의 기준점. 위치는 스크롤 영역 내용의 맨 위에서 잰 px */
export interface PreviewAnchors {
  height: number;
  headings: number[];
  blocks: { top: number; bottom: number }[];
}

interface Pair {
  line: number;
  y: number;
}

const QUOTE = /^(?: {0,3}> ?)+/;
const ATX = /^ {0,3}#{1,6}(?:[ \t]|$)/;
const FENCE_OPEN = /^ {0,3}(`{3,}|~{3,})(.*)$/;
const SETEXT = /^ {0,3}(?:=+|-+)[ \t]*$/;
// 밑줄 제목의 윗줄이 될 수 없는 줄(목록·표·인용·들여쓰기 코드·가로줄 등)
const NOT_PARAGRAPH = /^(?: {4}|\t| {0,3}(?:[-*+]|\d{1,9}[.)])(?:[ \t]|$)| {0,3}\||.*\|.*\|)/;

export function sourceAnchors(markdown: string): SourceAnchors {
  const lines = markdown.split('\n').map((line) => line.replace(/\r$/, ''));
  const headings: number[] = [];
  const blocks: { start: number; end: number }[] = [];
  let fence: { char: string; len: number; start: number } | null = null;
  // 지금 문단의 첫 줄(밑줄 제목은 문단 첫 줄이 제목 위쪽이다)
  let paragraphStart = -1;

  lines.forEach((raw, i) => {
    const line = raw.replace(QUOTE, '');
    if (fence) {
      const close = new RegExp(`^ {0,3}${fence.char === '`' ? '`' : '~'}{${fence.len},}[ \\t]*$`);
      if (close.test(line)) {
        blocks.push({ start: fence.start, end: i });
        fence = null;
      }
      return;
    }
    const open = FENCE_OPEN.exec(line);
    if (open && !(open[1][0] === '`' && open[2].includes('`'))) {
      fence = { char: open[1][0], len: open[1].length, start: i };
      paragraphStart = -1;
      return;
    }
    if (line.trim() === '') {
      paragraphStart = -1;
      return;
    }
    if (ATX.test(line)) {
      headings.push(i);
      paragraphStart = -1;
      return;
    }
    if (SETEXT.test(line) && paragraphStart >= 0) {
      headings.push(paragraphStart);
      paragraphStart = -1;
      return;
    }
    if (paragraphStart < 0) paragraphStart = NOT_PARAGRAPH.test(line) || SETEXT.test(line) ? -1 : i;
  });
  if (fence) blocks.push({ start: (fence as { start: number }).start, end: lines.length - 1 });
  return { lineCount: lines.length, headings, blocks };
}

/** 미리보기 스크롤 영역(scroller) 안의 제목·코드·다이어그램 위치 */
export function previewAnchors(scroller: HTMLElement): PreviewAnchors {
  const box = scroller.getBoundingClientRect();
  const origin = box.top + scroller.clientTop - scroller.scrollTop;
  const headings = Array.from(scroller.querySelectorAll('h1, h2, h3, h4, h5, h6')).map(
    (el) => el.getBoundingClientRect().top - origin,
  );
  const blocks = Array.from(scroller.querySelectorAll('pre, .mermaid-block')).map((el) => {
    const r = el.getBoundingClientRect();
    return { top: r.top - origin, bottom: r.bottom - origin };
  });
  return { height: scroller.scrollHeight, headings, blocks };
}

/** 짝지은 기준점(줄 → 위치). 줄과 위치가 함께 늘어나는 것만 남긴다 */
export function anchorPairs(source: SourceAnchors, preview: PreviewAnchors): Pair[] {
  const pairs: Pair[] = [];
  if (source.headings.length === preview.headings.length) {
    source.headings.forEach((line, i) => pairs.push({ line, y: preview.headings[i] }));
  }
  if (source.blocks.length === preview.blocks.length) {
    source.blocks.forEach((block, i) => {
      pairs.push({ line: block.start, y: preview.blocks[i].top });
      pairs.push({ line: block.end + 1, y: preview.blocks[i].bottom });
    });
  }
  pairs.sort((a, b) => a.line - b.line || a.y - b.y);
  const result: Pair[] = [{ line: 0, y: 0 }];
  for (const pair of pairs) {
    const last = result[result.length - 1];
    if (pair.line > last.line && pair.y >= last.y && pair.line <= source.lineCount) result.push(pair);
  }
  const last = result[result.length - 1];
  result.push({ line: Math.max(source.lineCount, last.line + 1), y: Math.max(preview.height, last.y) });
  return result;
}

/** 원문 줄(0부터)에 해당하는 미리보기 위치 */
export function lineToY(pairs: Pair[], line: number): number {
  for (let i = pairs.length - 2; i >= 0; i--) {
    const a = pairs[i];
    if (line >= a.line) {
      const b = pairs[i + 1];
      const t = Math.min(1, (line - a.line) / (b.line - a.line));
      return a.y + t * (b.y - a.y);
    }
  }
  return 0;
}

/**
 * 미리보기를 스크롤할 위치. 커서 줄의 내용이 미리보기 칸에서 커서가 편집기 칸에 있는 높이(ratio, 0~1)에 오게 한다.
 * 내용 끝을 넘지 않는다.
 */
export function followTop(source: SourceAnchors, preview: PreviewAnchors, line: number, ratio: number, viewport: number): number {
  const y = lineToY(anchorPairs(source, preview), line);
  const max = Math.max(0, preview.height - viewport);
  return Math.round(Math.min(max, Math.max(0, y - ratio * viewport)));
}
