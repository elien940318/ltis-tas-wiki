// TAS Wiki React 화면 (R-019 7단계). 설정 이유는 sdd/01_planning/03_architecture/runtime-architecture.md "프런트엔드"
import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';

// 개발 서버가 요청을 넘길 앱 주소(docker compose의 app). 포트를 바꿨으면(.env APP_PORT) 이 값을 준다
const appUrl = process.env.TASWIKI_APP_URL ?? 'http://localhost:8080';

export default defineConfig({
  // 앱 안에서 /app/ 아래로 내려 준다(FrontendController, /app/assets/**)
  base: '/app/',
  plugins: [react()],
  build: {
    // Maven 빌드는 빌드 폴더(${build.dir}/frontend-dist)로 보낸다. 직접 실행하면 frontend/dist
    outDir: process.env.TASWIKI_FRONTEND_OUT_DIR ?? 'dist',
    emptyOutDir: true,
  },
  server: {
    port: 5173,
    strictPort: true,
    proxy: {
      // /app 밖의 모든 요청(API, 로그인·로그아웃, JSP 화면, /resource 정적 파일)을 앱으로 넘긴다.
      // changeOrigin을 켜지 않아 Host가 localhost:5173으로 남고, 로그인 뒤 이동 주소도 5173에 머문다.
      // 쿠키(세션, XSRF-TOKEN)는 포트를 가리지 않아 브라우저에서는 같은 출처처럼 동작한다(CORS 설정 없음).
      '^/(?!app(?:/|$|\\?))': { target: appUrl },
    },
  },
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.ts'],
    css: false,
  },
});
