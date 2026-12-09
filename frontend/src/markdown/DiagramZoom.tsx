import { useEffect, useRef, useState } from 'react';
import { Button, Group, Modal, Text } from '@mantine/core';

// 다이어그램 크게 보기 (59, R-057). 화면에 이미 그린 Mermaid SVG(mermaid가 strict로 거른 것)를 복제해 창에 넣는다.
// HTML 문자열로 넣지 않고 DOM 노드를 붙인다(dangerouslySetInnerHTML은 MarkdownView에서만).
// 64: 이미지 크게 보기(ImageZoom, R-065). 같은 주소로 새 img를 만든다. 크기는 원본 대비 %이고 처음에는 창에 맞춘다.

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
        {/* 70: diagram-zoom-canvas는 어둡게 보기에서 흰 바탕(밝은 Mermaid 그림, markdown.css) */}
        <div ref={attach} role="img" aria-label="크게 본 다이어그램" className="diagram-zoom-canvas" style={{ width: `${scale * 100}%`, margin: '0 auto' }} />
      </div>
    </Modal>
  );
}

const IMAGE_MIN = 0.1;
const IMAGE_MAX = 4;
/** 창 안에서 이미지 둘레에 남길 여백(px) */
const IMAGE_GUTTER = 48;

/**
 * 원본을 창 너비에 맞추는 배율. 원본보다 키우지 않는다.
 * 높이는 맞추지 않는다(세로로 긴 화면 캡처가 글씨를 못 읽을 만큼 작아지므로 세로 스크롤로 본다)
 */
export function fitScale(naturalWidth: number, boxWidth: number) {
  if (naturalWidth <= 0 || boxWidth <= 0) return 1;
  return Math.max(IMAGE_MIN, Math.min(1, boxWidth / naturalWidth));
}

export interface ZoomImage {
  src: string;
  alt: string;
  /** 원본 너비(px) */
  width: number;
}

export function ImageZoom({ image, onClose }: { image: ZoomImage | null; onClose: () => void }) {
  const [scale, setScale] = useState(1);
  const [fit, setFit] = useState(1);

  // 창을 열 때마다 창에 맞춘 크기에서 시작한다
  useEffect(() => {
    if (!image) return;
    const next = fitScale(image.width, window.innerWidth - IMAGE_GUTTER);
    setFit(next);
    setScale(next);
  }, [image]);

  const zoom = (next: number) => setScale(Math.min(IMAGE_MAX, Math.max(IMAGE_MIN, Math.round(next * 100) / 100)));
  // 25%씩 원본 기준 배율로 움직인다(창에 맞춘 값이 25%의 배수가 아니어도 다음 단계로)
  const zoomIn = () => zoom((Math.floor(scale / STEP + 1e-6) + 1) * STEP);
  const zoomOut = () => zoom(Math.max(IMAGE_MIN, (Math.ceil(scale / STEP - 1e-6) - 1) * STEP));

  return (
    <Modal opened={image !== null} onClose={onClose} title="이미지 크게 보기" fullScreen>
      <Group gap="xs" mb="sm">
        <Button size="xs" variant="default" onClick={zoomOut} disabled={scale <= IMAGE_MIN} aria-label="축소">
          −
        </Button>
        <Button size="xs" variant="default" onClick={() => setScale(fit)} aria-label="화면에 맞춤">
          맞춤
        </Button>
        <Button size="xs" variant="default" onClick={() => setScale(1)} aria-label="원본 크기">
          원본
        </Button>
        <Button size="xs" variant="default" onClick={zoomIn} disabled={scale >= IMAGE_MAX} aria-label="확대">
          +
        </Button>
        <Text size="sm" c="dimmed" aria-live="polite" data-testid="image-zoom-scale">
          원본의 {Math.round(scale * 100)}%
        </Text>
      </Group>
      <div style={{ overflow: 'auto', height: 'calc(100vh - 140px)', textAlign: 'center' }} aria-label="크게 본 이미지 영역">
        {image && (
          <img
            src={image.src}
            alt={image.alt || '크게 본 이미지'}
            style={{ width: Math.round(image.width * scale), height: 'auto', maxWidth: 'none' }}
          />
        )}
      </div>
    </Modal>
  );
}
