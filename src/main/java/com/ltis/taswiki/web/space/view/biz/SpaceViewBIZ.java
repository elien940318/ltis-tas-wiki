package com.ltis.taswiki.web.space.view.biz;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.api.PageSizes;
import com.ltis.taswiki.api.SpaceListItemVo;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.common.biz.dao.vo.JoinStatus;
import com.ltis.taswiki.web.common.biz.dao.vo.JoinType;
import com.ltis.taswiki.web.common.biz.dao.vo.WeSpaceJoin;
import com.ltis.taswiki.web.space.view.biz.dao.SpaceViewDQM;
import com.ltis.taswiki.web.space.view.biz.dao.vo.WikiTree;
import com.ltis.taswiki.web.space.view.svc.SpaceViewSVC;
import com.ltis.taswiki.web.space.view.svc.impl.SpaceViewSVCImpl;

/**
 * 공간 보기 (35-space-view-screens, R-019 9-2). 공간 하나를 다루는 메서드는 컨트롤러가 먼저 권한을 검사한다(R-043).
 * 가입 신청만 조회 권한 없이 부른다(볼 수 없는 공간에 신청하는 것이 쓰임새).
 * R-091 90에서 옛 {@code SpaceViewService}의 이름을 바꿨다. 트랜잭션은 {@code SpaceViewSVCImpl}(컨트롤러 → SpaceViewSVC → SpaceViewSVCImpl → 이 클래스).
 */
@Component
public class SpaceViewBIZ {

	public static final List<String> SCOPES = Arrays.asList("all", "joined", "owned");

	/** 가입 상태(화면 표시용) */
	public enum JoinState {
		/** 관리자이거나 권한 행이 있다 */
		MEMBER,
		/** 가입 신청 대기 */
		REQUESTED,
		/** 초대받고 아직 수락하지 않음(내 정보의 공간가입/초대목록에서 수락, 9-3) */
		INVITED,
		/** 신청·초대 기록이 끝남(거절·취소·승인 뒤 권한이 빠짐). 옛 규칙대로 다시 신청할 수 없다 */
		ENDED,
		NONE
	}

	@Autowired
	private SpaceViewDQM spaceViewDQM;

	@Resource(name = "entityService")
	private EntityService entityService;

	public List<SpaceListItemVo> spaces(int viewerIdx, String scope) {
		return spaceViewDQM.spaces(viewerIdx, checkScope(scope));
	}

	/** 공간 정보(권한 판정 값 canEdit·canManage는 컨트롤러가 넣는다). 사용 중인 공간이 아니면 404 */
	public Map<String, Object> space(int viewerIdx, int spaceIdx) {
		Map<String, Object> row = spaceViewDQM.space(viewerIdx, spaceIdx);
		if (row == null) {
			throw ApiException.notFound("공간이 없습니다.");
		}
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("spaceIdx", row.get("spaceIdx"));
		data.put("name", row.get("name"));
		data.put("description", row.get("description"));
		data.put("exposed", "Y".equals(String.valueOf(row.get("exposed"))));
		data.put("viewPrivacy", row.get("viewPrivacy"));
		data.put("editPrivacy", row.get("editPrivacy"));
		data.put("adminIdx", row.get("adminIdx"));
		data.put("adminNick", row.get("adminNick"));
		data.put("logoUrl", logoUrl((String) row.get("imgPath"), (String) row.get("imgName")));
		data.put("viewMembers", spaceViewDQM.members(spaceIdx, "view"));
		data.put("editMembers", spaceViewDQM.members(spaceIdx, "edit"));
		data.put("favorited", truthy(row.get("favorited")));
		return data;
	}

	/** 가입 상태와 신청할 수 있는지. 사용 중인 공간이 아니면 404 */
	public JoinInfo joinInfo(int viewerIdx, boolean siteAdmin, int spaceIdx) {
		Map<String, Object> row = spaceViewDQM.joinState(viewerIdx, spaceIdx);
		if (row == null) {
			throw ApiException.notFound("공간이 없습니다.");
		}
		return JoinInfo.of(viewerIdx, siteAdmin, row);
	}

	/** 가입 신청. 신청할 수 없으면 409 */
	public void requestJoin(int viewerIdx, boolean siteAdmin, int spaceIdx) throws Throwable {
		JoinInfo info = joinInfo(viewerIdx, siteAdmin, spaceIdx);
		if (!info.isCanRequestJoin()) {
			throw ApiException.conflict(info.reason());
		}
		entityService.insertEntity(new WeSpaceJoin(spaceIdx, JoinType.REQUEST, viewerIdx, JoinStatus.REQUEST, viewerIdx));
	}

	/** 다른 회원의 가입 상태(초대할 수 있는지 판단, 36). row: SpaceView.joinState 결과. 등급 9는 따로 보지 않는다 */
	public static JoinState joinStateOf(int userIdx, Map<String, Object> row) {
		return JoinInfo.of(userIdx, false, row).getState();
	}

	public WikiTree.Page wikiTree(int spaceIdx, int page, Integer size) {
		return WikiTree.page(WikiTree.build(spaceViewDQM.wikiTreeRows(spaceIdx)), page, PageSizes.of(size));
	}

	static String checkScope(String scope) {
		String s = scope == null || scope.isEmpty() ? "all" : scope;
		if (!SCOPES.contains(s)) {
			throw ApiException.badRequest("scope는 all, joined, owned 중 하나입니다.");
		}
		return s;
	}

	/** 업로드한 로고가 없으면 null(화면이 기본 그림을 쓴다). 저장 경로는 옛 화면과 같은 /resource/real 아래 */
	static String logoUrl(String path, String name) {
		if (name == null || name.trim().isEmpty() || path == null) {
			return null;
		}
		return "/resource/real" + path + "/" + name;
	}

	static boolean truthy(Object v) {
		if (v == null) {
			return false;
		}
		if (v instanceof Boolean) {
			return (Boolean) v;
		}
		if (v instanceof Number) {
			return ((Number) v).intValue() != 0;
		}
		return "1".equals(v.toString()) || "true".equalsIgnoreCase(v.toString());
	}

	/** 가입 상태 판단 결과 */
	public static final class JoinInfo {
		private final JoinState state;
		private final boolean openToAll;
		private final boolean canRequestJoin;

		JoinInfo(JoinState state, boolean openToAll) {
			this.state = state;
			this.openToAll = openToAll;
			this.canRequestJoin = state == JoinState.NONE && !openToAll;
		}

		/** row: SpaceView.joinState 결과 */
		static JoinInfo of(int viewerIdx, boolean siteAdmin, Map<String, Object> row) {
			boolean openToAll = "ALLGROUP".equals(row.get("viewPrivacy")) || "ALLGROUP".equals(row.get("editPrivacy"));
			Object admin = row.get("adminIdx");
			boolean spaceAdmin = admin instanceof Number && ((Number) admin).intValue() == viewerIdx;
			JoinState state;
			if (siteAdmin || spaceAdmin || truthy(row.get("granted"))) {
				state = JoinState.MEMBER;
			} else if (row.get("joinStatus") == null) {
				state = JoinState.NONE;
			} else {
				String status = String.valueOf(row.get("joinStatus"));
				boolean pending = "REQUEST".equals(status) || "REAPPLICATION".equals(status);
				if (pending) {
					state = "INVITE".equals(String.valueOf(row.get("joinType"))) ? JoinState.INVITED : JoinState.REQUESTED;
				} else {
					state = JoinState.ENDED;
				}
			}
			return new JoinInfo(state, openToAll);
		}

		public JoinState getState() {
			return state;
		}

		public boolean isCanRequestJoin() {
			return canRequestJoin;
		}

		String reason() {
			if (openToAll && state != JoinState.MEMBER) {
				return "전체 공개 공간이라 가입 신청이 필요 없습니다.";
			}
			switch (state) {
			case MEMBER:
				return "이미 이 공간의 구성원입니다.";
			case REQUESTED:
				return "이미 가입 신청한 공간입니다.";
			case INVITED:
				return "초대받은 공간입니다. 내 정보의 공간가입/초대목록에서 수락하세요.";
			case ENDED:
				return "이전 가입 신청·초대 기록이 있어 다시 신청할 수 없습니다. 공간 관리자에게 문의하세요.";
			default:
				return "가입 신청할 수 없습니다.";
			}
		}
	}
}
