import { Alert, Button, Group } from '@mantine/core';
import { ApiError } from '../api/client';

/** 조회 실패 안내. 로그인 필요·비밀번호 변경 필요는 클라이언트가 이미 화면을 옮기므로 일반 문장만 보여 준다 */
export function QueryError({ error, onRetry }: { error: unknown; onRetry?: () => void }) {
  const message = error instanceof ApiError ? error.message : '화면을 불러오지 못했습니다.';
  return (
    <Alert color="red" title="불러오지 못했습니다" role="alert">
      <Group justify="space-between" wrap="nowrap">
        <span>{message}</span>
        {onRetry && (
          <Button size="xs" variant="light" color="red" onClick={onRetry}>
            다시 시도
          </Button>
        )}
      </Group>
    </Alert>
  );
}
