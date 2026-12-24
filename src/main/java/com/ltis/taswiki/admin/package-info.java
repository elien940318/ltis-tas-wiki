/**
 * 옛 관리자 화면 주소를 React 관리자 화면(/app/admin/...)으로 이동시키는 컨트롤러. 관리자 기능은 하위 패키지와 api.admin에 있다.
 *
 * <p>하는 일: 옛 관리자 주소({@code /admin/...})를 React 관리자 화면({@code /app/admin/...})으로 보낸다. 관리자 기능은 하위 패키지
 * {@code content}(첫 화면·공간·위키·키워드·게시판), {@code member}(회원·그룹), {@code system}(헤더 메뉴·접근 제어), {@code biz}(공간·위키·키워드
 * 공통 업무)와 REST API {@code api.admin}에 있다.</p>
 *
 * <p>권한: 관리자 화면·API는 등급 9만(보안 설정과 컨트롤러 양쪽에서 검사). 규칙: 옛 주소는 지우지 않는다(R-019).</p>
 */
package com.ltis.taswiki.admin;
