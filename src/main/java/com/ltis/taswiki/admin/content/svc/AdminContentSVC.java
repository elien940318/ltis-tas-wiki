package com.ltis.taswiki.admin.content.svc;

import java.util.List;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import com.ltis.taswiki.admin.content.svc.impl.AdminContentSVCImpl;

/**
 * 관리자 첫 화면·콘텐츠 관리 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 AdminContentSVCImpl, 업무 로직은 AdminContentBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface AdminContentSVC {

	void deleteKeyword(int tagIdx, int byUser) throws Throwable;

	/** 공간 삭제(공간의 위키도 사용 안 함, 옛 처리) */
	void deleteSpace(int spaceIdx, int byUser) throws Throwable;

	/** 여러 위키를 관리자 삭제(보호 코드 9, 옛 처리) */
	void deleteWikis(List<Integer> wikiIdxs, int byUser) throws Throwable;

	/** 키워드 20개씩(page는 0부터) */
	Map<String, Object> keywords(int page);

	/** 첫 화면: 수, 방문(옛 화면처럼 이 화면을 열면 센다), 최근 30일 공간·위키 */
	Map<String, Object> overview(HttpServletRequest request);

	Map<String, Object> post(int postIdx);

	List<Map<String, Object>> posts(Integer spaceIdx, String author, String title, String text);

	/** 공간 상세와 그 공간의 위키 */
	Map<String, Object> space(int spaceIdx);

	List<Map<String, Object>> spaceNames();

	/** 공간 목록. 조건이 없으면 최근 30일 */
	List<Map<String, Object>> spaces(String q, Integer adminIdx);

	/** 이름(1~100자)·설명(800자)·관리자(있는 회원)·노출(Y/N) */
	void updateSpace(int spaceIdx, String name, String description, Integer adminIdx, String exposed, int byUser) throws Throwable;

	void updateWikiStatus(int wikiIdx, String status, int byUser) throws Throwable;

	/** 위키 목록. 조건이 없으면 최근 30일. protect는 보호 코드 하나. deleted면 삭제된 위키(사용 안 함 + 보호 코드 9, 삭제 이력, 기간 제한 없음, R-051) */
	List<Map<String, Object>> wikis(String author, String title, String text, String space, String protect, boolean deleted);
}
