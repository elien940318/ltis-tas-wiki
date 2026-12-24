/**
 * 옛 키워드(태그) 화면 주소를 React 화면으로 이동시키는 컨트롤러.
 *
 * <p>하는 일: 메뉴({@code WE_MENU})·북마크·옛 링크에 남은 옛 주소를 받아 같은 기능의 React 화면({@code /app/...})으로 보낸다({@code redirect:}).
 * 화면을 그리지 않는다(JSP·뷰 리졸버는 48에서 없앴다).</p>
 *
 * <p>규칙: 옛 주소는 지우지 않는다(R-019). 새 기능은 여기 두지 않고 React 화면과 {@code api} 패키지의 REST API로 만든다.</p>
 */
package com.ltis.taswiki.web.wiki.keyword.controller;
