<%@tag language="java" pageEncoding="UTF-8"
%><%@tag body-content="empty"
%><%@taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" 
%><%@taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions"
%><%@taglib prefix="gf" uri="http://www.gliderwiki.org/gftags"
%><%@attribute name="taglist" required="true" rtexprvalue="true" type="java.lang.Object" description="태그리스트객체" 
%>
<c:choose>
<c:when test="${empty taglist}">
등록된 태그 목록이 없습니다. 
</c:when>
<c:otherwise>
	<c:forEach items="${taglist}" var="tagVoList" varStatus="stat">
       <%-- 34: 키워드 화면(React)으로 바로. 태그는 쿼리 값으로 URL 인코딩한다(/·?·#·공백이 든 태그) --%>
       <c:url var="tagHref" value="/app/tags"><c:param name="tag" value="${tagVoList.weTag}" /></c:url>
       <a href="${fn:escapeXml(tagHref)}" class="tag"><strong>${fn:escapeXml(tagVoList.weTag)} (${tagVoList.tagCnt})</strong></a>,
       </c:forEach>	
   </c:otherwise>
</c:choose>	 