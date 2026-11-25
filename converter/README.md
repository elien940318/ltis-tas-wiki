# 옛 위키 문서 변환기

옛 자체 위키 태그(`GLIDER`)로 쓴 위키·리비전 백업·템플릿을 마크다운으로 바꾸는 실행 jar다(R-017, 8단계 8-1, `sdd/02_plan/01_feature/33-glider-converter.md`). 앱과 따로 실행한다.

## 전제
- **사내 구축 때 이 변환은 필수다**(2026-11-25 사용자 결정). 9단계 9-5에서 앱의 옛 태그 파서·JSP 보기를 지우므로 형식이 `GLIDER`로 남은 문서는 앱에서 볼 수 없다. `report`로 대상을 확인하고 `convert`까지 마친 뒤 사용자에게 연다.
- **이 시스템의 앱을 대상 DB에 먼저 연결해 띄운다.** Flyway가 기존 DB를 기준선(V1)으로 표시하고 V2 이후(V5까지가 변환기의 전제, V6은 원본 홍보 메뉴 삭제)를 적용한다(V5: 원문 백업 테이블 `WE_GLIDER_BACKUP`, 본문 컬럼 `MEDIUMTEXT`). 변환기는 V5 미만이면 멈춘다(종료 코드 2).
- 첨부·이미지 주소(`/resource/real/…`)는 바꾸지 않는다. 옛 서버의 첨부 폴더를 데이터 폴더(`TASWIKI_DATA_DIR`의 `real/`)로 복사하는 것은 운영 절차다.
- 변환하기 전에 DB를 백업한다(`mysqldump`). 변환기도 원문을 `WE_GLIDER_BACKUP`에 남긴다.

## 빌드
```bash
mvn -f converter/pom.xml package        # → converter/target/ltis-tas-wiki-converter.jar (단위 테스트 포함)
```
앱의 마크다운 렌더러·새니타이저 소스를 함께 컴파일하므로 변환 결과 HTML이 화면과 같다. 의존성 버전은 루트 `pom.xml`과 맞춘다(flexmark 0.64.8, OWASP 새니타이저 20261107.1, MySQL 커넥터 8.0.33).

## 실행
접속 정보는 앱과 같은 환경 변수로 준다(명령줄에 비밀번호를 넣지 않는다).
```bash
export DB_HOST=… DB_PORT=3306 DB_NAME=… DB_USERNAME=… DB_PASSWORD=…
java -jar ltis-tas-wiki-converter.jar report --report=report.txt   # 1) 시험 실행: DB를 바꾸지 않고 보고서만
java -jar ltis-tas-wiki-converter.jar convert --report=convert.txt # 2) 변환
java -jar ltis-tas-wiki-converter.jar restore                      # (필요할 때) 되돌리기
```
| 명령 | 동작 |
|---|---|
| `report` | 형식이 `GLIDER`인 행을 메모리에서 변환해 보고서만 낸다(기본) |
| `convert` | 문서마다 트랜잭션: 원문·옛 HTML을 `WE_GLIDER_BACKUP`에 넣고, 원문 = 마크다운, HTML = 새니타이즈한 렌더링 결과, 형식 = `MARKDOWN`. 이미 변환한 것은 대상이 아니라 다시 실행해도 된다 |
| `restore` | 백업으로 원문·HTML·형식 `GLIDER`를 되돌리고 백업 행을 지운다. 변환 뒤 마크다운 편집기로 고친 것은 건너뛴다 |

옵션: `--only=wiki,bak,template`(대상), `--wiki=번호`(위키 하나와 그 리비전 백업만, 템플릿 제외), `--report=파일`.
종료 코드: 0 성공, 1 실패한 문서가 있음(보고서 "실패" 줄), 2 인자·접속·스키마 오류.

## 보고서
대상별 처리·건너뜀·실패 수, 바꾼 문법별 건수, 무시한 서식(색·배경·글꼴·크기·정렬·이미지 크기·표 칸 병합·상자 배경색) 건수, 문서별 경고(Mermaid로 바꾸지 못한 그래프 등)·건너뜀·실패. 사내 데이터는 먼저 `report`로 태그 사용 분포와 경고를 확인한다.

## 바꾸지 않는 것
- 파생 데이터(`WE_WIKI_SUMMARY`·`WE_WIKI_LINK`·`WE_WIKI_NOTE`): 옛 파서가 같은 원문에서 만든 값이라 그대로 둔다(되돌리기를 정확히 하려고). 문서를 다음에 저장할 때 마크다운 기준으로 다시 만들어진다.
- 첨부 행(`WE_WIKI_FILE`)과 파일, 태그, 리비전 번호.

변환 규칙 표는 `sdd/02_plan/01_feature/33-glider-converter.md` "A. 변환 규칙". 로컬 개발 DB에서 돌리는 방법은 `sdd/99_toolchain/converter/README.md`.
