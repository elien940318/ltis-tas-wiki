/**
 * 앱 시작점과 Boot 설정(필터·리스너·오류 페이지·업로드 파일 경로). 나머지 빈은 XML 설정(src/main/resources/spring)이 컴포넌트 스캔으로 만든다.
 *
 * <p>하는 일: {@code TasWikiApplication}이 Spring Boot 실행형 WAR(내장 Tomcat 9)를 띄우고 {@code src/main/resources/spring}의 XML
 * 설정을 {@code @ImportResource}로 가져온다. {@code TasWikiWebConfig}는 옛 {@code web.xml}의 필터·리스너·오류 페이지와 업로드·화면 파일 경로를
 * 맡는다. 외장 Tomcat 배포도 지원한다.</p>
 *
 * <p>주의: 새 {@code Filter} 빈은 Boot가 서블릿 필터로 자동 등록한다(보안 체인 안에서 쓰는 필터는 자동 등록을 끈다). {@code ServletContext.getRealPath}는
 * 실행형 WAR에서 null이라 쓰지 않는다. 규칙: {@code sdd/01_planning/03_architecture/runtime-architecture.md} "Spring Boot 구성".</p>
 */
package com.ltis.taswiki;
