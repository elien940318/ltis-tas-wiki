/**
 * [옛 구조] 요청·세션 도우미. 쓰지 않는 것은 지울 후보로 표시했다.
 *
 * <p>하는 일: 요청에서 접속 IP·세션 값을 읽는 도우미({@code RequestManager}·{@code SessionUtil})와 옛 게시판 페이지 번호 도우미.</p>
 *
 * <p>주의: 원본에서 온 옛 구조다. 글·댓글에 남기는 IP는 아직 헤더를 믿는 {@code RequestManager.getRemoteAddress}를 쓴다(알려진 제약). 쓰지 않는 것은 지울 후보로
 * 표시했다.</p>
 */
package com.ltis.taswiki.util;
