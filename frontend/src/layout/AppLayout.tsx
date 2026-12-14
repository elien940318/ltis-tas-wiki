import { Fragment, useState } from 'react';
import { Container, Menu, Text, useComputedColorScheme, useMantineColorScheme } from '@mantine/core';
import { Link, NavLink, Outlet, useNavigate } from 'react-router';
import { logout } from '../api/client';
import { useMe } from '../api/me';
import { menuTarget, useHeaderMenus, type HeaderMenu } from '../api/menus';
import { clearAllDrafts } from '../markdown/wikiDraft';
import { MARKDOWN_GUIDE_ID, MarkdownGuide } from '../components/MarkdownGuide';
import './legacy.css';

// React 화면 공통 레이아웃 (R-019).
// 34: 검색창(→ /search?q=). 원본 홍보 링크·저작권 줄은 두지 않는다(R-049).
// 46: 주 메뉴는 메뉴 데이터(/api/menus, 관리자 메뉴 관리)로 그린다(사용자 결정). 로고·검색·관리자 링크·로그아웃은 코드에 둔다.
// 50 (R-052, 사용자 결정): 헤더는 옛 JSP 화면처럼 파란 2단이다. 윗줄은 로고·주 메뉴(말풍선 펼침)·검색,
// 아랫줄(오른쪽 정렬)은 내 닉네임·관리자(관리자만)·로그아웃만 둔다. 본문은 그대로.
// 70 (R-071): 다크 모드 전환. 77 (R-078, 사용자 결정): 글자 버튼 대신 토글 스위치를 아랫줄 메뉴 뒤 세로선 오른쪽 맨 끝에 따로 둔다.
// 87 (R-090): 아랫줄 로그아웃 왼쪽 "마크다운 활용"(운영 서비스의 "위키마크업활용" 자리) → 오른쪽 안내 창. 메뉴 데이터가 아니라 코드에 둔다.
export function AppLayout() {
  const me = useMe();
  const [guideOpen, setGuideOpen] = useState(false);

  return (
    <>
      <header className="tw-header" role="banner">
        <div className="tw-main">
          <div className="tw-wrap">
            <h1 className="tw-logo">
              <Link to="/dashboard" title="home">
                지방세Wiki
              </Link>
            </h1>
            <div className="tw-spacer" />
            <nav aria-label="주 메뉴">
              <ul className="tw-navi">
                <HeaderMenus />
              </ul>
            </nav>
            <HeaderSearch />
          </div>
        </div>
        <div className="tw-sub">
          <div className="tw-wrap">
            <nav aria-label="사용자 메뉴">
              <ul className="tw-navi">
                {me.data && (
                  <>
                    <li>
                      <span data-testid="me-nick">{me.data.nick}</span>
                      <span> 님</span>
                    </li>
                    <li className="tw-bar" aria-hidden>
                      |
                    </li>
                  </>
                )}
                {me.data?.admin && (
                  <>
                    <li>
                      <a href="/app/admin">관리자</a>
                    </li>
                    <li className="tw-bar" aria-hidden>
                      |
                    </li>
                  </>
                )}
                <li>
                  <button
                    type="button"
                    aria-expanded={guideOpen}
                    aria-controls={MARKDOWN_GUIDE_ID}
                    onClick={() => setGuideOpen((o) => !o)}
                  >
                    마크다운 활용
                  </button>
                </li>
                <li className="tw-bar" aria-hidden>
                  |
                </li>
                <li>
                  <button
                    type="button"
                    onClick={() => {
                      clearAllDrafts(); // 64(R-062): 같은 PC를 여럿이 쓸 수 있어 위키 임시 저장본을 지운다
                      void logout();
                    }}
                  >
                    로그아웃
                  </button>
                </li>
              </ul>
            </nav>
            {/* 77 (R-078): 메뉴와 떨어진 맨 오른쪽 자리(앞에 옅은 세로선) */}
            <div className="tw-scheme-slot">
              <ColorSchemeToggle />
            </div>
          </div>
        </div>
      </header>
      <MarkdownGuide opened={guideOpen} onClose={() => setGuideOpen(false)} />
      <main>
        {/* 본문 폭은 옛 화면·헤더와 같은 980px(50, 좌우 여백 16px 포함 1012). 본문 모양은 그대로 */}
        <Container size={1012} py="md">
          <Outlet />
        </Container>
      </main>
    </>
  );
}

/**
 * 70 (R-071): 밝게·어둡게 보기 전환. 지금 보이는 모드(처음은 PC 설정)의 반대로 바꾸고 이 브라우저에 저장한다.
 * 77 (R-078): 토글 스위치(role="switch", 이름 "어둡게 보기", 켜짐 = 어둡게). 트랙 양쪽에 해·달이 늘 있고 흰 손잡이가 고른 쪽을 덮는다
 */
function ColorSchemeToggle() {
  const { setColorScheme } = useMantineColorScheme();
  const dark = useComputedColorScheme('light', { getInitialValueInEffect: false }) === 'dark';
  return (
    <button
      type="button"
      role="switch"
      aria-checked={dark}
      aria-label="어둡게 보기"
      title={dark ? '밝게 보기로 바꾸기' : '어둡게 보기로 바꾸기'}
      className="tw-scheme"
      onClick={() => setColorScheme(dark ? 'light' : 'dark')}
    >
      <span className="tw-scheme-track" aria-hidden>
        <span className="tw-scheme-knob" />
        <svg className="tw-scheme-sun" width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round">
          <circle cx="12" cy="12" r="4.5" fill="currentColor" />
          <path d="M12 1.5v2.5M12 20v2.5M1.5 12H4M20 12h2.5M4.6 4.6l1.8 1.8M17.6 17.6l1.8 1.8M4.6 19.4l1.8-1.8M17.6 6.4l1.8-1.8" />
        </svg>
        <svg className="tw-scheme-moon" width="12" height="12" viewBox="0 0 24 24" fill="currentColor">
          <path d="M20.5 14.6A8.6 8.6 0 0 1 9.4 3.5a8.8 8.8 0 1 0 11.1 11.1z" />
        </svg>
      </span>
    </button>
  );
}

/** 위키 검색창(옛 화면처럼 입력칸 + 검색 버튼). 제출하면 검색 화면으로(빈 값은 무시) */
function HeaderSearch() {
  const navigate = useNavigate();
  const [value, setValue] = useState('');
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
      <input type="text" aria-label="검색어 입력" value={value} maxLength={100} onChange={(e) => setValue(e.currentTarget.value)} />
      <button type="submit">검색</button>
    </form>
  );
}

/** 맨 위 메뉴 하나를 링크로(화면 안 이동 또는 일반 링크). 주소가 없거나 안전하지 않으면 글자만 */
function MenuAnchor({ item }: { item: HeaderMenu }) {
  const target = menuTarget(item.url);
  if (!target) return <Text span className="tw-item">{item.name}</Text>;
  if ('to' in target) {
    return (
      <NavLink to={target.to} className={({ isActive }) => (isActive ? 'tw-item active' : 'tw-item')}>
        {item.name}
      </NavLink>
    );
  }
  return (
    <a href={target.href} className="tw-item">
      {item.name}
    </a>
  );
}

/** 헤더 주 메뉴: 하위 메뉴가 있으면 말풍선 펼침 메뉴(마우스를 올리거나 누르면). 못 읽으면 비운다(다른 기능은 그대로) */
function HeaderMenus() {
  const me = useMe();
  // 비밀번호 변경이 필요한 회원은 변경 화면 밖 API가 막혀 있다(40). 메뉴를 부르지 않는다
  const menus = useHeaderMenus(!!me.data && !me.data.passwordChangeRequired);
  if (!menus.data) return null;
  return (
    <>
      {menus.data.map((m, i) => (
        <Fragment key={m.menuIdx}>
          {i > 0 && (
            <li className="tw-bar" aria-hidden>
              |
            </li>
          )}
          <li>
            {m.children && m.children.length > 0 ? (
              <Menu
                trigger="click-hover"
                openDelay={50}
                closeDelay={200}
                position="bottom"
                offset={8}
                withArrow
                arrowSize={14}
                withinPortal
                classNames={{ dropdown: 'tw-layer', arrow: 'tw-layer-arrow', item: 'tw-layer-item' }}
              >
                <Menu.Target>
                  <button type="button" className="tw-item">
                    {m.name}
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
        </Fragment>
      ))}
    </>
  );
}
