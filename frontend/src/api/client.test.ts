import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { api, ApiError, csrfToken, logout, navigation } from './client';

function jsonResponse(status: number, body: unknown) {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });
}

describe('API 클라이언트', () => {
  let fetchMock: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    fetchMock = vi.fn();
    vi.stubGlobal('fetch', fetchMock);
    document.cookie = 'XSRF-TOKEN=' + encodeURIComponent('tok/en=1');
    vi.spyOn(navigation, 'toLogin').mockImplementation(() => {});
    vi.spyOn(navigation, 'assign').mockImplementation(() => {});
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
    document.cookie = 'XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT';
  });

  it('쿠키의 CSRF 토큰을 읽는다', () => {
    expect(csrfToken()).toBe('tok/en=1');
  });

  it('GET은 CSRF 헤더 없이 보내고 data를 돌려준다', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, { data: { nick: '닉' } }));

    await expect(api.get('/api/me')).resolves.toEqual({ nick: '닉' });

    const [url, init] = fetchMock.mock.calls[0];
    expect(url).toBe('/api/me');
    expect(init.method).toBe('GET');
    expect(init.credentials).toBe('same-origin');
    expect(init.headers['X-XSRF-TOKEN']).toBeUndefined();
  });

  it('GET 외 요청에는 X-XSRF-TOKEN 헤더를 붙인다', async () => {
    // 응답 본문은 한 번만 읽을 수 있으므로 호출마다 새로 만든다
    fetchMock.mockImplementation(() => Promise.resolve(jsonResponse(200, { data: 1 })));

    await api.del('/api/favorites/SPACE/3');
    await api.post('/api/friends', { targetUserIdx: 2 });

    expect(fetchMock.mock.calls[0][1].headers['X-XSRF-TOKEN']).toBe('tok/en=1');
    const post = fetchMock.mock.calls[1][1];
    expect(post.headers['X-XSRF-TOKEN']).toBe('tok/en=1');
    expect(post.headers['Content-Type']).toBe('application/json');
    expect(post.body).toBe('{"targetUserIdx":2}');
  });

  it('오류 응답을 ApiError(상태·코드·문장)로 바꾼다', async () => {
    fetchMock.mockResolvedValue(jsonResponse(403, { error: { code: 'FORBIDDEN', message: '권한이 없습니다.' } }));

    const error = await api.get('/api/x').catch((e: unknown) => e);

    expect(error).toBeInstanceOf(ApiError);
    expect(error).toMatchObject({ status: 403, code: 'FORBIDDEN', message: '권한이 없습니다.' });
    expect(navigation.toLogin).not.toHaveBeenCalled();
  });

  it('401이면 로그인 화면으로 보낸다', async () => {
    fetchMock.mockResolvedValue(jsonResponse(401, { error: { code: 'UNAUTHORIZED', message: '로그인이 필요합니다.' } }));

    await expect(api.get('/api/me')).rejects.toMatchObject({ status: 401 });
    expect(navigation.toLogin).toHaveBeenCalledTimes(1);
  });

  it('비밀번호 변경이 필요하면 변경 화면으로 보낸다', async () => {
    fetchMock.mockResolvedValue(
      jsonResponse(403, { error: { code: 'PASSWORD_CHANGE_REQUIRED', message: '비밀번호를 바꾸세요.' } }),
    );

    await expect(api.get('/api/me')).rejects.toMatchObject({ code: 'PASSWORD_CHANGE_REQUIRED' });
    expect(navigation.assign).toHaveBeenCalledWith('/app/my/password');
  });

  it('JSON이 아닌 응답도 ApiError로', async () => {
    fetchMock.mockResolvedValue(new Response('<html>', { status: 500 }));

    await expect(api.get('/api/x')).rejects.toMatchObject({ status: 500, code: 'INTERNAL_ERROR' });
  });

  it('로그아웃은 CSRF 토큰과 함께 POST /logout 뒤 로그인 화면으로', async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 200 }));

    await logout();

    const [url, init] = fetchMock.mock.calls[0];
    expect(url).toBe('/logout');
    expect(init.method).toBe('POST');
    expect(init.headers['X-XSRF-TOKEN']).toBe('tok/en=1');
    expect(navigation.assign).toHaveBeenCalledWith('/');
  });
});
