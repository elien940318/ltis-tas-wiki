/**
 * 관리자 REST API(/api/admin/**, 등급 9만).
 *
 * <p>하는 일: 관리자 화면이 부르는 REST API: 첫 화면·공간·위키·키워드·게시판({@code AdminContentApiController}),
 * 회원·그룹({@code AdminUserApiController}), 헤더 메뉴·접근 제어({@code AdminSystemApiController}), 공통
 * 도우미({@code AdminApiSupport}).</p>
 *
 * <p>권한: 등급 9만. 보안 설정({@code /api/admin/**})과 컨트롤러 양쪽에서 검사한다. 그룹 회원 넣기·빼기는 그룹 관리자용 API({@code /api/me/groups/**})가
 * 따로 있다.</p>
 */
package com.ltis.taswiki.api.admin;
