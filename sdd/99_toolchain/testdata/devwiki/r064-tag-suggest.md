<!--
title: [개선 보고서] R-064 태그 자동완성
tags: 개선보고서, R-064, 태그, 편집기
by: admin
stage: s12
req: R-064
summary: 태그 칸이 기존 태그를 문서 수와 함께 10개 제안, 대소문자만 다른 태그는 기존 표기로
-->
# [개선 보고서] R-064 태그 자동완성

| 항목 | 내용 |
|---|---|
| 요구사항 | R-064 (2026-12-08, 페르소나 검토 D10) |
| 작업 기록 | `sdd/02_plan/02_screen/64-persona-screen-fixes.md` |
| 커밋 | `109d04c` |
| 상태 | 완료 |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
- 페르소나 검토 D10: "태그 칸이 기존 태그를 제안하지 않아 표기가 갈린다."

### 분석
- 실제로 `Release`와 `release`, `SR`과 `sr`처럼 같은 뜻의 태그가 따로 쌓여 키워드 화면에서 문서가 나뉘었다.
- 기존 키워드 API(`GET /api/tags`, R-045)가 이미 **볼 수 있는 공간 기준** 태그와 문서 수를 주므로 서버 변경 없이 화면에서 제안한다.
- 대소문자만 다른 태그를 입력하면 기존 표기로 바꿔 넣는다(새 표기가 생기지 않게).

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 작성자는 **이미 쓰이는 태그를 골라** 같은 주제의 문서와 묶이게 하고 싶다.

### 증상과 재현
1. 새 위키의 태그 칸에 `코드`를 친다.
2. 개선 전: 아무 제안이 없어 `코드강조`·`코드 강조`·`code` 등 제각각 입력되었다.

{{shot:tag-suggest|개선 후: "코드"를 치면 기존 태그가 문서 수와 함께 제안된다}}

### 흐름
```mermaid
flowchart LR
  A[태그 칸 입력] --> B["/api/tags(볼 수 있는 공간 기준)"]
  B --> C[문서 수 순 10개 제안]
  C --> D[고르기]
  A --> E{대소문자만 다른 기존 태그?}
  E -->|예| F[기존 표기로 바꿈]
  E -->|아니오| G[새 태그]
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 태그 칸에 글자를 치면 기존 태그가 문서 수와 함께 제안되고, 고르면 들어간다 | 화면 테스트, 브라우저 `persona64` |
| AC2 | 대소문자만 다른 태그는 기존 표기로 들어간다 | 화면 테스트 |
| AC3 | 볼 수 없는 공간에만 있는 태그는 제안되지 않는다 | `/api/tags` 권한(R-045) |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 제안과 문서 수
1. `user`로 기능 시험 → 새 위키 → 태그 칸에 `코드`.
- 기대 결과: `코드강조 N건` 같은 제안이 보인다. 고르면 칩이 생긴다.

### TC2. 대소문자 통일
1. 태그 칸에 `sr`을 치고 Enter.
- 기대 결과: 기존 표기 `SR`로 들어간다.

### TC3. 권한
1. `user`로 `관리자전용` 태그를 친다.
- 기대 결과: 제안 없음(경영 지원 공간은 볼 수 없음).

## 5. 기능 명세 및 설계
### 바꾼 파일
- `pages/WikiEditPage.tsx`(태그 칸 `TagsInput`), `api/wiki.ts`(태그 목록 조회)

### 전후 비교 (React)
```diff
- <TagsInput label="태그" value={tags} onChange={setTags} maxTags={TAG_MAX} clearable placeholder="입력 뒤 Enter" />
+ <TagsInput label="태그" value={tags} onChange={changeTags}
+   data={tagOptions.map((t) => t.tag)} limit={TAG_SUGGEST_LIMIT}
+   renderOption={({ option }) => (
+     <Group justify="space-between" w="100%" wrap="nowrap">
+       <span>{option.value}</span>
+       <Text size="xs" c="dimmed">{tagCounts.get(option.value) ?? 0}건</Text>
+     </Group>
+   )}
+   maxTags={TAG_MAX} clearable placeholder="입력 뒤 Enter (기존 태그를 제안합니다)" />
```
```ts
/** 대소문자만 다른 태그는 기존 표기로 바꾸고, 그렇게 겹친 태그는 하나만 남긴다 */
const changeTags = (next: string[]) => {
  const known = new Map(tagOptions.map((t) => [t.tag.toLowerCase(), t.tag]));
  const out: string[] = [];
  for (const tag of next) {
    const value = known.get(tag.toLowerCase()) ?? tag;
    if (!out.some((o) => o.toLowerCase() === value.toLowerCase())) out.push(value);
  }
  setTags(out);
};
```

## 6. 성능 목표 및 성공 지표
- 서버 쿼리는 R-045의 `WikiList.tags`를 그대로 쓴다(실행 계획은 R-045 보고서 참고). 편집 화면을 열 때 한 번만 부른다.
- 성공 지표: 새로 생기는 "대소문자만 다른 태그" 0건.

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| UI 설계서(위키 편집) | 태그 제안 목록(문서 수) | 반영 |
| 사용자 매뉴얼 "새 위키 쓰기"·"태그" | 제안·표기 통일 | 반영(기본공간 03·11번 문서) |
