import { describe, expect, it } from 'vitest';
import { diffStats, lineDiff, MAX_CELLS } from './lineDiff';

const show = (before: string, after: string) =>
  lineDiff(before, after).map((l) => `${l.type === 'same' ? ' ' : l.type === 'add' ? '+' : '-'}${l.text}`);

describe('리비전 줄 비교', () => {
  it('바뀐 줄만 삭제·추가로, 나머지는 같은 줄로', () => {
    expect(show('a\nb\nc\nd', 'a\nB\nc\nd\ne')).toEqual([' a', '-b', '+B', ' c', ' d', '+e']);
  });

  it('줄 번호는 앞·뒤 리비전 기준', () => {
    const lines = lineDiff('x\ny', 'new\nx\ny');
    expect(lines[0]).toEqual({ type: 'add', text: 'new', oldNo: null, newNo: 1 });
    expect(lines[2]).toEqual({ type: 'same', text: 'y', oldNo: 2, newNo: 3 });
  });

  it('CRLF와 LF는 같은 줄, 빈 원문', () => {
    expect(show('a\r\nb', 'a\nb')).toEqual([' a', ' b']);
    expect(show('', 'a')).toEqual(['+a']);
    expect(show('a', '')).toEqual(['-a']);
    expect(lineDiff('', '')).toEqual([]);
  });

  it('가운데 사이에 끼운 줄과 지운 줄', () => {
    const lines = lineDiff('1\n2\n3\n4\n5', '1\n3\n3.5\n4\n5');
    expect(diffStats(lines)).toEqual({ added: 1, removed: 1 });
    expect(show('1\n2\n3\n4\n5', '1\n3\n3.5\n4\n5')).toEqual([' 1', '-2', ' 3', '+3.5', ' 4', ' 5']);
  });

  it('너무 크면 가운데를 통째로 삭제 + 추가로', () => {
    const size = Math.ceil(Math.sqrt(MAX_CELLS)) + 1;
    const a = Array.from({ length: size }, (_, i) => `a${i}`).join('\n');
    const b = Array.from({ length: size }, (_, i) => `b${i}`).join('\n');
    expect(diffStats(lineDiff(a, b))).toEqual({ added: size, removed: size });
  });
});
