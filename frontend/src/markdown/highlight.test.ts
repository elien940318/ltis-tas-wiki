import { describe, expect, it } from 'vitest';
import { diffLines, highlightCodeBlocks, languageOf } from './highlight';

// 69 (R-070): 보기 화면 코드 강조·diff 줄 색·복사 버튼
function container(html: string): HTMLElement {
  const root = document.createElement('div');
  root.innerHTML = html;
  return root;
}

describe('코드 강조', () => {
  it('정한 언어는 강조 span, 언어 이름과 복사 버튼을 붙이고 글자는 그대로', () => {
    const java = 'public class A {\n  // 주석\n  String s = "x";\n}\n';
    const root = container(`<pre><code class="language-java">${java.replace(/</g, '&lt;')}</code></pre>`);
    highlightCodeBlocks(root);
    const code = root.querySelector('code')!;
    expect(code.classList.contains('hljs')).toBe(true);
    expect(code.querySelector('.hljs-keyword')?.textContent).toBe('public');
    expect(code.querySelector('.hljs-comment')?.textContent).toBe('// 주석');
    expect(code.querySelector('.hljs-string')?.textContent).toBe('"x"');
    expect(code.textContent).toBe(java.replace(/\n$/, '')); // 서버가 붙인 끝 줄바꿈 하나는 뺀다
    expect(root.querySelector('pre > .code-lang')?.textContent).toBe('java');
    expect(root.querySelector('pre > button.code-copy')?.textContent).toBe('복사');
  });

  it('별칭(html·sh·yml·ts·js)과 정한 언어(sql·json·properties·python)', () => {
    const root = container(
      ['html', 'sh', 'yml', 'ts', 'js', 'sql', 'json', 'properties', 'python']
        .map((l) => `<pre><code class="language-${l}">${l === 'html' ? '&lt;div class="a"&gt;x&lt;/div&gt;' : l === 'sql' ? 'SELECT 1 FROM t' : 'a = "b" # c'}</code></pre>`)
        .join(''),
    );
    highlightCodeBlocks(root);
    root.querySelectorAll('code').forEach((code) => {
      expect(code.classList.contains('hljs'), code.className).toBe(true);
    });
    expect(root.querySelector('.language-sql .hljs-keyword')?.textContent).toBe('SELECT');
  });

  it('diff: + 추가, - 삭제, @@ 위치 줄. 복사할 글자(textContent)는 원래와 같다(끝 줄바꿈 하나만 뺌)', () => {
    const diff = '@@ -1,2 +1,2 @@\n a\n-b\n+c\n\n';
    expect(diffLines('+x\n-y')).toBe('<span class="diff-line diff-add">+x\n</span><span class="diff-line diff-del">-y</span>');
    const root = container(`<pre><code class="language-diff">${diff}</code></pre>`);
    highlightCodeBlocks(root);
    const code = root.querySelector('code')!;
    expect(code.querySelector('.diff-hunk')?.textContent).toBe('@@ -1,2 +1,2 @@\n');
    expect(code.querySelector('.diff-del')?.textContent).toBe('-b\n');
    expect(code.querySelector('.diff-add')?.textContent).toBe('+c\n');
    expect(code.textContent).toBe(diff.replace(/\n$/, ''));
  });

  it('언어가 없거나 모르는 언어는 글자 그대로(복사 버튼만), mermaid는 건드리지 않는다', () => {
    const root = container(
      '<pre><code>평문</code></pre><pre><code class="language-cobol">MOVE A TO B</code></pre><pre><code class="language-mermaid">graph TD</code></pre>',
    );
    highlightCodeBlocks(root);
    const [plain, cobol, mermaid] = Array.from(root.querySelectorAll('pre'));
    expect(plain.querySelector('code')!.innerHTML).toBe('평문');
    expect(plain.querySelector('.code-lang')).toBeNull();
    expect(plain.querySelector('.code-copy')).toBeTruthy();
    expect(cobol.querySelector('code')!.innerHTML).toBe('MOVE A TO B');
    expect(cobol.querySelector('.code-lang')?.textContent).toBe('cobol');
    expect(mermaid.querySelector('.code-copy')).toBeNull();
    expect(mermaid.hasAttribute('data-highlighted')).toBe(false);
  });

  it('두 번 불러도 한 번만 처리한다', () => {
    const root = container('<pre><code class="language-java">int a;</code></pre>');
    highlightCodeBlocks(root);
    highlightCodeBlocks(root);
    expect(root.querySelectorAll('.code-copy')).toHaveLength(1);
    expect(root.querySelectorAll('.code-lang')).toHaveLength(1);
  });

  it('코드 안의 HTML 글자는 글자로만 남는다(요소가 생기지 않음)', () => {
    const text = '<script>alert(1)</script><img src=x onerror=alert(2)>';
    const esc = text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
    const root = container(
      `<pre><code class="language-html">${esc}</code></pre><pre><code class="language-diff">+${esc}</code></pre><pre><code class="language-java">"${esc}"</code></pre>`,
    );
    highlightCodeBlocks(root);
    expect(root.querySelector('script')).toBeNull();
    expect(root.querySelector('img')).toBeNull();
    const codes = Array.from(root.querySelectorAll('code')).map((c) => c.textContent);
    expect(codes).toEqual([text, '+' + text, '"' + text + '"']);
  });

  it('언어 이름 읽기', () => {
    const el = document.createElement('code');
    el.className = 'language-Java other';
    expect(languageOf(el)).toBe('java');
    el.className = '';
    expect(languageOf(el)).toBeNull();
  });
});
