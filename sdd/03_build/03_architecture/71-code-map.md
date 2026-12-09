# 71. 코드 지도(기능 지도·자동 코드 목록·코드 안 설명 규칙) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-072 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/71-code-map.md` |
| 검증 기록 | `04_verify/03_architecture/71-code-map.md` |
| 작성일 | 2026-12-09 |

## 결과 요약
- 자바 클래스 267개, 패키지 63개, 매퍼 19개, 화면 파일 58개 모두에 한 줄 설명이 생겼다.
- 코드 목록 `sdd/01_planning/03_architecture/code-index.md`를 스크립트가 만든다. 패키지별 클래스·종류·설명·상태, 매퍼, 화면 파일이 들어간다.
- 상태 표시
  - `옛 구조` 101개: 원본에서 온 방식(인터페이스+Impl 서비스·DAO, 자체 ORM과 엔티티, 옛 VO·도우미)
  - `지울 후보` 35개: 쓰는 곳이 없다.
- 기능 지도 `sdd/01_planning/03_architecture/code-map.md`: 계정·목록·공간·위키·관리자·공통 기능 약 30개를 화면 → API → 서비스 → DAO·매퍼 → 테이블 → 권한으로 잇는다.
- 동작은 바뀌지 않았다(주석, `package-info.java`, 매퍼·화면 파일 첫 주석만).

## 도구
- `sdd/99_toolchain/codemap/build_codemap.py`(새)·`README.md`
  - 자바: 선언 바로 위 Javadoc을 찾는다. 여러 줄 어노테이션은 건너뛴다. 첫 문단을 이어 붙여 첫 문장까지 쓴다. `[옛 구조]`·`[지울 후보]`는 상태 칸으로 뺀다.
  - 종류는 어노테이션과 이름으로 정한다: 컨트롤러·서비스·DAO·설정·부품·엔티티(`@Table`)·값(`Vo`·`Form`·`Request`)·예외·인터페이스·열거형·어노테이션·기타.
  - 매퍼는 첫 `<!-- -->` 주석, 화면 파일은 첫 주석(`//` 줄들 또는 `/** */`)을 읽는다.
  - `--check`: 설명이 빠졌거나 목록이 코드와 다르면 실패한다.

## 코드 (주석만)
- 클래스 173개의 선언 바로 위에 설명을 넣었다.
  - 설명이 없던 151개
  - 설명이 부실하거나 낡은 것(영문 원본 설명, 테이블 이름만, 옛 JSP 언급 등)과 상태 표시가 필요한 것
  - 원본 머리 주석(`@FileName`·`@author` 등)은 지우지 않고 그 위 첫 줄에 넣었다. 설명이 없던 클래스는 새 Javadoc을 만들었다.
- 지울 후보 판정: 클래스 이름이 `src/main`의 다른 자바·XML에 나오지 않는 것이다. 컨트롤러, `*Impl`, Boot 부품은 뺐다. 지울 후보끼리만 서로 부르는 묶음도 포함했다.
  - 묶음: FTP 업로드(`FtpFileUploader`·`FtpReply`·`FtpException`), 옛 태그 서비스(`TagService`·`TagServiceImpl`·`TagDao`·`TagDaoImpl`), `MenuDao`·`MenuDaoImpl`, `FileService`·`ApacheFileUtilService`
  - 쓰지 않는 엔티티: `Attachment`·`AttachmentCategory`·`AttachmentType`·`Temp`·`WeCategory`·`WeSpaceAuthority`·`WeSpaceGroup`·`WeSpaceImage`·`ImageInfo`·`WeSpaceUser`·`WeTmpFile`·`WeUserInfo`
  - 쓰지 않는 값·도우미: `JsonResponse`·`TempVo`·`UploadFileVo`·`SpaceInfoVo`·`ByteUtils`·`PageNavigation`·`SessionUtil`·`DownLoadAction`·`MsgException`·`PageMoveException`·`AdminMainService`·`AuthorityProcessor`
- `package-info.java` 64개(루트 포함)
- 매퍼 5개(`CommonManage`·`MainManage`·`MemberManage`·`SpaceManage`·`WikiManage`): DOCTYPE 다음에 설명 주석을 넣었다.
- 화면 파일 3개(`main.tsx`·`pages/NotFoundPage.tsx`·`App.tsx`) 첫 주석. `App.tsx`는 코드 중간 주석이 설명으로 잡혀 맨 위에 넣었다.

## 문서
- CLAUDE.md "작업 방식": 새 클래스·패키지·매퍼·화면 파일의 설명 규칙과 `--check`
- `runtime-architecture.md` 머리에 기능 지도·코드 목록 안내

## 겪은 문제
- 일회용 넣기 스크립트의 문제 두 가지
  - `TasWikiApplication`에서 여러 줄 어노테이션 중간에 설명을 넣었다. 이 클래스에는 이미 좋은 설명이 있어 되돌렸고, 생성 스크립트가 여러 줄 어노테이션을 건너뛰게 고쳤다.
  - `FileService`(LF·CRLF가 섞인 파일)의 빈 줄 하나의 줄바꿈을 바꿨다. 되돌린 뒤 그 줄의 줄바꿈을 따라 바이트 단위로 넣었다. Edit 도구로 넣었을 때도 파일 전체 줄바꿈이 바뀌어 같은 방법을 썼다.
- 처음 분석 스크립트는 주석 본문 안의 `/api/**` 글자를 주석 시작으로 읽어 설명이 잘렸다. 생성 스크립트는 줄 맨 앞의 `/**`만 주석 시작으로 본다.
