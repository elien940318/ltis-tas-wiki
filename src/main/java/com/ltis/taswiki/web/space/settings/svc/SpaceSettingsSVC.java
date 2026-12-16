package com.ltis.taswiki.web.space.settings.svc;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import com.ltis.taswiki.web.space.settings.biz.dao.vo.SpaceForm;
import com.ltis.taswiki.web.space.settings.svc.impl.SpaceSettingsSVCImpl;

/**
 * 공간 만들기·설정·로고·가입 관리 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 SpaceSettingsSVCImpl, 업무 로직은 SpaceSettingsBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface SpaceSettingsSVC {

	/** 새 공간. 만든 사람이 관리자. 이미지 행(기본 그림)을 같이 넣는다(공간 정보 쿼리들이 이미지 행을 기대한다) */
	int create(int userIdx, SpaceForm form);

	void update(int userIdx, int spaceIdx, SpaceForm form);

	Map<String, Object> settings(int spaceIdx);

	List<Map<String, Object>> groups();

	/** 닉네임·이름 검색. 앞뒤 공백을 빼고 1~50자(아니면 400) */
	List<Map<String, Object>> users(String q);

	/** 로고 저장 → 주소 */
	String saveLogo(int spaceIdx, String fileName, byte[] bytes) throws IOException;

	/** 기본 그림으로 되돌린다(파일은 남는다) */
	void deleteLogo(int spaceIdx);

	Map<String, Object> joins(int spaceIdx);

	/** 가입 신청 승인·거절. 다른 공간·초대·없는 번호는 404, 대기 중이 아니면 409. 승인하면 회원 조회 권한 행 */
	void decideJoin(int spaceIdx, int joinIdx, String action);

	/**
	 * 초대. 이미 구성원(관리자·권한 행)이거나 신청·초대 기록이 있는 회원, 승인되지 않은 회원은 건너뛴다.
	 * 전체 공개 공간은 409(초대가 필요 없다)
	 */
	Map<String, Object> invite(int inviterIdx, int spaceIdx, List<Integer> userIdxs);
}
