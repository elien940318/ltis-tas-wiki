/**
 * 접근 제어 IP 목록(RestrictIpService, 공통 서비스). 즐겨찾기·인맥·임시 첨부·포인트 업무는 R-092에서 web.wiki.common.svc·biz로 옮겼다.
 *
 * <p>하는 일: 접근 제어 IP 목록을 DB({@code WE_ACCESS})에서 읽어 두고 {@code IPRestrictFilter}가 요청마다 확인하게 하는 공통 서비스
 * {@code RestrictIpService}. 관리자가 차단 주소를 바꾸면({@code AccessControlBIZ}) 목록을 다시 읽는다({@code reload}).</p>
 *
 * <p>주의: 프록시 뒤에서는 {@code TASWIKI_FORWARD_HEADERS=native}를 켜야 실제 사용자 주소로 판정한다. 꺼진 채 프록시 주소를 막으면 모두가
 * 막힌다({@code sdd/01_planning/06_iac/operations.md} 6장).</p>
 */
package com.ltis.taswiki.web.wiki.common.service;
