// 없는 화면 주소(/app/...)의 안내 화면.
import { Anchor, Stack, Text, Title } from '@mantine/core';

export function NotFoundPage() {
  return (
    <Stack>
      <Title order={2}>화면을 찾을 수 없습니다</Title>
      <Text>주소를 확인하세요.</Text>
      <Anchor href="/dashboard">대시보드로 가기</Anchor>
    </Stack>
  );
}
