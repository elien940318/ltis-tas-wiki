/**
 * 위키 이동(다른 문서 아래·공간 맨 위로, 하위 글 함께)(새 구조, WikiMoveDQM).
 *
 * <p>하는 일: 위키 이동: 다른 문서 아래나 공간 맨 위로, 하위 글을 함께 옮기고 즐겨찾기·알림 행의 공간도 바꾼다. 화면 {@code components/WikiMoveDialog.tsx}, API
 * {@code /api/wikis/{idx}/move/**}({@code WikiMoveApiController}). 권한: 원래 공간과 옮길 공간의 수정 권한 + (처음 쓴 사람, 등급 9, 또는
 * 원래 공간이 자기가 관리하는 그룹의 공간인 등급 3·8).</p>
 *
 * <p>구성: {@code svc}(SVC) → {@code svc/impl}(SVCImpl, 트랜잭션) → {@code biz}(BIZ, 업무 로직·권한) → {@code biz/dao}(매퍼). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.wiki.move;
