import { useState } from 'react';
import { Anchor, Button, Group, Loader, Modal, Paper, Stack, Table, Text } from '@mantine/core';
import { notifications } from '@mantine/notifications';
import { useQueryClient } from '@tanstack/react-query';
import { Link, useNavigate, useParams } from 'react-router';
import { ApiError } from '../api/client';
import { deleteTemplate, useRenderPreview, useTemplate, useTemplates, wikiKeys, type TemplateSummary } from '../api/wiki';
import { ListPager, useClientPaging } from '../components/ListPager';
import { QueryError } from '../components/QueryError';
import { NotFoundPage } from './NotFoundPage';
import { MarkdownView } from '../markdown/MarkdownView';
import { PageHeader } from '../components/PageHeader';
import { IconPlus } from '../icons';

// 템플릿 목록·보기 (34, 전에는 JSP /template/list·/template/view). 마크다운 템플릿만(32 API).
// 작성·수정 화면은 편집기가 커서 따로(TemplateNewPage, 지연 로딩). 지우기·고치기는 작성자·관리자(서버가 canDelete·canEdit로 알려 줌, 81).

function errorMessage(error: unknown) {
  return error instanceof ApiError ? error.message : '다시 시도하세요.';
}

type Target = Pick<TemplateSummary, 'templateIdx' | 'name'>;

/** 지우기 확인 창. 지운 뒤 onDone */
function useDeleteConfirm(onDone: () => void) {
  const queryClient = useQueryClient();
  const [target, setTarget] = useState<Target | null>(null);
  const [busy, setBusy] = useState(false);

  const confirm = async () => {
    if (!target) return;
    setBusy(true);
    try {
      await deleteTemplate(target.templateIdx);
      // 목록만 다시 읽는다(지운 템플릿의 보기 쿼리를 다시 읽으면 404가 잠깐 보인다)
      await queryClient.invalidateQueries({ queryKey: wikiKeys.templates, exact: true });
      notifications.show({ color: 'teal', message: `"${target.name}" 템플릿을 지웠습니다.` });
      setTarget(null);
      onDone();
    } catch (error) {
      notifications.show({ color: 'red', title: '지우지 못했습니다', message: errorMessage(error) });
    } finally {
      setBusy(false);
    }
  };

  const modal = (
    <Modal opened={target !== null} onClose={() => setTarget(null)} title="템플릿 삭제" centered>
      <Stack>
        <Text>"{target?.name}" 템플릿을 지울까요?</Text>
        <Group justify="flex-end">
          <Button variant="default" onClick={() => setTarget(null)}>
            취소
          </Button>
          <Button color="red" loading={busy} onClick={() => void confirm()}>
            지우기
          </Button>
        </Group>
      </Stack>
    </Modal>
  );
  return { ask: setTarget, modal };
}

export function TemplatesPage() {
  const templates = useTemplates();
  const paging = useClientPaging(templates.data);
  const del = useDeleteConfirm(() => {});

  return (
    <Stack gap="lg">
      <PageHeader
        title="템플릿 목록"
        description='위키를 쓸 때 편집 화면의 "템플릿" 메뉴에서 골라 본문에 넣습니다.'
        actions={
          <Button component={Link} to="/templates/new" size="sm" leftSection={<IconPlus size={15} stroke={1.8} />}>
            새 템플릿
          </Button>
        }
      />
      {templates.isPending ? (
        <Loader aria-label="불러오는 중" />
      ) : templates.isError ? (
        <QueryError error={templates.error} onRetry={() => void templates.refetch()} />
      ) : templates.data.length === 0 ? (
        <Text c="dimmed">등록된 템플릿이 없습니다.</Text>
      ) : (
        <Paper withBorder>
          <Table striped aria-label="템플릿">
            <Table.Thead>
              <Table.Tr>
                <Table.Th>이름</Table.Th>
                <Table.Th>작성자</Table.Th>
                <Table.Th>작성일</Table.Th>
                <Table.Th aria-label="동작" />
              </Table.Tr>
            </Table.Thead>
            <Table.Tbody>
              {paging.pageItems.map((t) => (
                <Table.Tr key={t.templateIdx}>
                  <Table.Td>
                    <Anchor component={Link} to={`/templates/${t.templateIdx}`}>
                      {t.name}
                    </Anchor>
                  </Table.Td>
                  <Table.Td>{t.authorNick}</Table.Td>
                  <Table.Td>{t.createdAt}</Table.Td>
                  <Table.Td>
                    <Group gap="xs" wrap="nowrap">
                      {t.canEdit && (
                        <Button
                          size="xs"
                          variant="light"
                          component={Link}
                          to={`/templates/${t.templateIdx}/edit`}
                          aria-label={`${t.name} 수정`}
                        >
                          수정
                        </Button>
                      )}
                      {t.canDelete && (
                        <Button size="xs" variant="light" color="red" onClick={() => del.ask(t)} aria-label={`${t.name} 삭제`}>
                          삭제
                        </Button>
                      )}
                    </Group>
                  </Table.Td>
                </Table.Tr>
              ))}
            </Table.Tbody>
          </Table>
        </Paper>
      )}
      <ListPager {...paging.pager} label="템플릿 페이지" />
      {del.modal}
    </Stack>
  );
}

export function TemplateViewPage() {
  const { templateIdx } = useParams();
  const idx = Number(templateIdx);
  if (!Number.isInteger(idx) || idx <= 0) return <NotFoundPage />;
  return <TemplateView idx={idx} />;
}

function TemplateView({ idx }: { idx: number }) {
  const navigate = useNavigate();
  const template = useTemplate(idx);
  const del = useDeleteConfirm(() => navigate('/templates'));

  if (template.isPending) return <Loader aria-label="불러오는 중" />;
  if (template.isError) return <QueryError error={template.error} onRetry={() => void template.refetch()} />;

  return (
    <Stack gap="md">
      <PageHeader
        title={template.data.name}
        crumbs={[<Link key="t" to="/templates">템플릿</Link>]}
        actions={
          <>
          <Button size="xs" variant="default" component={Link} to="/templates">
            목록
          </Button>
          {template.data.canDelete && (
            <Button size="xs" color="red" variant="default" onClick={() => del.ask(template.data)}>
              삭제
            </Button>
          )}
          {template.data.canEdit && (
            <Button size="xs" component={Link} to={`/templates/${idx}/edit`}>
              수정
            </Button>
          )}
          </>
        }
      />
      <Paper withBorder p="md">
        <TemplateBody markdown={template.data.markdown} />
      </Paper>
      {del.modal}
    </Stack>
  );
}

/** 본문은 서버가 렌더링·새니타이즈한 html로만 그린다(미리보기 API, R-016) */
function TemplateBody({ markdown }: { markdown: string }) {
  const rendered = useRenderPreview(markdown);
  if (rendered.isError) return <QueryError error={rendered.error} />;
  if (!rendered.data) return <Loader size="sm" aria-label="본문을 그리는 중" />;
  return <MarkdownView html={rendered.data.html} label="템플릿 본문" />;
}
