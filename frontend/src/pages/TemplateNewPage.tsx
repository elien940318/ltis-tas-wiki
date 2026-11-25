import { useEffect, useState } from 'react';
import { Button, Group, Loader, Paper, SimpleGrid, Stack, Tabs, TextInput, Title } from '@mantine/core';
import { useDebouncedValue, useMediaQuery } from '@mantine/hooks';
import { notifications } from '@mantine/notifications';
import { useQueryClient } from '@tanstack/react-query';
import { Link, useNavigate } from 'react-router';
import { ApiError } from '../api/client';
import { createTemplate, useRenderPreview, wikiKeys } from '../api/wiki';
import { QueryError } from '../components/QueryError';
import { MarkdownEditor } from '../markdown/MarkdownEditor';
import { MarkdownView } from '../markdown/MarkdownView';

// 새 템플릿 (34, 전에는 JSP /template, 옛 태그 편집기). 이름 + 마크다운 원문 편집기 + 서버 렌더링 미리보기.
// 편집기(CodeMirror)가 커서 이 화면을 열 때 불러온다(App.tsx). 첨부는 넣지 않는다(템플릿은 위키에 딸리지 않음).

const NAME_MAX = 100;

export function TemplateNewPage() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const wide = useMediaQuery('(min-width: 62em)');
  const [name, setName] = useState('');
  const [markdown, setMarkdown] = useState('');
  const [saving, setSaving] = useState(false);
  const [debounced] = useDebouncedValue(markdown, 500);
  const preview = useRenderPreview(debounced);
  const dirty = name.length > 0 || markdown.length > 0;

  useEffect(() => {
    if (!dirty) return;
    const warn = (event: BeforeUnloadEvent) => event.preventDefault();
    window.addEventListener('beforeunload', warn);
    return () => window.removeEventListener('beforeunload', warn);
  }, [dirty]);

  const save = async () => {
    setSaving(true);
    try {
      const { templateIdx } = await createTemplate(name.trim(), markdown);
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
    <Paper withBorder p="md" mih="60vh" style={{ overflow: 'auto' }} aria-label="미리보기 영역">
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
      <Title order={2}>새 템플릿</Title>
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
        <Button variant="default" component={Link} to="/templates">
          취소
        </Button>
        <Button
          loading={saving}
          disabled={name.trim().length === 0 || markdown.trim().length === 0}
          onClick={() => void save()}
        >
          저장
        </Button>
      </Group>
    </Stack>
  );
}
