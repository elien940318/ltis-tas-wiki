import { type ReactNode, useMemo, useRef } from 'react';
import { ActionIcon, Group, Menu, Tooltip } from '@mantine/core';
import {
  IconBinaryTree,
  IconBold,
  IconCode,
  IconFoldDown,
  IconHeading,
  IconInfoSquareRounded,
  IconItalic,
  IconLink,
  IconList,
  IconListCheck,
  IconListNumbers,
  IconPaperclip,
  IconQuote,
  IconSeparatorHorizontal,
  IconSourceCode,
  IconStrikethrough,
  IconTable,
} from '../icons';
import { notifications } from '@mantine/notifications';
import CodeMirror, { EditorView, type ReactCodeMirrorRef } from '@uiw/react-codemirror';
import { markdown, markdownLanguage } from '@codemirror/lang-markdown';
import { languages } from '@codemirror/language-data';
import {
  ALERT_TYPES,
  MERMAID_TEMPLATE,
  TABLE_TEMPLATE,
  alertBlock,
  codeBlock,
  detailsBlock,
  type Edit,
  type EditorState,
  heading,
  insertBlock,
  insertText,
  link,
  prefixLines,
  wrap,
} from './markdownCommands';
import { inCodeBlock, tableFromClipboard } from './tablePaste';

// 마크다운 원문 편집기 (R-016, 31). CodeMirror 6 + Mantine 툴바. 원문을 그대로 다룬다(원문 보존).
// 코드 블록 언어 강조는 @codemirror/language-data가 그 언어를 처음 만날 때 불러온다.
// 첨부(32): 툴바 "첨부", 파일 끌어 놓기, 이미지 붙여 넣기 → onFiles가 올리고 돌려준 문법을 그 자리에 넣는다.
// 63: onCursor로 커서 줄과 칸 안의 높이를 알린다(분할 보기의 미리보기 따라가기).
// 64: 툴바 "접기"(<details> 블록, R-063).
// 68: 엑셀·HTML 표를 붙여 넣으면 마크다운 표로 바꾼다(R-069, tablePaste.ts).

interface Props {
  value: string;
  onChange: (value: string) => void;
  height?: string;
  /** 파일을 올리고 본문에 넣을 글자를 돌려준다(32). 없으면 첨부 기능을 숨긴다 */
  onFiles?: (files: File[]) => Promise<string>;
  /**
   * 편집기에 포커스가 있을 때 커서가 움직이거나 내용이 바뀌면 부른다(63, 미리보기 따라가기).
   * line은 커서 줄(0부터), ratio는 편집기 보이는 칸에서 커서의 세로 위치(0~1)
   */
  onCursor?: (cursor: EditorCursor) => void;
}

export interface EditorCursor {
  line: number;
  ratio: number;
}

// 여러 번 바뀌어도 한 프레임에 한 번만 잰다(requestMeasure는 같은 key의 요청을 바꿔 넣는다)
const CURSOR_MEASURE = {};

/**
 * 68: 붙여 넣은 것이 표면 마크다운 표로 바꾸고 true. 코드 블록 안이거나 표가 아니면 false(기본 처리).
 * 원래 텍스트를 먼저 넣고 표로 바꾸는 변경을 따로 보낸다. 실행 취소 기록은 input.paste 변경을 앞 변경과 묶지 않으므로
 * Ctrl+Z 한 번에 원래 텍스트로 돌아간다.
 */
function pasteTable(view: EditorView, data: DataTransfer | null): boolean {
  if (!data) return false;
  const text = data.getData('text/plain');
  const html = data.getData('text/html');
  const sel = view.state.selection.main;
  if (inCodeBlock(view.state.doc.toString(), sel.from)) return false;
  const table = tableFromClipboard(html, text);
  if (!table) return false;
  const raw = text.length > 0 ? text : table;
  view.dispatch({
    changes: { from: sel.from, to: sel.to, insert: raw },
    selection: { anchor: sel.from + raw.length },
    userEvent: 'input.paste',
    scrollIntoView: true,
  });
  const edit = insertBlock({ doc: view.state.doc.toString(), from: sel.from, to: sel.from + raw.length }, table);
  view.dispatch({
    changes: { from: edit.from, to: edit.to, insert: edit.insert },
    selection: { anchor: edit.selFrom, head: edit.selTo },
    userEvent: 'input.paste',
    scrollIntoView: true,
  });
  notifications.show({ color: 'teal', message: '표를 마크다운 표로 바꿨습니다. 원래 글자로 되돌리려면 Ctrl+Z를 누르세요.' });
  return true;
}

export function MarkdownEditor({ value, onChange, height = '60vh', onFiles, onCursor }: Props) {
  const ref = useRef<ReactCodeMirrorRef>(null);
  const fileInput = useRef<HTMLInputElement>(null);
  const onFilesRef = useRef(onFiles);
  onFilesRef.current = onFiles;
  const onCursorRef = useRef(onCursor);
  onCursorRef.current = onCursor;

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

  /** 커서 줄과 칸 안의 높이를 onCursor로 알린다(63). 화면 위치는 업데이트 중에 읽을 수 없어 requestMeasure로 읽는다 */
  const reportCursor = (view: EditorView) => {
    if (!onCursorRef.current) return;
    view.requestMeasure({
      key: CURSOR_MEASURE,
      read: (v) => {
        const head = v.state.selection.main.head;
        const line = v.state.doc.lineAt(head).number - 1;
        let ratio = 0.3;
        try {
          const coords = v.coordsAtPos(head);
          const box = v.scrollDOM.getBoundingClientRect();
          if (coords && box.height > 0) ratio = Math.min(1, Math.max(0, (coords.top - box.top) / box.height));
        } catch {
          // 위치를 잴 수 없으면(화면 밖 등) 칸의 위쪽 1/3에 맞춘다
        }
        return { line, ratio };
      },
      write: (cursor) => onCursorRef.current?.(cursor),
    });
  };

  const extensions = useMemo(
    () => [
      markdown({ base: markdownLanguage, codeLanguages: languages }),
      EditorView.lineWrapping,
      // 입력 영역(contenteditable)의 이름. 화면 낭독기와 브라우저 확인 도구가 이것으로 찾는다
      EditorView.contentAttributes.of({ 'aria-label': '본문(마크다운)' }),
      // 63: 커서 위치를 알린다. 커서가 그대로인 줄을 다시 눌러도(미리보기를 직접 스크롤한 뒤) 알린다
      EditorView.updateListener.of((update) => {
        if (!update.view.hasFocus) return;
        if (update.selectionSet || update.docChanged || update.focusChanged) reportCursor(update.view);
      }),
      EditorView.domEventHandlers({
        drop(event, view) {
          const files = Array.from(event.dataTransfer?.files ?? []);
          if (files.length === 0 || !onFilesRef.current) return false;
          event.preventDefault();
          const pos = view.posAtCoords({ x: event.clientX, y: event.clientY }) ?? undefined;
          void insertFilesRef.current(files, pos);
          return true;
        },
        mouseup(_event, view) {
          reportCursor(view);
          return false;
        },
        paste(event, view) {
          // 68: 표(엑셀 탭 텍스트·HTML 표)는 마크다운 표로. 엑셀은 그림도 함께 넣으므로 파일 업로드보다 먼저 본다
          if (pasteTable(view, event.clipboardData)) {
            event.preventDefault();
            return true;
          }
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

  // 101(R-101 D안): 도구는 아이콘 단추. 이름(aria-label)은 그대로이고 마우스를 올리면 이름이 뜬다
  const icon = (Icon: typeof IconBold) => <Icon size={16} stroke={1.8} />;
  const tool = (glyph: ReactNode, title: string, command: (state: EditorState) => Edit) => (
    <Tooltip key={title} label={title}>
      <ActionIcon size={28} variant="subtle" color="gray" aria-label={title} onClick={() => run(command)}>
        {glyph}
      </ActionIcon>
    </Tooltip>
  );
  const sep = (key: string) => <span key={key} className="tw-tool-sep" aria-hidden />;

  return (
    <div>
      <Group gap={2} mb={6} role="toolbar" aria-label="서식" className="tw-toolbar">
        {tool(icon(IconBold), '굵게', (s) => wrap(s, '**', '**', '굵은 글자'))}
        {tool(icon(IconItalic), '기울임', (s) => wrap(s, '*', '*', '기울인 글자'))}
        {tool(icon(IconStrikethrough), '취소선', (s) => wrap(s, '~~', '~~', '취소한 글자'))}
        <Menu position="bottom-start">
          <Menu.Target>
            <ActionIcon size={28} variant="subtle" color="gray" title="제목" aria-label="제목">
              {icon(IconHeading)}
            </ActionIcon>
          </Menu.Target>
          <Menu.Dropdown>
            {[1, 2, 3].map((level) => (
              <Menu.Item key={level} onClick={() => run((s) => heading(s, level))}>
                제목 {level}
              </Menu.Item>
            ))}
          </Menu.Dropdown>
        </Menu>
        {sep('s1')}
        {tool(icon(IconLink), '링크', link)}
        {tool(icon(IconCode), '인라인 코드', (s) => wrap(s, '`', '`', '코드'))}
        {tool(icon(IconSourceCode), '코드 블록', codeBlock)}
        {tool(icon(IconQuote), '인용', (s) => prefixLines(s, '> '))}
        {sep('s2')}
        {tool(icon(IconList), '목록', (s) => prefixLines(s, '- '))}
        {tool(icon(IconListNumbers), '번호 목록', (s) => prefixLines(s, (i) => `${i + 1}. `))}
        {tool(icon(IconListCheck), '작업 목록', (s) => prefixLines(s, '- [ ] '))}
        {tool(icon(IconTable), '표', (s) => insertBlock(s, TABLE_TEMPLATE, '제목'))}
        {sep('s3')}
        <Menu position="bottom-start">
          <Menu.Target>
            <ActionIcon size={28} variant="subtle" color="gray" title="알림 블록" aria-label="알림 블록">
              {icon(IconInfoSquareRounded)}
            </ActionIcon>
          </Menu.Target>
          <Menu.Dropdown>
            {ALERT_TYPES.map((a) => (
              <Menu.Item key={a.type} onClick={() => run((s) => alertBlock(s, a.type))}>
                {a.label} ({a.type})
              </Menu.Item>
            ))}
          </Menu.Dropdown>
        </Menu>
        {tool(icon(IconBinaryTree), 'Mermaid 다이어그램', (s) => insertBlock(s, MERMAID_TEMPLATE))}
        {tool(icon(IconFoldDown), '접기 블록', detailsBlock)}
        {tool(icon(IconSeparatorHorizontal), '가로줄', (s) => insertBlock(s, '---'))}
        {onFiles && (
          <>
            {sep('s4')}
            <Tooltip label="첨부·이미지 (끌어 놓기·붙여 넣기도 됩니다)">
              <ActionIcon size={28} variant="subtle" color="gray" aria-label="첨부" onClick={() => fileInput.current?.click()}>
                {icon(IconPaperclip)}
              </ActionIcon>
            </Tooltip>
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
