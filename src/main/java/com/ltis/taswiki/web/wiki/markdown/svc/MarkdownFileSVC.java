package com.ltis.taswiki.web.wiki.markdown.svc;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import java.util.List;
import java.util.Map;
import org.springframework.web.multipart.MultipartFile;
import com.ltis.taswiki.web.wiki.markdown.biz.MarkdownFileBIZ;
import com.ltis.taswiki.web.wiki.markdown.svc.impl.MarkdownFileSVCImpl;

/**
 * 마크다운 위키 첨부 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 MarkdownFileSVCImpl, 업무 로직은 MarkdownFileBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface MarkdownFileSVC {

	/** 임시 폴더에 올린다(옛 첨부와 같은 확장자·크기 검사). 돌려주는 값은 화면용 값 */
	Map<String, Object> upload(MemberSessionVo user, MultipartFile file) throws Throwable;

	/** 위키의 첨부 목록(화면용) */
	List<Map<String, Object>> list(int wikiIdx);

	/** 위키 첨부 하나(사용 중인 것). 없으면 null */
	Map<String, Object> getWikiFile(int fileIdx);

	void disable(int fileIdx);

	/**
	 * 주소의 파일을 찾는다. 위키 첨부면 wikiIdx가 들어 있고(호출하는 쪽이 조회 권한 검사),
	 * 임시 파일이면 올린 사람에게만 돌려준다. 없거나 남의 임시 파일이면 null(404).
	 */
	MarkdownFileBIZ.StoredFile find(MemberSessionVo user, String saveName);
}
