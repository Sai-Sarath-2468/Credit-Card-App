package com.creditcard.system.card.config;

import jakarta.servlet.Filter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;

@Configuration(proxyBeanMethods = false)
public class CardCsrfConfiguration {
	@Bean
	FilterRegistrationBean<Filter> cardCsrfProtection() {
		// Run after Spring Security. Preserve its token repository when it already protects the request.
		CsrfFilter fallback = new CsrfFilter(new HttpSessionCsrfTokenRepository());
		Filter filter = (request, response, chain) -> {
			if (request.getAttribute(CsrfToken.class.getName()) == null) {
				fallback.doFilter(request, response, chain);
			} else {
				chain.doFilter(request, response);
			}
		};
		var registration = new FilterRegistrationBean<>(filter);
		registration.setName("cardCsrfProtection");
		registration.addUrlPatterns("/api/cards", "/api/cards/*", "/card-docs/csrf");
		return registration;
	}
}
