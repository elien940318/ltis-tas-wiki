<!--
title: [개선 보고서] R-055 목록 페이지 나눔과 한 번에 볼 개수
tags: 개선보고서, R-055, 목록, 화면
by: admin
stage: s12
req: R-055
summary: 내 위키목록·전체공간보기 등이 한 번에 다 나오던 것을 페이지로. 10·20·50·100 선택, 화면마다 기억
-->
# [개선 보고서] R-055 목록 페이지 나눔과 한 번에 볼 개수

| 항목 | 내용 |
|---|---|
| 요구사항 | R-055 (2026-11-27) |
| 작업 기록 | `sdd/02_plan/02_screen/56-list-paging.md`, `57-page-size-global.md` |
| 커밋 | `be66b60` 외 |
| 상태 | 완료 |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
1. "내 위키목록이나 전체공간보기 등에서 데이터가 너무 많이 나온다. 페이지 방식으로 바꾼다."
2. "모든 페이지 나눔에는 한 번에 볼 글의 개수를 직접 고르는 선택 상자를 페이지 번호 맨 오른쪽에 둔다."

### 분석
- 대량 시험 데이터(공간 20개·위키 700개, R-053)를 넣자 목록 화면이 수백 줄로 늘어났다.
- 정할 값은 사용자가 맡겼다("진행시켜줘"): 선택지 10·20·50·100, 기본 20(원래 10개씩 나누던 게시판·위키 트리는 10), 고른 값은 화면마다 브라우저(`localStorage`)에 기억.
- 서버가 나누는 목록(게시판·위키 트리)은 큰 값으로 서버를 무겁게 하지 못하게 **정해진 값만** 받는다.

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 회원은 **긴 목록을 페이지로 넘기며** 보고, 필요하면 한 번에 더 많이 보고 싶다.

### 증상과 재현
1. 문서가 100건 넘는 계정으로 내 위키목록을 연다.
2. 개선 전: 모든 문서가 한 화면에 이어져 스크롤이 끝없이 길었다.

{{shot:paging|개선 후 내 위키목록(admin): 아래에 페이지 번호와 맨 오른쪽 "20개씩" 선택 상자}}

### 흐름
```mermaid
flowchart LR
  S[선택 상자 10·20·50·100] -->|화면별 키로 저장| L[(localStorage)]
  S --> P[1페이지부터 다시]
  P -->|화면이 나누는 목록| M[받은 목록을 잘라 보여 줌]
  P -->|서버가 나누는 목록| A["GET ...?page=&size="]
  A --> V{size가 10·20·50·100?}
  V -->|아니오| D[기본 20]
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 대상 목록이 정한 개수씩 보이고, 페이지 번호 맨 오른쪽에 선택 상자가 있다 | 화면 테스트 `ListPager.test.tsx` |
| AC2 | 개수를 바꾸면 첫 페이지부터 그 개수로 보이고, 화면을 다시 열어도 유지된다 | 화면 테스트, 브라우저 `paging` |
| AC3 | 게시판·위키 트리 API는 `size`를 10·20·50·100만 받는다 | 단위 테스트 `PageSizes` |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 페이지 넘기기
1. `admin`으로 내 위키목록을 연다.
2. 아래 페이지 번호 2를 누른다.
- 기대 결과: 21번째 문서부터 20건.

### TC2. 개수 바꾸기와 기억
1. 선택 상자에서 50개씩을 고른다. → 1페이지부터 50건.
2. 대시보드로 갔다가 내 위키목록을 다시 연다.
- 기대 결과: 50개씩 그대로.

### TC3. 정해진 값 밖
1. `GET /api/spaces/{n}/wiki-tree?size=1000`
- 기대 결과: 20개 단위로 온다(`pageSize: 20`).

## 5. 기능 명세 및 설계
### 바꾼 파일
- 화면: `components/ListPager.tsx`(새, 페이지 번호 + 선택 상자), 목록 화면 9곳
- 서버: `api/PageSizes.java`(새), `SpaceApiController`·`SpaceBoardApiController`, `WikiTree`

### 전후 비교 (Java)
```java
/** 서버에서 나누는 목록의 한 번에 볼 개수(56-list-paging, R-055). 화면의 선택 상자와 같은 값만 받는다 */
public final class PageSizes {
	public static final int DEFAULT = 20;
	public static final List<Integer> ALLOWED = Collections.unmodifiableList(Arrays.asList(10, 20, 50, 100));
	/** 10·20·50·100이면 그대로, 없거나 다른 값이면 20 */
	public static int of(Integer size) {
		return size != null && ALLOWED.contains(size) ? size : DEFAULT;
	}
}
```
```diff
  // SpaceApiController.wikiTree
- WikiTree.Page p = spaceViewService.wikiTree(spaceIdx, page);            // 10개 고정
+ WikiTree.Page p = spaceViewService.wikiTree(spaceIdx, page, size);      // PageSizes.of(size)
```

## 6. 성능 목표 및 성공 지표
- SQL은 바꾸지 않았다(위키 트리는 맨 위 문서 단위로 자바에서 나눈다). 실행 계획 비교 대상이 아니다.
- 성공 지표: 목록 화면 첫 표시 행 수가 최대 20(기본), `size=1000` 같은 요청이 20으로 제한됨(단위 테스트).

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| UI 설계서(목록 공통) | 페이지 번호 + 맨 오른쪽 개수 선택 | 반영(`01_planning/02_screen`) |
| API 규칙 | `page`·`size` 파라미터와 허용 값 | 반영(`api-conventions.md`) |
| 사용자 매뉴얼 "공간 둘러보기" | 개수 선택 설명 | 반영(기본공간 02번 문서) |
