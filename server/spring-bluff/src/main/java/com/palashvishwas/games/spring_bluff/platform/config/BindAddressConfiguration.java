package com.palashvishwas.games.spring_bluff.platform.config;

import java.net.InetAddress;
import java.net.UnknownHostException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.boot.web.server.servlet.ConfigurableServletWebServerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

/**
 * Default bind is {@code server.address} (localhost). {@code bluff.bind-all=true}
 * or env {@code BLUFF_BIND_ALL=true} listens on every interface.
 */
@Configuration
public class BindAddressConfiguration {

	private static final InetAddress ALL_INTERFACES = allInterfaces();

	private static InetAddress allInterfaces() {
		try {
			return InetAddress.getByAddress(new byte[] { 0, 0, 0, 0 });
		} catch (UnknownHostException ex) {
			throw new IllegalStateException(ex);
		}
	}

	@Bean
	@Order(Ordered.LOWEST_PRECEDENCE)
	WebServerFactoryCustomizer<ConfigurableServletWebServerFactory> bindAllInterfacesCustomizer(
			@Value("${bluff.bind-all:false}") boolean bindAll) {
		return factory -> {
			if (bindAll) {
				factory.setAddress(ALL_INTERFACES);
			}
		};
	}
}
