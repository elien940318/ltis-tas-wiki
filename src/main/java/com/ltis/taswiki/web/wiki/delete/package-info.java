/**
 * 위키 삭제(처음 쓴 사람·등급 3·8·9, 하위 글 수)(새 구조, WikiDeleteDQM).
 *
 * <p>하는 일: 위키 삭제: 삭제 표시({@code WE_USE_YN = 'N'}, 보호 코드 9, 지운 회원·시각 {@code WE_DEL_USER}·{@code WE_DEL_DATE}), 하위 글 수
 * 확인. 화면 {@code pages/WikiViewPage.tsx}의 삭제 단추, API {@code DELETE /api/wikis/{idx}}({@code WikiApiController}).
 * 권한: 그 공간의 수정 권한 + (처음 쓴 사람 또는 등급 3·8·9).</p>
 *
 * <p>구성: {@code svc}(SVC) → {@code svc/impl}(SVCImpl, 트랜잭션) → {@code biz}(BIZ, 업무 로직·권한) → {@code biz/dao}(매퍼). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.wiki.delete;
