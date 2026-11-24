import { useMemo, useRef } from 'react';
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
  insertText,
  link,
  prefixLines,
  wrap,
} from './markdownCommands';

// 마크다운 원문 편집기 (R-016, 31). CodeMirror 6 + Mantine 툴바. 원문을 그대로 다룬다(원문 보존).
// 코드 블록 언어 강조는 @codemirror/language-data가 그 언어를 처음 만날 때 불러온다.
// 첨부(32): 툴바 "첨부", 파일 끌어 놓기, 이미지 붙여 넣기 → onFiles가 올리고 돌려준 문법을 그 자리에 넣는다.

interface Props {
  value: string;
  onChange: (value: string) => void;
  height?: string;
  /** 파일을 올리고 본문에 넣을 글자를 돌려준다(32). 없으면 첨부 기능을 숨긴다 */
  onFiles?: (files: File[]) => Promise<string>;
}

export function MarkdownEditor({ value, onChange, height = '60vh', onFiles }: Props) {
  const ref = useRef<ReactCodeMirrorRef>(null);
  const fileInput = useRef<HTMLInputElement>(null);
  const onFilesRef = useRef(onFiles);
  onFilesRef.current = onFiles;

  const apply = (view: EditorView, edit: Edit) => {
    view.dispatch({
      changes: { from: edit.from, to: edit.to, insert: edit.insert },
      selection: { anchor: edit.selFrom, head: edit.selTo },
      scrollIntoView: true,
    });
    view.focus();
  };

  const run = (command: (state: EditorState) => Edit) => {
    const view = ref.current?.view;
    if (!view) return;
    const sel = view.state.selection.main;
    apply(view, command({ doc: view.state.doc.toString(), from: sel.from, to: sel.to }));
  };

  /** 파일을 올리고 pos(없으면 지금 선택)에 넣는다 */
  const insertFiles = async (files: File[], pos?: number) => {
    const handler = onFilesRef.current;
    const view = ref.current?.view;
    if (!handler || !view || files.length === 0) return;
    const text = await handler(files);
    if (!text) return;
    const sel = view.state.selection.main;
    const from = pos ?? sel.from;
    const to = pos ?? sel.to;
    apply(view, insertText({ doc: view.state.doc.toString(), from, to }, text));
  };
  const insertFilesRef = useRef(insertFiles);
  insertFilesRef.current = insertFiles;

  const extensions = useMemo(
    () => [
      markdown({ base: markdownLanguage, codeLanguages: languages }),
      EditorView.lineWrapping,
      // 입력 영역(contenteditable)의 이름. 화면 낭독기와 브라우저 확인 도구가 이것으로 찾는다
      EditorView.contentAttributes.of({ 'aria-label': '본문(마크다운)' }),
      EditorView.domEventHandlers({
        drop(event, view) {
          const files = Array.from(event.dataTransfer?.files ?? []);
          if (files.length === 0 || !onFilesRef.current) return false;
          event.preventDefault();
          const pos = view.posAtCoords({ x: event.clientX, y: event.clientY }) ?? undefined;
          void insertFilesRef.current(files, pos);
          return true;
        },
        paste(event) {
          const files = Array.from(event.clipboardData?.files ?? []);
          if (files.length === 0 || !onFilesRef.current) return false;
          event.preventDefault();
          void insertFilesRef.current(files);
          return true;
        },
      }),
    ],
    [],
  );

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
        {onFiles && (
          <>
            <Button
              size="compact-sm"
              variant="default"
              title="첨부·이미지 (끌어 놓기·붙여 넣기도 됩니다)"
              aria-label="첨부"
              onClick={() => fileInput.current?.click()}
            >
              첨부
            </Button>
            <input
              ref={fileInput}
              type="file"
              multiple
              hidden
              aria-label="첨부 파일 고르기"
              onChange={(e) => {
                const files = Array.from(e.currentTarget.files ?? []);
                e.currentTarget.value = '';
                void insertFiles(files);
              }}
            />
          </>
        )}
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
