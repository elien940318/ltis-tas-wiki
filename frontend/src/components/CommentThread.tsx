import { useState } from 'react';
import { Button, Group, Modal, Paper, Stack, Text, Textarea, Title } from '@mantine/core';
import { notifications } from '@mantine/notifications';
import type { UseQueryResult } from '@tanstack/react-query';
import { ApiError } from '../api/client';
import { COMMENT_MAX, type Comment, type CommentActions } from '../api/comments';
import { QueryError } from './QueryError';

// 댓글 목록·쓰기·수정·삭제 (31 위키 보기에서 빼냄, 38 게시판). 댓글은 글자로만 출력한다(R-025).
// 수정·삭제 버튼은 서버가 준 canEdit(작성자·공간 관리 권한)일 때만. 서버도 다시 검사한다.

function errorMessage(error: unknown) {
  return error instanceof ApiError ? error.message : '다시 시도하세요.';
}

export function CommentThread({
  comments,
  actions,
  className,
}: {
  comments: UseQueryResult<Comment[]>;
  actions: CommentActions;
  className?: string;
}) {
  const { create, update, remove } = actions;
  const [text, setText] = useState('');
  const [editing, setEditing] = useState<{ idx: number; text: string } | null>(null);
  const [deleting, setDeleting] = useState<Comment | null>(null);

  const fail = (error: unknown) => notifications.show({ color: 'red', title: '처리하지 못했습니다', message: errorMessage(error) });

  return (
    <Stack gap="sm" className={className} component="section" aria-label="댓글">
      <Title order={3}>댓글 {comments.data ? comments.data.length : ''}</Title>
      {comments.isError && <QueryError error={comments.error} onRetry={() => void comments.refetch()} />}
      {comments.data?.map((c) => (
        <Paper key={c.commentIdx} withBorder p="sm" aria-label={`댓글 ${c.authorNick ?? ''}`}>
          <Group justify="space-between" mb={4}>
            <Text size="sm" fw={600}>
              {c.authorNick ?? '알 수 없음'}{' '}
              <Text span size="xs" c="dimmed">
                {c.createdAt}
              </Text>
            </Text>
            {c.canEdit && editing?.idx !== c.commentIdx && (
              <Group gap={4}>
                <Button size="compact-xs" variant="subtle" onClick={() => setEditing({ idx: c.commentIdx, text: c.text })}>
                  수정
                </Button>
                <Button size="compact-xs" variant="subtle" color="red" onClick={() => setDeleting(c)}>
                  삭제
                </Button>
              </Group>
            )}
          </Group>
          {editing?.idx === c.commentIdx ? (
            <Stack gap={4}>
              <Textarea
                aria-label="댓글 수정"
                autosize
                minRows={2}
                maxLength={COMMENT_MAX}
                value={editing.text}
                onChange={(e) => setEditing({ idx: c.commentIdx, text: e.currentTarget.value })}
              />
              <Group gap={4} justify="flex-end">
                <Button size="xs" variant="default" onClick={() => setEditing(null)}>
                  취소
                </Button>
                <Button
                  size="xs"
                  loading={update.isPending}
                  onClick={() =>
                    update.mutate({ commentIdx: c.commentIdx, text: editing.text }, { onSuccess: () => setEditing(null), onError: fail })
                  }
                >
                  저장
                </Button>
              </Group>
            </Stack>
          ) : (
            <Text size="sm" style={{ whiteSpace: 'pre-wrap' }}>
              {c.text}
            </Text>
          )}
        </Paper>
      ))}
      <Textarea
        aria-label="댓글 쓰기"
        placeholder="댓글을 쓰세요"
        autosize
        minRows={2}
        maxLength={COMMENT_MAX}
        value={text}
        onChange={(e) => setText(e.currentTarget.value)}
      />
      <Group justify="flex-end">
        <Button
          size="xs"
          disabled={text.trim().length === 0}
          loading={create.isPending}
          onClick={() => create.mutate(text, { onSuccess: () => setText(''), onError: fail })}
        >
          댓글 등록
        </Button>
      </Group>
      <Modal opened={deleting !== null} onClose={() => setDeleting(null)} title="댓글 삭제">
        <Stack>
          <Text size="sm">이 댓글을 지울까요?</Text>
          <Group justify="flex-end">
            <Button variant="default" onClick={() => setDeleting(null)}>
              취소
            </Button>
            <Button
              color="red"
              onClick={() => {
                const target = deleting;
                setDeleting(null);
                if (target) remove.mutate(target.commentIdx, { onError: fail });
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
