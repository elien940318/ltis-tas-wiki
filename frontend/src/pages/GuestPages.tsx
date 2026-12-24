// 로그인 전 화면 (41-login-join-screens): 로그인(통계·아이디 찾기)과 가입. 공통 레이아웃(/api/me)을 쓰지 않는다
// 50 (R-052, 사용자 결정): 옛 JSP 첫 화면 배치(파란 헤더, 회색 상자의 안내·LOGIN 영역, 베스트·최신 Wiki 자리, 아이콘 통계).
// 원본 홍보 문구·저작권 줄은 넣지 않는다(R-049)
// 101 (R-101 D안): 두 칸(왼쪽 브랜드 판: 로고·소개·통계, 오른쪽 폼)으로 바꿨다. 옛 그림·legacy.css는 지웠다.
// 안내 자리 고정(60)과 개발용 시험 계정 표(R-076, 접지 않음)는 그대로다
import { useRef, useState, type FormEvent, type ReactNode } from 'react';
import { Link, useSearchParams } from 'react-router';
import {
  Alert,
  Anchor,
  Button,
  Checkbox,
  Group,
  Modal,
  PasswordInput,
  Stack,
  Text,
  TextInput,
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
import '../layout/app.css';
import '../layout/guest.css';

function errorMessage(error: unknown) {
  return error instanceof ApiError ? error.message : '다시 시도하세요.';
}

/** 로그인 전 화면의 두 칸: 왼쪽 브랜드 판(로고·소개·통계), 오른쪽 폼 */
function GuestLayout({ children }: { children: ReactNode }) {
  return (
    <div className="tw-guest">
      <header className="tw-guest-brand" role="banner">
        <h1 className="tw-logo">
          <a href="/">
            <span className="tw-logo-mark" aria-hidden>
              W
            </span>
            지방세Wiki
          </a>
        </h1>
        <div className="tw-guest-pitch">
          <h2>함께 쓰고 나누는 사내 위키</h2>
          <p>계정이 없으면 가입 신청 뒤 관리자 승인을 받아 쓸 수 있습니다.</p>
          <HomeStatsPanel />
        </div>
      </header>
      <main className="tw-guest-main">
        <div className="tw-guest-card">{children}</div>
      </main>
    </div>
  );
}

const loginErrors: Record<string, string> = {
  bad: '아이디 또는 비밀번호가 올바르지 않습니다.',
  disabled: '관리자 승인을 기다리는 계정입니다. 승인된 뒤 로그인할 수 있습니다.',
};

/** 통계(사용자 결정 2026-11-26: 옛 첫 화면의 세 값). 읽지 못하면 숫자 자리를 비운다(로그인은 그대로) */
function HomeStatsPanel() {
  const stats = useHomeStats();
  const d = stats.data;
  return (
    <ul className="tw-guest-stats" role="region" aria-label="통계">
      <li>
        <b>{d ? `${d.totalVisits} / ${d.todayVisits}` : '-'}</b>
        <h3>방문(전체 / 오늘)</h3>
      </li>
      <li>
        <b>{d ? String(d.wikiCount) : '-'}</b>
        <h3>개설된 Wiki</h3>
      </li>
      <li>
        <b>{d ? String(d.tagCount) : '-'}</b>
        <h3>총태그</h3>
      </li>
    </ul>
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
      <h2>로그인</h2>
      <p>지방세Wiki 계정으로 로그인하세요.</p>
      <form className="tw-box-top" ref={formRef} method="post" action="/user/login" aria-label="로그인" onSubmit={submit}>
        <input type="hidden" name="_csrf" defaultValue="" />
        {/* 실패하면 서버가 이 화면으로 돌려보내며 이유를 붙인다(error=bad|disabled) */}
        <input type="hidden" name="spring-security-fail-redirect" value="/app/login" />
        <TextInput
          label="아이디"
          title="아이디입력"
          name="j_username"
          autoComplete="username"
          value={userId}
          onChange={(e) => {
            setUserId(e.currentTarget.value);
            setInvalid(null);
          }}
        />
        <PasswordInput
          label="비밀번호"
          title="비밀번호입력"
          name="j_password"
          autoComplete="current-password"
          value={password}
          onChange={(e) => {
            setPassword(e.currentTarget.value);
            setInvalid(null);
          }}
        />
        {/* 60: 안내 자리는 늘 비워 둔다(안내가 생겨도 아래 요소가 밀리지 않게, 두 줄까지) */}
        <div className="tw-login-msg" role="alert">
          {error}
        </div>
        <div className="tw-login-chk">
          <Checkbox size="sm" label="아이디 저장" checked={saveId} onChange={(e) => setSaveId(e.currentTarget.checked)} />
          <Checkbox
            size="sm"
            label="자동 로그인"
            name="_spring_security_remember_me"
            value="true"
            checked={remember}
            onChange={(e) => setRemember(e.currentTarget.checked)}
          />
        </div>
        <button type="submit" className="tw-login-btn">
          로그인
        </button>
        <div className="tw-login-util">
          <button type="button" onClick={() => setFindOpen(true)}>
            로그인이 안되나요?
          </button>
          <Link to="/join">계정이 없으신가요?</Link>
        </div>
      </form>
      <DevAccountsPanel
        onPick={(a) => {
          setUserId(a.userId);
          setPassword(a.password);
          setInvalid(null);
        }}
      />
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
        <Stack>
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
      <h2>가입</h2>
      <p>가입하면 관리자가 승인한 뒤 로그인할 수 있습니다.</p>
      <form aria-label="가입" onSubmit={(e: FormEvent) => void submit(e)}>
        <Stack>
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
      </form>
    </GuestLayout>
  );
}
