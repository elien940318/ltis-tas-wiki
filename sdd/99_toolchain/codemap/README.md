# 코드 목록 생성 (R-072, 71-code-map)

자바 클래스·패키지, MyBatis 매퍼, React 화면 파일의 한 줄 설명을 모아 `sdd/01_planning/03_architecture/code-index.md`를 만든다. 설명의 원본은 코드 안 주석이라, 코드를 고칠 때 주석만 맞추면 목록이 따라온다.

| 대상 | 설명을 읽는 곳 |
|---|---|
| 자바 클래스 | 클래스 선언 바로 위 Javadoc의 첫 문장(어노테이션은 건너뜀). 원본 머리 주석(`@FileName` 등)은 설명으로 보지 않는다 |
| 자바 패키지 | `package-info.java`의 Javadoc 첫 문장 |
| 매퍼 XML | 파일의 첫 `<!-- -->` 주석 첫 문장 |
| 화면 파일(`frontend/src`, 테스트 제외) | 파일의 첫 주석(`//` 줄들 또는 `/** */`) 첫 문장 |

- **상태 표시**: 클래스 설명 앞에 `[옛 구조]`(원본에서 온 방식, 새 코드의 본보기로 삼지 않음) 또는 `[지울 후보]`(쓰는 곳이 없음)를 붙이면 목록의 "상태" 칸에 나온다.
- 기능별로 어느 파일을 보는지는 사람이 쓰는 `sdd/01_planning/03_architecture/code-map.md`(기능 지도)에 둔다.

## 실행
로컬에 Python이 없으면 Docker로 돌린다(저장소 루트에서, Git Bash).
```bash
MSYS_NO_PATHCONV=1 docker run --rm -v "$(pwd -W):/w" -w /w python:3-alpine python -I sdd/99_toolchain/codemap/build_codemap.py          # 다시 만들기
MSYS_NO_PATHCONV=1 docker run --rm -v "$(pwd -W):/w" -w /w python:3-alpine python -I sdd/99_toolchain/codemap/build_codemap.py --check  # 검사
```
- `--check`는 설명이 빠진 클래스·패키지·매퍼·화면 파일이 있거나 `code-index.md`가 코드와 다르면 `!!` 줄을 찍고 종료 코드 1로 끝난다. 통과하면 마지막 줄이 `OK`다.
- 클래스·패키지·매퍼·화면 파일을 새로 만들거나 설명을 바꿨으면 다시 만든 뒤 `--check`를 통과시키고 커밋한다(작업 목록 `tasks/build_index.py --check`와 같은 시점).
