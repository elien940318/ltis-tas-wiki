// 없는 화면 주소(/app/...)의 안내 화면. 101(R-101 D안): 가운데 큰 404와 안내, 주 동작은 대시보드로
import { Button, Stack, Text, Title } from '@mantine/core';
import { IconHome } from '../icons';

export function NotFoundPage() {
  return (
    <Stack align="center" gap="sm" py={64} ta="center">
      <Text fz={64} fw={800} lh={1} c="dimmed" aria-hidden style={{ letterSpacing: '-2px' }}>
        404
      </Text>
      <Title order={2} fz={22}>
        화면을 찾을 수 없습니다
      </Title>
      <Text c="dimmed">주소를 확인하세요.</Text>
      <Button component="a" href="/dashboard" mt="sm" leftSection={<IconHome size={16} stroke={1.8} />}>
        대시보드로 가기
      </Button>
    </Stack>
  );
}
