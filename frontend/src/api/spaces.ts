// 공간 보기 API (35-space-view-screens): 목록, 정보, 위키 트리, 즐겨찾기, 가입 신청.
// 서버가 지금 볼 수 있는 공간만 돌려준다(R-043). 가입 신청만 볼 권한 없이 부른다.
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from './client';
import { meKeys } from './me';
import defaultSpaceLogo from '../assets/default_big.jpg';

export type SpaceScope = 'all' | 'joined' | 'owned';
export type Privacy = 'ALLGROUP' | 'GROUP' | 'USER';
export type JoinStatus = 'MEMBER' | 'REQUESTED' | 'INVITED' | 'ENDED' | 'NONE';

export interface SpaceListItem {
  spaceIdx: number;
  name: string;
  viewPrivacy: Privacy;
  editPrivacy: Privacy;
  adminNick: string | null;
  createdAt: string;
  wikiCount: number;
  favorited: boolean;
}

export interface SpaceMember {
  type: 'GROUP' | 'USER';
  name: string;
}

export interface SpaceDetail {
  spaceIdx: number;
  name: string;
  description: string | null;
  exposed: boolean;
  viewPrivacy: Privacy;
  editPrivacy: Privacy;
  adminIdx: number;
  adminNick: string | null;
  logoUrl: string | null;
  viewMembers: SpaceMember[];
  editMembers: SpaceMember[];
  favorited: boolean;
  canEdit: boolean;
  canManage: boolean;
  joinStatus: JoinStatus;
  canRequestJoin: boolean;
}

export interface WikiTreeNode {
  wikiIdx: number;
  title: string;
  format: 'MARKDOWN' | 'GLIDER';
  authorNick: string | null;
  updatedAt: string;
  commentCount: number;
  children: WikiTreeNode[];
}

export interface WikiTreePage {
  page: number;
  pageSize: number;
  totalRoots: number;
  totalPages: number;
  items: WikiTreeNode[];
}

export const spaceKeys = {
  list: (scope: SpaceScope) => ['spaces', 'list', scope] as const,
  detail: (spaceIdx: number) => ['spaces', spaceIdx] as const,
  tree: (spaceIdx: number, page: number, size: number) => ['spaces', spaceIdx, 'tree', page, size] as const,
};

/** 공간 기본 그림(로고를 올리지 않았거나 그림을 못 읽을 때). 옛 화면과 같은 그림(48부터 화면 빌드에 들어 있다) */
export const DEFAULT_SPACE_LOGO = defaultSpaceLogo;

export const privacyLabel: Record<Privacy, string> = {
  ALLGROUP: '전체 공개',
  GROUP: '그룹 공개',
  USER: '구성원 공개',
};

export function useSpaces(scope: SpaceScope) {
  return useQuery({ queryKey: spaceKeys.list(scope), queryFn: () => api.get<SpaceListItem[]>(`/api/spaces?scope=${scope}`) });
}

export function useSpace(spaceIdx: number) {
  return useQuery({ queryKey: spaceKeys.detail(spaceIdx), queryFn: () => api.get<SpaceDetail>(`/api/spaces/${spaceIdx}`) });
}

/** 페이지를 넘기는 동안 앞 페이지를 그대로 보여 준다. size는 맨 위 문서 개수(10·20·50·100, 56) */
export function useWikiTree(spaceIdx: number, page: number, size: number, enabled: boolean) {
  return useQuery({
    queryKey: spaceKeys.tree(spaceIdx, page, size),
    queryFn: () => api.get<WikiTreePage>(`/api/spaces/${spaceIdx}/wiki-tree?page=${page}&size=${size}`),
    placeholderData: keepPreviousData,
    enabled,
  });
}

/** 공간 즐겨찾기 켜기·끄기. 끝나면 목록·정보·내 즐겨찾기를 다시 읽는다 */
export function useToggleSpaceFavorite() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ spaceIdx, on }: { spaceIdx: number; on: boolean }) =>
      on ? api.post<unknown>(`/api/spaces/${spaceIdx}/favorite`) : api.del<unknown>(`/api/favorites/SPACE/${spaceIdx}`),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['spaces'] });
      void queryClient.invalidateQueries({ queryKey: meKeys.favorites });
      void queryClient.invalidateQueries({ queryKey: ['dashboard'] }); // 39: 대시보드의 별
    },
  });
}

/**
 * 가입 신청. 공간 정보를 읽은 화면(메인)에서만 정보를 다시 읽는다(가입 상태 갱신).
 * 볼 권한이 없어 정보가 403이었던 화면에서 다시 읽으면 데이터가 없는 쿼리가 '불러오는 중'으로 돌아가
 * 403 안내와 "보냈습니다" 표시가 사라진다(TanStack Query 5)
 */
export function useJoinRequest() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (spaceIdx: number) => api.post<{ message: string }>(`/api/spaces/${spaceIdx}/join-requests`),
    onSuccess: (_data, spaceIdx) => {
      if (queryClient.getQueryState(spaceKeys.detail(spaceIdx))?.status === 'success') {
        void queryClient.invalidateQueries({ queryKey: spaceKeys.detail(spaceIdx) });
      }
    },
  });
}
