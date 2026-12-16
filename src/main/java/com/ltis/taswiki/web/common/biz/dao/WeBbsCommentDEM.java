package com.ltis.taswiki.web.common.biz.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * WE_BBS_COMMENT 테이블 매퍼(DEM): 게시글 댓글 등록·수정·삭제 표시.
 * SQL은 {@code WeBbsCommentDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeBbsCommentDEM {

	int insertComment(@Param("postIdx") int postIdx, @Param("text") String text, @Param("userIdx") int userIdx, @Param("userName") String userName, @Param("ip") String ip);

	int updateComment(@Param("postIdx") int postIdx, @Param("commentIdx") int commentIdx, @Param("text") String text);

	int deleteComment(@Param("postIdx") int postIdx, @Param("commentIdx") int commentIdx);
}
