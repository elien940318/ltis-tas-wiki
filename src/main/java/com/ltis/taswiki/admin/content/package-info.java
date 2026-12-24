/**
 * 관리자 첫 화면과 공간·위키·키워드·게시판 관리(서비스 + AdminContentDQM, 쓰기는 테이블 DEM).
 *
 * <p>하는 일: 관리자 첫 화면(현황 수)과 공간·위키·키워드·게시판 관리: 공간 정보 고치기·지우기, 위키 찾기·상태 바꾸기·여러 개 지우기·삭제 이력, 태그 지우기, 모든 공간의 게시글 보기. 화면
 * {@code pages/AdminPages.tsx}, API
 * {@code /api/admin/overview}·{@code spaces}·{@code wikis}·{@code keywords}·{@code posts}({@code AdminContentApiController}).
 * 권한: 등급 9만(보안 설정과 컨트롤러 양쪽에서 검사).</p>
 *
 * <p>구성: {@code svc}(SVC) → {@code svc/impl}(SVCImpl, 트랜잭션) → {@code biz}(BIZ, 업무 로직·권한) → {@code biz/dao}(매퍼). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.admin.content;
