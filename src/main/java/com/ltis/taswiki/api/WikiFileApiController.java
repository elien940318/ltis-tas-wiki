package com.ltis.taswiki.api;

import org.springframework.beans.factory.annotation.Autowired;
import com.ltis.taswiki.web.wiki.markdown.svc.MarkdownFileSVC;
import com.ltis.taswiki.web.wiki.markdown.biz.MarkdownFileBIZ;
import java.io.File;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import com.ltis.taswiki.web.space.service.SpacePermissionService;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * 마크다운 위키 첨부 API (32-markdown-wiki-extras).
 * 업로드는 multipart라 화면은 fetch + CSRF 헤더로 보낸다(본문의 _csrf는 읽히지 않는다, R-026).
 * 파일 주소 /api/files/{saveName}: 위키 첨부는 그 위키 조회 권한(R-043), 저장 전 임시 파일은 올린 사람만(남의 것은 404).
 * 이미지(png·jpg·jpeg·gif·bmp)만 바로 보이고 나머지는 내려받기. 모두 nosniff + sandbox(같은 출처에서 실행되지 않게).
 */
@Controller
public class WikiFileApiController {

	@Autowired
	private MarkdownFileSVC markdownFileSVC;

	@Resource(name = "spacePermissionService")
	private SpacePermissionService spacePermissionService;

	/** 임시 첨부 올리기. 위키를 저장할 때 uploads에 저장 이름을 넣으면 그 위키에 붙는다 */
	@RequestMapping(value = "/api/uploads", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> upload(@LoginUser MemberSessionVo loginUser,
			@RequestParam(value = "file", required = false) MultipartFile file) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(markdownFileSVC.upload(loginUser, file));
	}

	@RequestMapping(value = "/api/files/{saveName:.+}", method = RequestMethod.GET)
	public void file(@LoginUser MemberSessionVo loginUser, @PathVariable("saveName") String saveName,
			HttpServletResponse response) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		MarkdownFileBIZ.StoredFile stored = markdownFileSVC.find(loginUser, saveName);
		if (stored == null) {
			throw ApiException.notFound("파일을 찾을 수 없습니다.");
		}
		if (stored.getWikiIdx() != null) {
			spacePermissionService.requireViewWiki(loginUser, stored.getWikiIdx());
		}
		File file = stored.getFile();
		if (file == null || !file.isFile()) {
			throw ApiException.notFound("파일을 찾을 수 없습니다.");
		}
		String image = MarkdownFileBIZ.imageContentType(saveName);
		response.setContentType(image != null ? image : "application/octet-stream");
		response.setHeader("Content-Disposition", (image != null ? "inline" : "attachment") + "; filename*=UTF-8''"
				+ encodeName(stored.getName() == null ? saveName : stored.getName()));
		response.setHeader("X-Content-Type-Options", "nosniff");
		response.setHeader("Content-Security-Policy", "sandbox; default-src 'none'; img-src 'self'; style-src 'unsafe-inline'");
		response.setHeader("Cache-Control", "private, no-cache");
		response.setContentLengthLong(file.length());
		Files.copy(file.toPath(), response.getOutputStream());
	}

	/** 위키의 첨부 목록(조회 권한) */
	@RequestMapping(value = "/api/wikis/{wikiIdx}/files", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> list(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		spacePermissionService.requireViewWiki(loginUser, wikiIdx);
		List<Map<String, Object>> files = markdownFileSVC.list(wikiIdx);
		return ApiResponses.ok(files);
	}

	/** 첨부 지우기(사용 안 함, 수정 권한). 다른 위키의 첨부는 404 */
	@RequestMapping(value = "/api/wikis/{wikiIdx}/files/{fileIdx}", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> delete(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx,
			@PathVariable("fileIdx") Integer fileIdx) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		spacePermissionService.requireEditWiki(loginUser, wikiIdx);
		Map<String, Object> row = markdownFileSVC.getWikiFile(fileIdx);
		if (row == null || ((Number) row.get("wikiIdx")).intValue() != wikiIdx.intValue()) {
			throw ApiException.notFound("첨부를 찾을 수 없습니다.");
		}
		markdownFileSVC.disable(fileIdx);
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("fileIdx", fileIdx);
		return ApiResponses.ok(data);
	}

	static String encodeName(String name) throws IOException {
		return URLEncoder.encode(name, "UTF-8").replace("+", "%20");
	}
}
