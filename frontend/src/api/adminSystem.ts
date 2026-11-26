// 관리자 헤더 메뉴·접근 제어 API (46-admin-system-screens). 관리자(등급 9)만 부를 수 있다(서버가 403)
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from './client';
import { menuKeys } from './menus';

export interface AdminMenu {
  menuIdx: number;
  name: string;
  url: string;
  /** 저장된 주소가 링크로 그려도 되는 주소인지(옛 데이터 확인용) */
  safeUrl: boolean;
  orderIdx: number | null;
  accessLevel: number | null;
  useYn: string;
  children?: AdminMenu[];
}

export interface AccessItem {
  accessIdx: number;
  ip: string;
  createdByNick: string | null;
  createdAt: string | null;
}

/** 서버 MenuManageService.LEVELS와 같다 */
export const LEVEL_LABELS: Record<string, string> = {
  '0': '모두',
  '1': '일반사용자',
  '3': '그룹관리자',
  '8': '사이트운영자',
  '9': '시스템어드민',
};

export const MENU_NAME_MAX = 30;
export const MENU_URL_MAX = 50;

const keys = {
  menus: ['admin-system', 'menus'] as const,
  access: ['admin-system', 'access'] as const,
};

export function useAdminMenus() {
  return useQuery({ queryKey: keys.menus, queryFn: () => api.get<AdminMenu[]>('/api/admin/menus') });
}

/** 메뉴를 바꾸면 관리 목록과 헤더 메뉴를 다시 읽는다 */
function useMenuMutation<T, R = unknown>(fn: (input: T) => Promise<R>) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: fn,
    onSuccess: () => {
      client.invalidateQueries({ queryKey: keys.menus });
      client.invalidateQueries({ queryKey: menuKeys.header });
    },
  });
}

export interface MenuInput {
  parentIdx?: number | null;
  name: string;
  url: string;
  orderIdx: number;
  accessLevel: number;
  useYn: string;
}

export function useCreateMenu() {
  return useMenuMutation((input: MenuInput) => api.post<{ menuIdx: number }>('/api/admin/menus', input));
}

export function useUpdateMenu() {
  return useMenuMutation(({ menuIdx, ...input }: MenuInput & { menuIdx: number }) => api.put(`/api/admin/menus/${menuIdx}`, input));
}

export function useDeleteMenu() {
  return useMenuMutation((menuIdx: number) => api.del(`/api/admin/menus/${menuIdx}`));
}

export function useAccessList() {
  return useQuery({ queryKey: keys.access, queryFn: () => api.get<{ currentIp: string | null; items: AccessItem[] }>('/api/admin/access') });
}

function useAccessMutation<T>(fn: (input: T) => Promise<unknown>) {
  const client = useQueryClient();
  return useMutation({ mutationFn: fn, onSuccess: () => client.invalidateQueries({ queryKey: keys.access }) });
}

export function useAddAccess() {
  return useAccessMutation((ip: string) => api.post('/api/admin/access', { ip }));
}

export function useRemoveAccess() {
  return useAccessMutation((accessIdx: number) => api.del(`/api/admin/access/${accessIdx}`));
}
