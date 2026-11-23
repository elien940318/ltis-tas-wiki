package com.ltis.taswiki.api.admin;

import com.ltis.taswiki.api.ApiException;

/**
 * 관리자 API 공통 도우미.
 */
final class AdminApiSupport {

	private AdminApiSupport() {
	}

	/**
	 * 쉼표로 구분한 번호 목록을 검사해 정리한 문자열("1,2,3")로 돌려준다. 숫자가 아니거나 비어 있으면 400.
	 * (기존 서비스가 쉼표 문자열을 받아서 그 형식을 유지한다)
	 */
	static String idList(String csv) {
		if (csv == null || csv.trim().length() == 0) {
			throw ApiException.badRequest("대상을 선택하세요.");
		}
		StringBuilder sb = new StringBuilder();
		for (String part : csv.split(",")) {
			String id = part.trim();
			if (id.length() == 0) {
				continue;
			}
			try {
				Integer.parseInt(id);
			} catch (NumberFormatException e) {
				throw ApiException.badRequest("번호 형식이 올바르지 않습니다.");
			}
			if (sb.length() > 0) {
				sb.append(',');
			}
			sb.append(id);
		}
		if (sb.length() == 0) {
			throw ApiException.badRequest("대상을 선택하세요.");
		}
		return sb.toString();
	}
}
