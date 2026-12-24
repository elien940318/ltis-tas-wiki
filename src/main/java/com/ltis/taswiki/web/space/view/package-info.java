/**
 * 공간 목록·공간 메인·위키 트리(서비스 + SpaceViewDQM).
 *
 * <p>하는 일: 공간 목록, 공간 메인(위키 트리, 맨 위 문서 단위로 페이지 나눔), 공간 정보, 가입 신청. 화면
 * {@code pages/SpacesPage.tsx}·{@code SpaceMainPage.tsx}·{@code SpaceInfoPage.tsx}, API {@code /api/spaces},
 * {@code /api/spaces/{idx}}, {@code /wiki-tree}, {@code /join-requests}({@code SpaceApiController}). 권한: 그 공간의
 * 조회 권한. 목록은 볼 수 있는 공간만.</p>
 *
 * <p>구성: {@code svc}(SVC) → {@code svc/impl}(SVCImpl, 트랜잭션) → {@code biz}(BIZ, 업무 로직·권한) → {@code biz/dao}(매퍼) →
 * {@code biz/dao/vo}(VO). 규칙: {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.space.view;
