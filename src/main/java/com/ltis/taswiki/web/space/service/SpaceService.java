/**
 * @FileName  : SpaceService.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 4.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.space.service;

import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import com.ltis.taswiki.framework.exception.ResourceNotFoundException;
import com.ltis.taswiki.web.domain.AuthorityType;
import com.ltis.taswiki.web.space.dao.SpaceDao;
import com.ltis.taswiki.web.vo.SpaceInfoVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 아직 JSP인 화면이 쓰는 공간 조회. 공간 화면은 React로 옮겼다(35 보기 SpaceViewService, 36 관리 SpaceSettingsService).
 * 남은 것: 대시보드의 최근 공간(9-3), 게시판 JSP의 공간 정보(37).
 *
 * @author bluepoet
 */
@Service("spaceService")
@Transactional(propagation = Propagation.REQUIRED, readOnly = true)
public class SpaceService {

	@Resource(name = "spaceDao")
	SpaceDao spaceDao;

	public List<Map<String, String>> getRecentSpaceList(Integer weUserIdx, Integer startRow, Integer endRow) throws Throwable {
		return spaceDao.getRecentSpaceList(weUserIdx, startRow, endRow);
	}

	public SpaceInfoVo getSpaceInfo(int spaceIdx) throws Throwable {
		SpaceInfoVo spaceInfoVo = spaceDao.getSpaceInfo(spaceIdx);

		// 해당하는 공간이 없다면
		if (spaceInfoVo == null) {
			throw new ResourceNotFoundException(SpaceInfoVo.class, spaceIdx);
		}

		// 공간조회 그룹 조회
		spaceInfoVo.setViewParticipant(getAuthorityParticipant("view", spaceInfoVo.getViewPrivacy(),
				spaceInfoVo.getSpaceIdx()));

		// 공간 생성.조회 그룹조회
		spaceInfoVo.setEditParticipant(getAuthorityParticipant("edit", spaceInfoVo.getEditPrivacy(),
				spaceInfoVo.getSpaceIdx()));

		return spaceInfoVo;
	}

	private List<Map<String, Object>> getAuthorityParticipant(String tranType, AuthorityType type, Integer spaceIdx) {
		if (type.equals(AuthorityType.GROUP)) {
			return spaceDao.getGroupParticipant(tranType, spaceIdx);
		}

		return spaceDao.getUserParticipant(tranType, spaceIdx);
	}
}
