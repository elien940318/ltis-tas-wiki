/**
 * 마크다운 위키 저장·첨부·템플릿·댓글: 이 기능만 쓰는 VO (R-092).
 *
 * <p>하는 일: 마크다운 위키: 문서 보기·작성·수정·하위 글·리비전 기록과 되돌리기, 첨부(올리기·내려받기·지우기), 템플릿, 댓글. 렌더러({@code MarkdownRenderer})와
 * 새니타이저({@code MarkdownHtmlPolicy})가 화면에 넣을 HTML을 만든다. 이 폴더는 이 기능에서만 쓰는 값 객체(요청 본문, 검사를 마친 값, 조회 결과 묶음)다.</p>
 *
 * <p>규칙: 여러 기능이 함께 쓰는 VO·엔티티는 {@code web.common.biz.dao.vo}에 둔다. 비밀번호 저장 값이 든 도메인 객체({@code WeUser} 등)를 API 응답으로
 * 그대로 내보내지 않는다(R-022, 응답은 {@code api} 패키지의 전용 VO).</p>
 */
package com.ltis.taswiki.web.wiki.markdown.biz.dao.vo;
