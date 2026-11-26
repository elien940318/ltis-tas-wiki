<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@include file="/WEB-INF/views/common/include/tags.jspf" %>
<!-- 메인메뉴[S] -->
<c:if test="${type eq 'M'}">
<ul class="navi">
	<c:forEach items="${mainList }" var="mainList" varStatus="idx">
	<li>
		<a href="${fn:escapeXml(mainList.we_menu_url)}" class="mainMenu" name="head_menu" id="head_${mainList.we_menu_idx}" title="${mainList.we_menu_group}" data-menu-name="${fn:escapeXml(mainList.we_menu_name)}">${fn:escapeXml(mainList.we_menu_name)}</a>
		<input type="hidden" id="input_head_${mainList.we_menu_idx}" value="${mainList.we_menu_idx}">
	</li>
	<c:choose>
		<c:when test="${idx.last}"></c:when>
		<c:otherwise><li class="bar"> | </li></c:otherwise>
	</c:choose>
	</c:forEach>
</ul>
</c:if>
<!-- 메인메뉴[E] -->
<js:scripts>

<script type="text/javascript">
$(document).ready(function() {
	$(".mainMenu").on("click", function(e) {
		e.preventDefault();

		// 46: 맨 위 메뉴에 주소가 있으면(대시보드) 이동한다. 주소가 빈 묶음 메뉴는 펼침만 한다(하위 메뉴는 마우스를 올리면 그린다)
		var goUrl = $(this).attr("href");
		if(goUrl && goUrl.charAt(0) == "/" && goUrl.charAt(1) != "/") {
			location.href = goUrl;
		}
	});
});

</script>
</js:scripts>


