import { useEffect, useRef, useState, type FormEvent, type ReactNode } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router';
import { Alert, Anchor, Badge, Button, Group, Loader, Modal, Paper, Stack, Table, Text, TextInput, Textarea, Title } from '@mantine/core';
import { notifications } from '@mantine/notifications';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { ApiError } from '../api/client';
import {
  POST_TEXT_MAX,
  POST_TITLE_MAX,
  type Post,
  type PostInput,
  boardKeys,
  createPost,
  deletePost,
  recordPostView,
  updatePost,
  usePost,
  usePostCommentActions,
  usePostComments,
  usePosts,
} from '../api/board';
import { useSpace } from '../api/spaces';
import { CommentThread } from '../components/CommentThread';
import { ListPager, usePageSize } from '../components/ListPager';
import { QueryError } from '../components/QueryError';
import { SpaceHeader } from './SpaceMainPage';

// 공간 게시판 (38-space-board-screens, R-019 9-2. 전에는 JSP /space/{공간}/board…).
// 본문·제목·댓글은 일반 글자로만 출력한다(사용자 결정, R-025). 글쓰기는 공간을 볼 수 있으면 누구나, 수정·삭제는 서버가 준 canEdit.

function errorMessage(error: unknown) {
  return error instanceof ApiError ? error.message : '다시 시도하세요.';
}

function useIds() {
  const { spaceIdx, postIdx } = useParams();
  return { spaceIdx: Number(spaceIdx), postIdx: Number(postIdx) };
}

/** 머리: 공간 머리·탭("게시판" 탭)과 오른쪽 동작. 공간 정보를 못 읽으면 "공간 › 게시판" */
function BoardHeader({ spaceIdx, children }: { spaceIdx: number; children?: ReactNode }) {
  const space = useSpace(spaceIdx);
  if (space.isSuccess) return <SpaceHeader space={space.data} actions={children} />;
  return (
    <Group justify="space-between" align="flex-end">
      <Stack gap={0}>
        <Anchor component={Link} to={`/spaces/${spaceIdx}`} size="sm">
          {space.data?.name ?? '공간'}
        </Anchor>
        <Title order={2}>게시판</Title>
      </Stack>
      <Group gap="xs">{children}</Group>
    </Group>
  );
}

export function BoardListPage() {
  const { spaceIdx } = useIds();
  const [params, setParams] = useSearchParams();
  const page = Math.max(1, Number(params.get('page')) || 1);
  const [size, setSize] = usePageSize();
  const posts = usePosts(spaceIdx, page, size);

  return (
    <Stack>
      <BoardHeader spaceIdx={spaceIdx}>
        {posts.isSuccess && (
          <Button component={Link} to={`/spaces/${spaceIdx}/board/new`} size="sm">
            글쓰기
          </Button>
        )}
      </BoardHeader>
      {posts.isPending && <Loader aria-label="불러오는 중" />}
      {posts.isError && <QueryError error={posts.error} onRetry={() => void posts.refetch()} />}
      {posts.isSuccess && posts.data.total === 0 && <Text c="dimmed">아직 글이 없습니다.</Text>}
      {posts.isSuccess && posts.data.items.length > 0 && (
        <Table striped highlightOnHover aria-label="게시글 목록">
          <Table.Thead>
            <Table.Tr>
              <Table.Th>제목</Table.Th>
              <Table.Th w={140}>작성자</Table.Th>
              <Table.Th w={110}>쓴 날</Table.Th>
              <Table.Th w={70}>조회</Table.Th>
            </Table.Tr>
          </Table.Thead>
          <Table.Tbody>
            {posts.data.items.map((p) => (
              <Table.Tr key={p.postIdx}>
                <Table.Td>
                  <Anchor component={Link} to={`/spaces/${spaceIdx}/board/${p.postIdx}`}>
                    {p.title}
                  </Anchor>
                  {p.commentCount > 0 && (
                    <Badge ml={6} size="sm" variant="light" aria-label={`댓글 ${p.commentCount}개`}>
                      {p.commentCount}
                    </Badge>
                  )}
                </Table.Td>
                <Table.Td>{p.authorNick ?? '알 수 없음'}</Table.Td>
                <Table.Td>{p.createdAt?.slice(0, 10)}</Table.Td>
                <Table.Td>{p.hitCount}</Table.Td>
              </Table.Tr>
            ))}
          </Table.Tbody>
        </Table>
      )}
      {posts.isSuccess && (
        <ListPager
          label="게시글 쪽"
          total={posts.data.total}
          page={page}
          totalPages={posts.data.totalPages}
          onPage={(p) => setParams({ page: String(p) })}
          size={size}
          onSize={(n) => {
            setSize(n);
            setParams({});
          }}
        />
      )}
    </Stack>
  );
}

export function BoardPostPage() {
  const { spaceIdx, postIdx } = useIds();
  const post = usePost(spaceIdx, postIdx);
  const counted = useRef(false);

  useEffect(() => {
    if (post.isSuccess && !counted.current) {
      counted.current = true;
      void recordPostView(spaceIdx, postIdx).catch(() => undefined);
    }
  }, [post.isSuccess, spaceIdx, postIdx]);

  return (
    <Stack>
      <BoardHeader spaceIdx={spaceIdx}>
        <Button component={Link} to={`/spaces/${spaceIdx}/board`} size="sm" variant="default">
          목록
        </Button>
      </BoardHeader>
      {post.isPending && <Loader aria-label="불러오는 중" />}
      {post.isError && <QueryError error={post.error} onRetry={() => void post.refetch()} />}
      {post.isSuccess && <PostArticle post={post.data} />}
    </Stack>
  );
}

function PostArticle({ post }: { post: Post }) {
  const { spaceIdx, postIdx } = post;
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [confirming, setConfirming] = useState(false);
  const refreshList = () => void queryClient.invalidateQueries({ queryKey: [...boardKeys.all(spaceIdx), 'page'] });
  const comments = usePostComments(spaceIdx, postIdx);
  const actions = usePostCommentActions(spaceIdx, postIdx, refreshList);
  const remove = useMutation({
    mutationFn: () => deletePost(spaceIdx, postIdx),
    onSuccess: () => {
      // 글 쿼리는 지우지 않는다(이 화면이 아직 붙어 있어 지우면 바로 다시 읽어 404가 난다). 다시 열면 서버가 404
      notifications.show({ message: '글을 지웠습니다.' });
      refreshList();
      navigate(`/spaces/${spaceIdx}/board`);
    },
    onError: (error) => notifications.show({ color: 'red', title: '지우지 못했습니다', message: errorMessage(error) }),
  });

  return (
    <Stack>
      <Paper withBorder p="md" component="article" aria-label="게시글">
        <Group justify="space-between" align="flex-start" wrap="nowrap">
          <Title order={3} style={{ overflowWrap: 'anywhere' }}>
            {post.title}
          </Title>
          {post.canEdit && (
            <Group gap="xs" wrap="nowrap">
              <Button component={Link} to={`/spaces/${spaceIdx}/board/${postIdx}/edit`} size="xs" variant="default">
                수정
              </Button>
              <Button size="xs" color="red" variant="light" onClick={() => setConfirming(true)}>
                삭제
              </Button>
            </Group>
          )}
        </Group>
        <Text size="sm" c="dimmed" mt={4}>
          {post.authorNick ?? '알 수 없음'} · {post.createdAt}
          {post.updatedAt && ` · 고침 ${post.updatedAt}`} · 조회 {post.hitCount}
        </Text>
        <Text mt="md" style={{ whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' }}>
          {post.text}
        </Text>
      </Paper>
      <CommentThread comments={comments} actions={actions} />
      <Modal opened={confirming} onClose={() => setConfirming(false)} title="글 삭제">
        <Stack>
          <Text size="sm">이 글을 지울까요? 댓글도 함께 보이지 않습니다.</Text>
          <Group justify="flex-end">
            <Button variant="default" onClick={() => setConfirming(false)}>
              취소
            </Button>
            <Button
              color="red"
              loading={remove.isPending}
              onClick={() => {
                setConfirming(false);
                remove.mutate();
              }}
            >
              지우기
            </Button>
          </Group>
        </Stack>
      </Modal>
    </Stack>
  );
}

export function BoardNewPage() {
  const { spaceIdx } = useIds();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const save = useMutation({
    mutationFn: (input: PostInput) => createPost(spaceIdx, input),
    onSuccess: (r) => {
      void queryClient.invalidateQueries({ queryKey: [...boardKeys.all(spaceIdx), 'page'] });
      navigate(`/spaces/${spaceIdx}/board/${r.postIdx}`);
    },
  });
  return (
    <Stack>
      <BoardHeader spaceIdx={spaceIdx} />
      <PostEditor
        heading="글쓰기"
        initial={{ title: '', text: '' }}
        saving={save.isPending}
        error={save.error}
        onSave={(input) => save.mutate(input)}
        onCancel={() => navigate(`/spaces/${spaceIdx}/board`)}
      />
    </Stack>
  );
}

export function BoardEditPage() {
  const { spaceIdx, postIdx } = useIds();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const post = usePost(spaceIdx, postIdx);
  const save = useMutation({
    mutationFn: (input: PostInput) => updatePost(spaceIdx, postIdx, input),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: boardKeys.all(spaceIdx) });
      navigate(`/spaces/${spaceIdx}/board/${postIdx}`);
    },
  });
  return (
    <Stack>
      <BoardHeader spaceIdx={spaceIdx} />
      {post.isPending && <Loader aria-label="불러오는 중" />}
      {post.isError && <QueryError error={post.error} onRetry={() => void post.refetch()} />}
      {post.isSuccess && !post.data.canEdit && (
        <Alert color="yellow" title="고칠 수 없습니다">
          글쓴이와 공간 관리자만 고칠 수 있습니다.
        </Alert>
      )}
      {post.isSuccess && post.data.canEdit && (
        <PostEditor
          heading="글 수정"
          initial={{ title: post.data.title, text: post.data.text }}
          saving={save.isPending}
          error={save.error}
          onSave={(input) => save.mutate(input)}
          onCancel={() => navigate(`/spaces/${spaceIdx}/board/${postIdx}`)}
        />
      )}
    </Stack>
  );
}

function PostEditor({
  heading,
  initial,
  saving,
  error,
  onSave,
  onCancel,
}: {
  heading: string;
  initial: PostInput;
  saving: boolean;
  error: unknown;
  onSave: (input: PostInput) => void;
  onCancel: () => void;
}) {
  const [title, setTitle] = useState(initial.title);
  const [text, setText] = useState(initial.text);
  const ready = title.trim().length > 0 && text.trim().length > 0;
  return (
    <Stack
      component="form"
      onSubmit={(e: FormEvent) => {
        e.preventDefault();
        if (ready) onSave({ title, text });
      }}
    >
      <Title order={3}>{heading}</Title>
      {error != null && (
        <Alert color="red" title="저장하지 못했습니다" role="alert">
          {errorMessage(error)}
        </Alert>
      )}
      <TextInput label="제목" required maxLength={POST_TITLE_MAX} value={title} onChange={(e) => setTitle(e.currentTarget.value)} />
      <Textarea
        label="본문"
        required
        autosize
        minRows={10}
        maxLength={POST_TEXT_MAX}
        value={text}
        onChange={(e) => setText(e.currentTarget.value)}
      />
      <Group justify="flex-end">
        <Button variant="default" onClick={onCancel}>
          취소
        </Button>
        <Button type="submit" loading={saving} disabled={!ready}>
          저장
        </Button>
      </Group>
    </Stack>
  );
}
