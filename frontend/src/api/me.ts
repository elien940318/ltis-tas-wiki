// 로그인 회원 자신의 데이터 (GET /api/me, /api/me/favorites, DELETE /api/favorites/...)
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from './client';
import defaultProfileImage from '../assets/default_img.jpg';

export interface Me {
  userIdx: number;
  userId: string;
  nick: string;
  grade: number;
  admin: boolean;
  passwordChangeRequired: boolean;
}

export interface FavoriteSpace {
  spaceIdx: number;
  name: string;
  addedAt: string;
}

export interface FavoriteWiki {
  wikiIdx: number;
  spaceIdx: number;
  title: string;
  addedAt: string;
}

export interface Favorites {
  spaces: FavoriteSpace[];
  wikis: FavoriteWiki[];
}

export type FavoriteType = 'SPACE' | 'WIKI';

export const meKeys = {
  me: ['me'] as const,
  favorites: ['me', 'favorites'] as const,
};

export function useMe() {
  return useQuery({ queryKey: meKeys.me, queryFn: () => api.get<Me>('/api/me'), staleTime: 5 * 60 * 1000 });
}

export function useFavorites() {
  return useQuery({ queryKey: meKeys.favorites, queryFn: () => api.get<Favorites>('/api/me/favorites') });
}

export function useDeleteFavorite() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ type, idx }: { type: FavoriteType; idx: number }) =>
      api.del<number>(`/api/favorites/${type}/${idx}`),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: meKeys.favorites }),
  });
}

/** 프로필 사진이 없을 때의 기본 그림(옛 화면과 같은 그림, 39. 48부터 화면 빌드에 들어 있다) */
export const DEFAULT_PROFILE_IMAGE = defaultProfileImage;
