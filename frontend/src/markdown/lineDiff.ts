// 리비전 원문 비교 (R-016, 32). 줄 단위 LCS. 새 패키지를 들이지 않으려고 직접 만든다.
// 앞뒤의 같은 줄은 먼저 떼고, 남은 부분이 너무 크면(표 크기 제한) 그 부분은 통째로 삭제 + 추가로 보인다.

export interface DiffLine {
  type: 'same' | 'add' | 'del';
  text: string;
  /** 앞 리비전의 줄 번호(1부터). 추가 줄은 null */
  oldNo: number | null;
  /** 뒤 리비전의 줄 번호. 삭제 줄은 null */
  newNo: number | null;
}

/** LCS 표 칸 수 상한(약 16MB) */
export const MAX_CELLS = 4_000_000;

export function splitLines(text: string): string[] {
  if (text === '') return [];
  return text.replace(/\r\n?/g, '\n').split('\n');
}

export function lineDiff(before: string, after: string): DiffLine[] {
  const a = splitLines(before);
  const b = splitLines(after);
  let start = 0;
  while (start < a.length && start < b.length && a[start] === b[start]) start++;
  let endA = a.length;
  let endB = b.length;
  while (endA > start && endB > start && a[endA - 1] === b[endB - 1]) {
    endA--;
    endB--;
  }

  const out: DiffLine[] = [];
  for (let i = 0; i < start; i++) out.push({ type: 'same', text: a[i], oldNo: i + 1, newNo: i + 1 });
  out.push(...middle(a, b, start, endA, endB));
  for (let i = endA, j = endB; i < a.length; i++, j++) out.push({ type: 'same', text: a[i], oldNo: i + 1, newNo: j + 1 });
  return out;
}

function middle(a: string[], b: string[], start: number, endA: number, endB: number): DiffLine[] {
  const n = endA - start;
  const m = endB - start;
  const out: DiffLine[] = [];
  if (n === 0 && m === 0) return out;
  if (n * m > MAX_CELLS || n === 0 || m === 0) {
    for (let i = start; i < endA; i++) out.push({ type: 'del', text: a[i], oldNo: i + 1, newNo: null });
    for (let j = start; j < endB; j++) out.push({ type: 'add', text: b[j], oldNo: null, newNo: j + 1 });
    return out;
  }
  // len[i][j] = a[start+i..], b[start+j..]의 LCS 길이 (뒤에서부터 채운다)
  const width = m + 1;
  const len = new Uint32Array((n + 1) * width);
  for (let i = n - 1; i >= 0; i--) {
    for (let j = m - 1; j >= 0; j--) {
      len[i * width + j] =
        a[start + i] === b[start + j]
          ? len[(i + 1) * width + j + 1] + 1
          : Math.max(len[(i + 1) * width + j], len[i * width + j + 1]);
    }
  }
  let i = 0;
  let j = 0;
  while (i < n && j < m) {
    if (a[start + i] === b[start + j]) {
      out.push({ type: 'same', text: a[start + i], oldNo: start + i + 1, newNo: start + j + 1 });
      i++;
      j++;
    } else if (len[(i + 1) * width + j] >= len[i * width + j + 1]) {
      out.push({ type: 'del', text: a[start + i], oldNo: start + i + 1, newNo: null });
      i++;
    } else {
      out.push({ type: 'add', text: b[start + j], oldNo: null, newNo: start + j + 1 });
      j++;
    }
  }
  for (; i < n; i++) out.push({ type: 'del', text: a[start + i], oldNo: start + i + 1, newNo: null });
  for (; j < m; j++) out.push({ type: 'add', text: b[start + j], oldNo: null, newNo: start + j + 1 });
  return out;
}

/** 추가·삭제 줄 수 */
export function diffStats(lines: DiffLine[]) {
  return {
    added: lines.filter((l) => l.type === 'add').length,
    removed: lines.filter((l) => l.type === 'del').length,
  };
}
