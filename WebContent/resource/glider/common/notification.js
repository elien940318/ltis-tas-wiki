(function ($) {
	"use strict";

	GliderWiki.namespace("Notification");

	/**
	 * 알림 배지(안 읽은 알림 개수)를 갱신한다.
	 * 실시간 알림(Redis + socket.io)은 제거됨 - docs/refactoring/01-remove-redis.md 참고
	 */
	GliderWiki.Notification.Perception = Class.extend({
		init: function() {
		},
		process: function() {
			var me = this;
			me.showNewNotiCount();
		},
		showNewNotiCount: function() {
			$.ajax({
				type: "get",
				url : "/noti/newNotiCount",
				dataType : "html",
				async:true,
				disableGlobalErrorProcessor:true,
				error: function() {	},
				success: function(data){
					var newNotiCount = data;
					$("#notificationCount").text(newNotiCount);
				}
			});
		}
	});
})(jQuery);
