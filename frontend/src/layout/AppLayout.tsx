import { useRef, useState } from 'react';
import { Avatar, Container, Menu, Text, Tooltip, useComputedColorScheme, useMantineColorScheme } from '@mantine/core';
import { useHotkeys } from '@mantine/hooks';
import { IconBook2, IconChevronDown, IconFileText, IconLogout, IconMoon, IconSearch, IconShieldCog, IconSun, IconUser } from '../icons';
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router';
import { logout } from '../api/client';
import { useMe } from '../api/me';
import { menuTarget, useHeaderMenus, type HeaderMenu } from '../api/menus';
import { clearAllDrafts } from '../markdown/wikiDraft';
import { MARKDOWN_GUIDE_ID, MarkdownGuide } from '../components/MarkdownGuide';
import './app.css';

// React 화면 공통 레이아웃 (R-019).
// 34: 검색창(→ /search?q=). 원본 홍보 링크·저작권 줄은 두지 않는다(R-049).
// 46: 주 메뉴는 메뉴 데이터(/api/menus, 관리자 메뉴 관리)로 그린다(사용자 결정). 로고·검색·관리자 링크·로그아웃은 코드에 둔다.
// 70 (R-071)·77 (R-078): 다크 모드 전환 스위치(role="switch", 이름 "어둡게 보기"). 87 (R-090): "마크다운 활용" → 오른쪽 안내 창.
// 101 (R-101 D안, 사용자 결정): 2단은 유지하고 모양을 바꾼다. 윗줄은 로고·가운데 검색창(/ 키)·마크다운 활용·밝게/어둡게·
// 사용자 메뉴(내 정보·내 위키·관리자·로그아웃), 아랫줄은 메뉴 데이터를 밑줄 탭으로 그리고 오른쪽 끝에 관리자(관리자만).
export function AppLayout() {
  const me = useMe();
  const [guideOpen, setGuideOpen] = useState(false);

  return (
    <>
      <header className="tw-hd" role="banner">
        <div className="tw-hd-in tw-hd-top">
          <h1 className="tw-logo">
            <Link to="/dashboard" title="home">
              <span className="tw-logo-mark" aria-hidden>
                W
              </span>
              지방세Wiki
            </Link>
          </h1>
          <div className="tw-hd-spacer" />
          <HeaderSearch />
          <div className="tw-hd-spacer" />
          <Tooltip label="마크다운 활용">
            <button
              type="button"
              className="tw-hd-tool"
              aria-label="마크다운 활용"
              aria-expanded={guideOpen}
              aria-controls={MARKDOWN_GUIDE_ID}
              onClick={() => setGuideOpen((o) => !o)}
            >
              <IconBook2 size={17} stroke={1.7} />
            </button>
          </Tooltip>
          <ColorSchemeToggle />
          <UserMenu />
        </div>
        <div className="tw-hd-in tw-hd-tabs">
          <nav aria-label="주 메뉴" style={{ display: 'flex' }}>
            <ul className="tw-tabs">
              <HeaderMenus />
            </ul>
          </nav>
          <div className="tw-hd-spacer" />
          <nav aria-label="사용자 메뉴" style={{ display: 'flex' }}>
            {me.data?.admin && (
              <NavLink to="/admin" className={({ isActive }) => (isActive ? 'tw-tab active' : 'tw-tab')}>
                <IconShieldCog size={15} stroke={1.7} />
                관리자
              </NavLink>
            )}
          </nav>
        </div>
      </header>
      <MarkdownGuide opened={guideOpen} onClose={() => setGuideOpen(false)} />
      <main>
        {/* 본문 폭 1160px(좌우 여백 16px 포함 1192, 101) */}
        <Container size={1192} py="md">
          <Outlet />
        </Container>
      </main>
    </>
  );
}

/** 사용자 메뉴: 사진 자리(닉네임 첫 글자)와 닉네임 → 내 정보·내 위키·관리자(관리자만)·로그아웃 */
function UserMenu() {
  const me = useMe();
  if (!me.data) return null;
  const { nick, userId, admin } = me.data;
  return (
    <Menu position="bottom-end" width={240} offset={6}>
      <Menu.Target>
        <button type="button" className="tw-user" aria-label={`${nick} 님 메뉴`}>
          <Avatar size={26} radius="xl" color="brand" aria-hidden>
            {nick.slice(0, 1).toUpperCase()}
          </Avatar>
          <span data-testid="me-nick">{nick}</span>
          <IconChevronDown size={14} stroke={1.8} aria-hidden />
        </button>
      </Menu.Target>
      <Menu.Dropdown>
        <Menu.Label>
          <Text size="sm" fw={700} c="var(--mantine-color-text)">
            {nick} 님
          </Text>
          <Text size="xs" c="dimmed" truncate>
            {userId}
          </Text>
        </Menu.Label>
        <Menu.Divider />
        <Menu.Item component={Link} to="/my/profile" leftSection={<IconUser size={16} stroke={1.7} />}>
          내 정보
        </Menu.Item>
        <Menu.Item component={Link} to="/my/wikis" leftSection={<IconFileText size={16} stroke={1.7} />}>
          내 위키
        </Menu.Item>
        {admin && (
          <Menu.Item component={Link} to="/admin" leftSection={<IconShieldCog size={16} stroke={1.7} />}>
            관리자 화면
          </Menu.Item>
        )}
        <Menu.Divider />
        <Menu.Item
          leftSection={<IconLogout size={16} stroke={1.7} />}
          onClick={() => {
            clearAllDrafts(); // 64(R-062): 같은 PC를 여럿이 쓸 수 있어 위키 임시 저장본을 지운다
            void logout();
          }}
        >
          로그아웃
        </Menu.Item>
      </Menu.Dropdown>
    </Menu>
  );
}

/**
 * 70 (R-071): 밝게·어둡게 보기 전환. 지금 보이는 모드(처음은 PC 설정)의 반대로 바꾸고 이 브라우저에 저장한다.
 * 77 (R-078): 스위치(role="switch", 이름 "어둡게 보기", 켜짐 = 어둡게). 101: 헤더 도구 버튼 모양, 지금 모드의 아이콘(해·달)
 */
function ColorSchemeToggle() {
  const { setColorScheme } = useMantineColorScheme();
  const dark = useComputedColorScheme('light', { getInitialValueInEffect: false }) === 'dark';
  return (
    <Tooltip label={dark ? '밝게 보기로 바꾸기' : '어둡게 보기로 바꾸기'}>
      <button
        type="button"
        role="switch"
        aria-checked={dark}
        aria-label="어둡게 보기"
        className="tw-hd-tool tw-scheme"
        onClick={() => setColorScheme(dark ? 'light' : 'dark')}
      >
        {dark ? <IconSun size={17} stroke={1.7} /> : <IconMoon size={17} stroke={1.7} />}
      </button>
    </Tooltip>
  );
}

/** 위키 검색창. 제출하면 검색 화면으로(빈 값은 무시). 101: 화면 어디서든 / 키로 검색창으로 */
function HeaderSearch() {
  const navigate = useNavigate();
  const [value, setValue] = useState('');
  const input = useRef<HTMLInputElement>(null);
  useHotkeys([['/', () => input.current?.focus()]]);
  return (
    <form
      className="tw-search"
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
      <IconSearch className="tw-search-icon" size={15} stroke={1.8} aria-hidden />
      <input
        ref={input}
        type="text"
        aria-label="검색어 입력"
        placeholder="위키 검색 — 제목·본문"
        value={value}
        maxLength={100}
        onChange={(e) => setValue(e.currentTarget.value)}
      />
      <kbd aria-hidden>/</kbd>
      <button type="submit" aria-label="검색">
        <IconSearch size={14} stroke={2} />
      </button>
    </form>
  );
}

/** 화면 안 주소(/spaces?scope=…)가 지금 화면이면 true. 쿼리가 있으면 쿼리까지 같아야 한다 */
function isCurrent(to: string, pathname: string, search: string): boolean {
  const [path, query] = to.split('?');
  if (query !== undefined) return pathname === path && search === `?${query}`;
  return pathname === path || pathname.startsWith(`${path}/`);
}

/** 맨 위 메뉴 하나를 탭 링크로(화면 안 이동 또는 일반 링크). 주소가 없거나 안전하지 않으면 글자만 */
function MenuAnchor({ item }: { item: HeaderMenu }) {
  const target = menuTarget(item.url);
  if (!target) return <Text span className="tw-tab">{item.name}</Text>;
  if ('to' in target) {
    return (
      <NavLink to={target.to} className={({ isActive }) => (isActive ? 'tw-tab active' : 'tw-tab')}>
        {item.name}
      </NavLink>
    );
  }
  return (
    <a href={target.href} className="tw-tab">
      {item.name}
    </a>
  );
}

/** 헤더 주 메뉴: 하위 메뉴가 있으면 펼침 메뉴(마우스를 올리거나 누르면). 지금 화면이 하위 메뉴면 부모 탭에 밑줄. 못 읽으면 비운다 */
function HeaderMenus() {
  const me = useMe();
  const { pathname, search } = useLocation();
  // 비밀번호 변경이 필요한 회원은 변경 화면 밖 API가 막혀 있다(40). 메뉴를 부르지 않는다
  const menus = useHeaderMenus(!!me.data && !me.data.passwordChangeRequired);
  if (!menus.data) return null;
  return (
    <>
      {menus.data.map((m) => (
        <li key={m.menuIdx}>
          {m.children && m.children.length > 0 ? (
            <Menu trigger="click-hover" openDelay={50} closeDelay={200} position="bottom-start" offset={0}>
              <Menu.Target>
                <button
                  type="button"
                  className={
                    m.children.some((c) => {
                      const t = menuTarget(c.url);
                      return !!t && 'to' in t && isCurrent(t.to, pathname, search);
                    })
                      ? 'tw-tab active'
                      : 'tw-tab'
                  }
                >
                  {m.name}
                  <IconChevronDown className="tw-chev" size={13} stroke={1.8} aria-hidden />
                </button>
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
            <MenuAnchor item={m} />
          )}
        </li>
      ))}
    </>
  );
}
