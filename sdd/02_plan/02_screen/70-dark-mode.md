# 70. 다크 모드(밝게·어둡게 보기 전환) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-071 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 10단계 뒤 기능 보강(사용자 요구 2026-12-09) |
| 상태 | 완료 (2026-12-09) |
| 선행 작업 | `29-react-foundation`(Mantine), `50-legacy-look-header`(옛 화면 모양 헤더·로그인, `legacy.css`), `69-code-highlight`(코드 강조 색) |
| 작성일 | 2026-12-09 |
| 구현 기록 | `03_build/02_screen/70-dark-mode.md` |
| 검증 기록 | `04_verify/02_screen/70-dark-mode.md` |
| 이후 변경 | `77-color-scheme-switch`(글자 버튼 "어둡게 보기"/"밝게 보기"를 아랫줄 맨 오른쪽 토글 스위치로, R-078) |

## 사용자 요구 (2026-12-09)
- "다크모드 변환기능이 없다고 들었던것같아. 해당기능도 구현하자"
- 세부는 관례에 맞는 기본값으로 정하고 보고한다(아래 "정한 것").

## 지금 구조 (조사)
- `App.tsx`의 `MantineProvider`에 색 설정이 없다(밝게 고정). Mantine 컴포넌트는 색 모드를 바꾸면 스스로 맞춘다.
- 화면 파일(TSX)에는 고정 색이 없다. 직접 쓴 색은 CSS 두 파일에만 있다.
  - `layout/legacy.css`: 옛 화면 모양 헤더(파란 2단, 말풍선 메뉴)·로그인 화면(옛 GIF·JPG 그림 포함)
  - `markdown/markdown.css`: 표 머리글·알림 블록 배경 `gray-0`, 코드 강조·diff 색(69), 버튼 배경
- Mermaid는 `theme: 'default'`(밝은 그림, 배경 투명)로 그린다. 다이어그램 확대 창도 같은 그림을 쓴다.
- HTML 저장 파일은 자체 밝은 CSS를 쓴다. 인쇄(PDF)는 화면 스타일을 그대로 쓴다.
- `postcss-preset-mantine`이 있어 CSS에서 `light-dark()`를 쓸 수 있다.

## 정한 것 (관례에 맞는 기본값)
1. **전환 위치**: 헤더 아랫줄 "로그아웃" 앞에 글자 버튼 "어둡게 보기"/"밝게 보기"(옛 헤더처럼 글자 링크 모양)
2. **처음 값**: PC(운영체제)의 설정을 따른다. 한 번 고르면 그 브라우저에 저장한다(Mantine `localStorageColorSchemeManager`, 키 `taswiki-color-scheme`). 서버·DB에 저장하지 않는다.
3. **로그인·가입 화면은 밝게 고정**: 옛 화면 그림(흰 배경 GIF·JPG)이 어두운 바탕에서 깨진다.
4. **헤더**: 파란 2단 모양은 그대로 두고 어두운 파랑으로 바꾼다. 말풍선 메뉴는 어두운 바탕
5. **본문**: 표 머리글·알림 블록 배경, 코드 강조(GitHub 어두운 테마 계열 색), diff 줄 색, 복사 버튼
6. **Mermaid 그림**: 밝은 그림 그대로 두고 어두운 모드에서는 흰 바탕 상자에 넣는다(확대 창도). HTML 저장에 화면 그림을 그대로 쓰므로 어두운 그림을 만들지 않는다.
7. **인쇄(PDF)·HTML 저장은 항상 밝게**: 인쇄하는 동안만 밝은 모드로 바꿨다가 되돌린다(`beforeprint`·`afterprint`, 저장한 선택은 바꾸지 않음). HTML 저장은 지금처럼 자체 밝은 CSS다.

## 범위
- 화면
  - `App.tsx`: `colorSchemeManager`, `defaultColorScheme="auto"`, 로그인·가입 경로는 `forceColorScheme="light"`, 인쇄 중 밝게
  - `layout/AppLayout.tsx`: 전환 버튼
  - `layout/legacy.css`: 어두운 헤더·말풍선 메뉴
  - `markdown/markdown.css`: 위 5·6
  - `markdown/DiagramZoom.tsx`: 확대 창 그림 영역에 클래스(흰 바탕)
- 테스트
  - 화면 단위: 전환 버튼(글자가 바뀌고 저장됨), 로그인 화면은 밝게 고정
  - 브라우저 새 단계 `darkmode`: 처음 값이 PC 설정(어두운 설정 흉내)을 따름, 버튼으로 바꾸면 화면 바탕·헤더 색이 바뀌고 새로 열어도 유지, 위키 보기의 코드 강조·Mermaid 흰 바탕, 로그인 화면은 밝게, 인쇄 흉내(`emulateMedia print`) 중 밝게
- 문서: `runtime-architecture.md`(React 화면), 회귀 F48, 브라우저 README, B4 기준선, 대장

## 회귀 범위
- 기본: B1·B2·B4
- 새 항목: F48(`darkmode`)
- 영향: 헤더·로그인 모양 `loginlayout`, 본문 표시 `codehighlight`·`markdown`
- 서버를 바꾸지 않아 서버 시험은 제외한다.

## 완료 기준
| AC | 수용조건 | 확인 방법 |
|---|---|---|
| R-071-AC1 | 헤더의 버튼으로 밝게·어둡게를 바꾸고, 다시 열어도 고른 값이 유지된다. 고르기 전에는 PC 설정을 따른다 | 화면 단위 테스트, 브라우저 `darkmode` |
| R-071-AC2 | 어두운 모드에서 헤더·본문(표·알림·코드 강조·diff·복사 버튼)이 어두운 색으로 읽힌다. Mermaid 그림은 흰 바탕 상자에 보인다 | 브라우저 `darkmode` |
| R-071-AC3 | 로그인·가입 화면은 저장한 값과 관계없이 밝다 | 화면 단위 테스트, 브라우저 `darkmode` |
| R-071-AC4 | 인쇄할 때는 밝게 나오고 끝나면 원래 모드로 돌아온다. HTML 저장은 밝다 | 브라우저 `darkmode` |
| 회귀 | B4 실패 0, `darkmode`·`loginlayout`·`codehighlight`·`markdown` FAIL 0 | B4, 브라우저 |

## 실행 체크리스트
- [x] 조사·대장 등록
- [x] 색 모드 설정·전환 버튼·인쇄 처리와 단위 테스트
- [x] 헤더·본문 CSS
- [x] 브라우저 단계 `darkmode`
- [x] 검증(B4, 앱 기동, `darkmode`·`loginlayout`·`codehighlight`·`markdown`)
- [x] 문서·대장·커밋·푸시

## 진행 메모
- 2026-12-09: 계획 작성. 구현·검증 완료(구현·검증 기록 참고). CSS는 `light-dark()` 대신 `[data-mantine-color-scheme='dark']` 선택자로 통일했다. 이 작업은 50(헤더)·69(코드 강조)의 결과에 어두운 색을 더해 두 작업 헤더에 `이후 변경`을 적었다.
