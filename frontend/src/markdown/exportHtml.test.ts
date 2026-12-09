import { describe, expect, it, vi } from 'vitest';
import { buildHtmlDocument, exportFileName, inlineImages, stripScreenOnly } from './exportHtml';

describe('HTML 저장', () => {
  it('제목·정보는 이스케이프하고 본문(이미 그린 html)은 그대로, 스크립트는 넣지 않는다', () => {
    const doc = buildHtmlDocument('<b>제목</b>', 'a & b', '<p>본문</p><svg><g></g></svg>');
    expect(doc).toContain('<title>&lt;b&gt;제목&lt;/b&gt;</title>');
    expect(doc).toContain('<p class="export-meta">a &amp; b</p>');
    expect(doc).toContain('<article class="markdown-body"><p>본문</p><svg><g></g></svg></article>');
    expect(doc).not.toContain('<script');
  });

  it('화면 전용인 크게 보기 버튼·접근성 이름·안내 말풍선은 빼고 다이어그램·오류 안내는 남긴다(59)', () => {
    const root = document.createElement('div');
    root.innerHTML =
      '<div class="mermaid-block"><div class="mermaid-diagram" role="img" aria-label="다이어그램" title="누르면 크게 봅니다"><svg></svg></div>' +
      '<button type="button" class="mermaid-zoom no-print" aria-label="다이어그램 크게 보기">크게 보기</button></div>' +
      '<div class="mermaid-error" role="note">다이어그램을 그리지 못했습니다</div><p class="no-print">본문 글</p>';
    stripScreenOnly(root);
    expect(root.querySelector('button')).toBeNull();
    expect(root.querySelector('[aria-label]')).toBeNull();
    expect(root.querySelector('[title]')).toBeNull();
    expect(root.querySelector('.mermaid-diagram svg')).toBeTruthy();
    expect(root.textContent).toContain('다이어그램을 그리지 못했습니다');
    expect(root.textContent).toContain('본문 글'); // 본문의 같은 클래스 이름은 지우지 않는다
  });

  it('코드 블록의 복사 버튼·언어 이름은 빼고 강조는 남기며, 강조 색을 CSS에 넣는다(69)', () => {
    const root = document.createElement('div');
    root.innerHTML =
      '<pre class="code-block" data-highlighted=""><code class="hljs language-java"><span class="hljs-keyword">int</span> a;</code><span class="code-lang">java</span><button class="code-copy">복사</button></pre>';
    stripScreenOnly(root);
    expect(root.querySelector('.code-copy')).toBeNull();
    expect(root.querySelector('.code-lang')).toBeNull();
    expect(root.querySelector('[data-highlighted]')).toBeNull();
    expect(root.querySelector('.hljs-keyword')?.textContent).toBe('int');
    const doc = buildHtmlDocument('t', 'm', root.innerHTML);
    expect(doc).toContain('.hljs-keyword');
    expect(doc).toContain('.diff-line.diff-add');
  });

  it('파일 이름에 못 쓰는 글자는 뺀다', () => {
    expect(exportFileName('a/b:c?')).toBe('a b c.html');
    expect(exportFileName('   ')).toBe('wiki.html');
  });

  it('같은 출처 이미지만 data URI로 바꾸고, 받지 못하면 그대로 둔다', async () => {
    const root = document.createElement('div');
    root.innerHTML =
      '<img src="/api/files/1.png"><img src="https://example.com/x.png"><img src="/api/files/2.png"><img src="/api/files/3.html">';
    const fetcher = vi.fn(async (url: string) => {
      if (url.endsWith('1.png')) {
        return new Response(new Blob(['png'], { type: 'image/png' }), { headers: { 'Content-Type': 'image/png' } });
      }
      if (url.endsWith('3.html')) {
        return new Response('<script>', { headers: { 'Content-Type': 'application/octet-stream' } });
      }
      return new Response('', { status: 404 });
    });
    const count = await inlineImages(root, fetcher as unknown as typeof fetch, 'http://localhost:8080');
    const srcs = Array.from(root.querySelectorAll('img')).map((i) => i.getAttribute('src'));
    expect(count).toBe(1);
    expect(srcs[0]).toMatch(/^data:image\/png;base64,/);
    expect(srcs[1]).toBe('https://example.com/x.png');
    expect(srcs[2]).toBe('/api/files/2.png');
    expect(srcs[3]).toBe('/api/files/3.html');
    expect(fetcher).toHaveBeenCalledTimes(3);
  });
});
