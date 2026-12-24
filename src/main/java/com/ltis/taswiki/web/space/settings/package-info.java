/**
 * 공간 만들기·설정·로고·가입 관리(서비스 + SpaceSettingsDQM, 쓰기는 공간 테이블 DEM, 요청 값).
 *
 * <p>하는 일: 공간 만들기·설정(이름·설명·공개 범위·그룹·회원 권한)·로고, 가입 신청 승인·거절, 초대. 화면
 * {@code pages/SpaceFormPage.tsx}·{@code SpaceMembersPage.tsx}, API {@code POST /api/spaces},
 * {@code /api/spaces/{idx}/settings}·{@code logo}·{@code joins},
 * {@code /api/space-members/*}({@code SpaceSettingsApiController}). 권한: 만들기는 등급 3 이상, 설정·가입 관리는 그 공간의 관리
 * 권한(개설자·등급 9).</p>
 *
 * <p>구성: {@code svc}(SVC) → {@code svc/impl}(SVCImpl, 트랜잭션) → {@code biz}(BIZ, 업무 로직·권한) → {@code biz/dao}(매퍼) →
 * {@code biz/dao/vo}(VO). 규칙: {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.space.settings;
