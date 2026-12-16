/**
 * @FileName  : RestrictIpService.java
 * @Project   : NightHawk
 * @Date      : 2012. 9. 12.
 * @작성자      : @author bluepoet

 * @변경이력    : 46-admin-system-screens(2026-11-26) 사용 중인 차단 IP만 메모리에 두고(요청마다 DB를 읽지 않음), 바뀌면 커밋 뒤 다시 읽는다. IP는 표준 문자열로 비교
 * @프로그램 설명 : 차단할 IP 목록(시큐리티 필터 IPRestrictFilter가 쓴다)
 */
package com.ltis.taswiki.web.wiki.common.service;

import java.net.InetAddress;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.google.common.net.InetAddresses;
import com.ltis.taswiki.admin.system.biz.dao.AdminSystemDQM;

/**
 * 접근 제어 IP 목록을 DB에서 읽어 두고 IPRestrictFilter가 확인하게 한다.
 *
 * 차단할 IP 목록, 시큐리티에서 사용함
 * @author bluepoet
 */
public class RestrictIpService {

	@Autowired
	private AdminSystemDQM adminSystemDQM;

	/** null이면 다음 판정 때 DB에서 다시 읽는다 */
	private volatile Set<String> cache;

	/** 이 주소가 막혔는지(주소는 서버가 아는 접속 주소) */
	public boolean isBlocked(String remoteAddr) {
		String ip = normalize(remoteAddr);
		return ip != null && blockedIps().contains(ip);
	}

	Set<String> blockedIps() {
		Set<String> c = cache;
		if (c == null) {
			Set<String> loaded = new HashSet<String>();
			for (String ip : adminSystemDQM.activeIps()) {
				String n = normalize(ip);
				if (n != null) {
					loaded.add(n);
				}
			}
			c = Collections.unmodifiableSet(loaded);
			cache = c;
		}
		return c;
	}

	/** 목록이 바뀌었다. 트랜잭션 안이면 커밋 뒤에 비운다(다른 요청이 커밋 전 목록을 다시 담지 않게) */
	public void reload() {
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCompletion(int status) {
					cache = null;
				}
			});
		} else {
			cache = null;
		}
	}

	/**
	 * IP 문자열을 표준 형식으로(IPv6 `::1` → `0:0:0:0:0:0:0:1`). IP 형식이 아니면 null. 이름 조회(DNS)는 하지 않는다.
	 */
	public static String normalize(String ip) {
		if (ip == null || ip.isEmpty() || !InetAddresses.isInetAddress(ip)) {
			return null;
		}
		InetAddress address = InetAddresses.forString(ip);
		return address.getHostAddress();
	}
}
