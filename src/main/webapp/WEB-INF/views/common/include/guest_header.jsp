<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<header class="header" role="banner">
	<div class="main">
		<div class="wrap-cont">
			<h1>
				<a href="/">TAS Wiki</a>
			</h1>
			<ul class="navi">
				<c:if test="${not loginUser.guest}"><%-- R-041: 메인은 로그인한 사용자만 --%>
				<li>
					<a href="/dashboard">둘러보기</a>
				</li>
				</c:if>
			</ul>
		</div>
	</div>
	<div class="sub"></div>
</header>