/**
 * 여러 공간을 가로지르는 위키 목록: 내 위키·검색·키워드(새 구조, WikiListDQM)와 옛 목록 주소 이동.
 *
 * <p>하는 일: 여러 공간을 가로지르는 위키 목록: 내 위키, 검색, 키워드(태그)와 태그로 찾기. 화면
 * {@code pages/MyWikisPage.tsx}·{@code SearchPage.tsx}·{@code TagsPage.tsx}, API {@code /api/me/wikis},
 * {@code /api/search/wikis}, {@code /api/tags}, {@code /api/tags/wikis}({@code WikiListApiController}). 권한: 로그인.
 * 쿼리마다 볼 수 있는 공간만({@code CommonSQL.viewableSpace}).</p>
 *
 * <p>구성: {@code svc}(SVC) → {@code svc/impl}(SVCImpl, 트랜잭션) → {@code biz}(BIZ, 업무 로직·권한) → {@code biz/dao}(매퍼). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 *
 * <p>이 패키지 바로 아래의 {@code LegacyRedirects}는 옛 목록 주소(옛 헤더 검색창, 태그 구름 링크, 메뉴)를 React 화면 주소로 보낸다.</p>
 */
package com.ltis.taswiki.web.wiki.list;
