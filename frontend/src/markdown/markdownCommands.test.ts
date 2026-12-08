import { describe, expect, it } from 'vitest';
import {
  alertBlock,
  attachmentMarkdown,
  codeBlock,
  detailsBlock,
  type Edit,
  heading,
  insertBlock,
  insertText,
  link,
  prefixLines,
  wrap,
} from './markdownCommands';

/** 편집 결과 원문과 선택한 글자 */
function apply(doc: string, from: number, to: number, edit: (s: { doc: string; from: number; to: number }) => Edit) {
  const e = edit({ doc, from, to });
  const out = doc.slice(0, e.from) + e.insert + doc.slice(e.to);
  return { out, selected: out.slice(e.selFrom, e.selTo) };
}

describe('편집기 툴바 명령', () => {
  it('선택한 글자를 감싸고, 선택이 없으면 자리 글자를 넣어 선택한다', () => {
    expect(apply('가나다', 1, 2, (s) => wrap(s, '**', '**', '굵은 글자'))).toEqual({ out: '가**나**다', selected: '나' });
    expect(apply('가다', 1, 1, (s) => wrap(s, '~~', '~~', '취소'))).toEqual({ out: '가~~취소~~다', selected: '취소' });
  });

  it('링크는 주소 자리를 선택한다', () => {
    expect(apply('보기', 0, 2, link)).toEqual({ out: '[보기](https://)', selected: 'https://' });
  });

  it('제목은 줄 앞에 붙이고 이미 제목이면 수준만 바꾼다', () => {
    expect(apply('a\n본문\nb', 3, 3, (s) => heading(s, 2)).out).toBe('a\n## 본문\nb');
    expect(apply('### 본문', 2, 2, (s) => heading(s, 1)).out).toBe('# 본문');
  });

  it('여러 줄 목록·번호 목록·작업 목록, 원문의 다른 줄은 그대로', () => {
    const doc = '머리\n하나\n둘\n꼬리';
    expect(apply(doc, 3, 8, (s) => prefixLines(s, '- ')).out).toBe('머리\n- 하나\n- 둘\n꼬리');
    expect(apply(doc, 3, 8, (s) => prefixLines(s, (i) => `${i + 1}. `)).out).toBe('머리\n1. 하나\n2. 둘\n꼬리');
    // 선택이 다음 줄의 맨 앞(줄바꿈 바로 뒤)에서 끝나면 그 줄은 넣지 않는다
    expect(apply(doc, 3, 6, (s) => prefixLines(s, '- [ ] ')).out).toBe('머리\n- [ ] 하나\n둘\n꼬리');
  });

  it('블록은 앞뒤를 빈 줄로 띄워 넣는다', () => {
    expect(apply('', 0, 0, (s) => insertBlock(s, '---')).out).toBe('---\n');
    expect(apply('문단', 2, 2, (s) => insertBlock(s, '---')).out).toBe('문단\n\n---\n');
    expect(apply('위\n\n아래', 3, 3, (s) => insertBlock(s, '---')).out).toBe('위\n\n---\n\n아래');
  });

  it('알림 블록은 내용 자리를, 코드 블록은 선택한 글자를 감싼다', () => {
    expect(apply('', 0, 0, (s) => alertBlock(s, 'WARNING'))).toEqual({ out: '> [!WARNING]\n> 내용\n', selected: '내용' });
    expect(apply('x = 1', 0, 5, codeBlock).out).toBe('```\nx = 1\n```\n');
  });

  it('접기(64, R-063): <details> 틀을 넣고 "제목"을 선택한다. 선택한 글이 있으면 내용으로 감싼다', () => {
    // </details> 뒤에 늘 빈 줄을 남긴다(바로 다음 줄의 마크다운이 HTML 블록에 먹히지 않게)
    expect(apply('', 0, 0, detailsBlock)).toEqual({ out: '<details><summary>제목</summary>\n\n내용\n\n</details>\n\n', selected: '제목' });
    expect(apply('위\n로그 1\n로그 2', 2, 11, detailsBlock)).toEqual({
      out: '위\n\n<details><summary>제목</summary>\n\n로그 1\n로그 2\n\n</details>\n\n',
      selected: '제목',
    });
    expect(apply('로그\n아래 글', 0, 2, detailsBlock).out).toBe('<details><summary>제목</summary>\n\n로그\n\n</details>\n\n\n아래 글');
  });

  it('첨부는 이미지면 ![이름](주소), 아니면 [이름](주소)로 커서 자리에 넣는다', () => {
    expect(attachmentMarkdown('그림.png', '/api/files/1.png', true)).toBe('![그림.png](/api/files/1.png)');
    expect(attachmentMarkdown('a[1].zip', '/api/files/2.zip', false)).toBe('[a\\[1\\].zip](/api/files/2.zip)');
    expect(attachmentMarkdown('x', '/a b(1)', false)).toBe('[x](</a b(1)>)');
    expect(apply('가나', 1, 1, (s) => insertText(s, '[x](y)'))).toEqual({ out: '가[x](y)나', selected: '' });
  });
});
