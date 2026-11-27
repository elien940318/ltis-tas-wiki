// 공간 게시판 API (38-space-board-screens). 서버가 공간 조회 권한을 검사한다(R-043, 글쓰기도 조회 권한).
// 본문은 일반 글자(사용자 결정). 화면은 글자로만 출력한다.
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { api } from './client';
import { useCommentActions, useCommentList } from './comments';

export interface PostListItem {
  postIdx: number;
  title: string;
  authorIdx: number | null;
  authorNick: string | null;
  createdAt: string | null;
  hitCount: number;
  commentCount: number;
}

export interface PostPage {
  page: number;
  pageSize: number;
  total: number;
  totalPages: number;
  items: PostListItem[];
}

export interface Post {
  postIdx: number;
  spaceIdx: number;
  title: string;
  text: string;
  authorIdx: number | null;
  authorNick: string | null;
  createdAt: string | null;
  updatedAt: string | null;
  hitCount: number;
  canEdit: boolean;
}

export interface PostInput {
  title: string;
  text: string;
}

/** 서버 PostForm과 같다 */
export const POST_TITLE_MAX = 200;
export const POST_TEXT_MAX = 20000;

export const boardKeys = {
  all: (spaceIdx: number) => ['board', spaceIdx] as const,
  page: (spaceIdx: number, page: number, size: number) => ['board', spaceIdx, 'page', page, size] as const,
  post: (spaceIdx: number, postIdx: number) => ['board', spaceIdx, 'post', postIdx] as const,
  comments: (spaceIdx: number, postIdx: number) => ['board', spaceIdx, 'post', postIdx, 'comments'] as const,
};

const postBase = (spaceIdx: number, postIdx: number) => `/api/spaces/${spaceIdx}/posts/${postIdx}`;

/** 쪽을 넘기는 동안 앞 쪽을 그대로 보여 준다. size는 한 번에 볼 개수(10·20·50·100, 56) */
export function usePosts(spaceIdx: number, page: number, size: number) {
  return useQuery({
    queryKey: boardKeys.page(spaceIdx, page, size),
    queryFn: () => api.get<PostPage>(`/api/spaces/${spaceIdx}/posts?page=${page}&size=${size}`),
    placeholderData: keepPreviousData,
  });
}

export function usePost(spaceIdx: number, postIdx: number) {
  return useQuery({ queryKey: boardKeys.post(spaceIdx, postIdx), queryFn: () => api.get<Post>(postBase(spaceIdx, postIdx)) });
}

export function createPost(spaceIdx: number, input: PostInput) {
  return api.post<{ postIdx: number }>(`/api/spaces/${spaceIdx}/posts`, input);
}

export function updatePost(spaceIdx: number, postIdx: number, input: PostInput) {
  return api.put<null>(postBase(spaceIdx, postIdx), input);
}

export function deletePost(spaceIdx: number, postIdx: number) {
  return api.del<null>(postBase(spaceIdx, postIdx));
}

/** 조회수 +1(보기 화면을 열 때 한 번) */
export function recordPostView(spaceIdx: number, postIdx: number) {
  return api.post<null>(`${postBase(spaceIdx, postIdx)}/views`);
}

export function usePostComments(spaceIdx: number, postIdx: number) {
  return useCommentList(postBase(spaceIdx, postIdx), boardKeys.comments(spaceIdx, postIdx));
}

/** 댓글이 바뀌면 목록의 댓글 수도 다시 읽게 한다 */
export function usePostCommentActions(spaceIdx: number, postIdx: number, onChanged?: () => void) {
  return useCommentActions(postBase(spaceIdx, postIdx), boardKeys.comments(spaceIdx, postIdx), onChanged);
}
