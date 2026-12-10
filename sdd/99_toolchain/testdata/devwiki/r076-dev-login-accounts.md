<!--
title: [개선 보고서] R-076 로그인 화면에 개발용 시험 계정 목록
tags: 개선보고서, R-076, 로그인, 개발환경
by: t04.dev
stage: s13
req: R-076
summary: 안내 문구 아래에 시험 계정·비밀번호 표, 누르면 칸에 채움. 개발 compose만 켜고 운영 prod는 강제로 끔
-->
# [개선 보고서] R-076 로그인 화면에 개발용 시험 계정 목록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-076 (2026-12-09) |
| 작업 기록 | `sdd/02_plan/02_screen/75-dev-login-accounts.md` |
| 커밋 | `6856174` |
| 상태 | 완료 |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
- "메인화면에서 '함께 쓰고 나누는 사내 위키입니다. …' 라는 텍스트 아래에 기존 존재하던 계정과 신규로 생성한 계정정보 및 패스워드정보를 올려줘. 어차피 테스트용 계정이여서 상관없으니.."

### 분석
- 시험 계정(R-075)이 10개로 늘어 권한별로 로그인해 보기가 번거롭다.
- 비밀번호를 화면에 보이는 일이므로 **개발 환경에서만** 켠다.
  - 목록은 저장소 코드가 아니라 설정이 가리키는 JSON 파일(`docker/app/dev-login-accounts.json`)에서 읽는다.
  - 설정이 없으면 빈 목록(기본). 운영 `prod` 프로필은 설정을 **빈 값으로 고정**한다.
- 로그인 전 화면이 쓰는 기존 통계 API(`/api/account/*`)에 실어 보내 보안 규칙(비로그인 허용 경로)을 늘리지 않는다.

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 시험하는 사람은 **로그인 화면에서 계정을 눌러** 권한이 다른 계정으로 빨리 바꿔 가며 확인하고 싶다.

### 증상과 재현
1. 로그인 화면을 연다.
2. 개선 전: 시험 계정 아이디·비밀번호를 문서에서 찾아 복사해야 했다.

{{shot:login-accounts|개선 후: 안내 문구 아래 시험 계정 표(아이디·비밀번호·역할). 아이디를 누르면 로그인 칸에 채워진다}}

### 흐름
```mermaid
flowchart LR
  ENV["TASWIKI_DEV_LOGIN_ACCOUNTS<br/>(개발 compose만)"] --> Y["application.yml<br/>taswiki.dev-login-accounts"]
  PROD["prod 프로필: 빈 값 고정"] -.-> Y
  Y --> D[DevLoginAccounts]
  D -->|파일 읽기, 최대 50| S[AccountService.homeStats]
  S --> API["/api/account/stats → devAccounts"]
  API --> UI[GuestPages DevAccountsPanel]
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 개발 compose에서 로그인 화면 안내 아래에 계정 13개(아이디·비밀번호·역할)가 보인다 | 화면, 화면 테스트 |
| AC2 | 아이디를 누르면 아이디·비밀번호 칸이 채워진다 | `GuestPages.test.tsx` |
| AC3 | 설정이 없거나 `prod` 프로필이면 목록이 없다(응답에 `devAccounts` 없음) | `DevLoginAccountsTest` |
| AC4 | 파일을 읽지 못해도 로그인 화면은 그대로 뜬다 | `DevLoginAccountsTest` |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 목록과 채우기
1. 로그아웃 상태로 `/app/login`.
2. 표에서 `t04.dev@taswiki.local`을 누르고 로그인.
- 기대 결과: 개발자 계정으로 대시보드.

### TC2. 운영 이미지
1. 운영 이미지(`docker/prod`)로 띄운 로그인 화면.
- 기대 결과: 표가 없다.

## 5. 기능 명세 및 설계
### 바꾼 파일
- `DevLoginAccounts.java`(새), `AccountService`(`devAccounts`), `application.yml`, `docker-compose.yml`, `docker/app/dev-login-accounts.json`(새), 화면 `GuestPages.tsx`·`api/account.ts`·`legacy.css`

### 핵심 코드 (Java)
```java
/** 로그인 화면에 보여 줄 개발용 시험 계정 목록 (R-076). 설정이 없으면(기본, 운영 prod 프로필은 강제로 비움) 빈 목록이다 */
@Component("devLoginAccounts")
public class DevLoginAccounts {
	static final int MAX = 50;
	private final String path;

	public DevLoginAccounts(@Value("${taswiki.dev-login-accounts:}") String path) {
		this.path = path == null ? "" : path.trim();
		if (!this.path.isEmpty()) {
			logger.warn("로그인 화면에 개발용 시험 계정 목록을 보여 줍니다(taswiki.dev-login-accounts). 개발 환경에서만 켭니다");
		}
	}
	public boolean enabled() { return !path.isEmpty(); }
	/** {userId, password, role} 목록. 읽지 못하면 빈 목록(로그인 화면은 그대로) */
	public List<Map<String, String>> list() { ... }
}
```
```diff
  // AccountService.homeStats
+ if (devLoginAccounts != null && devLoginAccounts.enabled()) data.put("devAccounts", devLoginAccounts.list());
```
```yaml
taswiki:
  dev-login-accounts: ${TASWIKI_DEV_LOGIN_ACCOUNTS:}   # 기본: 끔
---
spring.config.activate.on-profile: prod
taswiki:
  dev-login-accounts: ""                              # 운영: 강제로 끔
```

## 6. 성능 목표 및 성공 지표
- 쿼리 변경 없음. 파일(1KB 안팎)을 요청마다 읽지만 로그인 화면 통계 요청에만 붙는다.
- 성공 지표: 운영 프로필 응답에 `devAccounts` 0건(단위 테스트), 개발 화면 계정 13개.

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| 설정·환경 변수 문서 | `TASWIKI_DEV_LOGIN_ACCOUNTS` | 반영(`01_planning/06_iac`) |
| UI 설계서(로그인) | 개발용 계정 표(개발 환경만) | 반영 |
| 운영 매뉴얼 | 운영에서 꺼져 있음을 확인 | 반영(운영 이미지 규칙) |
