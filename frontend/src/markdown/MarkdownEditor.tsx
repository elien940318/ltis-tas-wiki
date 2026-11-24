import { useRef } from 'react';
import { Button, Group, Menu } from '@mantine/core';
import CodeMirror, { EditorView, type ReactCodeMirrorRef } from '@uiw/react-codemirror';
import { markdown, markdownLanguage } from '@codemirror/lang-markdown';
import { languages } from '@codemirror/language-data';
import {
  ALERT_TYPES,
  MERMAID_TEMPLATE,
  TABLE_TEMPLATE,
  alertBlock,
  codeBlock,
  type Edit,
  type EditorState,
  heading,
  insertBlock,
  link,
  prefixLines,
  wrap,
} from './markdownCommands';

// 마크다운 원문 편집기 (R-016, 31). CodeMirror 6 + Mantine 툴바. 원문을 그대로 다룬다(원문 보존).
// 코드 블록 언어 강조는 @codemirror/language-data가 그 언어를 처음 만날 때 불러온다.

const extensions = [
  markdown({ base: markdownLanguage, codeLanguages: languages }),
  EditorView.lineWrapping,
  // 입력 영역(contenteditable)의 이름. 화면 낭독기와 브라우저 확인 도구가 이것으로 찾는다
  EditorView.contentAttributes.of({ 'aria-label': '본문(마크다운)' }),
];

interface Props {
  value: string;
  onChange: (value: string) => void;
  height?: string;
}

export function MarkdownEditor({ value, onChange, height = '60vh' }: Props) {
  const ref = useRef<ReactCodeMirrorRef>(null);

  const run = (command: (state: EditorState) => Edit) => {
    const view = ref.current?.view;
    if (!view) return;
    const sel = view.state.selection.main;
    const edit = command({ doc: view.state.doc.toString(), from: sel.from, to: sel.to });
    view.dispatch({
      changes: { from: edit.from, to: edit.to, insert: edit.insert },
      selection: { anchor: edit.selFrom, head: edit.selTo },
      scrollIntoView: true,
    });
    view.focus();
  };

  const tool = (label: string, title: string, command: (state: EditorState) => Edit) => (
    <Button key={title} size="compact-sm" variant="default" title={title} aria-label={title} onClick={() => run(command)}>
      {label}
    </Button>
  );

  return (
    <div>
      <Group gap={4} mb={6} role="toolbar" aria-label="서식">
        {tool('B', '굵게', (s) => wrap(s, '**', '**', '굵은 글자'))}
        {tool('I', '기울임', (s) => wrap(s, '*', '*', '기울인 글자'))}
        {tool('S', '취소선', (s) => wrap(s, '~~', '~~', '취소한 글자'))}
        <Menu position="bottom-start">
          <Menu.Target>
            <Button size="compact-sm" variant="default" title="제목" aria-label="제목">
              H
            </Button>
          </Menu.Target>
          <Menu.Dropdown>
            {[1, 2, 3].map((level) => (
              <Menu.Item key={level} onClick={() => run((s) => heading(s, level))}>
                제목 {level}
              </Menu.Item>
            ))}
          </Menu.Dropdown>
        </Menu>
        {tool('링크', '링크', link)}
        {tool('`코드`', '인라인 코드', (s) => wrap(s, '`', '`', '코드'))}
        {tool('코드 블록', '코드 블록', codeBlock)}
        {tool('인용', '인용', (s) => prefixLines(s, '> '))}
        {tool('• 목록', '목록', (s) => prefixLines(s, '- '))}
        {tool('1. 목록', '번호 목록', (s) => prefixLines(s, (i) => `${i + 1}. `))}
        {tool('☐ 할 일', '작업 목록', (s) => prefixLines(s, '- [ ] '))}
        {tool('표', '표', (s) => insertBlock(s, TABLE_TEMPLATE, '제목'))}
        <Menu position="bottom-start">
          <Menu.Target>
            <Button size="compact-sm" variant="default" title="알림 블록" aria-label="알림 블록">
              알림
            </Button>
          </Menu.Target>
          <Menu.Dropdown>
            {ALERT_TYPES.map((a) => (
              <Menu.Item key={a.type} onClick={() => run((s) => alertBlock(s, a.type))}>
                {a.label} ({a.type})
              </Menu.Item>
            ))}
          </Menu.Dropdown>
        </Menu>
        {tool('다이어그램', 'Mermaid 다이어그램', (s) => insertBlock(s, MERMAID_TEMPLATE))}
        {tool('―', '가로줄', (s) => insertBlock(s, '---'))}
      </Group>
      <CodeMirror
        ref={ref}
        value={value}
        onChange={onChange}
        extensions={extensions}
        height={height}
        basicSetup={{ foldGutter: false, highlightActiveLine: false }}
      />
    </div>
  );
}
