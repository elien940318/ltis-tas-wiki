// Mermaid 다이어그램 (R-016, 31). 라이브러리가 커서 다이어그램이 있는 문서에서만 불러온다(지연 로딩).
// 보안 수준 strict: 라벨의 HTML을 글자로 다루고 클릭 동작을 끈다. 결과 SVG는 mermaid가 DOMPurify로 거른다.

type MermaidApi = typeof import('mermaid').default;

let loading: Promise<MermaidApi> | null = null;
let seq = 0;

function load(): Promise<MermaidApi> {
  if (!loading) {
    loading = import('mermaid').then(({ default: mermaid }) => {
      mermaid.initialize({ startOnLoad: false, securityLevel: 'strict', suppressErrorRendering: true, theme: 'default' });
      return mermaid;
    });
  }
  return loading;
}

/**
 * container 안의 ```mermaid 코드 블록(<pre><code class="language-mermaid">)을 그림으로 바꾼다.
 * 문법이 틀린 블록은 그대로 두고 앞에 오류 안내를 붙인다. isCancelled가 true가 되면 멈춘다.
 */
export async function renderMermaidBlocks(container: HTMLElement, isCancelled: () => boolean): Promise<void> {
  const blocks = Array.from(container.querySelectorAll<HTMLElement>('pre > code.language-mermaid'));
  if (blocks.length === 0) return;
  const mermaid = await load();
  for (const code of blocks) {
    if (isCancelled()) return;
    const pre = code.parentElement;
    if (!pre || !pre.isConnected) continue;
    const source = code.textContent ?? '';
    try {
      const { svg } = await mermaid.render(`mermaid-${++seq}`, source);
      if (isCancelled() || !pre.isConnected) return;
      const figure = document.createElement('div');
      figure.className = 'mermaid-diagram';
      figure.setAttribute('role', 'img');
      figure.setAttribute('aria-label', '다이어그램');
      figure.title = '누르면 크게 봅니다';
      figure.innerHTML = svg; // strict 모드에서 mermaid가 거른 SVG
      // 59: 크게 보기 버튼. 누르면 MarkdownView가 창(DiagramZoom)을 연다. 인쇄·HTML 저장에서는 뺀다
      const zoom = document.createElement('button');
      zoom.type = 'button';
      zoom.className = 'mermaid-zoom no-print';
      zoom.textContent = '크게 보기';
      zoom.setAttribute('aria-label', '다이어그램 크게 보기');
      const block = document.createElement('div');
      block.className = 'mermaid-block';
      block.append(figure, zoom);
      pre.replaceWith(block);
    } catch (error) {
      if (isCancelled() || !pre.isConnected) return;
      const note = document.createElement('div');
      note.className = 'mermaid-error';
      note.setAttribute('role', 'note');
      const reason = error instanceof Error ? error.message.split('\n')[0] : '';
      note.textContent = `다이어그램을 그리지 못했습니다${reason ? `: ${reason}` : ''}`;
      pre.before(note);
    }
  }
}
