/**
 * 공통 도우미: 업로드 파일 쓰기·썸네일, 날짜·문자열, 트랜잭션 정리. 옛 FTP 도우미는 지울 후보다.
 *
 * <p>하는 일: 공통 도우미: 업로드 파일을 데이터 폴더의 임시·저장 위치에 쓰고 썸네일 만들기({@code FileUploader}·{@code GetThumbImage}), 날짜·문자열, 프로그램
 * 방식 트랜잭션 정리({@code TransactionUtil.rollbackIfActive}).</p>
 *
 * <p>주의: 업로드 위치는 {@code TasWikiPaths}(데이터 폴더)를 따른다. FTP 도우미({@code FtpFileUploader}·{@code FtpReply})와 몇몇 옛 도우미는 쓰는
 * 곳이 없는 지울 후보다(코드 목록의 상태 칸).</p>
 */
package com.ltis.taswiki.framework.util;
