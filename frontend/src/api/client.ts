// 서버 REST API 호출 (R-019). 규칙: sdd/01_planning/05_api/api-conventions.md
// - 같은 출처라 세션 쿠키가 그대로 간다(CORS 없음)
// - GET 외 요청에는 CSRF 토큰: 쿠키 XSRF-TOKEN → 헤더 X-XSRF-TOKEN (R-026)
// - 성공 {data}, 오류 {error: {code, message}}

export class ApiError extends Error {
  readonly status: number;
  readonly code: string;

  constructor(status: number, code: string, message: string) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.code = code;
  }
}

/** 화면 이동(테스트에서 바꿔 끼운다) */
export const navigation = {
  /** 로그인 화면으로. 앱이 내려 준 화면이면 다시 열어 서버가 로그인 화면으로 보내고 로그인 뒤 이 주소로 돌아오게 한다(저장된 요청).
   *  Vite 개발 서버의 화면은 서버가 지키지 않으므로 로그인 화면(/)으로 바로 간다 */
  toLogin(): void {
    if (import.meta.env.DEV) {
      window.location.assign('/');
    } else {
      window.location.reload();
    }
  },
  assign(url: string): void {
    window.location.assign(url);
  },
};

/** 비밀번호 강제 변경 화면(R-034, 40에서 React로) */
export const PASSWORD_CHANGE_PATH = '/app/my/password';

export function csrfToken(): string | undefined {
  const match = document.cookie.split('; ').find((part) => part.startsWith('XSRF-TOKEN='));
  return match ? decodeURIComponent(match.substring('XSRF-TOKEN='.length)) : undefined;
}

type Method = 'GET' | 'POST' | 'PUT' | 'DELETE';

export async function apiRequest<T>(method: Method, path: string, body?: unknown): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' };
  if (method !== 'GET') {
    const token = csrfToken();
    if (token) {
      headers['X-XSRF-TOKEN'] = token;
    }
  }
  // 파일 올리기(FormData)는 브라우저가 multipart 경계를 붙인다. 토큰은 본문이 아니라 헤더로(R-026)
  const multipart = typeof FormData !== 'undefined' && body instanceof FormData;
  if (body !== undefined && !multipart) {
    headers['Content-Type'] = 'application/json';
  }

  let response: Response;
  try {
    response = await fetch(path, {
      method,
      headers,
      body: body === undefined ? undefined : multipart ? (body as FormData) : JSON.stringify(body),
      credentials: 'same-origin',
    });
  } catch {
    throw new ApiError(0, 'NETWORK_ERROR', '서버에 연결하지 못했습니다. 잠시 뒤 다시 시도하세요.');
  }

  const json = (await response.json().catch(() => null)) as
    | { data?: T; error?: { code?: string; message?: string } }
    | null;

  if (response.ok && json && 'data' in json) {
    return json.data as T;
  }

  const error = new ApiError(
    response.status,
    json?.error?.code ?? (response.status === 401 ? 'UNAUTHORIZED' : 'INTERNAL_ERROR'),
    json?.error?.message ?? '요청을 처리하지 못했습니다.',
  );
  if (error.status === 401) {
    navigation.toLogin();
  } else if (error.code === 'PASSWORD_CHANGE_REQUIRED') {
    navigation.assign(PASSWORD_CHANGE_PATH);
  }
  throw error;
}

export const api = {
  get: <T>(path: string) => apiRequest<T>('GET', path),
  post: <T>(path: string, body?: unknown) => apiRequest<T>('POST', path, body),
  put: <T>(path: string, body?: unknown) => apiRequest<T>('PUT', path, body),
  del: <T>(path: string) => apiRequest<T>('DELETE', path),
  /** multipart 업로드(POST) */
  upload: <T>(path: string, form: FormData) => apiRequest<T>('POST', path, form),
};

/** 로그아웃(POST /logout, CSRF 토큰 필요). 끝나면 로그인 화면으로 */
export async function logout(): Promise<void> {
  const token = csrfToken();
  try {
    await fetch('/logout', {
      method: 'POST',
      headers: token ? { 'X-XSRF-TOKEN': token } : {},
      credentials: 'same-origin',
      redirect: 'manual',
    });
  } finally {
    navigation.assign('/');
  }
}
