# 화면 시안 생성기 (101, R-101)

D안(2단 탭형 헤더 + 플랫) 화면 예상도를 정적 HTML로 만든다. 사용자에게 보여 확인받은 시안의 원본이고, 화면을 고칠 때 모양을 맞춰 보는 기준이다. 앱 코드와 상관없고 빌드·테스트에 들어가지 않는다.

| 파일 | 하는 일 |
|---|---|
| `pages-d.mjs` | 화면 20종(+ 다크 5장)을 `out/d-<번호>-<화면>[-dark].html`로 만든다. 화면 목록은 파일 안의 `add(...)` |
| `mock.css`·`d.css`·`d2.css` | 시안 공통 모양과 D안 모양 |
| `header-d.html`·`dashboard.html`·`wikiview.html` | 헤더와 대시보드·위키 보기 본문 조각(`pages-d.mjs`가 읽어 붙인다) |
| `icons.txt` | 시안에 쓰는 아이콘 경로(`이름\|SVG path`, Tabler Icons MIT) |
| `serve.mjs` | `out/`의 HTML만 `127.0.0.1`에 내려 주는 미리보기 서버(기본 포트 5180, `PORT`로 바꿈) |

## 쓰는 법
PC의 Node(LTS)로 실행한다(패키지 설치 없음).

```bash
cd sdd/99_toolchain/mockup
node pages-d.mjs        # out/ 에 HTML 생성("25장")
node serve.mjs          # http://127.0.0.1:5180/d-02-dashboard.html
```

- 그림이 필요하면 Playwright MCP(로컬 주소만, R-048)로 열어 찍는다. 그림과 `out/`은 저장소에 넣지 않는다(다시 만들 수 있다).
- 시안의 데이터·이름은 개발 DB의 시험 값을 흉내 낸 것이다. 실제 값·개인 정보를 넣지 않는다.
