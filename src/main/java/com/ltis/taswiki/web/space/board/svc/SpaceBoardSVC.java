package com.ltis.taswiki.web.space.board.svc;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import java.util.List;
import java.util.Map;
import com.ltis.taswiki.web.space.board.biz.dao.vo.PostForm;
import com.ltis.taswiki.web.space.board.svc.impl.SpaceBoardSVCImpl;

/**
 * 공간 게시판 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 SpaceBoardSVCImpl, 업무 로직은 SpaceBoardBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface SpaceBoardSVC {

	/** 한 쪽. 0 이하는 1쪽, 넘친 쪽은 빈 목록. 개수는 PageSizes(10·20·50·100, 기본 20, 56·57) */
	Map<String, Object> page(int spaceIdx, Integer page, Integer size);

	/** 이 공간의 사용 중인 글. 없으면 404 */
	Map<String, Object> post(int spaceIdx, int postIdx);

	int create(MemberSessionVo user, int spaceIdx, PostForm form, String ip);

	void update(MemberSessionVo user, int spaceIdx, int postIdx, PostForm form);

	void delete(MemberSessionVo user, int spaceIdx, int postIdx);

	void addHit(int spaceIdx, int postIdx);

	List<Map<String, Object>> comments(int postIdx);

	/** 이 글의 사용 중인 댓글의 작성자 번호(없으면 null). 댓글이 없으면 404 */
	Integer commentAuthor(int postIdx, int commentIdx);

	void createComment(MemberSessionVo user, int postIdx, String text, String ip);

	void updateComment(int postIdx, int commentIdx, String text);

	void deleteComment(int postIdx, int commentIdx);
}
