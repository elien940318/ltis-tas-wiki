# 옛 위키 변환기 확인 (F20)

변환기(`converter/`, R-017, 2026-11-25 `33-glider-converter`)를 로컬 개발 DB에서 빌드·실행·확인한다. 앱 컨테이너 이미지(JDK 11 + Maven)로 돌리므로 PC에 JDK가 없어도 된다. 사내 환경에서 쓰는 방법은 `converter/README.md`.

| 파일 | 내용 |
|---|---|
| `run.sh` | `build`(컨테이너에서 `mvn -f /src/converter/pom.xml install`, 단위 테스트 포함 → Maven 캐시 볼륨 `m2-cache`에 실행 jar), `report`·`convert`·`restore`(그 jar를 compose 네트워크에서 실행, `DB_HOST=mysql`, 개발 DB 비밀번호 `pass`) |
| `check.sh` | 옛 저장 경로로 옛 형식 위키(리비전 2, 리비전 1은 백업)·템플릿을 만들고 → `report`(DB 그대로) → `convert`(형식·백업·조회 API html·옛 주소 이동·템플릿 목록) → 다시 `convert`(0건) → `restore`(원문 md5 그대로) → `convert --wiki` → 마크다운 API로 고친 뒤 `restore`(건너뜀) → V5 스키마. 줄마다 `OK`·`!!` |

## 실행
저장소 루트에서(Git Bash). 앱이 V5까지 마이그레이션된 상태로 떠 있어야 한다. `MSYS_NO_PATHCONV=1`을 켜지 않는다(`run.sh`가 docker 명령에만 켠다).
```bash
docker compose exec -T mysql mysqldump -uroot -ppass --single-transaction --default-character-set=utf8 glider > backup.sql
bash sdd/99_toolchain/converter/run.sh build                  # build exit=0
bash sdd/99_toolchain/converter/check.sh | tee f20.txt
grep -c '^OK' f20.txt; grep '^!!' f20.txt
docker compose exec -T mysql mysql -uroot -ppass --default-character-set=utf8 glider < backup.sql
```
- 옛 원문은 CRLF로 만들어 옛 저장 경로(`POST /wiki/new`·`/wiki/edit`·`/template/new/save`)로 보낸다. 한글은 퍼센트 인코딩한 파일을 `--data-binary @파일`로 보낸다(Windows 명령줄의 CP949 문제).
- 변환 규칙 하나하나는 단위 테스트(`converter/src/test`, `run.sh build`가 돌린다)가 본다.
