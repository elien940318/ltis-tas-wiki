import { useEffect, useRef, useState, type MouseEvent } from 'react';
import { Typography } from '@mantine/core';
import { DiagramZoom, ImageZoom, type ZoomImage } from './DiagramZoom';
import './markdown.css';

// 마크다운 본문 표시 (R-016, 31).
// **dangerouslySetInnerHTML은 이 컴포넌트에서만, 서버가 새니타이즈한 html에만 쓴다**(CLAUDE.md React 규칙의 예외).
// 원문(markdown)이나 다른 응답 값을 넣지 않는다. Mermaid 블록은 그 자리에서 그림으로 바꾼다.
// 59: 그린 다이어그램이나 그 "크게 보기" 버튼을 누르면 창으로 크게 본다(DiagramZoom).
// 64: 본문 이미지를 누르면 창으로 크게 본다(ImageZoom, R-065). 링크로 감싼 이미지는 링크가 먼저다.
// 69: 코드 블록 강조·diff 줄 색·언어 이름·복사 버튼(R-070, highlight.ts). 강조 HTML은 코드 글자를 highlight.js가
//     이스케이프해 만든 값뿐이다(서버 html 밖의 유일한 예외).

export function MarkdownView({ html, label = '본문' }: { html: string; label?: string }) {
  const ref = useRef<HTMLDivElement>(null);
  const [zoomed, setZoomed] = useState<SVGSVGElement | null>(null);
  const [zoomedImage, setZoomedImage] = useState<ZoomImage | null>(null);

  useEffect(() => {
    const container = ref.current;
    if (!container || !container.querySelector('pre > code.language-mermaid')) return;
    let cancelled = false;
    void import('./mermaid').then(({ renderMermaidBlocks }) => renderMermaidBlocks(container, () => cancelled));
    return () => {
      cancelled = true;
    };
  }, [html]);

  // 69: 코드 블록 강조·복사 버튼(R-070). 코드 블록이 있을 때만 highlight.js를 불러온다
  useEffect(() => {
    const container = ref.current;
    if (!container || !container.querySelector('pre > code:not(.language-mermaid)')) return;
    let cancelled = false;
    void import('./highlight').then(({ highlightCodeBlocks }) => {
      if (!cancelled) highlightCodeBlocks(container);
    });
    return () => {
      cancelled = true;
    };
  }, [html]);

  // 본문은 서버 html이라 버튼에 직접 처리기를 달 수 없어 감싼 요소에서 받는다
  const onClick = (event: MouseEvent<HTMLDivElement>) => {
    const target = event.target as Element;
    const copy = target.closest('.code-copy');
    if (copy) {
      const code = copy.parentElement?.querySelector('code');
      void copyText(code?.textContent ?? '').then((ok) => {
        copy.textContent = ok ? '복사됨' : '복사 실패';
        window.setTimeout(() => {
          copy.textContent = '복사';
        }, 1500);
      });
      return;
    }
    if (target instanceof HTMLImageElement && !target.closest('a') && !target.closest('.mermaid-block')) {
      // 아직 다 받지 못한 이미지는 원본 너비를 모른다. 그때는 보이는 너비로 연다
      const width = target.naturalWidth || Math.round(target.getBoundingClientRect().width);
      setZoomedImage({ src: target.currentSrc || target.src, alt: target.alt, width });
      return;
    }
    const block = target.closest('.mermaid-block');
    if (!block || !(target.closest('.mermaid-zoom') || target.closest('.mermaid-diagram'))) return;
    const svg = block.querySelector<SVGSVGElement>('.mermaid-diagram svg');
    if (svg) setZoomed(svg);
  };

  return (
    <Typography className="markdown-body">
      <div ref={ref} aria-label={label} onClick={onClick} dangerouslySetInnerHTML={{ __html: html }} />
      <DiagramZoom svg={zoomed} onClose={() => setZoomed(null)} />
      <ImageZoom image={zoomedImage} onClose={() => setZoomedImage(null)} />
    </Typography>
  );
}

/**
 * 글자를 클립보드로(69). https가 아닌 사내 주소에서는 navigator.clipboard가 없어 임시 textarea + execCommand로 한다
 */
export async function copyText(text: string): Promise<boolean> {
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(text);
      return true;
    }
  } catch {
    // 아래 방법으로 다시 해 본다
  }
  const area = document.createElement('textarea');
  area.value = text;
  area.setAttribute('readonly', '');
  area.style.position = 'fixed';
  area.style.opacity = '0';
  document.body.appendChild(area);
  area.select();
  try {
    return document.execCommand('copy');
  } catch {
    return false;
  } finally {
    area.remove();
  }
}

/** 본문 안의 제목으로 이동. 화면의 다른 요소와 id가 겹쳐도 본문 안에서만 찾는다 */
export function scrollToHeading(root: HTMLElement | null, id: string) {
  if (!root) return;
  const target = Array.from(root.querySelectorAll<HTMLElement>('[id]')).find((el) => el.id === id);
  target?.scrollIntoView({ behavior: 'smooth', block: 'start' });
}
