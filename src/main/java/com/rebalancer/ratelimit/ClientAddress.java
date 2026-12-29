package com.rebalancer.ratelimit;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

/** Finds out who really sent a request when proxies sit in front of the app. */
class ClientAddress {

	private final int trustedProxies;

	ClientAddress(int trustedProxies) {
		this.trustedProxies = trustedProxies;
	}

	String of(HttpServletRequest request) {
		return group(forwardedAddress(request));
	}

	/**
	 * Each proxy adds the address it saw at the end of X-Forwarded-For. Entries before those of our own
	 * proxies come from the client, who can write anything there to dodge the limit.
	 */
	private String forwardedAddress(HttpServletRequest request) {
		List<String> entries = Collections.list(request.getHeaders("X-Forwarded-For")).stream()
				.flatMap(header -> Arrays.stream(header.split(",")))
				.map(String::trim)
				.filter(entry -> !entry.isEmpty())
				.toList();
		if (trustedProxies == 0 || entries.size() < trustedProxies) {
			return request.getRemoteAddr();
		}
		return entries.get(entries.size() - trustedProxies);
	}

	/** One home or office usually owns a whole /64 of IPv6 addresses, so those count as one client. */
	private static String group(String address) {
		if (!address.contains(":")) {
			return address;
		}
		try {
			byte[] bytes = Inet6Address.ofLiteral(address).getAddress();
			Arrays.fill(bytes, 8, 16, (byte) 0);
			return InetAddress.getByAddress(bytes).getHostAddress() + "/64";
		}
		catch (IllegalArgumentException | UnknownHostException notAnAddress) {
			return address;
		}
	}

}
