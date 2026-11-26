// 헤더 메뉴 (46-admin-system-screens, 사용자 결정: React 헤더가 메뉴 데이터를 읽는다)
import { useQuery } from '@tanstack/react-query';
import { api } from './client';

export interface HeaderMenu {
  menuIdx: number;
  name: string;
  /** 안전한 상대 주소만(서버가 거름). 없으면 묶음 메뉴 */
  url: string | null;
  children?: HeaderMenu[];
}

export const menuKeys = { header: ['menus', 'header'] as const };

/** enabled=false면 부르지 않는다(비밀번호 변경이 필요한 동안: 서버가 403으로 막고 클라이언트가 변경 화면으로 다시 보내 반복된다) */
export function useHeaderMenus(enabled = true) {
  return useQuery({
    queryKey: menuKeys.header,
    queryFn: () => api.get<HeaderMenu[]>('/api/menus'),
    enabled,
    staleTime: 5 * 60 * 1000,
    retry: false,
  });
}

/**
 * 메뉴 주소를 링크로: `/app/...`은 화면 안 이동(to), 그 밖의 사이트 안 주소는 일반 링크(href).
 * 서버도 거르지만 화면에서도 `/`로 시작하고 `//`가 아닌 주소만 쓴다.
 */
export function menuTarget(url: string | null | undefined): { to: string } | { href: string } | null {
  if (!url || url[0] !== '/' || url.startsWith('//') || /[\s\\]/.test(url)) return null;
  if (url === '/app') return { to: '/' };
  if (url.startsWith('/app/') || url.startsWith('/app?')) return { to: url.slice(4) };
  return { href: url };
}
