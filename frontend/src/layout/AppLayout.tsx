import { useState } from 'react';
import { Anchor, AppShell, Button, Container, Group, Menu, Text, TextInput, UnstyledButton } from '@mantine/core';
import { Link, NavLink, Outlet, useNavigate } from 'react-router';
import { logout } from '../api/client';
import { useMe } from '../api/me';
import { menuTarget, useHeaderMenus, type HeaderMenu } from '../api/menus';

// React 화면 공통 레이아웃 (R-019). 아직 JSP인 화면은 일반 링크(<a>)로 연다(전체 새로고침).
// 34: 검색창(→ /search?q=). 원본 홍보 링크·저작권 줄은 두지 않는다(R-049).
// 46: 주 메뉴는 메뉴 데이터(/api/menus, 관리자 메뉴 관리)로 그린다(사용자 결정). 로고·검색·관리자 링크·로그아웃은 코드에 둔다.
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
                <HeaderMenus />
                {me.data?.admin && (
                  <Anchor href="/app/admin" size="sm">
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

/** 메뉴 하나를 링크로(화면 안 이동 또는 일반 링크). 주소가 없거나 안전하지 않으면 글자만 */
function MenuAnchor({ item }: { item: HeaderMenu }) {
  const target = menuTarget(item.url);
  if (!target) return <Text size="sm">{item.name}</Text>;
  if ('to' in target) {
    return (
      <Anchor component={NavLink} to={target.to} size="sm">
        {item.name}
      </Anchor>
    );
  }
  return (
    <Anchor href={target.href} size="sm">
      {item.name}
    </Anchor>
  );
}

/** 헤더 주 메뉴: 하위 메뉴가 있으면 펼침 메뉴. 못 읽으면 비운다(다른 기능은 그대로) */
function HeaderMenus() {
  const me = useMe();
  // 비밀번호 변경이 필요한 회원은 변경 화면 밖 API가 막혀 있다(40). 메뉴를 부르지 않는다
  const menus = useHeaderMenus(!!me.data && !me.data.passwordChangeRequired);
  if (!menus.data) return null;
  return (
    <>
      {menus.data.map((m) =>
        m.children && m.children.length > 0 ? (
          <Menu key={m.menuIdx} trigger="click-hover" openDelay={50} closeDelay={150} position="bottom-start" withinPortal>
            <Menu.Target>
              <UnstyledButton fz="sm" c="blue">
                {m.name}
              </UnstyledButton>
            </Menu.Target>
            <Menu.Dropdown>
              {m.children.map((c) => {
                const target = menuTarget(c.url);
                if (!target) {
                  return (
                    <Menu.Item key={c.menuIdx} disabled>
                      {c.name}
                    </Menu.Item>
                  );
                }
                return 'to' in target ? (
                  <Menu.Item key={c.menuIdx} component={Link} to={target.to}>
                    {c.name}
                  </Menu.Item>
                ) : (
                  <Menu.Item key={c.menuIdx} component="a" href={target.href}>
                    {c.name}
                  </Menu.Item>
                );
              })}
            </Menu.Dropdown>
          </Menu>
        ) : (
          <MenuAnchor key={m.menuIdx} item={m} />
        ),
      )}
    </>
  );
}
