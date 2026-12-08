import { useEffect, useMemo, useState } from 'react';
import { Alert, Button, Group, Loader, Modal, Select, Stack, Text } from '@mantine/core';
import { notifications } from '@mantine/notifications';
import { useQueryClient } from '@tanstack/react-query';
import { ApiError } from '../api/client';
import { type Wiki, moveWiki, useMoveParents, useMoveSpaces } from '../api/wiki';

// 위키 이동 창 (R-066, 65). 공간과 부모(없으면 맨 위)를 고르면 하위 글과 함께 옮긴다.
// 누가 옮길 수 있는지(처음 쓴 사람·등급 9 + 양쪽 공간 수정 권한)는 서버가 검사한다. 화면은 canMove로 버튼만 보인다.

const TOP = 'top';

export function WikiMoveDialog({
  wiki,
  opened,
  onClose,
  onMoved,
}: {
  wiki: Wiki;
  opened: boolean;
  onClose: () => void;
  onMoved: () => void;
}) {
  const queryClient = useQueryClient();
  const [spaceIdx, setSpaceIdx] = useState<number | null>(null);
  const [parent, setParent] = useState<string>(TOP);
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const spaces = useMoveSpaces(wiki.wikiIdx, opened);
  const parents = useMoveParents(wiki.wikiIdx, opened ? spaceIdx : null);

  useEffect(() => {
    if (opened) {
      setSpaceIdx(wiki.spaceIdx);
      setParent(TOP);
      setError(null);
    }
  }, [opened, wiki.spaceIdx]);

  const levels = useMemo(() => new Map((parents.data ?? []).map((p) => [String(p.wikiIdx), p.level])), [parents.data]);
  const parentOptions = useMemo(
    () => [{ value: TOP, label: '맨 위 (부모 없음)' }, ...(parents.data ?? []).map((p) => ({ value: String(p.wikiIdx), label: p.title }))],
    [parents.data],
  );

  const submit = async () => {
    if (spaceIdx === null) return;
    setSaving(true);
    setError(null);
    try {
      const r = await moveWiki(wiki.wikiIdx, spaceIdx, parent === TOP ? null : Number(parent));
      notifications.show({ color: 'teal', message: r.moved > 1 ? `하위 글 ${r.moved - 1}개와 함께 옮겼습니다.` : '옮겼습니다.' });
      void queryClient.invalidateQueries();
      onClose();
      onMoved();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : '다시 시도하세요.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <Modal opened={opened} onClose={onClose} title="위키 이동">
      <Stack>
        <Text size="sm">
          &quot;{wiki.title}&quot; 문서를 옮길 곳을 고르세요. 고른 문서의 마지막 하위 글 다음에 놓입니다.
        </Text>
        {wiki.childCount > 0 && (
          <Alert color="blue" title={`하위 글 ${wiki.childCount}개도 함께 옮겨집니다`}>
            첨부·댓글·태그·리비전도 그대로 따라갑니다.
          </Alert>
        )}
        {spaces.isPending ? (
          <Loader size="sm" aria-label="공간 불러오는 중" />
        ) : (
          <Select
            label="공간"
            searchable
            allowDeselect={false}
            data={(spaces.data ?? []).map((s) => ({ value: String(s.spaceIdx), label: s.current ? `${s.name} (지금 공간)` : s.name }))}
            value={spaceIdx === null ? null : String(spaceIdx)}
            onChange={(v) => {
              setSpaceIdx(v === null ? null : Number(v));
              setParent(TOP);
            }}
          />
        )}
        <Select
          label="부모 문서"
          description="제목으로 찾을 수 있습니다. 옮기는 문서와 그 하위 글은 고를 수 없습니다."
          searchable
          allowDeselect={false}
          disabled={parents.isPending}
          data={parentOptions}
          value={parent}
          onChange={(v) => setParent(v ?? TOP)}
          renderOption={({ option }) => (
            <Text size="sm" pl={(levels.get(option.value) ?? 0) * 16}>
              {option.label}
            </Text>
          )}
        />
        {error && (
          <Alert color="red" title="옮기지 못했습니다" role="alert">
            {error}
          </Alert>
        )}
        <Group justify="flex-end">
          <Button variant="default" onClick={onClose}>
            취소
          </Button>
          <Button loading={saving} disabled={spaceIdx === null} onClick={() => void submit()}>
            옮기기
          </Button>
        </Group>
      </Stack>
    </Modal>
  );
}
