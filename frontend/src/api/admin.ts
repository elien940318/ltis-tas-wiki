// 관리자 첫 화면·콘텐츠 API (42-admin-content-screens). 관리자(등급 9)만 부를 수 있다(서버가 403)
import { keepPreviousData, useInfiniteQuery, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from './client';

export interface AdminSpace {
  spaceIdx: number;
  name: string;
  adminIdx: number | null;
  adminNick: string | null;
  viewPrivacy: string;
  editPrivacy: string;
  exposed: string;
  createdAt: string | null;
  updatedAt: string | null;
}

export interface AdminWiki {
  wikiIdx: number;
  spaceIdx: number;
  spaceName: string | null;
  title: string;
  authorNick: string | null;
  protect: string | null;
  viewCount: number | null;
  agree: number | null;
  revision: number | null;
  createdAt: string | null;
  updatedAt: string | null;
  /** 삭제된 위키 목록(deleted)에서만: 지운 회원·시각(R-051 43) */
  deletedByNick?: string | null;
  deletedAt?: string | null;
}

export interface AdminSpaceDetail extends AdminSpace {
  description: string | null;
  wikis: AdminWiki[];
}

export interface Overview {
  counts: { users: number; spaces: number; wikis: number; tags: number; groups: number };
  visits: { total: number; today: number };
  recentSpaces: AdminSpace[];
  recentWikis: AdminWiki[];
}

export interface AdminKeyword {
  tagIdx: number;
  tag: string;
  wikiIdx: number;
  wikiTitle: string;
  revision: number;
  createdAt: string | null;
}

export interface AdminPost {
  postIdx: number;
  spaceIdx: number;
  spaceName: string | null;
  title: string;
  authorName: string | null;
  views: number | null;
  comments: number;
  createdAt: string | null;
}

/** 옛 위키 관리 화면의 상태(보호 코드). 서버 AdminContentService.PROTECT_CODES와 같다. 2(보호=잠금)는 R-077에서 뺐다 */
export const PROTECT_LABELS: Record<string, string> = {
  '0': '기본',
  '1': '준보호',
  '3': '신고',
  '4': '삭제예정',
  '6': '이의제기',
  '7': '토론',
  '8': '삭제복구',
  '9': '관리자삭제',
};

export const protectLabel = (code: string | null) => (code != null && PROTECT_LABELS[code]) || '기본';

export const SPACE_NAME_MAX = 100;
export const SPACE_DESC_MAX = 800;

const keys = {
  all: ['admin'] as const,
  overview: ['admin', 'overview'] as const,
  spaces: (q: string) => ['admin', 'spaces', q] as const,
  space: (idx: number) => ['admin', 'space', idx] as const,
  spaceNames: ['admin', 'space-names'] as const,
  wikis: (filter: WikiFilter) => ['admin', 'wikis', filter] as const,
  keywords: ['admin', 'keywords'] as const,
  posts: (filter: PostFilter) => ['admin', 'posts', filter] as const,
  post: (idx: number) => ['admin', 'post', idx] as const,
};

function query(params: Record<string, string | number | undefined | null>) {
  const q = new URLSearchParams();
  for (const [k, v] of Object.entries(params)) if (v != null && String(v).trim() !== '') q.set(k, String(v).trim());
  const s = q.toString();
  return s ? `?${s}` : '';
}

export function useOverview() {
  return useQuery({ queryKey: keys.overview, queryFn: () => api.get<Overview>('/api/admin/overview') });
}

export function useAdminSpaces(q: string) {
  return useQuery({ queryKey: keys.spaces(q), queryFn: () => api.get<AdminSpace[]>(`/api/admin/spaces${query({ q })}`), placeholderData: keepPreviousData });
}

export function useAdminSpace(spaceIdx: number | null) {
  return useQuery({
    queryKey: keys.space(spaceIdx ?? 0),
    queryFn: () => api.get<AdminSpaceDetail>(`/api/admin/spaces/${spaceIdx}`),
    enabled: spaceIdx != null,
  });
}

export function useSpaceNames() {
  return useQuery({ queryKey: keys.spaceNames, queryFn: () => api.get<{ spaceIdx: number; name: string }[]>('/api/admin/spaces?scope=all') });
}

/** 바꾸면 관리자 화면의 조회를 모두 다시 읽는다 */
function useAdminMutation<T>(fn: (input: T) => Promise<unknown>) {
  const client = useQueryClient();
  return useMutation({ mutationFn: fn, onSuccess: () => client.invalidateQueries({ queryKey: keys.all }) });
}

export interface SpaceInput {
  name: string;
  description: string;
  adminIdx: number | null;
  exposed: string;
}

export function useUpdateSpace(spaceIdx: number) {
  return useAdminMutation((input: SpaceInput) => api.put(`/api/admin/spaces/${spaceIdx}`, input));
}

/** 지운 공간의 상세는 다시 읽지 않는다(열린 창이 404를 받지 않게) */
export function useDeleteSpace() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (spaceIdx: number) => api.del(`/api/admin/spaces/${spaceIdx}`),
    onSuccess: (_data, spaceIdx) =>
      client.invalidateQueries({
        queryKey: keys.all,
        predicate: (q) => !(q.queryKey[1] === 'space' && q.queryKey[2] === spaceIdx),
      }),
  });
}

export interface WikiFilter {
  author?: string;
  title?: string;
  text?: string;
  space?: string;
  protect?: string;
  /** 'true'면 삭제 이력(삭제 플래그, 43) */
  deleted?: string;
}

export function useAdminWikis(filter: WikiFilter) {
  return useQuery({
    queryKey: keys.wikis(filter),
    queryFn: () => api.get<AdminWiki[]>(`/api/admin/wikis${query({ ...filter })}`),
    placeholderData: keepPreviousData,
  });
}

export function useUpdateWikiStatus() {
  return useAdminMutation(({ wikiIdx, status }: { wikiIdx: number; status: string }) =>
    api.put(`/api/admin/wikis/${wikiIdx}/status`, { status }),
  );
}

export function useDeleteWikis() {
  return useAdminMutation((wikiIdxs: number[]) => api.del(`/api/admin/wikis?idxs=${wikiIdxs.join(',')}`));
}

export function useAdminKeywords() {
  return useInfiniteQuery({
    queryKey: keys.keywords,
    queryFn: ({ pageParam }) => api.get<{ items: AdminKeyword[]; hasMore: boolean }>(`/api/admin/keywords?page=${pageParam}`),
    initialPageParam: 0,
    getNextPageParam: (last, pages) => (last.hasMore ? pages.length : undefined),
  });
}

export function useDeleteKeyword() {
  return useAdminMutation((tagIdx: number) => api.del(`/api/admin/keywords/${tagIdx}`));
}

export interface PostFilter {
  spaceIdx?: string;
  author?: string;
  title?: string;
  text?: string;
}

export function useAdminPosts(filter: PostFilter) {
  return useQuery({
    queryKey: keys.posts(filter),
    queryFn: () => api.get<AdminPost[]>(`/api/admin/posts${query({ ...filter })}`),
    placeholderData: keepPreviousData,
  });
}

export function useAdminPost(postIdx: number | null) {
  return useQuery({
    queryKey: keys.post(postIdx ?? 0),
    queryFn: () => api.get<{ postIdx: number; title: string; text: string }>(`/api/admin/posts/${postIdx}`),
    enabled: postIdx != null,
  });
}
