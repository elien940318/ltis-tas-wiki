/**
 * 설치 대신 기동할 때 하는 일(처음 관리자 계정 만들기).
 *
 * <p>하는 일: 원본의 웹 인스톨러 대신 기동할 때 하는 일: 회원이 한 명도 없는 DB에 환경 변수({@code TASWIKI_ADMIN_*})로 처음 관리자 계정을
 * 만든다({@code InitialAdminCreator}, R-023). 스키마는 Flyway가 만든다.</p>
 *
 * <p>주의: 회원이 있는 DB에서는 아무것도 하지 않는다(관리자 비밀번호 복구 수단이 아니다, {@code sdd/01_planning/06_iac/operations.md} 7장).</p>
 */
package com.ltis.taswiki.install;
