// 로그인 전 화면 (41-login-join-screens): 로그인(통계·아이디 찾기)과 가입. 공통 레이아웃(/api/me)을 쓰지 않는다
// 50 (R-052, 사용자 결정): 옛 JSP 첫 화면 배치(파란 헤더, 회색 상자의 안내·LOGIN 영역, 베스트·최신 Wiki 자리, 아이콘 통계).
// 원본 홍보 문구·저작권 줄은 넣지 않는다(R-049)
import { useRef, useState, type FormEvent, type ReactNode } from 'react';
import { Link, useSearchParams } from 'react-router';
import {
  Alert,
  Anchor,
  Button,
  Checkbox,
  Group,
  Modal,
  Paper,
  PasswordInput,
  Stack,
  Text,
  TextInput,
  Title,
} from '@mantine/core';
import { ApiError } from '../api/client';
import {
  type DevAccount,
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
import '../layout/legacy.css';

function errorMessage(error: unknown) {
  return error instanceof ApiError ? error.message : '다시 시도하세요.';
}

/** 옛 비로그인 헤더(파란 윗줄에 로고만, 빈 아랫줄)와 본문 폭 920px */
function GuestLayout({ children }: { children: ReactNode }) {
  return (
    <div className="tw-guest">
      <header className="tw-header" role="banner">
        <div className="tw-main">
          <div className="tw-wrap tw-narrow">
            <h1 className="tw-logo">
              <a href="/">TAS Wiki</a>
            </h1>
          </div>
        </div>
        <div className="tw-sub" />
      </header>
      <div className="tw-wrap tw-narrow tw-guest-body">{children}</div>
    </div>
  );
}

const loginErrors: Record<string, string> = {
  bad: '아이디 또는 비밀번호가 올바르지 않습니다.',
  disabled: '관리자 승인을 기다리는 계정입니다. 승인된 뒤 로그인할 수 있습니다.',
};

/** 통계(사용자 결정 2026-11-26: 옛 첫 화면 그대로, 50부터 옛 아이콘 그림). 읽지 못하면 숫자 자리를 비운다(로그인은 그대로) */
function HomeStatsPanel() {
  const stats = useHomeStats();
  const d = stats.data;
  return (
    <div className="tw-count" role="region" aria-label="통계">
      <h2>통계</h2>
      <div className="tw-box-count">
        <div className="tw-visit">
          <h3>방문</h3>
          <div>{d ? `${d.totalVisits} / ${d.todayVisits}` : '-'}</div>
        </div>
        <div className="tw-wiki">
          <h3>개설된 Wiki</h3>
          <div>{d ? String(d.wikiCount) : '-'}</div>
        </div>
        <div className="tw-tag">
          <h3>총태그</h3>
          <div>{d ? String(d.tagCount) : '-'}</div>
        </div>
      </div>
    </div>
  );
}

/**
 * R-076: 개발용 시험 계정 목록. 서버가 개발 설정일 때만 devAccounts를 보내므로 운영에서는 아무것도 그리지 않는다.
 * 행을 누르면 로그인 칸에 채운다(값은 JSX 글자로만 넣는다, R-025)
 */
function DevAccountsPanel({ onPick }: { onPick: (account: DevAccount) => void }) {
  const accounts = useHomeStats().data?.devAccounts;
  if (!accounts || accounts.length === 0) return null;
  return (
    <div className="tw-dev-accounts" role="region" aria-label="개발용 시험 계정">
      <h3>개발용 시험 계정 (개발 환경에서만 보입니다. 누르면 로그인 칸에 채웁니다)</h3>
      <table>
        <thead>
          <tr>
            <th scope="col">아이디</th>
            <th scope="col">비밀번호</th>
            <th scope="col">권한</th>
          </tr>
        </thead>
        <tbody>
          {accounts.map((a) => (
            <tr key={a.userId}>
              <td>
                <button type="button" onClick={() => onPick(a)} title="로그인 칸에 채우기">
                  {a.userId}
                </button>
              </td>
              <td>{a.password || '—'}</td>
              <td>{a.role}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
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
      <div className="tw-box-top">
        <div className="tw-about">
          <h2>TAS Wiki</h2>
          <p>함께 쓰고 나누는 사내 위키입니다. 계정이 없으면 가입 신청 뒤 관리자 승인을 받아 쓸 수 있습니다.</p>
          <DevAccountsPanel
            onPick={(a) => {
              setUserId(a.userId);
              setPassword(a.password);
              setInvalid(null);
            }}
          />
        </div>
        <form className="tw-login" ref={formRef} method="post" action="/user/login" aria-label="로그인" onSubmit={submit}>
          <div className="tw-login-art" aria-hidden />
          <input type="hidden" name="_csrf" defaultValue="" />
          {/* 실패하면 서버가 이 화면으로 돌려보내며 이유를 붙인다(error=bad|disabled) */}
          <input type="hidden" name="spring-security-fail-redirect" value="/app/login" />
          {/* 60: 안내 자리는 늘 비워 둔다(안내가 생겨도 아래 요소가 밀리지 않게, 두 줄까지) */}
          <div className="tw-login-msg" role="alert">
            {error}
          </div>
          <div className="tw-chk">
            <Checkbox size="xs" label="아이디 저장" checked={saveId} onChange={(e) => setSaveId(e.currentTarget.checked)} />
            <Checkbox
              size="xs"
              label="자동 로그인"
              name="_spring_security_remember_me"
              value="true"
              checked={remember}
              onChange={(e) => setRemember(e.currentTarget.checked)}
            />
          </div>
          <div className="tw-row">
            <TextInput size="xs" w={256} aria-label="아이디" title="아이디입력" name="j_username" autoComplete="username" value={userId} onChange={(e) => { setUserId(e.currentTarget.value); setInvalid(null); }} />
          </div>
          <div className="tw-row">
            <PasswordInput size="xs" w={256} aria-label="비밀번호" title="비밀번호입력" name="j_password" autoComplete="current-password" value={password} onChange={(e) => { setPassword(e.currentTarget.value); setInvalid(null); }} />
          </div>
          <div className="tw-util">
            <button type="button" onClick={() => setFindOpen(true)}>
              로그인이 안되나요?
            </button>
            <Link to="/join">계정이 없으신가요?</Link>
          </div>
          <button type="submit" className="tw-login-btn">
            로그인
          </button>
        </form>
      </div>
      <div className="tw-wrap-box">
        <div className="tw-left">
          <h2>베스트 Wiki</h2>
          <div className="tw-list">로그인하면 볼 수 있습니다.</div>
          <h2>최신 Wiki</h2>
          <div className="tw-list">로그인하면 볼 수 있습니다.</div>
        </div>
        <div className="tw-right">
          <HomeStatsPanel />
        </div>
      </div>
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
        <Stack maw={420} mx="auto">
          <Alert color="teal" title="가입했습니다" role="status">
            관리자가 승인하면 로그인할 수 있습니다.
          </Alert>
          <Button component={Link} to="/login">
            로그인 화면으로
          </Button>
        </Stack>
      </GuestLayout>
    );
  }

  return (
    <GuestLayout>
      <Paper withBorder p="lg" maw={420} mx="auto" component="form" aria-label="가입" onSubmit={(e: FormEvent) => void submit(e)}>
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
