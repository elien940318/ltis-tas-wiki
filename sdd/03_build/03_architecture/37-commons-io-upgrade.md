# 37. commons-io를 commons-fileupload 1.5에 맞춤 (공간 로고 업로드 500) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-050 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/37-commons-io-upgrade.md` |
| 검증 | `04_verify/03_architecture/37-commons-io-upgrade.md` |
| 날짜 | 2026-11-25 |

## 결과 요약
commons-io를 1.4에서 2.11.0으로 올려 10KB가 넘는 업로드를 `getBytes()`로 읽을 때 나던 `NoSuchMethodError`(공간 로고 업로드 500)를 고쳤다. 같은 문제가 다시 생기면 잡히도록 단위 테스트와 권한 행렬 시험을 넣었다.

| 파일 | 내용 |
|---|---|
| `pom.xml` | `dependencyManagement`의 commons-io `1.4` → `2.11.0`(이유 주석). 앱 WAR의 `WEB-INF/lib`가 `commons-io-2.11.0.jar` |
| `src/test/.../web/space/settings/SpaceSettingsTest` | `디스크에_쓰인_큰_업로드도_바이트로_읽힌다`: 한도 0인 `DiskFileItem`에 20KB를 써서 디스크에 있는지 확인하고 `CommonsMultipartFile.getBytes()`로 같은 바이트를 읽는다 |
| `sdd/99_toolchain/permission/write.sh` | 36 로고 시험 뒤에 `로고 API(10KB 넘는 그림)`: 1x1 PNG 뒤에 20KB를 붙인 그림(IEND 뒤 바이트는 그림 판독에 쓰이지 않음)으로 200 |

## 메모
- 원인은 21에서 fileupload만 올리고 그것이 쓰는 commons-io를 맞추지 않은 것이다. `dependencyManagement`로 전이 의존성 버전을 고정하면 라이브러리를 올릴 때 그 라이브러리가 요구하는 버전도 함께 봐야 한다.
- 검증에 쓰는 시험 파일이 너무 작으면 실제 크기에서만 타는 경로(디스크 임시 파일)를 놓친다.
