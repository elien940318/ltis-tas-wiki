// 댓글 API 훅 (31 위키, 38 게시판). 두 API는 모양이 같다:
// GET·POST {base}/comments, PUT·DELETE {base}/comments/{commentIdx}, 항목 {commentIdx, text, authorIdx, authorNick, createdAt, canEdit}
import { useMutation, useQuery, useQueryClient, type QueryKey } from '@tanstack/react-query';
import { api } from './client';

export interface Comment {
  commentIdx: number;
  text: string;
  authorIdx: number | null;
  authorNick: string | null;
  createdAt: string | null;
  canEdit: boolean;
}

/** 서버가 받는 댓글 길이(WikiCommentService.TEXT_MAX, PostForm.COMMENT_MAX) */
export const COMMENT_MAX = 1000;

/** base: 댓글이 달린 대상의 API 주소(예: /api/wikis/3) */
export function useCommentList(base: string, queryKey: QueryKey) {
  return useQuery({ queryKey, queryFn: () => api.get<Comment[]>(`${base}/comments`) });
}

export function useCommentActions(base: string, queryKey: QueryKey, onChanged?: () => void) {
  const queryClient = useQueryClient();
  const refresh = () => {
    onChanged?.();
    return queryClient.invalidateQueries({ queryKey });
  };
  return {
    create: useMutation({
      mutationFn: (text: string) => api.post<null>(`${base}/comments`, { text }),
      onSuccess: refresh,
    }),
    update: useMutation({
      mutationFn: ({ commentIdx, text }: { commentIdx: number; text: string }) => api.put<null>(`${base}/comments/${commentIdx}`, { text }),
      onSuccess: refresh,
    }),
    remove: useMutation({
      mutationFn: (commentIdx: number) => api.del<null>(`${base}/comments/${commentIdx}`),
      onSuccess: refresh,
    }),
  };
}

export type CommentActions = ReturnType<typeof useCommentActions>;
