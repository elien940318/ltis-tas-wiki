<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ include file="/WEB-INF/views/common/include/tags.jspf" %>
<%-- R-034 (2026-11-24): 비밀번호 변경. 관리자가 초기화한 회원은 바꾸기 전까지 이 화면만 쓸 수 있다(PasswordChangeRequiredInterceptor) --%>
<body>

<section class="contents " role="main">
	<div class="wrap-cont">
		<h2 class="tit-cont">비밀번호 변경</h2>
		<div class="body-cont my">
			<div class="sub edit-profile">
				<c:if test="${passwordChangeRequired}">
					<p class="txt" id="resetNotice">관리자가 비밀번호를 초기화했습니다. 새 비밀번호로 바꾼 뒤 이용할 수 있습니다.</p>
				</c:if>
				<div class="change-pw">
					<div class="wrap-row">
						<div class="row">
							<strong class="lab"> 현재 비밀번호</strong>
							<input type="password" id="currentPassword" name="currentPassword" title="현재 비밀번호" value=""/>
							<span class="txt">지금 로그인한 비밀번호(초기화했다면 관리자에게 받은 임시 비밀번호)를 입력하세요</span>
						</div>
						<div class="row">
							<strong class="lab"> 새 비밀번호</strong>
							<input type="password" id="newPassword" name="newPassword" title="새 비밀번호" value=""/>
							<span class="txt">6자 이상, 현재 비밀번호와 다르게 입력하세요</span>
						</div>
						<div class="row">
							<strong class="lab"> 비밀번호 확인</strong>
							<input type="password" id="newPasswordCheck" name="newPasswordCheck" title="비밀번호 확인" value=""/>
							<span class="txt">새 비밀번호를 다시 한번 입력하세요</span>
						</div>
					</div>
				</div>
			</div>
		</div>
		<div class="foot-cont">
			<button type="button" class="btn" id="changePasswordBtn" title="변경">변경</button>
		</div>
	</div>
</section>

<js:scripts>
<script type="text/javascript">
//<![CDATA[
$(document).ready(function() {
	$("#changePasswordBtn").bind("click", function() {
		var current = $("#currentPassword").val();
		var pwd = $("#newPassword").val();
		if (current == '') {
			GliderWiki.alert("알림", '현재 비밀번호를 입력하세요.');
			return;
		}
		if (pwd.length < 6) {
			GliderWiki.alert("알림", '새 비밀번호는 6글자 이상으로 입력하세요.');
			return;
		}
		if (pwd != $("#newPasswordCheck").val()) {
			GliderWiki.alert("알림", '새 비밀번호가 일치하지 않습니다. 다시 확인하세요.');
			return;
		}
		// CSRF 토큰은 wiki.js가 헤더로 붙인다(R-026)
		$.ajax({
			type: "POST",
			url: "/user/password",
			data: {currentPassword: current, newPassword: pwd},
			dataType: "json",
			success: function(obj) {
				var param = obj.param || obj;
				if (param.result == 'SUCCESS') {
					GliderWiki.alert("알림", '비밀번호를 바꿨습니다.');
					$("#okBtn").on("click", function() {
						location.href = '/dashboard';
					});
				} else {
					GliderWiki.alert("알림", GliderWiki.Utils.escapeHtml(param.msg || '비밀번호를 바꾸지 못했습니다.'));
				}
			},
			error: function() {
				GliderWiki.alert("에러", '통신 에러가 발생했습니다. 다시 시도하세요.');
			}
		});
	});
});
//]]>
</script>
</js:scripts>
</body>
