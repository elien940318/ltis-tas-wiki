// 로그인 전 계정 API (41-login-join-screens). 로그인 없이 부른다(보안 설정이 이 주소만 연다)
import { useQuery } from '@tanstack/react-query';
import { api, csrfToken } from './client';

export interface HomeStats {
  totalVisits: number;
  todayVisits: number;
  wikiCount: number;
  tagCount: number;
  /** R-076: 개발 환경(서버 설정 taswiki.dev-login-accounts)에서만 온다. 운영에는 없다 */
  devAccounts?: DevAccount[];
}

/** 로그인 화면에 보여 줄 개발용 시험 계정(R-076). password가 빈 계정은 비밀번호를 따로 받는다 */
export interface DevAccount {
  userId: string;
  password: string;
  role: string;
}

export interface JoinInput {
  userId: string;
  name: string;
  nick: string;
  password: string;
}

/** 서버 AccountService·PasswordService와 같다 */
export const NAME_MAX = 30;
export const NICK_MAX = 30;
export const USER_ID_MAX = 50;
export const PASSWORD_MIN = 6;

export function useHomeStats() {
  return useQuery({ queryKey: ['account', 'home'], queryFn: () => api.get<HomeStats>('/api/account/home') });
}

export function join(input: JoinInput) {
  return api.post<{ message: string }>('/api/account/join', input);
}

export function findId(nick: string, password: string) {
  return api.post<{ maskedId: string }>('/api/account/find-id', { nick, password });
}

/** 아이디 저장(옛 첫 화면의 saveUserId 쿠키 대신 브라우저 저장소). 저장소를 못 쓰면 저장하지 않는다 */
const SAVED_ID_KEY = 'taswiki.savedUserId';

export const savedUserId = {
  get(): string {
    try {
      return window.localStorage.getItem(SAVED_ID_KEY) ?? '';
    } catch {
      return '';
    }
  },
  set(userId: string | null): void {
    try {
      if (userId) {
        window.localStorage.setItem(SAVED_ID_KEY, userId);
      } else {
        window.localStorage.removeItem(SAVED_ID_KEY);
      }
    } catch {
      // 저장소를 쓸 수 없는 브라우저(사생활 보호 창 등)
    }
  },
};

/**
 * 로그인은 서버의 폼 처리(POST /user/login, Spring Security)로 보낸다. 화면을 옮겨 가야 자동 로그인 쿠키·저장된 요청 이동·
 * 비밀번호 강제 변경 이동이 서버 그대로 동작한다. CSRF 토큰은 폼 필드 _csrf(R-026). 테스트에서 바꿔 끼운다
 */
export const loginForm = {
  submit(form: HTMLFormElement): void {
    const field = form.elements.namedItem('_csrf') as HTMLInputElement | null;
    if (field) field.value = csrfToken() ?? '';
    form.submit();
  },
};
