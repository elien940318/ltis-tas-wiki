# 99. package-info.java에 패키지 역할 설명 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-099 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `71`, `92` |
| 계획 | `02_plan/03_architecture/99-package-info-roles.md` |
| 검증 | `04_verify/03_architecture/99-package-info-roles.md` |
| 날짜 | 2026-12-24 |

## 결과 요약
- `src/main/java`의 `package-info.java` 131개 모두에 역할 설명을 더했다(884줄 추가, 지운 줄 0). 첫 문장은 그대로라 코드 목록은 바뀌지 않는다.
- 형식(예: `web/main/semumenu/biz`):
  ```
  /**
   * 메뉴별 위키: 업무 로직(BIZ) (R-096).        ← 그대로(코드 목록이 읽음)
   *
   * <p>하는 일: … 이 폴더는 그 업무 로직({@code XxxBIZ}, {@code @Component})이다. 화면 …, API ….</p>
   *
   * <p>흐름: SVCImpl이 부르고 … 권한 검사는 여기서 한다: … 트랜잭션은 직접 열지 않는다.</p>
   */
  ```

## 내용 구성
| 패키지 | 더한 문단 |
|---|---|
| 기능 패키지(20개 기능의 위 패키지) | 하는 일·화면과 API·권한, 구성(있는 계층 폴더만) |
| `svc` | SVC 인터페이스의 역할, 컨트롤러가 주입받아 부름, 회원은 세션에서(R-022) |
| `svc/impl` | 트랜잭션 경계만(`@Transactional(rollbackFor = Throwable.class)`, 조회 `readOnly`), 로직·권한은 BIZ, 프로그램 방식 트랜잭션 금지(R-040) |
| `biz` | 업무 로직, 부르는 쪽·부르는 것, 그 기능의 권한 규칙, 트랜잭션은 열지 않음 |
| `biz/dao` | DQM·DEM 뜻, XML 위치·등록, `viewableSpace`, HashMap 별칭 |
| `biz/dao/vo` | 이 기능 전용 값, 공통 VO 위치, 도메인 객체를 응답으로 내보내지 않음 |
| 공통·시스템(루트, `api`, `framework.*`, `install`, `web.system.*`, `web.common.*`, `web.error`, `web.frontend` 등) | 하나씩: 하는 일과 지킬 규칙(보안 기본 거부·CSRF·출력 이스케이프·`getRealPath` 금지·자체 ORM 주의 등) |
| 옛 주소 이동 컨트롤러 7곳 | 옛 주소를 React 화면으로 보냄, 옛 주소를 지우지 않고 새 기능은 REST API로 |

## 바꾼 파일
- `src/main/java/**/package-info.java` 131개
- `CLAUDE.md`: R-072 규칙에 패키지 설명 형식 한 줄(R-099)
- `sdd/01_planning/01_feature/requirements.md`: R-099 등록·완료, R-098 커밋 칸 `c3e7453`

## 메모
- 처음 적용했을 때 `web/package-info.java`의 글자 `*/controller`가 주석 끝 기호로 읽혀 주석이 중간에 닫혔다(컴파일 전에 찾음). 모두 되돌린 뒤 문구를 "각 기능의 `controller` 폴더"로 바꾸고, 생성 스크립트가 `*/`를 보면 멈추게 해서 다시 적용했다.
- 처음에는 코드 표기를 백틱으로 썼으나 Java 11 Javadoc은 백틱을 코드로 보여 주지 않는다. 이 저장소의 관례(`{@code …}` 75줄, 백틱 1줄)에 맞춰 `{@code …}`로 바꿨다. 코드 표기 안에서는 줄을 자르지 않는다.
- 사실 확인: 비밀번호 변경 강제의 허용 경로(`PasswordChangeRequiredInterceptor`), IP 목록 다시 읽기(`AccessControlBIZ` → `RestrictIpService.reload`), 확장자 상수를 쓰는 곳(`FileUploader`), SVCImpl 23개의 트랜잭션 설정, 자체 ORM을 쓰는 BIZ는 코드로 확인했다.
- 생성 스크립트는 저장소 밖(작업용 임시 폴더)에서 돌렸다.
