# 93. 남은 빈 이름 주입을 `@Autowired`로 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-093 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `90`, `92` |
| 계획 | `02_plan/03_architecture/93-autowired-cleanup.md` |
| 검증 | `04_verify/03_architecture/93-autowired-cleanup.md` |
| 날짜 | 2026-12-24 |

## 결과 요약
- `src/main`의 `@Resource(name = "…")` 24곳(파일 18개)을 모두 `@Autowired`로 바꿨다. 이제 앱 코드에 빈 이름 주입은 없다(`src/main`·`src/test` 0곳).
- 주입되는 빈은 바뀌지 않는다(타입마다 빈이 하나). 필드 이름·타입·로직·API·스키마는 그대로다.

## 바꾼 것
| 대상 | 내용 |
|---|---|
| 컨트롤러 7개 | `api/MarkdownWikiApiController`(`MarkdownRenderer`·`SpacePermissionService`), `SpaceApiController`·`SpaceBoardApiController`·`SpaceSettingsApiController`·`WikiApiController`·`WikiFileApiController`·`WikiPageApiController`(`SpacePermissionService`) |
| BIZ 10개 | `AdminMemberBIZ`·`AccountBIZ`·`MyInfoBIZ`(`PasswordService`, `AccountBIZ`는 `DevLoginAccounts`도), `AccessControlBIZ`(`RestrictIpService`), `MainBIZ`(`EntityService`·`MainDQM`·`RequestManager`), `SpaceViewBIZ`·`WikiCommentBIZ`(`EntityService`), `MarkdownWikiBIZ`(`MarkdownRenderer`·`EntityService`), `WikiDeleteBIZ`·`WikiMoveBIZ`(`SpacePermissionService`) |
| 공통 서비스 1개 | `SpacePermissionService`(`EntityService`·`SpaceDQM`) |
| import | `javax.annotation.Resource`를 지우고, `@Autowired` import가 없던 `MainBIZ`·`SpacePermissionService`에 넣었다 |
| 규칙 문서 | `application-layering.md`의 "모두 `@Autowired`로 바꿨다"에 90·93 범위를 덧붙이고 갱신일을 고쳤다 |

## 방법
- CRLF를 지키는 스크립트(저장소 밖)로 정규식 `@Resource\(name\s*=\s*"[^"]*"\)` → `@Autowired`. 파일마다 `import javax.annotation.Resource;`가 정확히 하나인지, 바꾼 뒤 `@Resource`가 남지 않았는지 확인했다.
- 새 클래스·패키지가 없어 코드 목록(`code-index.md`)은 바뀌지 않는다.
