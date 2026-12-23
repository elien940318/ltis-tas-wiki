# 93. 남은 빈 이름 주입을 `@Autowired`로 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-093 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 로드맵 밖(사용자 요구, 2026-12-24) |
| 상태 | 완료 (2026-12-24) |
| 선행 작업 | `90`(빈 이름 주입을 `@Autowired`로), `92`(계층 폴더) |
| 작성일 | 2026-12-24 |
| 구현 기록 | `03_build/03_architecture/93-autowired-cleanup.md` |
| 검증 기록 | `04_verify/03_architecture/93-autowired-cleanup.md` |

## 목표
`community`와 `ltis-tas-wiki` 두 브랜치의 구조를 비교하다 `@Resource(name = …)`가 `src/main`에 24곳(파일 18개) 남은 것을 찾았다. 규칙 문서(`application-layering.md`)와 CLAUDE.md는 "모두 `@Autowired`로 바꿨다"고 적고 있다. 문서에 예외를 두기보다 코드를 규칙에 맞춘다(사용자가 추천 방법을 고름). `ltis-tas-wiki` 브랜치에서만 한다.

## 조사 결과
- 남은 곳: 컨트롤러 7(`api/*`의 `SpacePermissionService`·`MarkdownRenderer`), BIZ 10, 공통 서비스 `SpacePermissionService` 1. 주입 대상 타입은 9개: `SpacePermissionService`(9곳)·`EntityService`(5)·`PasswordService`(3)·`MarkdownRenderer`(2)·`RestrictIpService`·`RequestManager`·`DevLoginAccounts`·`MainDQM`·`SpaceDQM`(각 1).
- 타입마다 빈이 하나뿐이다: `@Service`·`@Component` 이름 빈(`passwordService`·`spacePermissionService`·`markdownRenderer`·`devLoginAccounts`·`entityService`), XML 빈 하나(`restrictIpService`, `requestManager`), 매퍼 인터페이스 하나(`MainDQM`·`SpaceDQM`). `EntityService`·`PasswordService`는 이미 다른 곳에서 `@Autowired`로 주입받는다. 그래서 타입 주입으로 같은 빈이 들어간다.
- `src/test`에는 `@Resource`가 없다. 테스트는 필드를 직접 채우거나 목을 쓰므로 주석 변경과 무관하다.

## 범위
1. 18개 파일의 `@Resource(name = "…")`를 `@Autowired`로, `import javax.annotation.Resource;`를 지운다(`@Autowired` import가 없던 `MainBIZ`·`SpacePermissionService`에는 넣는다). 필드 이름·타입·로직은 그대로.
2. 규칙 문서·CLAUDE.md의 "모두 바꿨다"는 이제 사실이므로 그대로 두고, 규칙 문서에 93을 덧붙인다.

## 회귀 범위 (`10_test/regression_verification.md`)
- B4(단위 테스트), B1·B2(빈 연결은 기동에서 드러난다), B3(`@Resource(name` 0곳, `src/main`·`src/test`).
- F49 조회 응답 비교(`snapshot.sh`, 84건): 바꾸기 전 ↔ 뒤. 쓰기 경로는 주입된 빈이 같아 따로 돌리지 않는다.
- 앱 로그: `BeanCreation`·`NoSuchBeanDefinition`·`NoUniqueBeanDefinition` 0건.

## 완료 기준
`@Resource(name` 0곳, B4·기동 통과, 조회 응답 84건이 바꾸기 전과 같다.
