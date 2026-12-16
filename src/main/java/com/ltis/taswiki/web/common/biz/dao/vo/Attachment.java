/**
 * @FileName  : Attachment.java
 * @Project   : NightHawk
 * @Date      : 2012. 1. 9.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.common.biz.dao.vo;

import java.util.Date;
import java.text.SimpleDateFormat;

import com.ltis.taswiki.framework.orm.sql.annotation.Column;
import com.ltis.taswiki.framework.orm.sql.annotation.Table;
import com.ltis.taswiki.web.common.biz.dao.vo.BaseObjectBean;


/**
 * 첨부파일관련 도메인 클래스
 * @author bluepoet
 *
 */

/**
 * [지울 후보] 옛 첨부 엔티티(attachments). 쓰는 곳이 없다.
 */
@Table("attachments")
public class Attachment extends BaseObjectBean {

	private static final long serialVersionUID = 1L;

	@Column(name="id", primaryKey=true, autoIncrement=true)
	private Long id;

	@Column(name="category")
	private AttachmentCategory category;

	@Column(name="user_id")
	private String user_id;

	@Column(name="board_no")
	private Integer board_no;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public AttachmentCategory getCategory() {
		return category;
	}

	public void setCategory(AttachmentCategory category) {
		this.category = category;
	}

	public String getUser_id() {
		return user_id;
	}

	public void setUser_id(String user_id) {
		this.user_id = user_id;
	}

	public Integer getBoard_no() {
		return board_no;
	}

	public void setBoard_no(Integer board_no) {
		this.board_no = board_no;
	}

	public String getExtension() {
		return extension;
	}

	public void setExtension(String extension) {
		this.extension = extension;
	}

	public String getFile_name() {
		return file_name;
	}

	public void setFile_name(String file_name) {
		this.file_name = file_name;
	}

	public Date getCreated_date() {
		return created_date;
	}

	public void setCreated_date(Date created_date) {
		this.created_date = created_date;
	}

	public static long getSerialversionuid() {
		return serialVersionUID;
	}

	@Column(name="extension")
	private String extension;

	@Column(name="file_name")
	private String file_name;

	@Column(name="created_date")
	private Date created_date;

	public Attachment() {}

	public String getFilePath() {
		return String.format("/%s/%s/%s.%s", getCategory().name().toLowerCase(),getCreatedDateYearMonth(), getFile_name(), getExtension());
	}

	public String getCreatedDateYearMonth() {
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM");
		return sdf.format(getCreated_date());
	}
}
