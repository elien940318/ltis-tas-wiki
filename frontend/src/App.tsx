// 앱 최상위: 화면 주소(라우트) 목록, 서버 조회(React Query) 설정, Mantine 테마·색 모드(70)·알림.
import { lazy, Suspense, useEffect } from 'react';
import { Loader, localStorageColorSchemeManager, MantineProvider } from '@mantine/core';
import { Notifications } from '@mantine/notifications';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { Navigate, Route, Routes, useLocation } from 'react-router';
import { ApiError } from './api/client';
import { AppLayout } from './layout/AppLayout';
import { AdminHomePage, AdminKeywordsPage, AdminLayout, AdminPostsPage, AdminSpacesPage, AdminWikisPage } from './pages/AdminPages';
import { AdminGroupsPage, AdminUsersPage } from './pages/AdminMemberPages';
import { AdminAccessPage, AdminMenusPage } from './pages/AdminSystemPages';
import { BoardEditPage, BoardListPage, BoardNewPage, BoardPostPage } from './pages/BoardPages';
import { DashboardPage } from './pages/DashboardPage';
import { FavoritesPage } from './pages/FavoritesPage';
import { JoinPage, LoginPage } from './pages/GuestPages';
import { MyFriendsPage, MyGroupsPage, MyPasswordPage, MyProfilePage, MySpacesPage } from './pages/MyInfoPages';
import { MyWikisPage } from './pages/MyWikisPage';
import { SearchPage } from './pages/SearchPage';
import { SpaceCreatePage, SpaceSettingsPage } from './pages/SpaceFormPage';
import { SpaceInfoPage } from './pages/SpaceInfoPage';
import { SpaceMainPage } from './pages/SpaceMainPage';
import { SpaceMembersPage } from './pages/SpaceMembersPage';
import { SpacesPage } from './pages/SpacesPage';
import { TagsPage } from './pages/TagsPage';
import { TemplateViewPage, TemplatesPage } from './pages/TemplatesPage';
import { WikiViewPage } from './pages/WikiViewPage';
import { NotFoundPage } from './pages/NotFoundPage';
import { theme } from './theme';

export function createQueryClient() {
  return new QueryClient({
    defaultOptions: {
      queries: {
        // 4xx(권한·로그인·값 오류)는 다시 시도해도 같으므로 한 번만. 네트워크·5xx는 한 번 더
        retry: (failureCount, error) =>
          !(error instanceof ApiError && error.status >= 400 && error.status < 500) && failureCount < 1,
        refetchOnWindowFocus: false,
      },
    },
  });
}

// 작성·수정 화면은 편집기(CodeMirror)가 커서 그 화면을 열 때 불러온다
const WikiEditPage = lazy(() => import('./pages/WikiEditPage').then((m) => ({ default: m.WikiEditPage })));
const WikiNewPage = lazy(() => import('./pages/WikiEditPage').then((m) => ({ default: m.WikiNewPage })));
const WikiRevisionsPage = lazy(() => import('./pages/WikiRevisionsPage').then((m) => ({ default: m.WikiRevisionsPage })));
const TemplateNewPage = lazy(() => import('./pages/TemplateNewPage').then((m) => ({ default: m.TemplateNewPage })));
const TemplateEditPage = lazy(() => import('./pages/TemplateNewPage').then((m) => ({ default: m.TemplateEditPage })));

const loading = <Loader aria-label="불러오는 중" />;

/** 라우트. 주소 앞의 /app은 BrowserRouter의 basename(main.tsx) */
export function AppRoutes() {
  return (
    <Routes>
      {/* 로그인 전 화면(41): 공통 레이아웃(/api/me) 없이. 서버가 비로그인에게 이 두 주소만 연다 */}
      <Route path="login" element={<LoginPage />} />
      <Route path="join" element={<JoinPage />} />
      <Route element={<AppLayout />}>
        <Route index element={<Navigate to="/dashboard" replace />} />
        <Route path="dashboard" element={<DashboardPage />} />
        <Route path="favorites" element={<FavoritesPage />} />
        <Route path="wikis/:wikiIdx" element={<WikiViewPage />} />
        <Route path="wikis/:wikiIdx/edit" element={<Suspense fallback={loading}><WikiEditPage /></Suspense>} />
        <Route path="wikis/:wikiIdx/revisions" element={<Suspense fallback={loading}><WikiRevisionsPage /></Suspense>} />
        <Route path="spaces" element={<SpacesPage />} />
        <Route path="spaces/:spaceIdx" element={<SpaceMainPage />} />
        <Route path="spaces/new" element={<SpaceCreatePage />} />
        <Route path="spaces/:spaceIdx/info" element={<SpaceInfoPage />} />
        <Route path="spaces/:spaceIdx/settings" element={<SpaceSettingsPage />} />
        <Route path="spaces/:spaceIdx/members" element={<SpaceMembersPage />} />
        <Route path="spaces/:spaceIdx/board" element={<BoardListPage />} />
        <Route path="spaces/:spaceIdx/board/new" element={<BoardNewPage />} />
        <Route path="spaces/:spaceIdx/board/:postIdx" element={<BoardPostPage />} />
        <Route path="spaces/:spaceIdx/board/:postIdx/edit" element={<BoardEditPage />} />
        <Route path="spaces/:spaceIdx/wikis/new" element={<Suspense fallback={loading}><WikiNewPage /></Suspense>} />
        <Route path="my/wikis" element={<MyWikisPage />} />
        <Route path="my/profile" element={<MyProfilePage />} />
        <Route path="my/password" element={<MyPasswordPage />} />
        <Route path="my/spaces" element={<MySpacesPage />} />
        <Route path="my/friends" element={<MyFriendsPage />} />
        <Route path="my/groups" element={<MyGroupsPage />} />
        <Route path="search" element={<SearchPage />} />
        <Route path="tags" element={<TagsPage />} />
        <Route path="templates" element={<TemplatesPage />} />
        <Route path="templates/new" element={<Suspense fallback={loading}><TemplateNewPage /></Suspense>} />
        <Route path="templates/:templateIdx" element={<TemplateViewPage />} />
        <Route path="templates/:templateIdx/edit" element={<Suspense fallback={loading}><TemplateEditPage /></Suspense>} />
        {/* 관리자(42). 서버가 /app/admin을 등급 9에게만 연다 */}
        <Route path="admin" element={<AdminLayout />}>
          <Route index element={<AdminHomePage />} />
          <Route path="spaces" element={<AdminSpacesPage />} />
          <Route path="wikis" element={<AdminWikisPage />} />
          <Route path="keywords" element={<AdminKeywordsPage />} />
          <Route path="posts" element={<AdminPostsPage />} />
          {/* 회원·그룹(45) */}
          <Route path="users" element={<AdminUsersPage />} />
          <Route path="groups" element={<AdminGroupsPage />} />
          {/* 메뉴·접근 제어(46) */}
          <Route path="menus" element={<AdminMenusPage />} />
          <Route path="access" element={<AdminAccessPage />} />
        </Route>
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  );
}

// 70 (R-071): 다크 모드. 처음은 PC 설정(auto), 헤더에서 고른 값은 이 브라우저에 저장한다(서버에 두지 않음)
const colorSchemeManager = localStorageColorSchemeManager({ key: 'taswiki-color-scheme' });

/** 로그인·가입 화면은 옛 화면 그림(흰 바탕 GIF·JPG) 때문에 밝게 고정한다(70) */
export function isGuestPath(pathname: string): boolean {
  return /^\/(login|join)\/?$/.test(pathname);
}

/** 인쇄(PDF)하는 동안만 밝게. 저장한 선택은 바꾸지 않고 끝나면 되돌린다(70) */
function PrintInLight() {
  useEffect(() => {
    const root = document.documentElement;
    let previous: string | null = null;
    const before = () => {
      previous = root.getAttribute('data-mantine-color-scheme');
      root.setAttribute('data-mantine-color-scheme', 'light');
    };
    const after = () => {
      if (previous) root.setAttribute('data-mantine-color-scheme', previous);
      previous = null;
    };
    window.addEventListener('beforeprint', before);
    window.addEventListener('afterprint', after);
    return () => {
      window.removeEventListener('beforeprint', before);
      window.removeEventListener('afterprint', after);
    };
  }, []);
  return null;
}

export function App({ queryClient }: { queryClient: QueryClient }) {
  const { pathname } = useLocation();
  return (
    <MantineProvider
      theme={theme}
      colorSchemeManager={colorSchemeManager}
      defaultColorScheme="auto"
      forceColorScheme={isGuestPath(pathname) ? 'light' : undefined}
    >
      <PrintInLight />
      <Notifications position="top-right" />
      <QueryClientProvider client={queryClient}>
        <AppRoutes />
      </QueryClientProvider>
    </MantineProvider>
  );
}
