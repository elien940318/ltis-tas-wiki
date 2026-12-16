/**
 * @FileName  : WeUserInfo.java
 * @Project   : NightHawk
 * @Date      : 2011. 12. 9. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.common.biz.dao.vo;

import java.util.Date;

import com.ltis.taswiki.framework.orm.sql.annotation.Column;
import com.ltis.taswiki.framework.orm.sql.annotation.Table;
import com.ltis.taswiki.web.common.biz.dao.vo.BaseObjectBean;


/**
 * [지울 후보] 엔티티: WE_USER_INFO. 쓰는 곳이 없다.
 *
 * @author yion
 *
 */
@Table("WE_USER_INFO")
public class WeUserInfo extends BaseObjectBean {
	private static final long serialVersionUID = 426766516886165166L;

	@Column(primaryKey=true, autoIncrement=true)
	private Integer user_idx;
	
	@Column(name="user_id") 
	private String user_id;
	
	@Column
	private String user_name;
	
	@Column
	private Date join_date;
	

	public Integer getUser_idx() {
		return user_idx;
	}

	public void setUser_idx(Integer user_idx) {
		this.user_idx = user_idx;
	}

	public String getUser_id() {
		return user_id;
	}

	public void setUser_id(String user_id) {
		this.user_id = user_id;
	}

	public String getUser_name() {
		return user_name;
	}

	public void setUser_name(String user_name) {
		this.user_name = user_name;
	}

	public Date getJoin_date() {
		return join_date;
	}

	public void setJoin_date(Date join_date) {
		this.join_date = join_date;
	}

	public static long getSerialversionuid() {
		return serialVersionUID;
	}

	
}
