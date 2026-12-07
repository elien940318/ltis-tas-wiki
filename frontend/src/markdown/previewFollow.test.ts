import { describe, expect, it } from 'vitest';
import { anchorPairs, followTop, lineToY, previewAnchors, sourceAnchors } from './previewFollow';

// 분할 보기 미리보기 따라가기 (R-061, 63)

describe('sourceAnchors', () => {
  it('# 제목과 펜스 블록의 줄을 찾는다. 펜스 안의 #은 제목이 아니다', () => {
    const md = ['# 처음', '', '문단', '', '```mermaid', '# 주석', 'graph TD', '```', '', '## 다음', '~~~', 'x', '~~~'].join('\n');
    expect(sourceAnchors(md)).toEqual({
      lineCount: 13,
      headings: [0, 9],
      blocks: [
        { start: 4, end: 7 },
        { start: 10, end: 12 },
      ],
    });
  });

  it('밑줄 제목은 문단 첫 줄이 기준이고, 목록·빈 줄 뒤의 ---는 가로줄이다', () => {
    const md = ['첫 줄', '이어진 줄', '===', '', '---', '', '- 항목', '---', '', '부제', '---'].join('\n');
    expect(sourceAnchors(md).headings).toEqual([0, 9]);
  });

  it('#만 있는 줄도 제목, #뒤에 빈칸이 없으면 제목이 아니다. 인용 안의 제목·펜스도 센다', () => {
    const md = ['#', '#태그', '> ## 인용 제목', '> ```', '> 코드', '> ```'].join('\n');
    const anchors = sourceAnchors(md);
    expect(anchors.headings).toEqual([0, 2]);
    expect(anchors.blocks).toEqual([{ start: 3, end: 5 }]);
  });

  it('짧은 펜스로는 닫히지 않고, 닫지 않은 펜스는 문서 끝까지다', () => {
    const md = ['````', '```', '# 안', '````', '```', '끝 안 남'].join('\n');
    expect(sourceAnchors(md)).toEqual({
      lineCount: 6,
      headings: [],
      blocks: [
        { start: 0, end: 3 },
        { start: 4, end: 5 },
      ],
    });
  });

  it('CRLF 원문도 같다', () => {
    expect(sourceAnchors('# a\r\n\r\n```\r\nx\r\n```\r\n').blocks).toEqual([{ start: 2, end: 4 }]);
  });
});

describe('anchorPairs·lineToY', () => {
  const source = { lineCount: 20, headings: [0, 10], blocks: [{ start: 4, end: 7 }] };
  const preview = { height: 2000, headings: [0, 1500], blocks: [{ top: 200, bottom: 1200 }] };

  it('제목·블록 위아래를 기준점으로 짝짓고 처음·끝을 더한다', () => {
    expect(anchorPairs(source, preview)).toEqual([
      { line: 0, y: 0 },
      { line: 4, y: 200 },
      { line: 8, y: 1200 },
      { line: 10, y: 1500 },
      { line: 20, y: 2000 },
    ]);
  });

  it('기준점 사이는 비례로 옮긴다(다이어그램 블록 안은 블록 높이를 따라감)', () => {
    const pairs = anchorPairs(source, preview);
    expect(lineToY(pairs, 2)).toBe(100);
    expect(lineToY(pairs, 6)).toBe(700);
    expect(lineToY(pairs, 10)).toBe(1500);
    expect(lineToY(pairs, 15)).toBe(1750);
    expect(lineToY(pairs, 25)).toBe(2000);
  });

  it('종류별 개수가 다르면 그 종류는 쓰지 않는다', () => {
    const pairs = anchorPairs(source, { ...preview, headings: [0] });
    expect(pairs).toEqual([
      { line: 0, y: 0 },
      { line: 4, y: 200 },
      { line: 8, y: 1200 },
      { line: 20, y: 2000 },
    ]);
  });

  it('줄은 늘어나는데 위치가 거꾸로인 기준점은 버린다', () => {
    const pairs = anchorPairs({ lineCount: 10, headings: [2, 5], blocks: [] }, { height: 500, headings: [300, 100], blocks: [] });
    expect(pairs).toEqual([
      { line: 0, y: 0 },
      { line: 2, y: 300 },
      { line: 10, y: 500 },
    ]);
  });
});

describe('followTop', () => {
  const source = { lineCount: 20, headings: [0, 10], blocks: [] };
  const preview = { height: 2000, headings: [0, 1500], blocks: [] };

  it('커서 줄의 위치가 칸 안에서 커서와 같은 높이에 오게 한다', () => {
    expect(followTop(source, preview, 10, 0.25, 400)).toBe(1400);
  });

  it('처음보다 위, 끝보다 아래로 가지 않는다', () => {
    expect(followTop(source, preview, 0, 0.5, 400)).toBe(0);
    expect(followTop(source, preview, 19, 0, 400)).toBe(1600);
    expect(followTop(source, { ...preview, height: 300 }, 19, 0, 400)).toBe(0);
  });
});

describe('previewAnchors', () => {
  it('스크롤 영역 안의 제목·코드·다이어그램 위치를 내용 맨 위에서 잰다', () => {
    const scroller = document.createElement('div');
    scroller.innerHTML = '<h1>a</h1><pre>x</pre><div class="mermaid-block">g</div><h2>b</h2>';
    const tops: Record<string, [number, number]> = { H1: [150, 180], PRE: [200, 260], DIV: [300, 700], H2: [800, 830] };
    for (const el of Array.from(scroller.children)) {
      const [top, bottom] = tops[el.tagName];
      el.getBoundingClientRect = () => ({ top, bottom }) as DOMRect;
    }
    scroller.getBoundingClientRect = () => ({ top: 100, bottom: 500 }) as DOMRect;
    Object.defineProperty(scroller, 'scrollTop', { value: 40 });
    Object.defineProperty(scroller, 'scrollHeight', { value: 1200 });
    expect(previewAnchors(scroller)).toEqual({
      height: 1200,
      headings: [90, 740],
      blocks: [
        { top: 140, bottom: 200 },
        { top: 240, bottom: 640 },
      ],
    });
  });
});
