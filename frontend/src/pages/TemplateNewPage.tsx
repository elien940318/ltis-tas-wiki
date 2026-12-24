import { useEffect, useState } from 'react';
import { Alert, Anchor, Button, Group, Loader, Paper, SimpleGrid, Stack, Tabs, TextInput } from '@mantine/core';
import { useDebouncedValue, useMediaQuery } from '@mantine/hooks';
import { notifications } from '@mantine/notifications';
import { useQueryClient } from '@tanstack/react-query';
import { Link, useNavigate, useParams } from 'react-router';
import { ApiError } from '../api/client';
import { createTemplate, updateTemplate, useRenderPreview, useTemplate, wikiKeys } from '../api/wiki';
import { QueryError } from '../components/QueryError';
import { MarkdownEditor } from '../markdown/MarkdownEditor';
import { MarkdownView } from '../markdown/MarkdownView';
import { NotFoundPage } from './NotFoundPage';
import { PageHeader } from '../components/PageHeader';

// 새 템플릿(34, 전에는 JSP /template, 옛 태그 편집기)과 템플릿 수정(81, R-082). 이름 + 마크다운 원문 편집기 + 서버 렌더링 미리보기.
// 편집기(CodeMirror)가 커서 이 화면을 열 때 불러온다(App.tsx). 첨부는 넣지 않는다(템플릿은 위키에 딸리지 않음).
// 수정은 작성자·관리자만(서버가 canEdit로 알려 주고 PUT에서 다시 검사한다).

const NAME_MAX = 100;

export function TemplateNewPage() {
  return <TemplateForm heading="새 템플릿" cancelTo="/templates" save={(name, markdown) => createTemplate(name, markdown)} />;
}

export function TemplateEditPage() {
  const { templateIdx } = useParams();
  const idx = Number(templateIdx);
  if (!Number.isInteger(idx) || idx <= 0) return <NotFoundPage />;
  return <TemplateEdit idx={idx} />;
}

function TemplateEdit({ idx }: { idx: number }) {
  const template = useTemplate(idx);
  if (template.isPending) return <Loader aria-label="불러오는 중" />;
  if (template.isError) return <QueryError error={template.error} onRetry={() => void template.refetch()} />;
  if (!template.data.canEdit) {
    return (
      <Stack gap="sm">
        <PageHeader title="템플릿 수정" />
        <Alert color="yellow" title="이 템플릿을 고칠 권한이 없습니다">
          템플릿은 만든 사람과 관리자만 고칠 수 있습니다.
        </Alert>
        <Anchor component={Link} to={`/templates/${idx}`} size="sm">
          템플릿 보기로
        </Anchor>
      </Stack>
    );
  }
  return (
    <TemplateForm
      heading="템플릿 수정"
      initialName={template.data.name}
      initialMarkdown={template.data.markdown}
      cancelTo={`/templates/${idx}`}
      save={(name, markdown) => updateTemplate(idx, name, markdown)}
    />
  );
}

interface TemplateFormProps {
  heading: string;
  initialName?: string;
  initialMarkdown?: string;
  cancelTo: string;
  save: (name: string, markdown: string) => Promise<{ templateIdx: number }>;
}

/** 이름·원문 편집과 미리보기. 저장하면 템플릿 보기로 간다 */
function TemplateForm({ heading, initialName = '', initialMarkdown = '', cancelTo, save }: TemplateFormProps) {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const wide = useMediaQuery('(min-width: 62em)');
  const [name, setName] = useState(initialName);
  const [markdown, setMarkdown] = useState(initialMarkdown);
  const [saving, setSaving] = useState(false);
  const [debounced] = useDebouncedValue(markdown, 500);
  const preview = useRenderPreview(debounced);
  const dirty = name !== initialName || markdown !== initialMarkdown;

  useEffect(() => {
    if (!dirty) return;
    const warn = (event: BeforeUnloadEvent) => event.preventDefault();
    window.addEventListener('beforeunload', warn);
    return () => window.removeEventListener('beforeunload', warn);
  }, [dirty]);

  const submit = async () => {
    setSaving(true);
    try {
      const { templateIdx } = await save(name.trim(), markdown);
      await queryClient.invalidateQueries({ queryKey: wikiKeys.templates });
      notifications.show({ color: 'teal', message: '템플릿을 저장했습니다.' });
      navigate(`/templates/${templateIdx}`);
    } catch (error) {
      notifications.show({
        color: 'red',
        title: '저장하지 못했습니다',
        message: error instanceof ApiError ? error.message : '다시 시도하세요.',
      });
    } finally {
      setSaving(false);
    }
  };

  const editor = <MarkdownEditor value={markdown} onChange={setMarkdown} />;
  const previewPane = (
    <Paper withBorder p="md" h="60vh" style={{ overflow: 'auto' }} aria-label="미리보기 영역">
      {debounced.trim().length === 0 ? null : preview.isError ? (
        <QueryError error={preview.error} />
      ) : preview.data ? (
        <MarkdownView html={preview.data.html} label="미리보기" />
      ) : (
        <Loader size="sm" aria-label="미리보기를 만드는 중" />
      )}
    </Paper>
  );

  return (
    <Stack gap="sm">
      <PageHeader title={heading} crumbs={[<Link key="t" to="/templates">템플릿</Link>]} />
      <TextInput
        label="템플릿 이름"
        required
        value={name}
        maxLength={NAME_MAX}
        onChange={(e) => setName(e.currentTarget.value)}
      />
      {wide ? (
        <SimpleGrid cols={2}>
          {editor}
          {previewPane}
        </SimpleGrid>
      ) : (
        <Tabs defaultValue="edit" keepMounted>
          <Tabs.List>
            <Tabs.Tab value="edit">편집</Tabs.Tab>
            <Tabs.Tab value="preview">미리보기</Tabs.Tab>
          </Tabs.List>
          <Tabs.Panel value="edit" pt="xs">
            {editor}
          </Tabs.Panel>
          <Tabs.Panel value="preview" pt="xs">
            {previewPane}
          </Tabs.Panel>
        </Tabs>
      )}
      <Group justify="flex-end">
        <Button variant="default" component={Link} to={cancelTo}>
          취소
        </Button>
        <Button
          loading={saving}
          disabled={name.trim().length === 0 || markdown.trim().length === 0}
          onClick={() => void submit()}
        >
          저장
        </Button>
      </Group>
    </Stack>
  );
}
