// 대시보드 API (39-dashboard-screen). 목록·수는 서버가 볼 수 있는 공간만 돌려준다(R-043). 키워드는 /api/tags(lists.ts).
import { useInfiniteQuery, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from './client';
import { meKeys } from './me';
import type { Privacy } from './spaces';

export interface DashboardWiki {
  wikiIdx: number;
  title: string;
  spaceIdx: number;
  viewPrivacy: Privacy;
  authorIdx: number | null;
  authorNick: string | null;
  createdAt: string | null;
  favorited: boolean;
}

export interface DashboardSpace {
  spaceIdx: number;
  name: string;
  viewPrivacy: Privacy;
  creatorIdx: number | null;
  creatorNick: string | null;
  createdAt: string | null;
  favorited: boolean;
}

export interface DashboardNotice {
  postIdx: number;
  spaceIdx: number;
  spaceName: string;
  title: string;
  authorNick: string | null;
  createdAt: string | null;
}

export interface DashboardUpdate {
  wikiIdx: number;
  title: string;
  authorIdx: number | null;
  authorNick: string | null;
  profileImage: string | null;
  updatedAt: string | null;
  excerpt: string;
}

export interface RankItem {
  wikiIdx: number;
  title: string;
  count: number;
}

export interface PointItem {
  userIdx: number;
  nick: string;
  point: number;
}

export interface DashboardSummary {
  spaceCount: number;
  wikiCount: number;
  ranking: { agree: RankItem[]; favorite: RankItem[]; point: PointItem[] };
}

export interface SectionItems {
  'recent-wikis': DashboardWiki;
  'all-wikis': DashboardWiki;
  spaces: DashboardSpace;
  notices: DashboardNotice;
  updates: DashboardUpdate;
}

export type Section = keyof SectionItems;

interface SectionPage<S extends Section> {
  page: number;
  items: SectionItems[S][];
  hasMore: boolean;
}

export const dashboardKeys = {
  all: ['dashboard'] as const,
  summary: ['dashboard', 'summary'] as const,
  section: (section: Section) => ['dashboard', 'section', section] as const,
};

export function useDashboardSummary() {
  return useQuery({ queryKey: dashboardKeys.summary, queryFn: () => api.get<DashboardSummary>('/api/dashboard') });
}

/** 목록 하나. "더 보기"로 5건씩 이어 붙인다 */
export function useDashboardSection<S extends Section>(section: S) {
  return useInfiniteQuery({
    queryKey: dashboardKeys.section(section),
    queryFn: ({ pageParam }) => api.get<SectionPage<S>>(`/api/dashboard/${section}?page=${pageParam}`),
    initialPageParam: 1,
    getNextPageParam: (last) => (last.hasMore ? last.page + 1 : undefined),
  });
}

/** 위키 즐겨찾기 켜기·끄기. 끝나면 대시보드·내 즐겨찾기를 다시 읽는다 */
export function useToggleWikiFavorite() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ wikiIdx, on }: { wikiIdx: number; on: boolean }) =>
      on ? api.post<unknown>(`/api/wikis/${wikiIdx}/favorite`) : api.del<unknown>(`/api/favorites/WIKI/${wikiIdx}`),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: dashboardKeys.all });
      void queryClient.invalidateQueries({ queryKey: meKeys.favorites });
    },
  });
}
