/**
 * 업로드 허용 확장자 등 상수.
 *
 * <p>하는 일: 업로드 허용 확장자 목록({@code FtpConstant})과 옛 FTP 상수. 첨부·그림 업로드가 확장자를 검사할 때 쓴다.</p>
 *
 * <p>주의: 허용 확장자에 HTML·SWF가 있어 첨부는 그림 말고는 화면에 바로 보이게 내려 주지 않는다({@code application/octet-stream} + {@code attachment}
 * + {@code sandbox}, R-016).</p>
 */
package com.ltis.taswiki.framework.util.constant;
