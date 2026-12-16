package com.ltis.taswiki.web.space.board.biz;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.api.PageSizes;
import com.ltis.taswiki.web.common.biz.dao.WeBbsCommentDEM;
import com.ltis.taswiki.web.common.biz.dao.WeBbsDEM;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import com.ltis.taswiki.web.space.board.biz.dao.SpaceBoardDQM;
import com.ltis.taswiki.web.space.board.biz.dao.vo.PostForm;
import com.ltis.taswiki.web.space.board.svc.SpaceBoardSVC;
import com.ltis.taswiki.web.space.board.svc.impl.SpaceBoardSVCImpl;

/**
 * 공간 게시판 (38-space-board-screens, R-019 9-2). 권한 검사(조회, 작성자·공간 관리)는 호출하는 쪽(API)이 한다(R-043).
 * 글은 늘 공간 번호와 함께 찾고, 없거나 지운 글·다른 공간의 글은 404. 작성자 번호·이름은 로그인 세션에서 넣는다.
 * R-091 90에서 옛 {@code SpaceBoardService}의 이름을 바꿨다. 트랜잭션은 {@code SpaceBoardSVCImpl}(컨트롤러 → SpaceBoardSVC → SpaceBoardSVCImpl → 이 클래스).
 */
@Component
public class SpaceBoardBIZ {

	@Autowired
	private SpaceBoardDQM spaceBoardDQM;

	@Autowired
	private WeBbsDEM weBbsDEM;

	@Autowired
	private WeBbsCommentDEM weBbsCommentDEM;

	/** 한 쪽. 0 이하는 1쪽, 넘친 쪽은 빈 목록. 개수는 PageSizes(10·20·50·100, 기본 20, 56·57) */
	public Map<String, Object> page(int spaceIdx, Integer page, Integer size) {
		int p = page == null || page < 1 ? 1 : page;
		int s = PageSizes.of(size);
		int total = spaceBoardDQM.count(spaceIdx);
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("page", p);
		data.put("pageSize", s);
		data.put("total", total);
		data.put("totalPages", totalPages(total, s));
		data.put("items", spaceBoardDQM.posts(spaceIdx, offset(p, s), s));
		return data;
	}

	static int totalPages(int total, int size) {
		return (total + size - 1) / size;
	}

	static int offset(int page, int size) {
		return (int) Math.min((long) (page - 1) * size, Integer.MAX_VALUE);
	}

	/** 이 공간의 사용 중인 글. 없으면 404 */
	public Map<String, Object> post(int spaceIdx, int postIdx) {
		Map<String, Object> post = spaceBoardDQM.post(spaceIdx, postIdx);
		if (post == null) {
			throw ApiException.notFound("글을 찾을 수 없습니다.");
		}
		return post;
	}

	public int create(MemberSessionVo user, int spaceIdx, PostForm form, String ip) {
		form.normalize();
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("spaceIdx", spaceIdx);
		p.put("title", form.getTitle());
		p.put("text", form.getText());
		p.put("userIdx", user.getWeUserIdx());
		p.put("userName", user.getWeUserNick());
		p.put("ip", ip);
		weBbsDEM.insertPost(p);
		return ((Number) p.get("postIdx")).intValue();
	}

	public void update(MemberSessionVo user, int spaceIdx, int postIdx, PostForm form) {
		form.normalize();
		if (weBbsDEM.updatePost(spaceIdx, postIdx, form.getTitle(), form.getText(), user.getWeUserIdx()) == 0) {
			throw ApiException.notFound("글을 찾을 수 없습니다.");
		}
	}

	public void delete(MemberSessionVo user, int spaceIdx, int postIdx) {
		if (weBbsDEM.deletePost(spaceIdx, postIdx, user.getWeUserIdx()) == 0) {
			throw ApiException.notFound("글을 찾을 수 없습니다.");
		}
	}

	public void addHit(int spaceIdx, int postIdx) {
		if (weBbsDEM.addHit(spaceIdx, postIdx) == 0) {
			throw ApiException.notFound("글을 찾을 수 없습니다.");
		}
	}

	public List<Map<String, Object>> comments(int postIdx) {
		return spaceBoardDQM.comments(postIdx);
	}

	/** 이 글의 사용 중인 댓글의 작성자 번호(없으면 null). 댓글이 없으면 404 */
	public Integer commentAuthor(int postIdx, int commentIdx) {
		Map<String, Object> row = spaceBoardDQM.comment(postIdx, commentIdx);
		if (row == null) {
			throw ApiException.notFound("댓글을 찾을 수 없습니다.");
		}
		Object author = row.get("authorIdx");
		return author == null ? null : ((Number) author).intValue();
	}

	public void createComment(MemberSessionVo user, int postIdx, String text, String ip) {
		weBbsCommentDEM.insertComment(postIdx, PostForm.comment(text), user.getWeUserIdx(), user.getWeUserNick(), ip);
	}

	public void updateComment(int postIdx, int commentIdx, String text) {
		weBbsCommentDEM.updateComment(postIdx, commentIdx, PostForm.comment(text));
	}

	public void deleteComment(int postIdx, int commentIdx) {
		weBbsCommentDEM.deleteComment(postIdx, commentIdx);
	}
}
