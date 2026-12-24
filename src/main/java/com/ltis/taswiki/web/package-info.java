/**
 * 화면·업무 기능의 서버 코드. 하위 패키지는 기능(공간·위키·회원 등)이나 옛 구조(dao·service·controller)로 나뉜다.
 *
 * <p>하는 일: 화면·업무 기능의 서버 코드. 기능 패키지({@code space}·{@code wiki}·{@code user}·{@code login}·{@code main})마다 표준 계층 폴더
 * {@code svc}·{@code svc/impl}·{@code biz}·{@code biz/dao}·{@code biz/dao/vo}가 있고, 여러 기능이 쓰는 매퍼·VO는
 * {@code common/biz/dao}({@code /vo})에 있다.</p>
 *
 * <p>그 밖에: 옛 주소 이동 컨트롤러(각 기능의 {@code controller} 폴더), 표준 구조 밖의 공통
 * 서비스({@code space.service}·{@code login.service}·{@code wiki.common.service}), 보안·시스템 부품({@code system}), 오류
 * 화면({@code error}), React 시작 파일({@code frontend}). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web;
