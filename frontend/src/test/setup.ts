// Vitest(jsdom) 준비: Mantine이 쓰는 브라우저 API 중 jsdom에 없는 것 (https://mantine.dev/guides/vitest/)
// 화면 정리(cleanup)는 각 테스트 파일의 afterEach에서 한다(Vitest 5는 이 파일에서 훅을 등록할 수 없다)
import { vi } from 'vitest';

const { getComputedStyle } = window;
window.getComputedStyle = (elt) => getComputedStyle(elt);
window.HTMLElement.prototype.scrollIntoView = () => {};

Object.defineProperty(window, 'matchMedia', {
  writable: true,
  value: vi.fn().mockImplementation((query: string) => ({
    matches: false,
    media: query,
    onchange: null,
    addListener: vi.fn(),
    removeListener: vi.fn(),
    addEventListener: vi.fn(),
    removeEventListener: vi.fn(),
    dispatchEvent: vi.fn(),
  })),
});

class ResizeObserver {
  observe() {}
  unobserve() {}
  disconnect() {}
}

window.ResizeObserver = ResizeObserver;

// Mantine Textarea(autosize)가 글꼴 로딩 이벤트를 듣는다(document.fonts). jsdom에는 없다 (2026-11-25, 31)
if (!('fonts' in document)) {
  Object.defineProperty(document, 'fonts', {
    value: { addEventListener: () => {}, removeEventListener: () => {}, ready: Promise.resolve() },
  });
}
