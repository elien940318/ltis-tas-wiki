// 로그인 전 화면 (41-login-join-screens): 로그인(통계·아이디 찾기)과 가입. 공통 레이아웃(/api/me)을 쓰지 않는다
import { useRef, useState, type FormEvent, type ReactNode } from 'react';
import { Link, useSearchParams } from 'react-router';
import {
  Alert,
  Anchor,
  Button,
  Center,
  Checkbox,
  Group,
  Modal,
  Paper,
  PasswordInput,
  SimpleGrid,
  Stack,
  Text,
  TextInput,
  Title,
} from '@mantine/core';
import { ApiError } from '../api/client';
import {
  NAME_MAX,
  NICK_MAX,
  PASSWORD_MIN,
  USER_ID_MAX,
  findId,
  join,
  loginForm,
  savedUserId,
  useHomeStats,
} from '../api/account';

function errorMessage(error: unknown) {
  return error instanceof ApiError ? error.message : '다시 시도하세요.';
}

function GuestLayout({ children }: { children: ReactNode }) {
  return (
    <Center mih="100vh" p="md" bg="gray.0">
      <Stack w="100%" maw={420}>
        <Title order={1} ta="center">
          TAS Wiki
        </Title>
        {children}
      </Stack>
    </Center>
  );
}

const loginErrors: Record<string, string> = {
  bad: '아이디 또는 비밀번호가 올바르지 않습니다.',
  disabled: '관리자 승인을 기다리는 계정입니다. 승인된 뒤 로그인할 수 있습니다.',
};

/** 통계(사용자 결정 2026-11-26: 옛 첫 화면 그대로). 읽지 못해도 로그인은 쓸 수 있게 조용히 숨긴다 */
function HomeStatsPanel() {
  const stats = useHomeStats();
  if (!stats.data) return null;
  const items = [
    { label: '방문 (전체 / 오늘)', value: `${stats.data.totalVisits} / ${stats.data.todayVisits}` },
    { label: '개설된 위키', value: String(stats.data.wikiCount) },
    { label: '총 태그', value: String(stats.data.tagCount) },
  ];
  return (
    <SimpleGrid cols={3} aria-label="통계">
      {items.map((item) => (
        <Paper key={item.label} withBorder p="xs" ta="center">
          <Text size="xs" c="dimmed">
            {item.label}
          </Text>
          <Text fw={700}>{item.value}</Text>
        </Paper>
      ))}
    </SimpleGrid>
  );
}

function FindIdModal({ opened, onClose }: { opened: boolean; onClose: () => void }) {
  const [nick, setNick] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [result, setResult] = useState<{ ok: boolean; text: string } | null>(null);

  const close = () => {
    setNick('');
    setPassword('');
    setResult(null);
    onClose();
  };

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setBusy(true);
    try {
      const data = await findId(nick, password);
      setResult({ ok: true, text: `가입한 아이디는 ${data.maskedId} 입니다.` });
    } catch (err) {
      setResult({ ok: false, text: errorMessage(err) });
    }
    setBusy(false);
  };

  return (
    <Modal opened={opened} onClose={close} title="아이디 찾기">
      <form aria-label="아이디 찾기" onSubmit={(e) => void submit(e)}>
        <Stack>
          <Text size="sm">닉네임과 비밀번호를 넣으면 가린 아이디를 알려 줍니다. 비밀번호를 잊었으면 관리자에게 초기화를 요청하세요.</Text>
          <TextInput label="닉네임" required value={nick} onChange={(e) => setNick(e.currentTarget.value)} />
          <PasswordInput label="비밀번호" required value={password} onChange={(e) => setPassword(e.currentTarget.value)} />
          {result && (
            <Alert color={result.ok ? 'teal' : 'red'} role="alert">
              {result.text}
            </Alert>
          )}
          <Group justify="flex-end">
            <Button type="submit" loading={busy} disabled={!nick.trim() || !password}>
              찾기
            </Button>
          </Group>
        </Stack>
      </form>
    </Modal>
  );
}

export function LoginPage() {
  const [params] = useSearchParams();
  const [userId, setUserId] = useState(() => savedUserId.get());
  const [password, setPassword] = useState('');
  const [saveId, setSaveId] = useState(() => savedUserId.get() !== '');
  const [remember, setRemember] = useState(false);
  const [invalid, setInvalid] = useState<string | null>(null);
  const [findOpen, setFindOpen] = useState(false);
  const formRef = useRef<HTMLFormElement>(null);
  const serverError = loginErrors[params.get('error') ?? ''] ?? (params.has('error') ? loginErrors.bad : null);

  const submit = (e: FormEvent) => {
    e.preventDefault();
    if (!userId.trim()) {
      setInvalid('아이디를 입력하세요.');
      return;
    }
    if (!password) {
      setInvalid('비밀번호를 입력하세요.');
      return;
    }
    savedUserId.set(saveId ? userId.trim() : null);
    if (formRef.current) loginForm.submit(formRef.current);
  };

  const error = invalid ?? serverError;
  return (
    <GuestLayout>
      <Paper withBorder p="lg" component="form" ref={formRef} method="post" action="/user/login" aria-label="로그인" onSubmit={submit}>
        <input type="hidden" name="_csrf" defaultValue="" />
        {/* 실패하면 서버가 이 화면으로 돌려보내며 이유를 붙인다(error=bad|disabled) */}
        <input type="hidden" name="spring-security-fail-redirect" value="/app/login" />
        <Stack>
          {error && (
            <Alert color="red" role="alert">
              {error}
            </Alert>
          )}
          <TextInput label="아이디" name="j_username" autoComplete="username" value={userId} onChange={(e) => setUserId(e.currentTarget.value)} />
          <PasswordInput label="비밀번호" name="j_password" autoComplete="current-password" value={password} onChange={(e) => setPassword(e.currentTarget.value)} />
          <Group>
            <Checkbox label="아이디 저장" checked={saveId} onChange={(e) => setSaveId(e.currentTarget.checked)} />
            <Checkbox
              label="자동 로그인"
              name="_spring_security_remember_me"
              value="true"
              checked={remember}
              onChange={(e) => setRemember(e.currentTarget.checked)}
            />
          </Group>
          <Button type="submit" fullWidth>
            로그인
          </Button>
          <Group justify="space-between">
            <Anchor component="button" type="button" size="sm" onClick={() => setFindOpen(true)}>
              아이디 찾기
            </Anchor>
            <Anchor component={Link} to="/join" size="sm">
              가입하기
            </Anchor>
          </Group>
        </Stack>
      </Paper>
      <HomeStatsPanel />
      <FindIdModal opened={findOpen} onClose={() => setFindOpen(false)} />
    </GuestLayout>
  );
}

export function JoinPage() {
  const [userId, setUserId] = useState('');
  const [name, setName] = useState('');
  const [nick, setNick] = useState('');
  const [password, setPassword] = useState('');
  const [check, setCheck] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [done, setDone] = useState(false);
  const mismatch = check.length > 0 && password !== check;
  const short = password.length > 0 && password.length < PASSWORD_MIN;

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (mismatch || short) return;
    setBusy(true);
    setError(null);
    try {
      await join({ userId: userId.trim(), name: name.trim(), nick: nick.trim(), password });
      setDone(true);
    } catch (err) {
      setError(errorMessage(err));
    }
    setBusy(false);
  };

  if (done) {
    return (
      <GuestLayout>
        <Alert color="teal" title="가입했습니다" role="status">
          관리자가 승인하면 로그인할 수 있습니다.
        </Alert>
        <Button component={Link} to="/login">
          로그인 화면으로
        </Button>
      </GuestLayout>
    );
  }

  return (
    <GuestLayout>
      <Paper withBorder p="lg" component="form" aria-label="가입" onSubmit={(e: FormEvent) => void submit(e)}>
        <Stack>
          <Title order={2} size="h4">
            가입
          </Title>
          {error && (
            <Alert color="red" role="alert">
              {error}
            </Alert>
          )}
          <TextInput
            label="아이디"
            description="영문·숫자와 . _ - @, 4~50자"
            required
            maxLength={USER_ID_MAX}
            autoComplete="username"
            value={userId}
            onChange={(e) => setUserId(e.currentTarget.value)}
          />
          <TextInput label="이름" required maxLength={NAME_MAX} value={name} onChange={(e) => setName(e.currentTarget.value)} />
          <TextInput label="닉네임" required maxLength={NICK_MAX} value={nick} onChange={(e) => setNick(e.currentTarget.value)} />
          <PasswordInput
            label="비밀번호"
            description={`${PASSWORD_MIN}자 이상`}
            required
            autoComplete="new-password"
            value={password}
            error={short ? `${PASSWORD_MIN}자 이상 입력하세요.` : undefined}
            onChange={(e) => setPassword(e.currentTarget.value)}
          />
          <PasswordInput
            label="비밀번호 확인"
            required
            autoComplete="new-password"
            value={check}
            error={mismatch ? '비밀번호와 다릅니다.' : undefined}
            onChange={(e) => setCheck(e.currentTarget.value)}
          />
          <Group justify="space-between">
            <Anchor component={Link} to="/login" size="sm">
              로그인 화면으로
            </Anchor>
            <Button type="submit" loading={busy} disabled={!userId.trim() || !name.trim() || !nick.trim() || !password || !check || mismatch || short}>
              가입
            </Button>
          </Group>
        </Stack>
      </Paper>
    </GuestLayout>
  );
}
