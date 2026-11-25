# 37. commons-io를 commons-fileupload 1.5에 맞춤 (공간 로고 업로드 500) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-050 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 9단계 9-2 진행 중 끼어든 버그 수정(게시판은 38로) |
| 상태 | 완료 (2026-11-25) |
| 선행 작업 | `21-spring5-java11`(fileupload 1.5로 올림), `07-maven`(commons-io 1.4 고정), `36-space-manage-screens`(로고 업로드) |
| 작성일 | 2026-11-25 |
| 구현 기록 | `03_build/03_architecture/37-commons-io-upgrade.md` |
| 검증 기록 | `04_verify/03_architecture/37-commons-io-upgrade.md` |

## 문제 (사용자 보고)
공간을 만든 뒤 설정 화면에서 사진을 로고로 올리면 오류가 난다. 앱 로그:
`java.lang.NoSuchMethodError: 'void org.apache.commons.io.IOUtils.readFully(java.io.InputStream, byte[])'`
`at org.apache.commons.fileupload.disk.DiskFileItem.get(DiskFileItem.java:313)` ← `CommonsMultipartFile.getBytes` ← `SpaceSettingsApiController.uploadLogo`

## 원인
- `pom.xml` `dependencyManagement`가 commons-io를 1.4로 고정했다(07). 21에서 commons-fileupload를 1.2.1 → 1.5로 올리면서 commons-io는 그대로 두었다. fileupload 1.5는 commons-io 2.x(2.11.0)를 쓴다.
- 업로드가 메모리 한도(`CommonsMultipartResolver` 기본 10KB)를 넘으면 디스크에 쓰이고, 그 파일을 `getBytes()`로 읽을 때 2.x에만 있는 `IOUtils.readFully`를 부른다.
- 36의 로고 업로드가 처음으로 `getBytes()`를 썼다. 검증의 시험 그림이 1x1 PNG(70바이트)라 메모리에서 읽혀 드러나지 않았다.
- 다른 업로드(위키 첨부 `MarkdownFileService`, 옛 `FileUploader`)는 `getInputStream()`이라 이 메서드를 거치지 않는다.

## 범위
- `pom.xml`: commons-io 1.4 → 2.11.0(fileupload 1.5가 선언한 버전, Maven Central). 앱 코드가 쓰는 `IOUtils.closeQuietly`·`FileUtils.copyFile`·`FilenameUtils.getFullPathNoEndSeparator`는 2.11에도 있다. 변환기(`converter/`)는 commons-io를 쓰지 않는다.
- 단위 테스트: 디스크에 쓴 업로드(`DiskFileItem`, 한도 0)를 `CommonsMultipartFile.getBytes()`로 읽는다(옛 버전에서 실패하는지 확인).
- 권한 행렬 `write.sh`: 10KB 넘는 그림으로 로고 업로드 200.

## 제외
- 다른 오래된 commons 라이브러리(lang 2.3 등) 정리.
- 업로드 메모리 한도 설정 변경.

## 완료 기준
- 새 테스트가 commons-io 1.4에서 `NoSuchMethodError`로 실패하고 2.11.0에서 통과
- `mvn test` 실패 0
- 권한 행렬 `!!` 0, 10KB 넘는 로고 200
- `build_index.py --check`

## 체크리스트
- [x] 1. 원인 확인(로그, jar 목록)
- [x] 2. pom·단위 테스트·도구
- [x] 3. 검증
- [x] 4. 문서·대장, 커밋

## 회귀 범위 (`10_test/regression_verification.md`)
| ID | 이유 |
|---|---|
| B1·B2·B4 | 의존성 버전 변경 |
| F16 | 업로드 경로(위키 첨부·로고)를 포함한 권한 행렬 |

## 현재 메모
- 2026-11-25: 사용자 보고로 시작, 같은 날 완료
