/**
 * 오류 화면 /error 하나(화면 요청은 안내, /api/** 요청은 JSON).
 *
 * <p>하는 일: 오류 화면 {@code /error} 하나({@code ErrorPageController}). 화면 요청에는 안내 문구(요청 속성 {@code message})를 담은 화면을, 원래
 * 주소가 {@code /api/**}인 요청에는 JSON을 돌려준다(R-044).</p>
 *
 * <p>규칙: 서버가 만드는 HTML에 넣는 값은 {@code HtmlUtils.htmlEscape}로 이스케이프한다(R-025). 다른 곳에서 오류 화면을 따로 만들지 않고
 * {@code sendError(상태)}로 여기에 넘긴다.</p>
 */
package com.ltis.taswiki.web.error;
