/**
 * REST API(/api/**) 호출 도우미 (R-022: DWR 대체).
 * 규칙: sdd/01_planning/05_api/api-conventions.md
 *
 *   TasApi.get('/api/users', {nick: 'a'}, function(data) { ... });
 *   TasApi.post('/api/friends', {targetUserIdx: 2}, function(data) { ... });
 *   TasApi.put('/api/space-joins/3', {spaceIdx: 1, status: 'CANCEL'}, function(data) { ... });
 *   TasApi.del('/api/friends/2', null, function(data) { ... });
 *
 * 성공하면 응답의 data를 넘긴다. 실패하면 onError(error, xhr)를 부르고, 없으면 오류 메시지를 알림으로 띄운다.
 * POST·PUT 본문은 JSON, GET·DELETE의 값은 쿼리 문자열로 보낸다.
 */
var TasApi = (function ($) {

	function showError(message) {
		if (window.GliderWiki && GliderWiki.alert) {
			GliderWiki.alert('알림', message);
		} else {
			alert(message);
		}
	}

	function parseError(xhr) {
		var error = null;
		try {
			var body = $.parseJSON(xhr.responseText);
			if (body && body.error) {
				error = body.error;
			}
		} catch (e) {
			// JSON이 아닌 응답 (로그인 화면 등)
		}
		if (!error) {
			if (xhr.status === 401) {
				error = { code: 'UNAUTHORIZED', message: '로그인이 필요합니다.' };
			} else if (xhr.status === 403) {
				error = { code: 'FORBIDDEN', message: '권한이 없습니다.' };
			} else {
				error = { code: 'HTTP_' + xhr.status, message: '처리 중 오류가 발생했습니다. 다시 시도하세요.' };
			}
		}
		return error;
	}

	function call(method, url, data, onSuccess, onError) {
		var options = {
			type: method,
			url: url,
			dataType: 'json',
			cache: false,
			success: function (body) {
				if (onSuccess) {
					onSuccess(body ? body.data : null);
				}
			},
			error: function (xhr) {
				var error = parseError(xhr);
				if (onError) {
					onError(error, xhr);
				} else {
					showError(error.message);
				}
			}
		};

		if (method === 'POST' || method === 'PUT') {
			options.contentType = 'application/json; charset=UTF-8';
			options.data = JSON.stringify(data || {});
		} else if (data) {
			var query = $.param(data);
			if (query) {
				options.url = url + (url.indexOf('?') < 0 ? '?' : '&') + query;
			}
		}

		return $.ajax(options);
	}

	return {
		get: function (url, data, onSuccess, onError) { return call('GET', url, data, onSuccess, onError); },
		post: function (url, data, onSuccess, onError) { return call('POST', url, data, onSuccess, onError); },
		put: function (url, data, onSuccess, onError) { return call('PUT', url, data, onSuccess, onError); },
		del: function (url, data, onSuccess, onError) { return call('DELETE', url, data, onSuccess, onError); }
	};
})(jQuery);
