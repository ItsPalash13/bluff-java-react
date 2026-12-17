package com.palashvishwas.games.spring_bluff.platform.security;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.palashvishwas.games.spring_bluff.identity.actor.adapter.in.web.AnonymousIdentityFilter;
import com.palashvishwas.games.spring_bluff.identity.actor.config.IdentityProperties;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.IdentityMode;
import com.palashvishwas.games.spring_bluff.platform.config.CorsOriginsProperties;

/**
 * Spring Security filter chain: authentication + coarse HTTP access.
 * <p>
 * {@code @EnableMethodSecurity} enables {@code @PreAuthorize} on controllers (e.g. room
 * endpoints via {@code @roomSecurity}). Fine-grained / contextual RBAC lives in the
 * authorization module + feature permission services — not as login-time authorities.
 * Identity mode decides whether anonymous Actors are admitted at the edge.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			AuthenticationSuccessHandler successHandler,
			AuthenticationFailureHandler failureHandler,
			LogoutSuccessHandler logoutHandler,
			IdentityProperties identityProperties) throws Exception {
		IdentityMode mode = identityProperties.getMode();

		http
				.csrf(AbstractHttpConfigurer::disable)
				.cors(Customizer.withDefaults())
				.authorizeHttpRequests(auth -> {
					auth.requestMatchers("/h2-console/**").permitAll();
					auth.requestMatchers("/ws", "/ws/**").permitAll();
					auth.requestMatchers(HttpMethod.GET, "/api/health").permitAll();
					auth.requestMatchers(HttpMethod.GET, "/api/actor/me").permitAll();
					if (identityProperties.allowsRegisteredAuth()) {
						auth.requestMatchers(HttpMethod.POST, "/api/auth/signup", "/api/auth/login").permitAll();
					} else {
						auth.requestMatchers("/api/auth/**").denyAll();
					}
					if (mode == IdentityMode.AUTHENTICATED) {
						auth.anyRequest().authenticated();
					} else {
						auth.anyRequest().permitAll();
					}
				})
				.headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
				.exceptionHandling(ex -> ex
						.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));

		if (identityProperties.allowsRegisteredAuth()) {
			http.formLogin(form -> form
					.loginProcessingUrl("/api/auth/login")
					.successHandler(successHandler)
					.failureHandler(failureHandler))
					.logout(logout -> logout
							.logoutUrl("/api/auth/logout")
							.logoutSuccessHandler(logoutHandler));
		} else {
			http.formLogin(AbstractHttpConfigurer::disable)
					.logout(AbstractHttpConfigurer::disable);
		}

		if (identityProperties.allowsAnonymous()) {
			http.addFilterAfter(new AnonymousIdentityFilter(identityProperties), AnonymousAuthenticationFilter.class);
		}

		return http.build();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource(CorsOriginsProperties corsOrigins) {
		CorsConfiguration config = new CorsConfiguration();
		config.setAllowedOriginPatterns(corsOrigins.getAllowedOriginPatterns());
		config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		config.setAllowedHeaders(List.of("*"));
		config.setAllowCredentials(true);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", config);
		return source;
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}
