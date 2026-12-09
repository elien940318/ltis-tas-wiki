import { describe, expect, it } from 'vitest';
import { inCodeBlock, rowsFromHtml, rowsFromTsv, tableFromClipboard, toMarkdownTable } from './tablePaste';

// 68 (R-069): 엑셀·HTML 표 붙여 넣기
describe('표 붙여 넣기', () => {
  it('엑셀 탭 텍스트: 첫 줄 머리글, 끝 줄바꿈은 빼고, 빈 칸은 빈 칸', () => {
    expect(tableFromClipboard('', 'SR\t제목\t담당\r\n101\t로그인 오류\t김\r\n102\t\t이\r\n')).toBe(
      ['| SR | 제목 | 담당 |', '| --- | --- | --- |', '| 101 | 로그인 오류 | 김 |', '| 102 |  | 이 |'].join('\n'),
    );
  });

  it('엑셀 따옴표 칸: 안의 줄바꿈은 <br>, 탭은 그대로, "" 는 " 하나', () => {
    expect(rowsFromTsv('이름\t메모\n가\t"첫 줄\n둘째 줄"\n나\t"탭\t안, ""인용"""\n')).toEqual([
      ['이름', '메모'],
      ['가', '첫 줄\n둘째 줄'],
      ['나', '탭\t안, "인용"'],
    ]);
    expect(tableFromClipboard(null, '이름\t메모\n가\t"첫 줄\n둘째 줄"\n')).toContain('| 가 | 첫 줄<br>둘째 줄 |');
  });

  it('표가 아닌 탭 텍스트는 null: 한 줄, 칸 수가 다름(탭 들여쓰기 코드), 탭 없음', () => {
    expect(rowsFromTsv('a\tb\n')).toBeNull();
    expect(rowsFromTsv('func main() {\n\tfmt.Println("x")\n}\n')).toBeNull();
    expect(rowsFromTsv('a\tb\nc\td\te\n')).toBeNull();
    expect(tableFromClipboard('', '그냥 글\n두 줄')).toBeNull();
    expect(tableFromClipboard(undefined, undefined)).toBeNull();
  });

  it('칸 안의 | 는 \\| 로, 앞뒤 공백은 정리', () => {
    expect(toMarkdownTable([[' a|b ', 'c'], ['1', ' 2 ']])).toBe('| a\\|b | c |\n| --- | --- |\n| 1 | 2 |');
  });

  it('HTML 표: th 머리글, br·p는 줄바꿈, colspan은 빈 칸, 짧은 줄은 채움', () => {
    const html =
      '<meta charset="utf-8"><style>td{color:red}</style><table><thead><tr><th>항목</th><th>값</th><th>비고</th></tr></thead>' +
      '<tbody><tr><td colspan="2">합친 칸</td><td>a<br>b</td></tr><tr><td><p>첫</p><p>둘</p></td><td>x</td></tr></tbody></table>';
    expect(rowsFromHtml(html)).toEqual([
      ['항목', '값', '비고'],
      ['합친 칸', '', 'a\nb'],
      ['첫\n둘', 'x'],
    ]);
    expect(tableFromClipboard(html, '항목\t값\t비고')).toBe(
      ['| 항목 | 값 | 비고 |', '| --- | --- | --- |', '| 합친 칸 |  | a<br>b |', '| 첫<br>둘 | x |  |'].join('\n'),
    );
  });

  it('HTML에 표 밖 글이 있거나 표가 여러 개·중첩이면 null(텍스트도 표가 아니면 그대로 붙음)', () => {
    expect(rowsFromHtml('<p>설명 문단</p><table><tr><td>a</td><td>b</td></tr></table>')).toBeNull();
    expect(rowsFromHtml('<table><tr><td>a</td><td>b</td></tr></table><table><tr><td>c</td></tr></table>')).toBeNull();
    expect(rowsFromHtml('<table><tr><td><table><tr><td>a</td></tr></table></td><td>b</td></tr></table>')).toBeNull();
    expect(rowsFromHtml('<p>표 없음</p>')).toBeNull();
    expect(tableFromClipboard('<p>설명</p><table><tr><td>a</td><td>b</td></tr></table>', '설명\na\tb')).toBeNull();
  });

  it('HTML 표의 스크립트는 실행하지 않고 글자로도 넣지 않는다', () => {
    (window as unknown as { __pwned?: boolean }).__pwned = false;
    const rows = rowsFromHtml('<table><tr><td>a<script>window.__pwned = true</script></td><td><img src=x onerror="window.__pwned=true">b</td></tr></table>');
    expect(rows).toEqual([['a', 'b']]);
    expect((window as unknown as { __pwned?: boolean }).__pwned).toBe(false);
  });

  it('코드 블록 안 판정: 열린 ``` 안이면 true, 닫힌 뒤·커서 줄의 울타리는 아직 아님', () => {
    const doc = '글\n```js\nconst a = 1;\n';
    expect(inCodeBlock(doc, doc.length)).toBe(true);
    const closed = '```\nx\n```\n';
    expect(inCodeBlock(closed, closed.length)).toBe(false);
    expect(inCodeBlock('```', 3)).toBe(false);
    expect(inCodeBlock('~~~~\n```\n', 9)).toBe(true); // 다른 울타리로는 닫히지 않는다
  });
});
