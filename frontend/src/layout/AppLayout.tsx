import { Anchor, AppShell, Button, Container, Group, Text } from '@mantine/core';
import { NavLink, Outlet } from 'react-router';
import { logout } from '../api/client';
import { useMe } from '../api/me';

// React 화면 공통 레이아웃 (R-019). 아직 JSP인 화면은 일반 링크(<a>)로 연다(전체 새로고침).
export function AppLayout() {
  const me = useMe();

  return (
    <AppShell header={{ height: 56 }} padding="md">
      <AppShell.Header>
        <Container size="lg" h="100%">
          <Group h="100%" justify="space-between" wrap="nowrap">
            <Group gap="lg" wrap="nowrap">
              <Anchor href="/dashboard" fw={700} c="dark" underline="never">
                TAS Wiki
              </Anchor>
              <Anchor href="/dashboard" size="sm">
                대시보드
              </Anchor>
              <Anchor component={NavLink} to="/favorites" size="sm">
                내 즐겨찾기
              </Anchor>
              {me.data?.admin && (
                <Anchor href="/admin/index" size="sm">
                  관리자
                </Anchor>
              )}
            </Group>
            <Group gap="sm" wrap="nowrap">
              {me.data && (
                <Text size="sm" data-testid="me-nick">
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
