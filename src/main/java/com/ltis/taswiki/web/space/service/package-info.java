/**
 * 공간 권한의 서버 판정(SpacePermissionService). 공간에 딸린 데이터를 다루는 경로는 모두 여기서 검사한다(R-043).
 *
 * <p>하는 일: 공간 권한의 서버 판정 {@code SpacePermissionService}: 조회 {@code requireView}, 위키 변경 {@code requireEdit}, 공간 관리
 * {@code requireManage}, 대상의 공간 찾기({@code spaceOfWiki} 등). {@code AuthorityProcessor}는 옛 권한 처리 인터페이스다.</p>
 *
 * <p>규칙: 공간에 딸린 데이터(공간·위키·게시판·첨부·댓글)를 다루는 경로는 모두 여기서 검사한다(R-043, 부르는 곳은 BIZ). 대상의 공간은 위키·글 번호로 서버가 찾고, 화면이 보낸 공간·회원
 * 번호를 믿지 않는다. 그룹 권한은 사용 중인 그룹·그룹 회원만(R-068). 확인 도구: {@code sdd/99_toolchain/permission/}.</p>
 */
package com.ltis.taswiki.web.space.service;
