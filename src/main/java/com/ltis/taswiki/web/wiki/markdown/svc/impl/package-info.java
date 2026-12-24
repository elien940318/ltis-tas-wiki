/**
 * 마크다운 위키 저장·첨부·템플릿·댓글: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).
 *
 * <p>하는 일: 마크다운 위키: 문서 보기·작성·수정·하위 글·리비전 기록과 되돌리기, 첨부(올리기·내려받기·지우기), 템플릿, 댓글. 렌더러({@code MarkdownRenderer})와
 * 새니타이저({@code MarkdownHtmlPolicy})가 화면에 넣을 HTML을 만든다. 이 폴더는 서비스 구현({@code XxxSVCImpl}, {@code @Service})으로,
 * 트랜잭션 경계만 두고 같은 기능의 BIZ에 그대로 위임한다.</p>
 *
 * <p>규칙: 클래스에 {@code @Transactional(rollbackFor = Throwable.class)}, 조회 메서드는
 * {@code @Transactional(readOnly = true)}. 업무 로직과 권한 검사는 여기 두지 않고 BIZ에 둔다. 프로그램 방식
 * 트랜잭션({@code tx.getTransaction()})을 새로 쓰지 않는다(R-040).</p>
 */
package com.ltis.taswiki.web.wiki.markdown.svc.impl;
