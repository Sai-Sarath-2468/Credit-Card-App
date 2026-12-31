package com.creditcard.system.card.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import tools.jackson.databind.json.JsonMapper;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:card-docs;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.datasource.driver-class-name=org.h2.Driver"
})
@AutoConfigureMockMvc
class CardDocsTest {
	@Autowired MockMvc mvc;
	@Autowired RequestMappingHandlerMapping mappings;

	@Test
	void swaggerAssetsAndCsrfAreAvailableToSignedInUsers() throws Exception {
		for (String path : new String[]{"/card-docs/index.html", "/webjars/swagger-ui/5.32.0/swagger-ui-bundle.js",
				"/webjars/swagger-ui/5.32.0/swagger-ui.css"}) {
			mvc.perform(get(path).with(user("reader"))).andExpect(status().isOk());
		}
		mvc.perform(get("/card-docs/csrf").with(user("reader"))).andExpect(jsonPath("$.token").isNotEmpty());
	}

	@Test
	void everyCardRouteHasAnOpenApiOperation() throws Exception {
		var response = mvc.perform(get("/card-docs/openapi.json").with(user("reader")))
				.andExpect(status().isOk()).andReturn().getResponse();
		var spec = JsonMapper.builder().build().readTree(response.getContentAsByteArray());
		var operations = mappings.getHandlerMethods().entrySet().stream()
				.filter(entry -> entry.getValue().getBeanType() == CardController.class).toList();
		assertThat(operations).hasSize(11);
		for (var entry : operations) {
			var mapping = entry.getKey();
			String method = mapping.getMethodsCondition().getMethods().iterator().next().name().toLowerCase(Locale.ROOT);
			for (String path : mapping.getPatternValues()) {
				assertThat(spec.path("paths").path(path).path(method).has("responses")).as(path).isTrue();
			}
		}
	}
}
