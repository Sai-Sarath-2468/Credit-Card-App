package com.creditcard.system.card.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.csrf.CsrfToken;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

class CardCsrfConfigurationTest {
	@Test
	void protectsWritesEvenWithoutGlobalCsrf() throws Exception {
		var registration = new CardCsrfConfiguration().cardCsrfProtection();
		assertThat(registration.getUrlPatterns()).contains("/api/cards/*", "/card-docs/csrf");
		var filter = registration.getFilter();
		var denied = new MockHttpServletResponse();
		filter.doFilter(new MockHttpServletRequest("PUT", "/api/cards/1/block"), denied,
				(request, response) -> fail("Missing CSRF token accepted"));
		assertThat(denied.getStatus()).isEqualTo(403);

		var get = new MockHttpServletRequest("GET", "/card-docs/csrf");
		filter.doFilter(get, new MockHttpServletResponse(), (request, response) -> {});
		var token = (CsrfToken) get.getAttribute(CsrfToken.class.getName());
		var write = new MockHttpServletRequest("PUT", "/api/cards/1/block");
		write.addHeader(token.getHeaderName(), token.getToken());
		write.setSession((MockHttpSession) get.getSession());
		var allowed = new MockHttpServletResponse();
		filter.doFilter(write, allowed, (request, response) -> response.getWriter().write("accepted"));
		assertThat(allowed.getContentAsString()).isEqualTo("accepted");
	}
}
