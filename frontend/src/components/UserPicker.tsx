import { useState } from 'react';
import { ActionIcon, Badge, Button, Group, Loader, Stack, Text, TextInput } from '@mantine/core';
import { type UserOption, useUserSearch } from '../api/spaceSettings';
import { QueryError } from './QueryError';

// 회원 고르기 (36: 공간 권한·초대). 닉네임·이름으로 찾아 더하고, 고른 회원은 배지로 보여 준다(이름은 글자로).

export function UserPicker({
  label,
  value,
  onChange,
  exclude = [],
}: {
  label: string;
  value: UserOption[];
  onChange: (users: UserOption[]) => void;
  /** 결과에서 뺄 회원(관리자 자신 등) */
  exclude?: number[];
}) {
  const [input, setInput] = useState('');
  const [query, setQuery] = useState('');
  const search = useUserSearch(query);
  const chosen = new Set(value.map((u) => u.userIdx));
  const search_ = () => setQuery(input.trim());

  return (
    <Stack gap={6}>
      <Group gap="xs" align="flex-end" wrap="nowrap">
        <TextInput
          label={label}
          placeholder="닉네임 또는 이름"
          value={input}
          maxLength={50}
          onChange={(e) => setInput(e.currentTarget.value)}
          onKeyDown={(e) => {
            if (e.key === 'Enter') {
              e.preventDefault();
              search_();
            }
          }}
          style={{ flex: 1 }}
        />
        <Button variant="default" onClick={search_} disabled={!input.trim()}>
          찾기
        </Button>
      </Group>
      {query &&
        (search.isPending ? (
          <Loader size="sm" aria-label="찾는 중" />
        ) : search.isError ? (
          <QueryError error={search.error} />
        ) : (
          <Group gap={6} aria-label={`${label} 검색 결과`}>
            {search.data.filter((u) => !exclude.includes(u.userIdx)).length === 0 && (
              <Text size="sm" c="dimmed">
                찾은 회원이 없습니다.
              </Text>
            )}
            {search.data
              .filter((u) => !exclude.includes(u.userIdx))
              .map((u) => (
                <Button
                  key={u.userIdx}
                  size="compact-sm"
                  variant="light"
                  disabled={chosen.has(u.userIdx)}
                  onClick={() => onChange([...value, u])}
                  aria-label={`${u.nick} 더하기`}
                >
                  {u.nick}
                  {u.name ? ` (${u.name})` : ''}
                </Button>
              ))}
          </Group>
        ))}
      <Group gap={6} aria-label={`${label} 고른 회원`}>
        {value.length === 0 ? (
          <Text size="sm" c="dimmed">
            고른 회원이 없습니다.
          </Text>
        ) : (
          value.map((u) => (
            <Badge
              key={u.userIdx}
              variant="light"
              color="grape"
              tt="none"
              rightSection={
                <ActionIcon size="xs" variant="transparent" color="grape" aria-label={`${u.nick} 빼기`} onClick={() => onChange(value.filter((x) => x.userIdx !== u.userIdx))}>
                  ×
                </ActionIcon>
              }
            >
              {u.nick}
            </Badge>
          ))
        )}
      </Group>
    </Stack>
  );
}
