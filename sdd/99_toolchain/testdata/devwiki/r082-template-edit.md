<!--
title: [개선 보고서] R-082 템플릿 수정 기능
tags: 개선보고서, R-082, 템플릿, 화면, API
by: admin
stage: s12
req: R-082
summary: 목록·보기·만들기·지우기만 있던 템플릿에 수정(PUT API와 수정 화면)을 더함. 고칠 수 있는 사람은 지우기와 같은 작성자·관리자
-->
# [개선 보고서] R-082 템플릿 수정 기능

| 항목 | 내용 |
|---|---|
| 요구사항 | R-082 (2026-12-10) |
| 작업 기록 | `sdd/02_plan/02_screen/81-template-edit.md` |
| 커밋 | `1cc6997` |
| 상태 | 완료 |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
- "개선보고서 탬플릿은 어떻게 수정할 수 있어 ?" → 지금은 수정 기능이 없어 "새로 저장하고 옛 것을 지우는" 방법만 있다고 설명 → **"수정 기능 넣는 걸로 진행해줘"**

### 분석
- 마크다운 템플릿 API(R-016)는 목록·보기·만들기·지우기 네 가지뿐이었다. 원본(GLiDER)에도 수정이 없었다.
- 고치려면 편집기에서 템플릿을 넣고 → 고친 본문을 같은 이름으로 다시 저장하고 → 옛 것을 지워야 했다. 같은 이름이 둘 남는 순간이 생긴다.
- 템플릿은 위키를 쓸 때 본문에 **복사**되므로, 고쳐도 이미 쓴 위키는 바뀌지 않는다(연결 없음).

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 템플릿을 만든 사람(또는 관리자)은 양식이 바뀌면 같은 템플릿을 그 자리에서 고치고 싶다.

### 상세 요구사항
- `PUT /api/markdown/templates/{n}` `{name, markdown}`: 만들기와 같은 검사(이름 1~100자, 본문 비지 않음·길이 한도). 없거나 지운 것 404, 작성자·등급 9가 아니면 403.
- 목록 항목과 보기 응답에 `canEdit`(보기에는 `canDelete`도).
- 화면 `/app/templates/:n/edit`: 저장된 이름·원문으로 시작, 미리보기, 저장하면 보기로. 권한이 없으면 안내만.
- 템플릿 목록·보기에 "수정" 단추(`canEdit`일 때).

### 흐름
```mermaid
flowchart LR
  subgraph 전
    A1[편집기에서 템플릿 넣기] --> B1[본문 고치기] --> C1[같은 이름으로 새로 저장] --> D1[옛 템플릿 지우기]
  end
  subgraph 후
    A2["템플릿 보기 → 수정"] --> B2[이름·원문 고치기] --> C2["저장(PUT)"]
  end
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 작성자·관리자는 "수정"으로 고쳐 저장하고 보기에 고친 내용이 보인다 | 화면 테스트, `markdown/template-edit.sh` |
| AC2 | 남의 템플릿 403, 없는 템플릿 404, 빈 이름·빈 본문 400 | `MarkdownTemplateServiceTest`, `template-edit.sh` |
| AC3 | 권한이 없으면 "수정" 단추가 없고 수정 주소는 안내만 | 화면 테스트 |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 작성자 수정
1. 템플릿을 만든 회원이 템플릿 보기 → "수정" → 이름 끝에 " v2"를 붙여 저장.
- 기대 결과: 보기 화면 제목이 바뀌고 DB `WE_UPD_USER`·`WE_UPD_DATE`가 채워진다.

### TC2. 남의 템플릿
1. 다른 등급 1 회원으로 같은 템플릿을 연다. 주소에 `/edit`를 붙여 들어간다.
- 기대 결과: 단추가 없고 "이 템플릿을 고칠 권한이 없습니다". API로 보내면 403.

### TC3. 지운 템플릿
1. 템플릿을 지운 뒤 같은 번호로 PUT.
- 기대 결과: 404.

## 5. 기능 명세 및 설계
### 바꾼 파일
- 서버: `MarkdownTemplateService`(`update`·`canEdit`·`checkMarkdown`), `MarkdownWikiDao.updateTemplate`, `MarkdownWiki.xml`, `MarkdownTemplateApiController`
- 화면: `TemplateNewPage.tsx`(공용 `TemplateForm`, `TemplateEditPage`), `TemplatesPage.tsx`, `App.tsx`, `api/wiki.ts`
- 도구: `sdd/99_toolchain/markdown/template-edit.sh`(19줄, 만든 템플릿은 끝에 지움)

### 전후 비교 (Java)
```diff
+	/** 이름·원문 고치기(81, R-082). 없거나 지운 것이면 404, 작성자·관리자가 아니면 403 */
+	public void update(MemberSessionVo user, int templateIdx, String name, String markdown) {
+		Map<String, Object> row = get(templateIdx);
+		if (!canEdit(user, row.get("authorIdx"))) {
+			throw ApiException.forbidden();
+		}
+		String n = cleanName(name);
+		checkMarkdown(markdown);
+		if (markdownWikiDao.updateTemplate(templateIdx, n, markdown, user.getWeUserIdx()) == 0) {
+			throw ApiException.notFound("템플릿을 찾을 수 없습니다.");
+		}
+	}
```
### 쿼리 (SQL)
```sql
UPDATE WE_TEMPLATE
   SET WE_TEMPLATE_NAME = #{name}, WE_TEMPLATE_TEXT = #{markdown}
     , WE_UPD_USER = #{userIdx}, WE_UPD_DATE = NOW()
 WHERE WE_TEMPLATE_IDX = #{templateIdx}
   AND WE_USE_YN = 'Y'                -- 지운 템플릿은 안 바뀜
   AND WE_TEMPLATE_FORMAT = 'MARKDOWN' -- 옛 형식은 안 바뀜
```

## 6. 성능 목표 및 성공 지표
- 기본 키 한 행 UPDATE. 목록·보기 쿼리는 그대로이고 응답에 불린 필드만 더해진다.
- 성공 지표: 템플릿을 고치려고 새로 저장·지우기를 하지 않는다. 같은 이름 템플릿이 겹쳐 남지 않는다.

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| API 규칙 | PUT 행, 응답의 `canEdit`·`canDelete` | 반영(`api-conventions.md`) |
| 권한 표 | 템플릿 고치기·지우기: 작성자·등급 9 | 반영(`permission-matrix.md`) |
| 기능 지도 | 템플릿 행 | 반영(`code-map.md`) |
| 남은 위험 | 리비전이 없어 동시에 고치면 나중 저장이 이김 | 기록(검증 기록) |
