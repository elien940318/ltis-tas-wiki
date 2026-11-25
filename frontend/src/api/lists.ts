// 여러 공간을 가로지르는 위키 목록 (34-wiki-list-screens): 내 위키, 검색, 키워드.
// 서버가 지금 볼 수 있는 공간의 것만 돌려준다(R-043).
import { useQuery } from '@tanstack/react-query';
import { api } from './client';

export interface WikiListItem {
  wikiIdx: number;
  spaceIdx: number;
  spaceName: string;
  title: string;
  format: 'MARKDOWN' | 'GLIDER';
  revision: number;
  authorNick: string | null;
  viewCount: number | null;
  agreeCount: number | null;
  createdAt: string;
  updatedAt: string;
}

export interface SearchResult {
  query: string;
  items: WikiListItem[];
  truncated: boolean;
}

export interface TagCount {
  tag: string;
  wikiCount: number;
}

export const listKeys = {
  myWikis: ['me', 'wikis'] as const,
  search: (q: string) => ['search', q] as const,
  tags: ['tags'] as const,
  tagWikis: (tag: string) => ['tags', tag] as const,
};

export function useMyWikis() {
  return useQuery({ queryKey: listKeys.myWikis, queryFn: () => api.get<WikiListItem[]>('/api/me/wikis') });
}

/** 검색어가 비어 있으면 부르지 않는다 */
export function useSearch(q: string) {
  return useQuery({
    queryKey: listKeys.search(q),
    queryFn: () => api.get<SearchResult>(`/api/search/wikis?q=${encodeURIComponent(q)}`),
    enabled: q.length > 0,
  });
}

export function useTags() {
  return useQuery({ queryKey: listKeys.tags, queryFn: () => api.get<TagCount[]>('/api/tags') });
}

export function useTagWikis(tag: string) {
  return useQuery({
    queryKey: listKeys.tagWikis(tag),
    queryFn: () => api.get<SearchResult>(`/api/tags/wikis?tag=${encodeURIComponent(tag)}`),
    enabled: tag.length > 0,
  });
}

/** 공간별로 묶는다. 공간 순서는 처음 나온 순서(서버 정렬)를 따른다 */
export function groupBySpace(items: WikiListItem[]) {
  const groups: { spaceIdx: number; spaceName: string; items: WikiListItem[] }[] = [];
  const bySpace = new Map<number, (typeof groups)[number]>();
  for (const item of items) {
    let group = bySpace.get(item.spaceIdx);
    if (!group) {
      group = { spaceIdx: item.spaceIdx, spaceName: item.spaceName, items: [] };
      bySpace.set(item.spaceIdx, group);
      groups.push(group);
    }
    group.items.push(item);
  }
  return groups;
}
