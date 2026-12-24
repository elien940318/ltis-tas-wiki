// 메뉴별 위키 트리 API (96-semu-menu-tree, R-096). 연결 위키 번호는 볼 수 있는 위키일 때만 온다(R-043).
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from './client';

export interface SemuMenu {
  menuId: string;
  parentId: string | null;
  name: string | null;
  menuNo: string | null;
  level: string | null;
  seq: number | null;
  wikiIdx: number | null;
}

export const semuMenuKeys = { all: ['semu-menus'] as const };

export function useSemuMenus() {
  return useQuery({ queryKey: semuMenuKeys.all, queryFn: () => api.get<SemuMenu[]>('/api/semu-menus') });
}

/** 메뉴에 위키 연결 저장(null이면 지움). 끝나면 목록을 다시 읽는다 */
export function useSaveSemuMenuWiki() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ menuId, wikiIdx }: { menuId: string; wikiIdx: number | null }) =>
      api.put<{ wikiIdx: number | null }>(`/api/semu-menus/${encodeURIComponent(menuId)}/wiki`, { wikiIdx }),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: semuMenuKeys.all }),
  });
}
