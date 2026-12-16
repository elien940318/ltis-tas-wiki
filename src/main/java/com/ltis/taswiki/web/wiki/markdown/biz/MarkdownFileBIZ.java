package com.ltis.taswiki.web.wiki.markdown.biz;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.framework.util.DateUtil;
import com.ltis.taswiki.web.common.biz.dao.vo.WeFile;
import com.ltis.taswiki.web.common.biz.dao.WeFileDEM;
import com.ltis.taswiki.web.common.biz.dao.WeWikiFileDEM;
import com.ltis.taswiki.web.system.TasWikiPaths;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import com.ltis.taswiki.web.common.biz.dao.vo.TempUploadVo;
import com.ltis.taswiki.web.wiki.common.biz.CommonBIZ;
import com.ltis.taswiki.framework.util.FileUploader;
import com.ltis.taswiki.framework.exception.FilePermitMsgException;
import com.ltis.taswiki.web.wiki.markdown.biz.dao.MarkdownWikiDQM;
import com.ltis.taswiki.web.wiki.markdown.svc.MarkdownFileSVC;
import com.ltis.taswiki.web.wiki.markdown.svc.impl.MarkdownFileSVCImpl;

/**
 * 마크다운 위키 첨부 (R-016 8단계, 32-markdown-wiki-extras).
 * 올리면 임시 폴더 + WE_FILE(올린 사람), 위키를 저장할 때 실제 폴더 + WE_WIKI_FILE(그 리비전)로 옮긴다.
 * 본문 주소는 저장 이름 하나(/api/files/{saveName})라 저장 전·뒤에 같다. 서버는 원문의 주소를 고치지 않는다.
 * 권한 검사(조회·수정)는 호출하는 쪽(API)이 한다(R-043). 여기서는 임시 파일의 주인만 본다.
 * R-091 90에서 옛 {@code MarkdownFileService}의 이름을 바꿨다. 트랜잭션은 {@code MarkdownFileSVCImpl}(컨트롤러 → MarkdownFileSVC → MarkdownFileSVCImpl → 이 클래스).
 */
@Component
public class MarkdownFileBIZ {

	private static final Logger logger = LoggerFactory.getLogger(MarkdownFileBIZ.class);

	/** 저장 이름: 날짜(8자리)+System.nanoTime()(음수일 수 있음) + "." + 소문자 확장자(FileUploader.makeFileByPolicy) */
	private static final Pattern SAVE_NAME = Pattern.compile("[0-9]{8}-?[0-9]{1,32}\\.[a-z0-9]{1,10}");

	/** 화면에 그대로 보여 줄 이미지 확장자. 나머지(허용 확장자의 HTML·SWF 등)는 늘 내려받기 */
	private static final Map<String, String> IMAGE_TYPES = new HashMap<String, String>();
	static {
		IMAGE_TYPES.put("png", "image/png");
		IMAGE_TYPES.put("jpg", "image/jpeg");
		IMAGE_TYPES.put("jpeg", "image/jpeg");
		IMAGE_TYPES.put("gif", "image/gif");
		IMAGE_TYPES.put("bmp", "image/bmp");
	}

	/** WE_FILE·WE_WIKI_FILE의 원래 이름 컬럼 길이 */
	static final int NAME_MAX = 50;

	/** 한 번 저장에 붙일 수 있는 첨부 수 */
	public static final int UPLOADS_PER_SAVE_MAX = 50;

	@Value("#{config['file.maxSize']}")
	private String uploadMaxSize;

	@Autowired
	private MarkdownWikiDQM markdownWikiDQM;

	@Autowired
	private WeWikiFileDEM weWikiFileDEM;

	@Autowired
	private WeFileDEM weFileDEM;

	@Autowired
	private CommonBIZ commonBIZ;

	public static boolean isValidSaveName(String saveName) {
		return saveName != null && SAVE_NAME.matcher(saveName).matches();
	}

	/** 확장자(점 뒤, 소문자). 없으면 "" */
	public static String extensionOf(String name) {
		if (name == null) {
			return "";
		}
		int dot = name.lastIndexOf('.');
		return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
	}

	/** 화면에 바로 보여 줄 이미지면 그 Content-Type, 아니면 null(내려받기) */
	public static String imageContentType(String name) {
		return IMAGE_TYPES.get(extensionOf(name));
	}

	/** 원래 이름을 컬럼 길이에 맞춘다(확장자는 남긴다). 경로가 섞여 오면 마지막 부분만 */
	static String fitName(String original) {
		String name = original == null ? "" : original;
		int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
		if (slash >= 0) {
			name = name.substring(slash + 1);
		}
		if (name.length() <= NAME_MAX) {
			return name;
		}
		int dot = name.lastIndexOf('.');
		String ext = dot > 0 && name.length() - dot <= 11 ? name.substring(dot) : "";
		return name.substring(0, NAME_MAX - ext.length()) + ext;
	}

	/** 저장 이름 목록: 비거나 같은 것은 빼고, 형식이 틀리면 400 */
	public static List<String> cleanSaveNames(List<String> names) {
		Set<String> clean = new LinkedHashSet<String>();
		if (names != null) {
			for (String n : names) {
				if (n == null || n.trim().isEmpty()) {
					continue;
				}
				if (!isValidSaveName(n.trim())) {
					throw ApiException.badRequest("첨부 이름이 올바르지 않습니다.");
				}
				clean.add(n.trim());
			}
		}
		if (clean.size() > UPLOADS_PER_SAVE_MAX) {
			throw ApiException.badRequest("한 번에 붙일 수 있는 첨부는 " + UPLOADS_PER_SAVE_MAX + "개까지입니다.");
		}
		return Arrays.asList(clean.toArray(new String[0]));
	}

	/** 임시 폴더에 올린다(옛 첨부와 같은 확장자·크기 검사). 돌려주는 값은 화면용 값 */
	public Map<String, Object> upload(MemberSessionVo user, MultipartFile file) throws Throwable {
		if (file == null || file.isEmpty()) {
			throw ApiException.badRequest("빈 파일입니다.");
		}
		// 옛 업로더는 Content-Type이 image/*면 썸네일을 만드는데, 읽을 수 없는 이미지면 NPE·IIOException이 난다. 먼저 400으로 거른다
		String contentType = file.getContentType();
		if (contentType != null && contentType.toLowerCase(Locale.ROOT).startsWith("image/") && !isReadableImage(file)) {
			throw ApiException.badRequest("이미지 파일을 읽지 못했습니다. 파일이 손상되지 않았는지 확인하세요.");
		}
		TempUploadVo temp;
		try {
			temp = FileUploader.uploadTempFile(file, TasWikiPaths.tempRoot(), String.valueOf(user.getWeUserIdx()),
					DateUtil.getToday(), Double.parseDouble(uploadMaxSize));
		} catch (FilePermitMsgException e) {
			throw ApiException.badRequest(e.getCustomMsg());
		} catch (IOException e) {
			// 이미지 형식이라고 왔지만 읽을 수 없는 파일(옛 업로더의 썸네일 만들기에서 실패). 500이 아니라 400
			logger.info("첨부 이미지를 읽지 못함: {}", e.getMessage());
			throw ApiException.badRequest("이미지 파일을 읽지 못했습니다. 파일이 손상되지 않았는지 확인하세요.");
		}
		if (temp == null || !temp.isUploaded()) {
			throw ApiException.badRequest("파일을 올리지 못했습니다.");
		}
		WeFile weFile = new WeFile();
		weFile.setWe_file_real_name(fitName(temp.getFileRealName()));
		weFile.setWe_file_save_name(temp.getFileSaveName());
		weFile.setWe_file_save_path(temp.getFilePath());
		weFile.setWe_file_size(String.valueOf((long) temp.getFileSize()));
		weFile.setWe_file_type(cutType(extensionOf(temp.getFileSaveName())));
		weFile.setWe_thumb_yn(temp.getThumbYn());
		weFile.setWe_thumb_name(temp.getThumbName());
		weFile.setWe_thumb_path(temp.getThumbPath());
		weFile.setWe_user_idx(user.getWeUserIdx());
		weFile.setWe_ins_date(DateUtil.getTodayTime());
		weFile.setWe_ins_user(String.valueOf(user.getWeUserIdx()));
		if (commonBIZ.insertWeFile(weFile) != 1) {
			throw new IllegalStateException("첨부 저장 실패");
		}
		return view(weFile.getWe_file_real_name(), temp.getFileSaveName(), (long) temp.getFileSize());
	}

	/**
	 * 위키를 저장할 때 임시 첨부를 그 위키·리비전에 붙인다. 다른 사람이 올린 것이면 400.
	 * 이미 이 위키에 붙은 이름은 건너뛴다(수정 화면에서 같은 이름을 다시 보내도 된다).
	 */
	public int attach(MemberSessionVo user, int wikiIdx, int revision, List<String> saveNames) throws Throwable {
		int count = 0;
		for (String saveName : saveNames) {
			Map<String, Object> attached = markdownWikiDQM.getWikiFileBySaveName(saveName);
			if (attached != null && ((Number) attached.get("wikiIdx")).intValue() == wikiIdx) {
				continue;
			}
			Map<String, Object> temp = markdownWikiDQM.getTempFile(saveName);
			if (temp == null || temp.get("userIdx") == null
					|| ((Number) temp.get("userIdx")).intValue() != user.getWeUserIdx().intValue()) {
				throw ApiException.badRequest("붙일 수 없는 첨부입니다: " + saveName);
			}
			String savePath = (String) temp.get("savePath");
			copyToReal(savePath, saveName);

			Map<String, Object> row = new HashMap<String, Object>();
			row.put("wikiIdx", wikiIdx);
			row.put("name", temp.get("name"));
			row.put("saveName", saveName);
			row.put("savePath", savePath);
			row.put("type", temp.get("type"));
			row.put("size", temp.get("size"));
			row.put("revision", revision);
			weWikiFileDEM.insertWikiFile(row);
			weFileDEM.deleteTempFile(((Number) temp.get("fileIdx")).intValue());
			count++;
		}
		return count;
	}

	/** 위키의 첨부 목록(화면용) */
	public List<Map<String, Object>> list(int wikiIdx) {
		List<Map<String, Object>> rows = markdownWikiDQM.getWikiFiles(wikiIdx);
		for (Map<String, Object> row : rows) {
			String saveName = (String) row.get("saveName");
			row.put("url", urlOf(saveName));
			row.put("image", imageContentType(saveName) != null);
		}
		return rows;
	}

	/** 위키 첨부 하나(사용 중인 것). 없으면 null */
	public Map<String, Object> getWikiFile(int fileIdx) {
		return markdownWikiDQM.getWikiFile(fileIdx);
	}

	public void disable(int fileIdx) {
		weWikiFileDEM.disableWikiFile(fileIdx);
	}

	/**
	 * 주소의 파일을 찾는다. 위키 첨부면 wikiIdx가 들어 있고(호출하는 쪽이 조회 권한 검사),
	 * 임시 파일이면 올린 사람에게만 돌려준다. 없거나 남의 임시 파일이면 null(404).
	 */
	public StoredFile find(MemberSessionVo user, String saveName) {
		if (!isValidSaveName(saveName)) {
			return null;
		}
		Map<String, Object> attached = markdownWikiDQM.getWikiFileBySaveName(saveName);
		if (attached != null) {
			return new StoredFile(((Number) attached.get("wikiIdx")).intValue(), (String) attached.get("name"),
					resolve(TasWikiPaths.realRoot(), (String) attached.get("savePath"), saveName));
		}
		Map<String, Object> temp = markdownWikiDQM.getTempFile(saveName);
		if (temp != null && temp.get("userIdx") != null
				&& ((Number) temp.get("userIdx")).intValue() == user.getWeUserIdx().intValue()) {
			return new StoredFile(null, (String) temp.get("name"),
					resolve(TasWikiPaths.tempRoot(), (String) temp.get("savePath"), saveName));
		}
		return null;
	}

	static boolean isReadableImage(MultipartFile file) {
		try (java.io.InputStream in = file.getInputStream()) {
			return javax.imageio.ImageIO.read(in) != null;
		} catch (IOException | RuntimeException e) {
			return false;
		}
	}

	public static String urlOf(String saveName) {
		return "/api/files/" + saveName;
	}

	static Map<String, Object> view(String name, String saveName, long size) {
		Map<String, Object> data = new HashMap<String, Object>();
		data.put("name", name);
		data.put("saveName", saveName);
		data.put("size", size);
		data.put("image", imageContentType(saveName) != null);
		data.put("url", urlOf(saveName));
		return data;
	}

	private static String cutType(String ext) {
		return ext.length() > 10 ? ext.substring(0, 10) : ext;
	}

	/** 데이터 폴더 밖을 가리키면 null */
	static File resolve(String root, String savePath, String saveName) {
		Path base = Paths.get(root).toAbsolutePath().normalize();
		Path file = base.resolve((savePath == null ? "" : savePath.replaceFirst("^/+", "")) + saveName).normalize();
		return file.startsWith(base) ? file.toFile() : null;
	}

	private static void copyToReal(String savePath, String saveName) throws IOException {
		File from = resolve(TasWikiPaths.tempRoot(), savePath, saveName);
		File to = resolve(TasWikiPaths.realRoot(), savePath, saveName);
		if (from == null || to == null || !from.isFile()) {
			throw ApiException.badRequest("임시 첨부 파일이 없습니다: " + saveName);
		}
		Files.createDirectories(to.getParentFile().toPath());
		// 옮기지 않고 복사한다: 저장이 롤백되면 임시 행이 되살아나므로 임시 파일도 남아 있어야 한다(옛 저장과 같음)
		Files.copy(from.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
		logger.debug("첨부 복사: {}", saveName);
	}

	/** 내려줄 파일. wikiIdx가 null이면 저장 전 임시 파일 */
	public static final class StoredFile {
		private final Integer wikiIdx;
		private final String name;
		private final File file;

		StoredFile(Integer wikiIdx, String name, File file) {
			this.wikiIdx = wikiIdx;
			this.name = name;
			this.file = file;
		}

		public Integer getWikiIdx() {
			return wikiIdx;
		}

		public String getName() {
			return name;
		}

		public File getFile() {
			return file;
		}
	}
}
