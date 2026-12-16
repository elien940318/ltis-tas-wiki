package com.ltis.taswiki.web.space.settings.biz;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.stereotype.Component;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.api.UploadedImage;
import com.ltis.taswiki.web.common.biz.dao.WeSpaceDEM;
import com.ltis.taswiki.web.common.biz.dao.WeSpaceGroupDEM;
import com.ltis.taswiki.web.common.biz.dao.WeSpaceImageDEM;
import com.ltis.taswiki.web.common.biz.dao.WeSpaceJoinDEM;
import com.ltis.taswiki.web.common.biz.dao.WeSpaceUserDEM;
import com.ltis.taswiki.web.space.view.biz.dao.SpaceViewDQM;
import com.ltis.taswiki.web.space.view.biz.SpaceViewBIZ;
import com.ltis.taswiki.web.system.TasWikiPaths;
import com.ltis.taswiki.web.space.settings.biz.dao.SpaceSettingsDQM;
import com.ltis.taswiki.web.space.settings.biz.dao.vo.SpaceForm;
import com.ltis.taswiki.web.space.settings.svc.SpaceSettingsSVC;
import com.ltis.taswiki.web.space.settings.svc.impl.SpaceSettingsSVCImpl;

/**
 * 공간 만들기·설정·로고·가입 관리 (36-space-manage-screens, R-019 9-2).
 * 권한 검사(만들기 등급 3, 나머지 requireManage)는 컨트롤러가 먼저 한다(R-043).
 * R-091 90에서 옛 {@code SpaceSettingsService}의 이름을 바꿨다. 트랜잭션은 {@code SpaceSettingsSVCImpl}(컨트롤러 → SpaceSettingsSVC → SpaceSettingsSVCImpl → 이 클래스).
 */
@Component
public class SpaceSettingsBIZ {

	public static final int USER_SEARCH_LIMIT = 50;
	public static final int USER_QUERY_MAX = 50;
	public static final long LOGO_MAX_BYTES = UploadedImage.MAX_BYTES;

	@Autowired
	private SpaceSettingsDQM spaceSettingsDQM;

	@Autowired
	private SpaceViewDQM spaceViewDQM;

	@Autowired
	private WeSpaceDEM weSpaceDEM;

	@Autowired
	private WeSpaceGroupDEM weSpaceGroupDEM;

	@Autowired
	private WeSpaceUserDEM weSpaceUserDEM;

	@Autowired
	private WeSpaceImageDEM weSpaceImageDEM;

	@Autowired
	private WeSpaceJoinDEM weSpaceJoinDEM;

	/** 새 공간. 만든 사람이 관리자. 이미지 행(기본 그림)을 같이 넣는다(공간 정보 쿼리들이 이미지 행을 기대한다) */
	public int create(int userIdx, SpaceForm form) {
		form.normalize();
		checkName(form.getName(), 0);
		checkTargets(form);
		Map<String, Object> p = spaceParams(form, userIdx);
		weSpaceDEM.insertSpace(p);
		int spaceIdx = ((Number) p.get("spaceIdx")).intValue();
		saveRows(spaceIdx, form);
		saveImage(spaceIdx, null, null, null, null);
		return spaceIdx;
	}

	public void update(int userIdx, int spaceIdx, SpaceForm form) {
		requireSpace(spaceIdx);
		form.normalize();
		checkName(form.getName(), spaceIdx);
		checkTargets(form);
		Map<String, Object> p = spaceParams(form, userIdx);
		p.put("spaceIdx", spaceIdx);
		weSpaceDEM.updateSpace(p);
		saveRows(spaceIdx, form);
	}

	public Map<String, Object> settings(int spaceIdx) {
		Map<String, Object> s = requireSpace(spaceIdx);
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("spaceIdx", s.get("spaceIdx"));
		data.put("name", s.get("name"));
		data.put("description", s.get("description"));
		data.put("exposed", "Y".equals(String.valueOf(s.get("exposed"))));
		data.put("viewPrivacy", s.get("viewPrivacy"));
		data.put("editPrivacy", s.get("editPrivacy"));
		data.put("adminIdx", s.get("adminIdx"));
		data.put("adminNick", s.get("adminNick"));
		data.put("viewGroups", spaceSettingsDQM.selectedGroups(spaceIdx, "view"));
		data.put("viewUsers", spaceSettingsDQM.selectedUsers(spaceIdx, "view"));
		data.put("editGroups", spaceSettingsDQM.selectedGroups(spaceIdx, "edit"));
		data.put("editUsers", spaceSettingsDQM.selectedUsers(spaceIdx, "edit"));
		Map<String, Object> img = spaceSettingsDQM.imageRow(spaceIdx);
		data.put("logoUrl", img == null ? null : logoUrl((String) img.get("path"), (String) img.get("name")));
		return data;
	}

	public List<Map<String, Object>> groups() {
		return spaceSettingsDQM.groups();
	}

	/** 닉네임·이름 검색. 앞뒤 공백을 빼고 1~50자(아니면 400) */
	public List<Map<String, Object>> users(String q) {
		String v = q == null ? "" : q.trim();
		if (v.isEmpty() || v.length() > USER_QUERY_MAX) {
			throw ApiException.badRequest("검색어는 1~" + USER_QUERY_MAX + "자입니다.");
		}
		return spaceSettingsDQM.users(likePattern(v), USER_SEARCH_LIMIT);
	}

	/** 로고 저장 → 주소 */
	public String saveLogo(int spaceIdx, String fileName, byte[] bytes) throws IOException {
		requireSpace(spaceIdx);
		Logo logo = Logo.check(fileName, bytes);
		String dir = "/space/" + spaceIdx;
		String name = UUID.randomUUID().toString().replace("-", "") + "." + logo.ext;
		Path target = Paths.get(TasWikiPaths.realRoot(), "space", String.valueOf(spaceIdx), name);
		Files.createDirectories(target.getParent());
		Files.write(target, bytes);
		saveImage(spaceIdx, dir, name, logo.width, logo.height);
		return logoUrl(dir, name);
	}

	/** 기본 그림으로 되돌린다(파일은 남는다) */
	public void deleteLogo(int spaceIdx) {
		requireSpace(spaceIdx);
		saveImage(spaceIdx, null, null, null, null);
	}

	public Map<String, Object> joins(int spaceIdx) {
		requireSpace(spaceIdx);
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("requests", spaceSettingsDQM.pendingRequests(spaceIdx));
		data.put("invites", spaceSettingsDQM.invites(spaceIdx));
		return data;
	}

	/** 가입 신청 승인·거절. 다른 공간·초대·없는 번호는 404, 대기 중이 아니면 409. 승인하면 회원 조회 권한 행 */
	public void decideJoin(int spaceIdx, int joinIdx, String action) {
		boolean approve = "approve".equals(action);
		if (!approve && !"reject".equals(action)) {
			throw ApiException.badRequest("action은 approve 또는 reject입니다.");
		}
		Map<String, Object> join = spaceSettingsDQM.join(joinIdx);
		if (join == null || ((Number) join.get("spaceIdx")).intValue() != spaceIdx || !"REQUEST".equals(join.get("joinType"))) {
			throw ApiException.notFound("가입 신청이 없습니다.");
		}
		String status = String.valueOf(join.get("joinStatus"));
		if (!"REQUEST".equals(status) && !"REAPPLICATION".equals(status)) {
			throw ApiException.conflict("이미 처리한 가입 신청입니다.");
		}
		weSpaceJoinDEM.setJoinStatus(joinIdx, approve ? "APPROVE" : "REJECT");
		if (approve) {
			weSpaceUserDEM.grantViewIfAbsent(spaceIdx, ((Number) join.get("userIdx")).intValue());
		}
	}

	/**
	 * 초대. 이미 구성원(관리자·권한 행)이거나 신청·초대 기록이 있는 회원, 승인되지 않은 회원은 건너뛴다.
	 * 전체 공개 공간은 409(초대가 필요 없다)
	 */
	public Map<String, Object> invite(int inviterIdx, int spaceIdx, List<Integer> userIdxs) {
		Map<String, Object> s = requireSpace(spaceIdx);
		if ("ALLGROUP".equals(s.get("viewPrivacy")) || "ALLGROUP".equals(s.get("editPrivacy"))) {
			throw ApiException.conflict("전체 공개 공간이라 초대가 필요 없습니다.");
		}
		List<Integer> ids = SpaceForm.clean(userIdxs);
		if (ids.isEmpty()) {
			throw ApiException.badRequest("초대할 회원을 고르세요.");
		}
		List<Integer> valid = existingUsers(ids);
		List<Integer> invited = new ArrayList<Integer>();
		List<Integer> skipped = new ArrayList<Integer>();
		for (Integer userIdx : ids) {
			Map<String, Object> state = spaceViewDQM.joinState(userIdx, spaceIdx);
			if (valid.contains(userIdx) && state != null
					&& SpaceViewBIZ.joinStateOf(userIdx, state) == SpaceViewBIZ.JoinState.NONE) {
				weSpaceJoinDEM.insertInvite(spaceIdx, userIdx, inviterIdx);
				invited.add(userIdx);
			} else {
				skipped.add(userIdx);
			}
		}
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("invited", invited);
		data.put("skipped", skipped);
		return data;
	}

	/** 초대 수락(9-3 내 정보, UserActionBIZ)에서 부른다: 회원 조회 권한 행(버그 수정, 36) */
	public void grantViewIfAbsent(int spaceIdx, int userIdx) {
		weSpaceUserDEM.grantViewIfAbsent(spaceIdx, userIdx);
	}

	private Map<String, Object> requireSpace(int spaceIdx) {
		Map<String, Object> s = spaceSettingsDQM.space(spaceIdx);
		if (s == null) {
			throw ApiException.notFound("공간이 없습니다.");
		}
		return s;
	}

	private void checkName(String name, int excludeIdx) {
		if (spaceSettingsDQM.nameTaken(name, excludeIdx) > 0) {
			throw ApiException.conflict("같은 이름의 공간이 있습니다.");
		}
	}

	/** 없는(또는 사용하지 않는) 그룹·회원 번호가 있으면 400 */
	private void checkTargets(SpaceForm form) {
		checkAll(existingGroups(merge(form.getViewGroups(), form.getEditGroups())), merge(form.getViewGroups(), form.getEditGroups()), "그룹");
		checkAll(existingUsers(merge(form.getViewUsers(), form.getEditUsers())), merge(form.getViewUsers(), form.getEditUsers()), "회원");
	}

	private static void checkAll(List<Integer> found, List<Integer> wanted, String label) {
		for (Integer id : wanted) {
			if (!found.contains(id)) {
				throw ApiException.badRequest("없는 " + label + "입니다: " + id);
			}
		}
	}

	private static List<Integer> merge(List<Integer> a, List<Integer> b) {
		List<Integer> all = new ArrayList<Integer>(a);
		for (Integer x : b) {
			if (!all.contains(x)) {
				all.add(x);
			}
		}
		return all;
	}

	private void saveRows(int spaceIdx, SpaceForm form) {
		replaceRows(spaceIdx, "view", form.getViewGroups(), form.getViewUsers());
		replaceRows(spaceIdx, "edit", form.getEditGroups(), form.getEditUsers());
	}

	// ---- 89: 옛 SpaceSettingsDao에서 옮긴 묶음 ----

	/** kind(view | edit)의 그룹·회원 권한 행을 지우고 다시 넣는다 */
	private void replaceRows(int spaceIdx, String kind, List<Integer> groups, List<Integer> users) {
		weSpaceGroupDEM.deleteGroupRows(spaceIdx, kind);
		weSpaceUserDEM.deleteUserRows(spaceIdx, kind);
		for (Integer g : groups) {
			weSpaceGroupDEM.insertGroupRow(spaceIdx, kind, g);
		}
		for (Integer u : users) {
			weSpaceUserDEM.insertUserRow(spaceIdx, kind, u);
		}
	}

	/** 로고 행이 없으면 넣고 있으면 고친다. path·name이 null이면 기본 그림 */
	private void saveImage(int spaceIdx, String path, String name, Integer width, Integer height) {
		Map<String, Object> row = spaceSettingsDQM.imageRow(spaceIdx);
		if (row == null) {
			weSpaceImageDEM.insertImage(spaceIdx, path, name, width, height);
		} else {
			weSpaceImageDEM.updateImage(((Number) row.get("imageIdx")).intValue(), path, name, width, height);
		}
	}

	private List<Integer> existingGroups(List<Integer> ids) {
		return ids.isEmpty() ? Collections.<Integer>emptyList() : spaceSettingsDQM.existingGroups(ids);
	}

	private List<Integer> existingUsers(List<Integer> ids) {
		return ids.isEmpty() ? Collections.<Integer>emptyList() : spaceSettingsDQM.existingUsers(ids);
	}

	private static Map<String, Object> spaceParams(SpaceForm form, int userIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("name", form.getName());
		p.put("description", form.getDescription());
		p.put("viewPrivacy", form.getViewPrivacy());
		p.put("editPrivacy", form.getEditPrivacy());
		p.put("exposed", form.exposedFlag());
		p.put("userIdx", userIdx);
		return p;
	}

	static String logoUrl(String path, String name) {
		if (path == null || name == null || name.trim().isEmpty()) {
			return null;
		}
		return "/resource/real" + path + "/" + name;
	}

	static String likePattern(String q) {
		return "%" + q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
	}

	/** 로고 검사(규칙은 UploadedImage: png·jpg·jpeg·gif, 2MB, 실제 그림). 아니면 400 */
	static final class Logo {
		final String ext;
		final int width;
		final int height;

		private Logo(String ext, int width, int height) {
			this.ext = ext;
			this.width = width;
			this.height = height;
		}

		static Logo check(String fileName, byte[] bytes) {
			UploadedImage image = UploadedImage.check("로고", fileName, bytes); // 40: 공용 검사로 빼냄
			return new Logo(image.ext, image.width, image.height);
		}
	}
}
