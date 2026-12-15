# 89. 서비스·데이터 계층 표준 구조: 데이터 계층(DAO → DEM·DQM) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-091 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/89-layering-data-mappers.md` |
| 구현 | `03_build/03_architecture/89-layering-data-mappers.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven, MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-12-15 |

## 회귀 범위와 DB
- 회귀 범위는 계획을 따랐다.
  - B1·B2·B3·B4
  - F49 응답 비교
  - 브라우저 단계 전체(쓰기 경로가 넓게 바뀜)
  - F16 권한 행렬
- 스키마 변경은 없다(Flyway 파일 그대로).
- 응답 비교(F49)는 지금 개발 DB(정리된 시험 데이터)에서 했다. 옛 코드가 떠 있을 때 두 번 저장해 서로 같은지 먼저 확인했다.
- 쓰기 시험의 DB 순서
  1. 시험 전에 개발 DB를 백업했다(`backup-89.sql`, 저장소 밖, 회원 15·공간 11·위키 290).
  2. DB를 비우고 앱을 다시 띄워 시드 DB를 만들고(회원 2·공간 1) 덤프했다(`seed-89.sql`).
  3. 시드에서 권한 행렬과 브라우저 단계를 돌렸다.
  4. 백업으로 되돌린 뒤 `wikimove`를 돌렸다(아래 참고).
  5. 다시 백업으로 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | 컨테이너 `mvn test`(화면 포함, `-v /src/frontend/node_modules`) | ✅ `Tests run: 186, Failures: 0, Errors: 0, Skipped: 0`, 화면 `Test Files  24 passed (24)`·`Tests  167 passed (167)`, `BUILD SUCCESS`(`Total time:  03:00 min`). 186 = 88의 185 + `LayeringRuleTest`의 SQL 폴더 검사 1 |
| B1·B2 | `docker compose restart app`(컨테이너 안 `mvn clean package`, 화면 포함, 테스트 생략) | ✅ `Schema \`glider\` is up to date. No migration necessary.`, `Started TasWikiApplication in 23.017 seconds`, `/actuator/health` `{"status":"UP"}`. 기동 중 매퍼 오류(XML 파싱·namespace·id) 없음 |
| B3 | 옛 이름 참조(`src/main`·`src/test`·`frontend/src`·`converter/src`): 옛 DAO 클래스 이름 26개·`SpaceInfoVo`·`WikiTagVo`·`TagService`, 옛 namespace 문장 이름(`"SpaceView.…"` 등 18개), `SpaceManage.viewableSpace`, 옛 XML 경로, `getSqlSession()` | ✅ 4줄. 모두 남겨도 되는 것이다: 옮긴 로직의 출처를 적은 주석 2(`AdminMemberService`·`SpaceSettingsService`의 "89: 옛 …Dao에서 옮김"), 자체 ORM의 `getSqlSession()` 2(`AutowiredSqlSessionDaoSupport` 설명, `EntityDaoImpl`). `getSqlSession()`을 쓰는 파일은 `AutowiredSqlSessionDaoSupport`·`EntityManager`·`EntityDaoImpl`(자체 ORM)뿐 |
| F49 | `snapshot.sh`(84건): 옛 코드 두 번 → 새 코드 | ✅ 옛 코드끼리 `diff -ri` `SAME`, 옛 코드 ↔ 새 코드 `SAME`. 맨 끝에 백업을 되돌린 DB ↔ 처음 저장도 `SAME` |
| F16 | 시드에서 `bash sdd/99_toolchain/permission/all.sh seed-89.sql` | ✅ `OK` 292, `!!` 0, 끝에 `DB를 백업으로 되돌림: 회원 2명, 공간 1개`. 처음에는 `OK` 291·`!!` 1(`admin 기대 404 실제 400 위키 상태 API(없는 위키)`)이었다. 89 전부터 있던 시험 오류라 시험을 고쳤다(아래 참고) |
| 브라우저 | 시드에서 단계별 실행(아래 표) | ✅ 모든 단계 `FAIL` 0. 앱 로그에 `BindingException`·`Invalid bound statement`·`Mapped Statements collection`·`MyBatisSystemException`·`BadSqlGrammar`·`트랜잭션 누수`가 0줄 |
| 되돌리기 | `backup-89.sql` 복원 → 앱 재기동 | ✅ 회원 15·공간 11·위키 290(시험 전과 같음), `Started TasWikiApplication`, 응답 비교 `SAME` |

### 브라우저 단계 (판정에 쓴 실행)
| 단계 | 실행 | `OK`·`FAIL` | 요약 줄 |
|---|---|---|---|
| join | 새 시드에서 단독(스크립트 고친 뒤) | 8·0 | `합계 7, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0`, `find-id: 200 {"data":{"maskedId":"u***@taswiki.local"}}` |
| main | 시드에서 잇달아 | 8·0 | `합계 7, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| rest | 위에 이어서(`WIKI`·`NEWUSER`는 DB의 마지막 번호) | 6·0 | `합계 7, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| account | 위에 이어서 | 5·0 | `합계 6, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| react | 위에 이어서 | 7·0 | `합계 5, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| markdown | 위에 이어서 | 15·0 | `합계 33, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| lists | 새 시드에서 단독(스크립트 고친 뒤) | 8·0 | `합계 7, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| spaces | 새 시드에서 단독(스크립트 고친 뒤) | 10·0 | `합계 19, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| spacemanage | 새 시드에서 단독(스크립트 고친 뒤) | 7·0 | `합계 7, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| board | 새 시드에서 단독(스크립트 고친 뒤) | 8·0 | `합계 13, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| dashboard | 시드에서 잇달아 | 7·0 | `합계 16, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| admin | 새 시드에서 단독(스크립트 고친 뒤) | 8·0 | `합계 11, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| wikidelete | 시드에서 잇달아 | 5·0 | `합계 8, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| members | 시드에서 잇달아 | 6·0 | `합계 6, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| system | 시드에서 잇달아 | 5·0 | `합계 6, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| myinfo | 새 시드에서 단독 | 6·0 | `합계 11, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| groupaccess | 시드에서 잇달아 | 5·0 | `합계 13, 403 또는 토큰 없음 2`(일부러 낸 403), `콘솔·페이지 오류 0` |
| wikimove | 개발 DB(백업 복원 뒤) | 8·0 | `합계 29, 403 또는 토큰 없음 4`(일부러 낸 403), `콘솔·페이지 오류 0` |

### 참고: 처음 잇달아 돌린 실행의 실패
처음에는 시드 DB 하나에서 `join`부터 `groupaccess`까지 잇달아 돌렸다. 결과는 `OK` 115·`FAIL` 17이었다. 실패한 단계를 하나씩 새 시드에서 다시 돌려 원인을 나눴다. **89 코드가 원인인 실패는 없었다.**
- 앞 단계가 남긴 데이터와 겹친 것. 단독으로는 통과했다.
  - `myinfo`의 "나도 추가": `dashboard`가 이미 서로 인맥으로 만들어 단추가 없었다.
  - `spaces`의 트리 쪽 나눔: 앞 단계가 공간 1에 만든 위키와 섞였다.
  - `wikimove`: 회원이 고칠 수 있는 다른 공간이 없었다(`옮길 다른 공간이 없음`). 예전 검증(65~67)처럼 개발 DB에서 돌렸다.
- 스크립트가 89 전의 변경을 따라가지 못한 것. 단독으로도 실패해서 `browser/csrf-check.js`를 고쳤다.
  - 회원 닉네임을 `사용자`로 가정했다. 시드(`R__dev_seed.sql`)의 닉네임은 `tester`다. 아이디 찾기 404는 85 검증에도 그대로 적혀 있다. 가입 승인 단추, 고른 회원, 게시판 "댓글 …" 라벨도 같은 원인이다.
  - 관리자 위키 상태 `'2'`(잠금): R-077이 없앤 값이다.
  - 템플릿 링크: R-082가 "`… 수정`" 링크를 더해 이름 부분 일치에 두 개가 잡혔다.
  - 공간 트리의 하위 문서: R-081이 처음에 접어 두게 바꿨다.
- 권한 행렬의 "위키 상태 API(없는 위키)"도 R-077 뒤의 상태 `"2"`를 보내 400이 났다. 89 코드를 넣기 전 결과와 같은 경로다(상태 검사가 위키 확인보다 먼저). 유효한 값 `"1"`을 보내도록 `permission/write.sh`를 고쳤다.

## 판정
통과. 옛 DAO가 모두 DEM·DQM 매퍼로 바뀌었다.
- 조회 응답 84건이 바꾸기 전과 같다.
- 쓰기 경로(위키·첨부·템플릿·공간·가입·게시판·내 정보·관리자 회원·그룹·메뉴·접근 제어·이동·삭제)는 브라우저 단계와 권한 행렬이 모두 통과했다.

배포하지 않음.
