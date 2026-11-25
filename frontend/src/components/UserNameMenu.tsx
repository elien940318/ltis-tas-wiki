import { Anchor, Menu, Text } from '@mantine/core';
import { notifications } from '@mantine/notifications';
import { ApiError } from '../api/client';
import { useMe } from '../api/me';
import { addFriend } from '../api/wiki';

// 회원 이름(39 대시보드. 옛 tooltip.js의 "인맥추가" 메뉴). 자기 자신·알 수 없는 회원은 이름 글자만.

export function UserNameMenu({ userIdx, nick, size = 'sm' }: { userIdx: number | null; nick: string | null; size?: string }) {
  const me = useMe();
  const name = nick ?? '알 수 없음';
  if (userIdx === null || !me.data || me.data.userIdx === userIdx) {
    return (
      <Text span size={size}>
        {name}
      </Text>
    );
  }
  const add = async () => {
    try {
      const r = await addFriend(userIdx);
      notifications.show({ message: r.message });
    } catch (error) {
      notifications.show({ color: 'red', title: '처리하지 못했습니다', message: error instanceof ApiError ? error.message : '다시 시도하세요.' });
    }
  };
  return (
    <Menu position="bottom-start" withinPortal>
      <Menu.Target>
        <Anchor component="button" type="button" size={size} c="inherit" aria-label={`${name} 메뉴`}>
          {name}
        </Anchor>
      </Menu.Target>
      <Menu.Dropdown>
        <Menu.Item onClick={() => void add()}>인맥 추가</Menu.Item>
      </Menu.Dropdown>
    </Menu>
  );
}
