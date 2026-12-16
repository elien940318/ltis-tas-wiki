package com.ltis.taswiki.web.space.settings.biz.dao.vo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;

import com.ltis.taswiki.api.ApiException;

/**
 * 공간 만들기·수정 요청 본문 (36-space-manage-screens). JSON을 그대로 받는다.
 * {@link #normalize()}가 값을 검사·정리한다(DB와 상관없는 부분이라 단위 테스트, SpaceFormTest).
 */
public class SpaceForm {

	public static final int NAME_MAX = 100;
	public static final int DESC_MAX = 800;
	public static final int TARGET_MAX = 500;
	static final List<String> PRIVACIES = Arrays.asList("ALLGROUP", "GROUP", "USER");

	private String name;
	private String description;
	private Boolean exposed;
	private String viewPrivacy;
	private String editPrivacy;
	private List<Integer> viewGroups;
	private List<Integer> viewUsers;
	private List<Integer> editGroups;
	private List<Integer> editUsers;

	/**
	 * 앞뒤 공백을 빼고 길이·공개 범위를 검사한다(아니면 400). 공개 범위에 맞지 않는 목록은 비운다:
	 * 전체 공개는 그룹·회원 모두, 구성원 공개는 그룹. 그룹 공개는 그룹과 회원(가입·초대로 들어온 회원, 36 사용자 결정)을 둘 다 둔다.
	 * 번호는 중복을 빼고 순서를 지킨다.
	 */
	public SpaceForm normalize() {
		name = name == null ? "" : name.trim();
		if (name.isEmpty()) {
			throw ApiException.badRequest("공간 이름을 입력하세요.");
		}
		if (name.length() > NAME_MAX) {
			throw ApiException.badRequest("공간 이름은 " + NAME_MAX + "자까지 쓸 수 있습니다.");
		}
		description = description == null ? "" : description.trim();
		if (description.length() > DESC_MAX) {
			throw ApiException.badRequest("공간 설명은 " + DESC_MAX + "자까지 쓸 수 있습니다.");
		}
		if (!PRIVACIES.contains(viewPrivacy) || !PRIVACIES.contains(editPrivacy)) {
			throw ApiException.badRequest("공개 범위는 ALLGROUP, GROUP, USER 중 하나입니다.");
		}
		viewGroups = "GROUP".equals(viewPrivacy) ? clean(viewGroups) : new ArrayList<Integer>();
		viewUsers = "ALLGROUP".equals(viewPrivacy) ? new ArrayList<Integer>() : clean(viewUsers);
		editGroups = "GROUP".equals(editPrivacy) ? clean(editGroups) : new ArrayList<Integer>();
		editUsers = "ALLGROUP".equals(editPrivacy) ? new ArrayList<Integer>() : clean(editUsers);
		return this;
	}

	public static List<Integer> clean(List<Integer> ids) {
		if (ids == null) {
			return new ArrayList<Integer>();
		}
		LinkedHashSet<Integer> set = new LinkedHashSet<Integer>();
		for (Integer id : ids) {
			if (id == null || id <= 0) {
				throw ApiException.badRequest("그룹·회원 번호가 올바르지 않습니다.");
			}
			set.add(id);
		}
		if (set.size() > TARGET_MAX) {
			throw ApiException.badRequest("그룹·회원은 " + TARGET_MAX + "개까지 고를 수 있습니다.");
		}
		return new ArrayList<Integer>(set);
	}

	/** 저장 값: Y | N */
	public String exposedFlag() {
		return Boolean.FALSE.equals(exposed) ? "N" : "Y";
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public Boolean getExposed() {
		return exposed;
	}

	public void setExposed(Boolean exposed) {
		this.exposed = exposed;
	}

	public String getViewPrivacy() {
		return viewPrivacy;
	}

	public void setViewPrivacy(String viewPrivacy) {
		this.viewPrivacy = viewPrivacy;
	}

	public String getEditPrivacy() {
		return editPrivacy;
	}

	public void setEditPrivacy(String editPrivacy) {
		this.editPrivacy = editPrivacy;
	}

	public List<Integer> getViewGroups() {
		return viewGroups;
	}

	public void setViewGroups(List<Integer> viewGroups) {
		this.viewGroups = viewGroups;
	}

	public List<Integer> getViewUsers() {
		return viewUsers;
	}

	public void setViewUsers(List<Integer> viewUsers) {
		this.viewUsers = viewUsers;
	}

	public List<Integer> getEditGroups() {
		return editGroups;
	}

	public void setEditGroups(List<Integer> editGroups) {
		this.editGroups = editGroups;
	}

	public List<Integer> getEditUsers() {
		return editUsers;
	}

	public void setEditUsers(List<Integer> editUsers) {
		this.editUsers = editUsers;
	}
}
