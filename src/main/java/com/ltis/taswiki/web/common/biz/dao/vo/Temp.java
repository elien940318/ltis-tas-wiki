/**
 * @FileName  : Temp.java
 * @Project   : NightHawk
 * @Date      : 2011. 12. 25.
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.common.biz.dao.vo;

import com.ltis.taswiki.framework.orm.sql.annotation.Column;
import com.ltis.taswiki.framework.orm.sql.annotation.Table;
import com.ltis.taswiki.web.common.biz.dao.vo.BaseObjectBean;

import com.google.gson.annotations.Expose;

/**
 * [지울 후보] 옛 시험용 엔티티(TEMP). 쓰는 곳이 없다.
 *
 * @author yion
 *
 */
@Table("TEMP")
public class Temp extends BaseObjectBean{

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public static long getSerialversionuid() {
		return serialVersionUID;
	}

	private static final long serialVersionUID = 1341805372689534733L;

	@Column(primaryKey=true, autoIncrement=true)
	@Expose
	private Integer id;

	@Column(name="name")
	private String name;

}
