import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen, waitFor } from '@testing-library/react';
import { MantineProvider } from '@mantine/core';
import { MarkdownView } from './MarkdownView';

// mermaid는 jsdom에서 그릴 수 없으므로 흉내 낸다(실제 그리기는 브라우저 도구 markdown 단계)
const render_ = vi.fn();
vi.mock('mermaid', () => ({
  default: {
    initialize: vi.fn(),
    render: (id: string, text: string) => render_(id, text),
  },
}));

function view(html: string) {
  return render(
    <MantineProvider env="test">
      <MarkdownView html={html} />
    </MantineProvider>,
  );
}

describe('마크다운 본문', () => {
  afterEach(() => {
    cleanup();
    render_.mockReset();
  });

  it('서버가 준 html을 그대로 넣는다(다이어그램이 없으면 mermaid를 부르지 않음)', () => {
    view('<h2 id="a">제목</h2><table><tbody><tr><td>칸</td></tr></tbody></table>');
    expect(screen.getByRole('heading', { name: '제목' })).toBeTruthy();
    expect(screen.getByRole('cell', { name: '칸' })).toBeTruthy();
    expect(render_).not.toHaveBeenCalled();
  });

  it('mermaid 코드 블록을 그림으로 바꾸고, 틀린 블록은 원문과 오류 안내를 남긴다', async () => {
    render_.mockImplementation(async (_id: string, text: string) => {
      if (text.includes('잘못')) throw new Error('Parse error on line 1\n...');
      return { svg: '<svg data-testid="diagram"><text>A</text></svg>' };
    });
    view(
      '<pre><code class="language-mermaid">graph TD\nA--&gt;B</code></pre>' +
        '<pre><code class="language-mermaid">잘못된 문법</code></pre>' +
        '<pre><code class="language-java">int a;</code></pre>',
    );
    await waitFor(() => expect(screen.getByRole('img', { name: '다이어그램' })).toBeTruthy());
    expect(render_).toHaveBeenCalledTimes(2);
    expect(render_.mock.calls[0][1]).toBe('graph TD\nA-->B');
    expect(screen.getByRole('note').textContent).toBe('다이어그램을 그리지 못했습니다: Parse error on line 1');
    expect(screen.getByText('잘못된 문법')).toBeTruthy();
    expect(screen.getByText('int a;')).toBeTruthy();
  });
});
