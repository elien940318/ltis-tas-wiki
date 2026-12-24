/**
 * 대시보드(표준 계층 구조 시범, R-091 88: DashboardSVC·SVCImpl → DashboardBIZ → DashboardDQM → DashboardDQM.xml).
 *
 * <p>하는 일: 로그인 첫 화면인 대시보드: 최근 위키·최근 공간·전체 위키와 수·최근 공지사항·최근 업데이트·랭킹 3종. 목록은 구간별로 5건씩 더 보기. 화면
 * {@code pages/DashboardPage.tsx}, API
 * {@code /api/dashboard}·{@code /api/dashboard/{section}}({@code DashboardApiController}). 권한: 로그인. 공간에 딸린 목록·수는
 * 모두 볼 수 있는 공간만({@code CommonSQL.viewableSpace}, R-043). 활동포인트 랭킹만 공간과 무관.</p>
 *
 * <p>구성: {@code svc}(SVC) → {@code svc/impl}(SVCImpl, 트랜잭션) → {@code biz}(BIZ, 업무 로직·권한) → {@code biz/dao}(매퍼). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.main.dashboard;
