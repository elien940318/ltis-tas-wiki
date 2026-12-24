// Mantine 테마 (101, R-101 D안): 브랜드 파랑·모서리·글꼴·어두운 색과 컴포넌트 기본값. 모든 화면이 이 값을 같이 쓴다.
import {
  ActionIcon,
  Badge,
  Button,
  Card,
  createTheme,
  Menu,
  Modal,
  Paper,
  Table,
  Tabs,
  Tooltip,
  type MantineColorsTuple,
} from '@mantine/core';

/** 옛 헤더 색 #157eb7(6번)을 가운데 둔 10단계 */
const brand: MantineColorsTuple = [
  '#e8f3fa',
  '#cfe5f3',
  '#a2cce8',
  '#71b1dc',
  '#4a9bd2',
  '#2f8dcb',
  '#157eb7',
  '#0f6a9c',
  '#0b5684',
  '#06425f',
];

/** 어둡게 보기: GitHub 계열 회색(0 글자 … 4 선 … 6 상자 … 7 바탕) */
const dark: MantineColorsTuple = [
  '#d1d7e0',
  '#b7bdc8',
  '#9198a1',
  '#6e7681',
  '#3d444d',
  '#2a313c',
  '#151b23',
  '#0d1117',
  '#090c10',
  '#05070a',
];

export const FONT_FAMILY = 'Pretendard, "Malgun Gothic", "맑은 고딕", system-ui, -apple-system, "Segoe UI", sans-serif';

export const theme = createTheme({
  primaryColor: 'brand',
  primaryShade: { light: 6, dark: 5 },
  colors: { brand, dark },
  fontFamily: FONT_FAMILY,
  headings: { fontFamily: FONT_FAMILY, fontWeight: '700' },
  defaultRadius: 'sm',
  radius: { xs: '4px', sm: '6px', md: '8px', lg: '12px', xl: '16px' },
  components: {
    Button: Button.extend({ defaultProps: { radius: 'sm' } }),
    ActionIcon: ActionIcon.extend({ defaultProps: { radius: 'sm' } }),
    Badge: Badge.extend({ defaultProps: { radius: 'sm', variant: 'light' } }),
    Card: Card.extend({ defaultProps: { withBorder: true, radius: 'sm', shadow: 'none' } }),
    Paper: Paper.extend({ defaultProps: { radius: 'sm', shadow: 'none' } }),
    Table: Table.extend({ defaultProps: { highlightOnHover: true, verticalSpacing: 'xs', horizontalSpacing: 'sm' } }),
    Tabs: Tabs.extend({ defaultProps: { variant: 'default' } }),
    Menu: Menu.extend({ defaultProps: { shadow: 'md', radius: 'sm', withinPortal: true } }),
    Modal: Modal.extend({ defaultProps: { radius: 'md' } }),
    Tooltip: Tooltip.extend({ defaultProps: { openDelay: 300, withArrow: true } }),
  },
});
