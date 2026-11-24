// 위키 문서 (R-016 8단계, 31). 규칙: sdd/01_planning/05_api/api-conventions.md
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from './client';

export interface Heading {
  level: number;
  text: string;
  id: string;
}

export type WikiFormat = 'MARKDOWN' | 'GLIDER';

export interface Wiki {
  wikiIdx: number;
  spaceIdx: number;
  spaceName: string | null;
  title: string;
  format: WikiFormat;
  revision: number;
  authorIdx: number | null;
  authorNick: string | null;
  createdAt: string | null;
  updatedAt: string | null;
  viewCount: number;
  agreeCount: number;
  locked: boolean;
  canEdit: boolean;
  canManage: boolean;
  tags: string[];
  /** 원문. HTML로 넣지 않는다(글자로만 다룬다) */
  markdown?: string;
  /** 서버가 새니타이즈한 HTML. 화면에 넣어도 되는 유일한 HTML(MarkdownView) */
  html?: string;
  headings?: Heading[];
  mermaidCount?: number;
}

export interface Rendered {
  html: string;
  headings: Heading[];
  mermaidCount: number;
}

export interface WikiInput {
  title: string;
  markdown: string;
  tags: string[];
  editReason?: string;
  baseRevision?: number;
}

export interface Comment {
  commentIdx: number;
  text: string;
  authorIdx: number | null;
  authorNick: string | null;
  createdAt: string | null;
  canEdit: boolean;
}

export const wikiKeys = {
  wiki: (idx: number) => ['wiki', idx] as const,
  comments: (idx: number) => ['wiki', idx, 'comments'] as const,
  render: (markdown: string) => ['markdown-render', markdown] as const,
};

export function useWiki(wikiIdx: number) {
  return useQuery({ queryKey: wikiKeys.wiki(wikiIdx), queryFn: () => api.get<Wiki>(`/api/wikis/${wikiIdx}`) });
}

/** 미리보기(입력이 멈춘 뒤의 원문을 넘긴다). 새 결과가 올 때까지 이전 결과를 보여 준다 */
export function useRenderPreview(markdown: string) {
  return useQuery({
    queryKey: wikiKeys.render(markdown),
    queryFn: () => api.post<Rendered>('/api/markdown/render', { markdown }),
    placeholderData: keepPreviousData,
    staleTime: Infinity,
  });
}

export function createWiki(spaceIdx: number, input: WikiInput) {
  return api.post<{ wikiIdx: number; revision: number }>(`/api/spaces/${spaceIdx}/wikis`, input);
}

export function updateWiki(wikiIdx: number, input: WikiInput) {
  return api.put<{ wikiIdx: number; revision: number }>(`/api/wikis/${wikiIdx}`, input);
}

export function recordView(wikiIdx: number) {
  return api.post<null>(`/api/wikis/${wikiIdx}/views`);
}

/** 공감. 공감 수(성공), -1 이미 공감, -2 오류, -3 본인 글 */
export function agreeWiki(wikiIdx: number) {
  return api.post<number>(`/api/wikis/${wikiIdx}/agree`);
}

export function favoriteWiki(wikiIdx: number) {
  return api.post<{ added: boolean }>(`/api/wikis/${wikiIdx}/favorite`);
}

export function reportWiki(wikiIdx: number) {
  return api.post<{ message: string }>(`/api/wikis/${wikiIdx}/report`);
}

export function addFriend(targetUserIdx: number) {
  return api.post<{ message: string }>('/api/friends', { targetUserIdx });
}

/** 잠금(보호 상태 2). 푸는 API는 없다 */
export function lockWiki(wikiIdx: number) {
  return api.put<{ message: string }>(`/api/wikis/${wikiIdx}/protect`);
}

export function deleteWiki(wikiIdx: number, revision: number) {
  return api.del<{ flag?: string; msg?: string }>(`/api/wikis/${wikiIdx}?revision=${revision}`);
}

export function useComments(wikiIdx: number) {
  return useQuery({
    queryKey: wikiKeys.comments(wikiIdx),
    queryFn: () => api.get<Comment[]>(`/api/wikis/${wikiIdx}/comments`),
  });
}

export function useCommentMutations(wikiIdx: number) {
  const queryClient = useQueryClient();
  const refresh = () => queryClient.invalidateQueries({ queryKey: wikiKeys.comments(wikiIdx) });
  return {
    create: useMutation({
      mutationFn: (text: string) => api.post<null>(`/api/wikis/${wikiIdx}/comments`, { text }),
      onSuccess: refresh,
    }),
    update: useMutation({
      mutationFn: ({ commentIdx, text }: { commentIdx: number; text: string }) =>
        api.put<null>(`/api/wikis/${wikiIdx}/comments/${commentIdx}`, { text }),
      onSuccess: refresh,
    }),
    remove: useMutation({
      mutationFn: (commentIdx: number) => api.del<null>(`/api/wikis/${wikiIdx}/comments/${commentIdx}`),
      onSuccess: refresh,
    }),
  };
}
