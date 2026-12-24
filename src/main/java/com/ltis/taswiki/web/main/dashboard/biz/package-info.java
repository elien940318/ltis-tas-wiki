/**
 * 대시보드: 업무 로직(BIZ) (R-092).
 *
 * <p>하는 일: 로그인 첫 화면인 대시보드: 최근 위키·최근 공간·전체 위키와 수·최근 공지사항·최근 업데이트·랭킹 3종. 목록은 구간별로 5건씩 더 보기. 이 폴더는 그 업무
 * 로직({@code XxxBIZ}, {@code @Component})이다. 화면 {@code pages/DashboardPage.tsx}, API
 * {@code /api/dashboard}·{@code /api/dashboard/{section}}({@code DashboardApiController}).</p>
 *
 * <p>흐름: {@code svc/impl}의 SVCImpl(또는 다른 BIZ)이 부르고, 이 기능의 {@code biz/dao} 매퍼와 공통 매퍼({@code web.common.biz.dao}), 공통
 * 서비스({@code SpacePermissionService}·{@code PasswordService} 등)를 부른다. 권한 검사는 여기서 한다: 로그인. 공간에 딸린 목록·수는 모두 볼 수 있는
 * 공간만({@code CommonSQL.viewableSpace}, R-043). 활동포인트 랭킹만 공간과 무관. 트랜잭션은 직접 열지 않는다(SVCImpl이 연다).</p>
 */
package com.ltis.taswiki.web.main.dashboard.biz;
