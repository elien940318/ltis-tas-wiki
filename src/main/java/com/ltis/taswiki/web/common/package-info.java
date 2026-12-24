/**
 * [옛 구조] 공통 기능. 하위 패키지에 자체 ORM 엔티티 공통 DAO·서비스가 있다.
 *
 * <p>하는 일: 여러 기능이 함께 쓰는 것들. 하위에 공통 매퍼·VO({@code biz/dao}·{@code biz/dao/vo}, 표준 구조)와 자체 ORM 공통
 * DAO·서비스({@code dao}·{@code service}, 옛 구조)가 있다. 이 패키지 바로 아래의 {@code DownLoadAction}은 옛 내려받기 처리다.</p>
 *
 * <p>주의: 첨부 주소는 {@code /api/files/{저장 이름}} 하나다({@code WikiFileApiController}, R-016). 옛 내려받기 경로를 새로 쓰지 않는다.</p>
 */
package com.ltis.taswiki.web.common;
