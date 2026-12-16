# 92. 기능 패키지마다 계층 폴더(svc·impl·biz·dao·vo) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-092 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/92-layering-packages.md` |
| 구현 | `03_build/03_architecture/92-layering-packages.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven, MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-12-16 |

## 회귀 범위와 DB
- 회귀 범위는 계획대로다: B4, B1·B2, B3, F49 응답 비교, 매퍼 namespace가 바뀌어 쓰기 경로도 F16 권한 행렬과 브라우저 단계, 앱 로그.
- 스키마 변경은 없다.
- 응답 비교(F49)는 옛 코드가 떠 있을 때 두 번 저장해 서로 같은지 먼저 확인했다.
- 쓰기 시험의 DB 순서: 개발 DB 백업(`backup-92.sql`, 저장소 밖, 회원 15·공간 11·위키 290) → 시드(`seed-89.sql`, 회원 2·공간 1)에서 권한 행렬과 브라우저 17단계 → 백업 복원 뒤 `wikimove`(다른 공간이 필요) → 백업 복원.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | 컨테이너 `mvn test`(화면 포함, `-v /src/frontend/node_modules`) | ✅ `Tests run: 190, Failures: 0, Errors: 0, Skipped: 0`, 화면 `Test Files  24 passed (24)`·`Tests  167 passed (167)`, `BUILD SUCCESS`(`Total time:  03:19 min`). 190 = 91의 189 + `LayeringRuleTest.계층마다_정한_폴더에_있다` 1 |
| B1·B2 | `docker compose restart app`(컨테이너 안 빌드, 화면 포함) | ✅ `Schema \`glider\` is up to date. No migration necessary.`, `Started TasWikiApplication in 21.919 seconds`, `/actuator/health` `{"status":"UP"}` |
| B3 | 옛 패키지·경로 참조(`src/main`·`src/test`·`converter/src`·`frontend/src`): `web.domain.`·`web.vo.`·`web.login.dao`·`web.main.dao`·`web.main.service`·`web.space.dao`·`web.user.dao`·`web.user.service`·`admin.service`·`web.wiki.parser.service`, `sql/X.xml` | ✅ 0줄 |
| F49 | `snapshot.sh`(84건): 옛 코드 두 번 → 새 코드 → 복원한 DB | ✅ 옛 코드끼리 `SAME`, 옛 코드 ↔ 새 코드 `SAME`, 마지막 백업 복원 뒤 ↔ 옛 코드 `SAME` |
| F16 | 시드에서 `bash sdd/99_toolchain/permission/all.sh seed-89.sql` | ✅ `OK` 292, `!!` 0, `DB를 백업으로 되돌림: 회원 2명, 공간 1개` |
| 브라우저 | 앞 6단계는 한 시드에서 잇달아, 나머지는 단계마다 새 시드에서(90과 같은 스크립트) | ✅ 17단계 `FAIL` 0(`OK` 124), 모든 단계 `콘솔·페이지 오류 0` |
| `wikimove` | 개발 DB(백업 복원 뒤) | ✅ `OK` 8·`FAIL` 0, `합계 29, 403 또는 토큰 없음 4`(일부러 낸 403), `콘솔·페이지 오류 0` |
| 앱 로그 | 92 코드로 띄운 뒤 시험 전체 | ✅ `트랜잭션 누수`·`UnexpectedRollback`·`BeanCreation`·`NoSuchBeanDefinition`·`BindingException`·`Invalid bound`·`TypeException` 0건 |
| 되돌리기 | `backup-92.sql` 복원 → 앱 재기동 | ✅ 회원 15·공간 11·위키 290, `{"status":"UP"}` |
| 작업 목록·코드 목록 | `build_index.py --check`, `build_codemap.py --check` | ✅ 커밋 전 통과(클래스 303, 매퍼 45, 문제 0) |

### 브라우저 단계 (`OK`·`FAIL`)
join 8·0, main 8·0, rest 6·0, account 5·0, react 7·0, markdown 15·0, lists 8·0, spaces 10·0, spacemanage 7·0, board 8·0, dashboard 7·0, admin 8·0, wikidelete 5·0, members 6·0, system 5·0, myinfo 6·0, groupaccess 5·0(`403 또는 토큰 없음 2`는 일부러 낸 403).

## 겪은 문제
- **첫 B4**: `LayeringRuleTest.SVC는_인터페이스이고_SVCImpl은_그것을_구현한_Service다` 실패(구현을 SVC와 같은 패키지에서 찾음) → 고쳐 다시 돌려 통과(구현 기록).
- **첫 쓰기 회귀**: 권한 행렬 도중 MySQL·앱 컨테이너가 함께 멈췄다(`Exited (255)`, Docker Desktop이 다시 시작된 것으로 보임). 권한 행렬 앞 210건은 `OK`였고 302번째 줄부터 연결 실패(`실제 000`)로 `!!` 82건, 이어진 단계는 `앱이 UP 되지 않음`. 코드와 상관없는 환경 문제라 컨테이너를 다시 올리고(백업 파일은 그대로 두고) 처음부터 다시 돌렸다. 위 결과는 다시 돌린 것이다.

## 배포
배포하지 않음(배포 환경 없음).
