# 37. commons-io를 commons-fileupload 1.5에 맞춤 (공간 로고 업로드 500) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-050 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/37-commons-io-upgrade.md` |
| 구현 | `03_build/03_architecture/37-commons-io-upgrade.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven, MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-11-25 |

회귀 범위는 계획의 "회귀 범위"(B1·B2·B4, F16). 개발 DB에 사용자가 화면을 확인하며 만든 공간(3번)이 있어 시험 전에 지금 DB를 따로 백업(`backup37.sql`)하고, 권한 행렬은 35의 `seed35.sql`로 돌린 뒤 `backup37.sql`로 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| 재현 | 사용자 보고 뒤 앱 로그 | ✅ `java.lang.NoSuchMethodError: 'void org.apache.commons.io.IOUtils.readFully(java.io.InputStream, byte[])'` `at org.apache.commons.fileupload.disk.DiskFileItem.get(DiskFileItem.java:313)` … `at com.ltis.taswiki.api.SpaceSettingsApiController.uploadLogo(SpaceSettingsApiController.java:78)` 4건. `WEB-INF/lib`에 `commons-fileupload-1.5.jar`·`commons-io-1.4.jar` |
| 새 테스트(옛 버전) | `pom.xml`만 되돌리고 `mvn -Dtest=SpaceSettingsTest test` | ✅ 예상대로 실패: `Tests run: 8, Failures: 0, Errors: 1`, `SpaceSettingsTest.디스크에_쓰인_큰_업로드도_바이트로_읽힌다:146 » NoSuchMethod` |
| B4 | 컨테이너 `mvn test`(화면 포함) | ✅ `Tests run: 107, Failures: 0, Errors: 0, Skipped: 0`(106 + 1), 화면 `Test Files  10 passed (10)`·`Tests  59 passed (59)`, `BUILD SUCCESS` |
| B1·B2 | `docker compose restart app` | ✅ `Started TasWikiApplication in 29.012 seconds`, `WEB-INF/lib`에 `commons-io-2.11.0.jar` |
| F16 | `bash sdd/99_toolchain/permission/all.sh seed35.sql` | ✅ `OK` 109, `!!` 0(36의 108 + 새 시험 1). `OK owner 기대 200 실제 200 로고 API(10KB 넘는 그림) {"data":{"logoUrl":"/resource/real/space/2/…`, 기존 `로고 API`·`로고 API(그림이 아님)`·`첨부 올리기 API`도 그대로 |
| 되돌리기 | `backup37.sql` 복원, 시험 로고 파일(`/data/real/space/2`) 삭제 | ✅ 공간 1·2·3(사용자가 만든 공간 유지) |

## 남은 위험
- 다른 오래된 commons 라이브러리(lang 2.3, collections 3.2, beanutils 1.6 등)도 `dependencyManagement`로 고정돼 있다. 지금 드러난 충돌은 없다.
- 화면에서 실제 사진으로 올리는 흐름은 사용자 확인으로 남긴다(브라우저 `spacemanage` 단계의 시험 그림은 여전히 작다).
- 배포하지 않음.
