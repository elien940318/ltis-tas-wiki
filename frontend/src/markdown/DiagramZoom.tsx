import { useEffect, useRef, useState } from 'react';
import { Button, Group, Modal, Text } from '@mantine/core';

// 다이어그램 크게 보기 (59, R-057). 화면에 이미 그린 Mermaid SVG(mermaid가 strict로 거른 것)를 복제해 창에 넣는다.
// HTML 문자열로 넣지 않고 DOM 노드를 붙인다(dangerouslySetInnerHTML은 MarkdownView에서만).

const MIN = 0.5;
const MAX = 4;
const STEP = 0.25;

export function DiagramZoom({ svg, onClose }: { svg: SVGSVGElement | null; onClose: () => void }) {
  const [scale, setScale] = useState(1);
  const host = useRef<HTMLDivElement | null>(null);

  // 창을 열 때마다 맞춤(100%)에서 시작한다
  useEffect(() => {
    if (svg) setScale(1);
  }, [svg]);

  const attach = (node: HTMLDivElement | null) => {
    host.current = node;
    if (!node || !svg) return;
    const clone = svg.cloneNode(true) as SVGSVGElement;
    clone.removeAttribute('height');
    clone.setAttribute('width', '100%');
    clone.style.maxWidth = 'none';
    clone.style.height = 'auto';
    node.replaceChildren(clone);
  };

  const zoom = (next: number) => setScale(Math.min(MAX, Math.max(MIN, Math.round(next / STEP) * STEP)));

  return (
    <Modal opened={svg !== null} onClose={onClose} title="다이어그램 크게 보기" fullScreen>
      <Group gap="xs" mb="sm">
        <Button size="xs" variant="default" onClick={() => zoom(scale - STEP)} disabled={scale <= MIN} aria-label="축소">
          −
        </Button>
        <Button size="xs" variant="default" onClick={() => zoom(1)} aria-label="화면에 맞춤">
          맞춤
        </Button>
        <Button size="xs" variant="default" onClick={() => zoom(scale + STEP)} disabled={scale >= MAX} aria-label="확대">
          +
        </Button>
        <Text size="sm" c="dimmed" aria-live="polite" data-testid="diagram-zoom-scale">
          {Math.round(scale * 100)}%
        </Text>
      </Group>
      <div style={{ overflow: 'auto', height: 'calc(100vh - 140px)' }} aria-label="크게 본 다이어그램 영역">
        <div ref={attach} role="img" aria-label="크게 본 다이어그램" style={{ width: `${scale * 100}%`, margin: '0 auto' }} />
      </div>
    </Modal>
  );
}
