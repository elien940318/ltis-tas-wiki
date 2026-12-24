/**
 * 공간 게시판(서비스 + SpaceBoardDQM, 쓰기는 WeBbsDEM·WeBbsCommentDEM, 요청 값).
 *
 * <p>하는 일: 공간 게시판: 글 목록·읽기·쓰기·고치기·지우기와 댓글. 화면 {@code pages/BoardPages.tsx}·{@code components/CommentThread.tsx},
 * API {@code /api/spaces/{idx}/posts/**}({@code SpaceBoardApiController}). 권한: 읽기·쓰기는 그 공간의 조회 권한, 고치기·지우기는
 * 작성자·공간 개설자·등급 9.</p>
 *
 * <p>구성: {@code svc}(SVC) → {@code svc/impl}(SVCImpl, 트랜잭션) → {@code biz}(BIZ, 업무 로직·권한) → {@code biz/dao}(매퍼) →
 * {@code biz/dao/vo}(VO). 규칙: {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.space.board;
