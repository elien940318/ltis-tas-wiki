// HTML 저장 (R-016, 32. 사용자 결정: 내보내기의 Mermaid는 그림으로).
// 화면에 그린 본문(서버가 새니타이즈한 html + mermaid가 strict로 그린 SVG)을 복제해 파일 하나로 만든다.
// 같은 출처 이미지(/api/files/…)는 data URI로 넣어 파일만 있어도 보이게 한다. 스크립트는 넣지 않는다.

const EXPORT_CSS = `
body { margin: 0; background: #fff; color: #212529; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", "Malgun Gothic", sans-serif; line-height: 1.6; }
main { max-width: 960px; margin: 0 auto; padding: 32px 16px; }
h1.export-title { border-bottom: 1px solid #dee2e6; padding-bottom: 8px; }
.export-meta { color: #868e96; font-size: 14px; }
pre { background: #f8f9fa; padding: 12px; overflow-x: auto; border-radius: 4px; }
code { font-family: ui-monospace, SFMono-Regular, Consolas, monospace; font-size: 90%; }
table { border-collapse: collapse; display: block; overflow-x: auto; }
th, td { border: 1px solid #dee2e6; padding: 6px 12px; }
blockquote { margin: 0; padding: 0 16px; border-left: 4px solid #dee2e6; color: #495057; }
img { max-width: 100%; height: auto; }
.markdown-alert { padding: 8px 16px; margin: 16px 0; border-left: 4px solid #228be6; background: #f1f8ff; }
.markdown-alert-tip { border-color: #40c057; background: #f2fbf4; }
.markdown-alert-important { border-color: #7950f2; background: #f6f3ff; }
.markdown-alert-warning { border-color: #fab005; background: #fff9e6; }
.markdown-alert-caution { border-color: #fa5252; background: #fff3f3; }
.markdown-alert-title { font-weight: 700; margin: 0 0 4px; }
.mermaid-diagram { text-align: center; margin: 16px 0; }
.mermaid-diagram svg { max-width: 100%; height: auto; }
.contains-task-list { list-style: none; padding-left: 8px; }
/* 69(R-070): 코드 강조·diff 줄 색. markdown.css와 같은 색 */
.hljs-keyword, .hljs-selector-tag, .hljs-doctag { color: #cf222e; }
.hljs-title, .hljs-title.function_, .hljs-title.class_, .hljs-section { color: #8250df; }
.hljs-string, .hljs-regexp, .hljs-meta .hljs-string { color: #0a3069; }
.hljs-number, .hljs-literal, .hljs-attr, .hljs-attribute, .hljs-variable.constant_ { color: #0550ae; }
.hljs-comment, .hljs-quote { color: #6e7781; font-style: italic; }
.hljs-meta, .hljs-type, .hljs-built_in, .hljs-symbol { color: #953800; }
.hljs-name, .hljs-tag { color: #116329; }
pre > code.hljs { display: block; }
.diff-line { display: block; margin: 0 -12px; padding: 0 12px; }
.diff-line.diff-add { background: #dafbe1; color: #116329; }
.diff-line.diff-del { background: #ffebe9; color: #82071e; }
.diff-line.diff-hunk { background: #ddf4ff; color: #0550ae; }
`;

export function escapeHtml(value: string): string {
  return value.replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c]!);
}

/** 내려받을 파일 이름(제목에서 파일 이름에 못 쓰는 글자를 뺀다) */
export function exportFileName(title: string): string {
  const base = title.replace(/[\\/:*?"<>|\u0000-\u001f]/g, ' ').replace(/\s+/g, ' ').trim().slice(0, 100);
  return `${base || 'wiki'}.html`;
}

export function buildHtmlDocument(title: string, meta: string, bodyHtml: string): string {
  const t = escapeHtml(title);
  return [
    '<!doctype html>',
    '<html lang="ko">',
    '<head>',
    '<meta charset="utf-8">',
    '<meta name="viewport" content="width=device-width, initial-scale=1">',
    `<title>${t}</title>`,
    `<style>${EXPORT_CSS}</style>`,
    '</head>',
    '<body>',
    '<main>',
    `<h1 class="export-title">${t}</h1>`,
    `<p class="export-meta">${escapeHtml(meta)}</p>`,
    `<article class="markdown-body">${bodyHtml}</article>`,
    '</main>',
    '</body>',
    '</html>',
  ].join('\n');
}

function blobToDataUri(blob: Blob): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result));
    reader.onerror = () => reject(reader.error);
    reader.readAsDataURL(blob);
  });
}

/**
 * 복제한 본문의 같은 출처 이미지를 data URI로 바꾼다. 받지 못한 이미지는 주소를 그대로 둔다.
 * 돌려주는 값은 바꾼 수
 */
export async function inlineImages(root: HTMLElement, fetcher: typeof fetch = fetch, origin = window.location.origin): Promise<number> {
  let count = 0;
  for (const img of Array.from(root.querySelectorAll('img'))) {
    const src = img.getAttribute('src');
    if (!src) continue;
    let url: URL;
    try {
      url = new URL(src, origin);
    } catch {
      continue;
    }
    if (url.origin !== origin) continue;
    try {
      const response = await fetcher(url.toString(), { credentials: 'same-origin' });
      const type = response.headers.get('Content-Type') ?? '';
      if (!response.ok || !type.startsWith('image/')) continue;
      img.setAttribute('src', await blobToDataUri(await response.blob()));
      count++;
    } catch {
      // 받지 못하면 주소를 그대로 둔다
    }
  }
  return count;
}

/**
 * 복제한 본문에서 화면 전용인 것을 뺀다. 화면용 안내(그리지 못한 다이어그램의 안내 등)는 그대로 두고,
 * 접근성 이름·안내 말풍선과 화면 전용 버튼(다이어그램 크게 보기, 59. 코드 복사 버튼·언어 이름, 69)을 지운다
 */
export function stripScreenOnly(root: HTMLElement): void {
  root.querySelectorAll('.mermaid-zoom, .code-copy, .code-lang').forEach((el) => el.remove());
  root.querySelectorAll('[data-highlighted]').forEach((el) => el.removeAttribute('data-highlighted'));
  root.querySelectorAll('[aria-label]').forEach((el) => el.removeAttribute('aria-label'));
  root.querySelectorAll('.mermaid-diagram[title]').forEach((el) => el.removeAttribute('title'));
}

/** 화면의 본문(MarkdownView가 그린 것)으로 HTML 파일을 만들어 내려받는다 */
export async function downloadWikiHtml(body: HTMLElement, title: string, meta: string): Promise<void> {
  const clone = body.cloneNode(true) as HTMLElement;
  stripScreenOnly(clone);
  await inlineImages(clone);
  const html = buildHtmlDocument(title, meta, clone.innerHTML);
  const url = URL.createObjectURL(new Blob([html], { type: 'text/html;charset=utf-8' }));
  try {
    const a = document.createElement('a');
    a.href = url;
    a.download = exportFileName(title);
    document.body.appendChild(a);
    a.click();
    a.remove();
  } finally {
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }
}
