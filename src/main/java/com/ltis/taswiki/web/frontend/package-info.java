/**
 * React 화면(/app/**)의 index.html을 내려 주는 컨트롤러.
 *
 * <p>하는 일: React 화면({@code /app/**})의 시작 파일 {@code index.html}을 클래스패스({@code app/})에서 읽어 내려 준다. React Router가 주소를
 * 나누므로 {@code /app} 아래 어떤 주소든 같은 파일이다. 화면 파일({@code /app/assets/**})은 {@code TasWikiWebConfig}가 내려 준다.</p>
 *
 * <p>권한: 로그인 전 화면({@code /app/login}·{@code /app/join})과 화면 파일만 비로그인 허용이고 나머지는 로그인이 필요하다(R-036, 보안 설정).</p>
 */
package com.ltis.taswiki.web.frontend;
