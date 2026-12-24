/**
 * 시스템 부품: 데이터 폴더 경로, 운영 설정 검사, 옛 상수·세션 도우미.
 *
 * <p>하는 일: 시스템 부품: 앱이 쓰는 파일 위치({@code TasWikiPaths}: 데이터 폴더 {@code TASWIKI_DATA_DIR}), 운영 프로필 필수 설정
 * 검사({@code ProdConfigCheck}: 빠지거나 빈 값이면 기동하지 않음, R-028), 보안 표현식 도우미({@code SessionService}), 옛 설정
 * 상수({@code SystemConst}).</p>
 *
 * <p>하위: {@code security}(Spring Security 부품), {@code argumentresolver}({@code @LoginUser}),
 * {@code interceptor}(비밀번호 변경 강제).</p>
 */
package com.ltis.taswiki.web.system;
