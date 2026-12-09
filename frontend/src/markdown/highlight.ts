// 보기 화면 코드 강조 (69, R-070 페르소나 검토 D3). MarkdownView가 코드 블록이 있을 때만 import()로 불러온다.
// 서버 html(새니타이즈됨)의 코드 글자를 textContent로 읽어 highlight.js로 강조한 값을 그 코드 요소에 넣는다.
// highlight.js는 글자를 이스케이프하고 강조 <span>만 붙이므로 코드 안의 HTML 글자는 글자로만 보인다.
// 이것이 MarkdownView 밖에서 HTML을 넣는 유일한 예외다(CLAUDE.md React 규칙, runtime-architecture "마크다운 위키").
import hljs from 'highlight.js/lib/core';
import java from 'highlight.js/lib/languages/java';
import sql from 'highlight.js/lib/languages/sql';
import xml from 'highlight.js/lib/languages/xml';
import javascript from 'highlight.js/lib/languages/javascript';
import typescript from 'highlight.js/lib/languages/typescript';
import json from 'highlight.js/lib/languages/json';
import yaml from 'highlight.js/lib/languages/yaml';
import bash from 'highlight.js/lib/languages/bash';
import properties from 'highlight.js/lib/languages/properties';
import python from 'highlight.js/lib/languages/python';

// 사용자 결정(2026-12-09): 이 언어들만. 언어를 적지 않은 블록은 자동 감지하지 않는다
hljs.registerLanguage('java', java);
hljs.registerLanguage('sql', sql);
hljs.registerLanguage('xml', xml);
hljs.registerLanguage('javascript', javascript);
hljs.registerLanguage('typescript', typescript);
hljs.registerLanguage('json', json);
hljs.registerLanguage('yaml', yaml);
hljs.registerLanguage('bash', bash);
hljs.registerLanguage('properties', properties);
hljs.registerLanguage('python', python);
hljs.registerAliases(['shell', 'console'], { languageName: 'bash' });

const DONE = 'data-highlighted';

function escapeText(value: string): string {
  return value.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
}

/**
 * diff 줄마다 배경색 클래스(+ 추가, - 삭제, @@ 위치). 글자는 이스케이프한다.
 * 줄 끝 줄바꿈은 줄 안에 둔다: 복사(textContent)하면 원래 글자와 같고, 빈 줄도 한 줄 높이로 보인다
 */
export function diffLines(text: string): string {
  const lines = text.split('\n');
  return lines
    .map((line, i) => {
      const kind = line.startsWith('@@') ? 'diff-hunk' : line.startsWith('+') ? 'diff-add' : line.startsWith('-') ? 'diff-del' : '';
      return `<span class="diff-line${kind ? ' ' + kind : ''}">${escapeText(line)}${i < lines.length - 1 ? '\n' : ''}</span>`;
    })
    .join('');
}

/** code 요소의 언어 이름(class="language-…"). 없으면 null */
export function languageOf(code: Element): string | null {
  const m = /(?:^|\s)language-([A-Za-z0-9_+#.-]+)/.exec(code.className);
  return m ? m[1].toLowerCase() : null;
}

/**
 * Mermaid가 아닌 코드 블록마다 한 번: 정한 언어는 강조, diff는 줄 색, 그 밖은 글자 그대로.
 * 블록 오른쪽 위에 언어 이름과 "복사" 버튼(화면 전용, 내보내기에서 뺀다)을 붙인다.
 */
export function highlightCodeBlocks(container: HTMLElement): void {
  container.querySelectorAll<HTMLElement>('pre > code').forEach((code) => {
    const pre = code.parentElement as HTMLElement;
    if (pre.hasAttribute(DONE)) return;
    const lang = languageOf(code);
    if (lang === 'mermaid') return;
    pre.setAttribute(DONE, '');
    pre.classList.add('code-block');
    // 서버는 코드 글자 끝에 줄바꿈을 하나 붙인다. 빼야 블록 아래에 빈 줄이 생기지 않고 복사한 글자도 깔끔하다
    const text = (code.textContent ?? '').replace(/\n$/, '');
    if (lang === 'diff') {
      code.innerHTML = diffLines(text);
      code.classList.add('hljs');
    } else if (lang && hljs.getLanguage(lang)) {
      code.innerHTML = hljs.highlight(text, { language: lang, ignoreIllegals: true }).value;
      code.classList.add('hljs');
    } else {
      code.textContent = text;
    }
    if (lang) {
      const label = document.createElement('span');
      label.className = 'code-lang';
      label.textContent = lang;
      pre.appendChild(label);
    }
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'code-copy';
    button.textContent = '복사';
    button.setAttribute('aria-label', '코드 복사');
    pre.appendChild(button);
  });
}
