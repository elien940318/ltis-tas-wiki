<!--
title: [개선 보고서] R-043 공간 권한을 서버에서 검사(조회·수정·관리)
tags: 개선보고서, R-043, 4단계, 보안, 권한, SQL
by: admin
stage: s04
req: R-043
summary: 화면이 보낸 공개 설정 값과 회원 1번을 믿던 권한 판정을 버리고, 대상의 공간을 서버가 찾아 조회·수정·관리를 검사
-->
# [개선 보고서] R-043 공간 권한을 서버에서 검사(조회·수정·관리)

| 항목 | 내용 |
|---|---|
| 요구사항 | R-043 (2026-11-23, R-026 조사에서 발견, 사용자 결정으로 5단계 전에 처리) |
| 단계 | 4단계(추가) |
| 커밋 | `1faec72` |
| 작업 기록 | `sdd/*/09_security/23-space-permission.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
공간마다 보기·수정 범위(전체·그룹·지정 회원)가 있지만, 서버는 화면을 그릴 때만 일부 확인했다. 위키·게시글·첨부 번호를 직접 부르면 다른 공간의 것도 볼 수 있었다.
### 원인
- 권한 판정이 화면이 보낸 공개 설정 값을 믿었다(`checkSearchSpaceInfo`).
- 개설자가 아니면 **회원 1번을 관리자로** 보았다(등급 9가 아니라 번호로).
- 게시글·댓글 수정·삭제에 작성자 확인이 없었다.
- 여러 공간을 가로지르는 목록(즐겨찾기·검색 등)이 권한을 거르지 않았다.

## 2. 사용자 스토리 및 상세 요구사항
- 사용자로서, 내가 볼 수 없는 공간의 글은 주소를 알아도 볼 수 없길 원한다.
- 개발자로서, 대상(위키·글·첨부)의 공간은 서버가 번호로 찾고 폼·경로의 `spaceIdx`를 믿지 않는다.

```mermaid
flowchart TB
  R["요청: 위키 123 수정"] --> F["spaceOfWiki(123) → 공간 7(DB에서)"]
  F --> E{"canEdit(회원, 공간 7)"}
  E -->|"개설자·등급 9"| OK["허용"]
  E -->|"수정 범위: 전체/그룹/지정 회원"| C{"해당?"}
  C -->|"예"| OK
  C -->|"아니오"| D["403"]
```

## 3. 수용 기준
- 공간에 딸린 데이터의 모든 경로가 `requireView`·`requireEdit`·`requireManage`를 거친다.
- 여러 공간을 가로지르는 목록 쿼리는 `SpaceManage.viewableSpace` 조각으로 거른다.
- 관리자 판정은 등급 9다(회원 번호 아님).

## 4. 검증 시나리오
### 4-1 조회
1. 지정 회원 공간에 없는 계정으로 그 공간의 위키 번호 직접 접근 → 403.
### 4-2 수정
1. 보기만 가능한 계정으로 위키 수정 저장 → 403.
### 4-3 작성자
1. 남의 게시글 삭제 → 403(개설자·등급 9는 허용).
- 도구: `sdd/99_toolchain/permission/`, 시험 계정(R-075) 표.

## 5. 기능 명세 및 설계
**개선 전** (`AuthorityCheckService.accessCheckAuthorityWikiPage`, 지운 코드)
```java
WeSpace weSpace = spaceService.getWeSpaceInfo(spaceIdx);
if (!weSpace.isAllGroupEditPrivacy()) {
    return WebConstant.SUCCESS;
} else {
    // 개설자, 어드민일 경우 패스
    if (weSpace.getWe_admin_idx() == loginIdx || loginIdx == 1) {
        return WebConstant.SUCCESS;
    } else {
        return spaceService.checkSearchSpaceInfo(weSpace.getWe_edit_privacy(), spaceIdx, loginIdx, "edit");
    }
}
```
**개선 후** (컨트롤러마다)
```java
spacePermissionService.requireViewWiki(loginUser, weWikiIdx);   // 위키의 실제 공간으로 조회 권한
spacePermissionService.requireEdit(loginUser, spaceIdx);        // 수정 권한(아니면 403)
```
- 테스트 `SpacePermissionServiceTest` 9건(공개·지정 회원·그룹·개설자·등급 9·회원 1번은 관리자 아님·없는 공간 404).

## 6. 성능 목표 및 성공 지표
- 위키 요청마다 공간 찾기·권한 쿼리 1~3개가 더해졌다(기본 키 조회). 목록에는 권한 하위 쿼리가 붙는다. 실제 실행 계획과 시간은 R-045(태그 목록)·R-068(공간 목록) 보고서에 있다.

## 7. 관련 산출물
- 권한 표 `sdd/01_planning/09_security/permission-matrix.md`, `CLAUDE.md` 공간 권한 규칙, 회귀 F14
