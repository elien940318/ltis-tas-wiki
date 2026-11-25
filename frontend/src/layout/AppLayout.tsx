import { useState } from 'react';
import { Anchor, AppShell, Button, Container, Group, Text, TextInput } from '@mantine/core';
import { Link, NavLink, Outlet, useNavigate } from 'react-router';
import { logout } from '../api/client';
import { useMe } from '../api/me';

// React 화면 공통 레이아웃 (R-019). 아직 JSP인 화면은 일반 링크(<a>)로 연다(전체 새로고침).
// 34: 검색창(→ /search?q=), 내 위키·키워드·템플릿 메뉴. 원본 홍보 링크·저작권 줄은 두지 않는다(R-049).
export function AppLayout() {
  const me = useMe();

  return (
    <AppShell header={{ height: 56 }} padding="md">
      <AppShell.Header>
        <Container size="lg" h="100%">
          <Group h="100%" justify="space-between" wrap="nowrap">
            <Group gap="lg" wrap="nowrap">
              <Anchor component={Link} to="/dashboard" fw={700} c="dark" underline="never">
                TAS Wiki
              </Anchor>
              <Group gap="md" wrap="nowrap" visibleFrom="sm" component="nav" aria-label="주 메뉴">
                <Anchor component={NavLink} to="/dashboard" size="sm">
                  대시보드
                </Anchor>
                <Anchor component={NavLink} to="/spaces" size="sm">
                  공간
                </Anchor>
                <Anchor component={NavLink} to="/my/wikis" size="sm">
                  내 위키
                </Anchor>
                <Anchor component={NavLink} to="/tags" size="sm">
                  키워드
                </Anchor>
                <Anchor component={NavLink} to="/templates" size="sm">
                  템플릿
                </Anchor>
                <Anchor component={NavLink} to="/favorites" size="sm">
                  내 즐겨찾기
                </Anchor>
                <Anchor component={NavLink} to="/my/profile" size="sm">
                  내 정보
                </Anchor>
                {me.data?.admin && (
                  <Anchor href="/admin/index" size="sm">
                    관리자
                  </Anchor>
                )}
              </Group>
            </Group>
            <Group gap="sm" wrap="nowrap">
              <HeaderSearch />
              {me.data && (
                <Text size="sm" data-testid="me-nick" visibleFrom="sm">
                  {me.data.nick}
                </Text>
              )}
              <Button size="xs" variant="default" onClick={() => void logout()}>
                로그아웃
              </Button>
            </Group>
          </Group>
        </Container>
      </AppShell.Header>
      <AppShell.Main>
        <Container size="lg">
          <Outlet />
        </Container>
      </AppShell.Main>
    </AppShell>
  );
}

/** 위키 검색창. 제출하면 검색 화면으로(빈 값은 무시) */
function HeaderSearch() {
  const navigate = useNavigate();
  const [value, setValue] = useState('');
  return (
    <form
      role="search"
      aria-label="위키 검색"
      onSubmit={(event) => {
        event.preventDefault();
        const q = value.trim();
        if (!q) return;
        navigate(`/search?q=${encodeURIComponent(q)}`);
        setValue('');
      }}
    >
      <TextInput size="xs" placeholder="위키 검색" aria-label="검색어 입력" value={value} maxLength={100} onChange={(e) => setValue(e.currentTarget.value)} w={180} />
    </form>
  );
}
