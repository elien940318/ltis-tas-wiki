<!--
title: [개선 보고서] R-052 React 헤더·메뉴·로그인 화면을 옛 JSP 배치로
tags: 개선보고서, R-052, 9단계, 화면, 메뉴, Flyway
by: admin
stage: s09
req: R-052
summary: 파란 2단 헤더·말풍선 메뉴·옛 메뉴 이름(V11)·옛 로그인 배치로 맞춤. 옛 화면은 기준선 커밋을 따로 띄워 같은 크기로 비교
-->
# [개선 보고서] R-052 React 헤더·메뉴·로그인 화면을 옛 JSP 배치로

| 항목 | 내용 |
|---|---|
| 요구사항 | R-052 (2026-11-26, 사용자 요구) |
| 단계 | 9단계 뒤 |
| 커밋 | `367b83d` |
| 작업 기록 | `sdd/*/02_screen/50-legacy-look-header.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
React로 옮긴 헤더(Mantine 기본 모양)와 메뉴 이름이 옛 화면과 달라 사용자가 메뉴를 찾지 못했다.
### 원인
- 9단계에서 기능 위주로 옮기며 헤더 배치·메뉴 이름(V9)을 새로 정했다.
- 옛 화면은 이미 지워져(48) 비교할 화면이 없었다.

## 2. 사용자 스토리 및 상세 요구사항
- 사용자로서, 익숙한 파란 헤더와 메뉴 이름(공간생성하기·공간정보·위키관리·내 정보)을 그대로 보고 싶다.
- 본문(카드)은 그대로 두고 폭만 옛 화면과 같은 980px.

```mermaid
flowchart TB
  H["헤더 윗줄: 로고 | 주 메뉴(말풍선 펼침) | 검색창 + 검색"]
  H2["헤더 아랫줄: 닉네임 님 · 관리자 · 로그아웃 (지금은 다크 모드 토글도, R-078)"]
  H --> H2
  L["옛 화면 비교: 기준선 커밋을 별도 컨테이너·별도 DB로 띄워 같은 크기로 캡처(look.sh)"]
```

{{shot:header-light|지금 헤더(옛 배치를 따른 파란 2단 헤더)}}

## 3. 수용 기준
- 메뉴 이름·순서가 원본 기본 데이터(V1)와 같다. 주소는 React 화면 주소 그대로.
- 로그인 화면이 옛 첫 화면 배치다. 관리자는 메뉴 관리에서 계속 고칠 수 있다.

## 4. 검증 시나리오
1. 헤더의 "공간정보"에 마우스 → 말풍선으로 전체공간보기·내가개설한공간·키워드 목록조회.
2. `bash sdd/99_toolchain/browser/look.sh` → 옛 화면과 새 화면 캡처를 나란히 비교.

## 5. 기능 명세 및 설계
**개선 후** (`V11__legacy_menu_names.sql` 일부)
```sql
-- 맨 위 "대시보드" 링크(V9가 넣음)는 숨긴다(옛 화면에는 없었다. 지우지 않아 관리자가 다시 켤 수 있다)
UPDATE WE_MENU SET WE_USE_YN = 'N' WHERE WE_MENU_TYPE = 'M' AND WE_MENU_URL = '/app/dashboard';
-- "공간 만들기"를 맨 위 "공간생성하기"로 되돌린다. 등급(3)은 그대로
UPDATE WE_MENU SET WE_MENU_TYPE = 'M', WE_MENU_PARENT_IDX = 0, WE_MENU_DEPTH = 1, WE_MENU_NAME = '공간생성하기', WE_MENU_ORDER_IDX = 1
 WHERE WE_MENU_TYPE = 'C' AND WE_MENU_URL = '/app/spaces/new';
```
- 화면: `frontend/src/layout/AppLayout.tsx`, `legacy.css`.

## 6. 성능 목표 및 성공 지표
- 해당 없음(모양). 지표: 옛 화면과 같은 메뉴 이름·순서·폭.

## 7. 관련 산출물
- UI: 헤더 설명(`runtime-architecture.md` React 절), 관리자 업무 안내 "헤더 메뉴", 다크 모드 토글 위치(R-078)
