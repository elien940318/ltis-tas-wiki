import type { KeyboardEvent, ReactNode } from 'react';
import { ActionIcon, Button, Code, Group, Paper, Table, Text } from '@mantine/core';

// 마크다운 활용 안내 창 (87, R-090). 헤더 "마크다운 활용"으로 여는 오른쪽 보조 영역.
// 모달이 아니다: 뒤를 어둡게 하지 않고 포커스를 가두지 않아 연 채로 편집기에 쓸 수 있다. 닫기 단추·창 안의 Esc로 닫는다.
// 내용은 서버 렌더러(MarkdownRenderer 확장·알림)와 새니타이저 허용 목록(MarkdownHtmlPolicy), 코드 강조 언어(markdown/highlight.ts)가 지원하는 것만 적는다.
// 예시는 JSX 글자로만 넣는다(dangerouslySetInnerHTML 없음).

export const MARKDOWN_GUIDE_ID = 'markdown-guide';

type Row = { src: string; result: ReactNode };

const HEADING_SIZES = [26, 22, 19, 17, 15, 14];

const HEADINGS: Row[] = HEADING_SIZES.map((size, i) => {
  const level = i + 1;
  return {
    src: `${'#'.repeat(level)} 제목${level}`,
    result: (
      <Text span fw={700} fz={size} lh={1.3}>
        제목{level} <Text span fz="xs" c="dimmed" fw={400}>(h{level})</Text>
      </Text>
    ),
  };
});

const TEXT_STYLES: Row[] = [
  { src: '**굵게**', result: <strong>굵게</strong> },
  { src: '*기울임*', result: <em>기울임</em> },
  { src: '***굵게 기울임***', result: <strong><em>굵게 기울임</em></strong> },
  { src: '~~취소선~~', result: <s>취소선</s> },
  { src: '<u>밑줄</u>', result: <u>밑줄</u> },
  { src: 'H<sub>2</sub>O, x<sup>2</sup>', result: <>H<sub>2</sub>O, x<sup>2</sup></> },
  { src: '`코드`', result: <Code>코드</Code> },
];

const BLOCKS: Row[] = [
  { src: '- 항목\n  - 하위 항목(띄어쓰기 2칸)', result: <ul style={{ margin: 0, paddingLeft: 18 }}><li>항목<ul style={{ paddingLeft: 18 }}><li>하위 항목</li></ul></li></ul> },
  { src: '1. 번호 목록\n2. 두 번째', result: <ol style={{ margin: 0, paddingLeft: 18 }}><li>번호 목록</li><li>두 번째</li></ol> },
  { src: '- [ ] 할 일\n- [x] 끝난 일', result: <>☐ 할 일<br />☑ 끝난 일</> },
  { src: '[네이버](https://www.naver.com)', result: <Text span c="blue" td="underline">네이버</Text> },
  { src: 'https://www.naver.com', result: <>주소만 써도 자동 링크</> },
  { src: '![설명](이미지 주소)', result: <>이미지 (툴바 "첨부"로 올리면 주소가 자동으로 들어감)</> },
  { src: '> 인용할 내용', result: <Text span c="dimmed" style={{ borderLeft: '3px solid var(--mantine-color-gray-4)', paddingLeft: 8 }}>인용할 내용</Text> },
  { src: '```java\nint a = 1;\n```', result: <>언어 이름을 쓰면 색으로 강조</> },
  { src: '| 왼쪽 | 가운데 | 오른쪽 |\n|:---|:---:|---:|\n| 가 | 나 | 다 |', result: <>표 (<Code>:</Code>로 칸 정렬)</> },
  { src: '---', result: <>가로줄</> },
  { src: '\\*별표\\*', result: <>*별표* (기호를 글자 그대로)</> },
];

const WIKI_ONLY: Row[] = [
  { src: '> [!NOTE]\n> 참고할 내용', result: <>알림 상자 (툴바 "알림")</> },
  { src: '```mermaid\nflowchart TD\n    시작 --> 처리\n    처리 --> 끝\n```', result: <>다이어그램 (툴바 "다이어그램", Mermaid). 보기 화면에서 그림으로 그려짐</> },
  { src: '<details><summary>제목</summary>\n\n접힌 내용\n\n</details>', result: <>▸ 제목 — 누르면 펼쳐짐 (툴바 "접기")</> },
  { src: '본문 문장[^1]\n\n[^1]: 각주 내용', result: <>본문 문장<sup>1</sup> — 글 아래에 각주</> },
];

function GuideTable({ rows, label }: { rows: Row[]; label: string }) {
  return (
    <Table withTableBorder withColumnBorders verticalSpacing={4} horizontalSpacing={6} fz="xs" aria-label={label} layout="fixed">
      <Table.Thead>
        <Table.Tr>
          <Table.Th w="55%">입력</Table.Th>
          <Table.Th>결과</Table.Th>
        </Table.Tr>
      </Table.Thead>
      <Table.Tbody>
        {rows.map((r) => (
          <Table.Tr key={r.src}>
            <Table.Td>
              <Code block style={{ whiteSpace: 'pre-wrap', wordBreak: 'break-all', background: 'transparent', padding: 0 }}>
                {r.src}
              </Code>
            </Table.Td>
            <Table.Td>{r.result}</Table.Td>
          </Table.Tr>
        ))}
      </Table.Tbody>
    </Table>
  );
}

function Section({ id, title, children }: { id: string; title: string; children: ReactNode }) {
  return (
    <section id={id} aria-labelledby={`${id}-title`} style={{ scrollMarginTop: 8 }}>
      <Text id={`${id}-title`} component="h3" fw={700} fz="sm" c="blue.7" mt="md" mb={6}>
        {title}
      </Text>
      {children}
    </section>
  );
}

function Note({ children }: { children: ReactNode }) {
  return (
    <Text fz="xs" c="dimmed" mt={4}>
      {children}
    </Text>
  );
}

function jump(id: string) {
  document.getElementById(id)?.scrollIntoView?.({ block: 'start', behavior: 'smooth' });
}

export function MarkdownGuide({ opened, onClose }: { opened: boolean; onClose: () => void }) {
  if (!opened) return null;
  const onKeyDown = (e: KeyboardEvent) => {
    if (e.key === 'Escape') {
      e.stopPropagation();
      onClose();
    }
  };
  return (
    <Paper
      component="aside"
      id={MARKDOWN_GUIDE_ID}
      aria-labelledby={`${MARKDOWN_GUIDE_ID}-title`}
      radius={0}
      shadow="xl"
      withBorder
      onKeyDown={onKeyDown}
      style={{ position: 'fixed', top: 0, right: 0, bottom: 0, width: 'min(400px, 100vw)', zIndex: 300, display: 'flex', flexDirection: 'column' }}
    >
      <Group justify="space-between" wrap="nowrap" px="md" py="sm" style={{ background: '#47a4d7', color: '#fff' }}>
        <Text id={`${MARKDOWN_GUIDE_ID}-title`} component="h2" fw={700} fz="md" m={0}>
          마크다운 활용 안내
        </Text>
        <ActionIcon variant="transparent" c="white" aria-label="마크다운 활용 안내 닫기" onClick={onClose}>
          ✕
        </ActionIcon>
      </Group>
      <div style={{ overflowY: 'auto', padding: '8px 16px 24px', flex: 1 }}>
        <Text fz="xs" c="dimmed">
          위키 본문은 마크다운으로 씁니다. 편집기 위 툴바 단추를 눌러도 같은 문법이 들어갑니다. 이 창을 연 채로 글을 쓸 수 있습니다.
        </Text>
        <Group gap={6} mt="xs">
          <Button size="compact-xs" variant="light" onClick={() => jump('markdown-guide-basic')}>
            기본 문법
          </Button>
          <Button size="compact-xs" variant="light" onClick={() => jump('markdown-guide-wiki')}>
            이 위키 전용
          </Button>
        </Group>

        <Section id="markdown-guide-basic" title="기본 문법">
          <Text fz="xs" fw={700} mb={4}>
            제목 (<Code>#</Code> 개수가 많을수록 작아짐)
          </Text>
          <GuideTable rows={HEADINGS} label="제목" />
          <Note>
            <Code>#</Code> 뒤에 띄어쓰기가 있어야 제목이 됩니다(<Code>#제목</Code>은 일반 글). 제목이 2개 이상이면 위키 보기 화면 오른쪽에 목차가 자동으로 생깁니다.
          </Note>

          <Text fz="xs" fw={700} mt="sm" mb={4}>
            글자 꾸미기
          </Text>
          <GuideTable rows={TEXT_STYLES} label="글자 꾸미기" />

          <Text fz="xs" fw={700} mt="sm" mb={4}>
            문단과 줄바꿈
          </Text>
          <Note>
            줄을 한 번만 바꾸면 화면에서는 이어서 붙습니다. 문단을 나누려면 빈 줄을 하나 둡니다. 같은 문단 안에서 줄만 바꾸려면 줄 끝에 <Code>\</Code>를 붙입니다.
          </Note>

          <Text fz="xs" fw={700} mt="sm" mb={4}>
            목록·링크·인용·코드·표
          </Text>
          <GuideTable rows={BLOCKS} label="목록·링크·인용·코드·표" />
          <Note>코드 강조 언어: java, sql, xml, javascript, typescript, json, yaml, bash, properties, python</Note>
        </Section>

        <Section id="markdown-guide-wiki" title="이 위키 전용">
          <GuideTable rows={WIKI_ONLY} label="이 위키 전용" />
          <Note>
            알림 종류: <Code>NOTE</Code>(참고), <Code>TIP</Code>(팁), <Code>IMPORTANT</Code>(중요), <Code>WARNING</Code>(경고), <Code>CAUTION</Code>(주의)
          </Note>
          <Note>첨부: 툴바 "첨부"로 파일을 올리면 본문에 링크가 들어갑니다. 이미지는 본문에 바로 보입니다.</Note>
        </Section>
      </div>
    </Paper>
  );
}
