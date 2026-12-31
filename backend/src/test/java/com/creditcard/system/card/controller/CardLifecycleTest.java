package com.creditcard.system.card.controller;

import com.creditcard.system.card.enums.CardType;
import com.creditcard.system.card.repository.CreditCardRepository;
import com.creditcard.system.card.service.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:card-lifecycle;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.datasource.driver-class-name=org.h2.Driver"
})
@AutoConfigureMockMvc
class CardLifecycleTest {
	@Autowired MockMvc mvc;
	@Autowired CardIssuanceService issuance;
	@Autowired CreditCardRepository cards;
	@Autowired JdbcTemplate jdbc;
	@MockitoBean TemporaryPinDelivery delivery;

	private final String owner = UUID.randomUUID().toString();

	@DynamicPropertySource
	static void testSecret(DynamicPropertyRegistry registry) {
		String secret = UUID.randomUUID().toString();
		registry.add("card.pin.pepper", () -> secret);
	}

	private record Customer(String ownerRef, Instant identityVerifiedAt) implements CardPrincipal {}

	private RequestPostProcessor login(String ref) {
		return authentication(UsernamePasswordAuthenticationToken.authenticated(
				new Customer(ref, Instant.now()), null, List.of()));
	}

	private long issue() {
		var assessment = new CardIssuanceService.Assessment(UUID.randomUUID().toString(), owner, 150, CardType.VISA, null);
		assertThat(issuance.issue(assessment)).isEqualTo(CardIssuanceService.Status.ISSUED);
		return cards.findByOwnerRefOrderById(owner).getFirst().getId();
	}

	private String temporary(long id) {
		var pin = ArgumentCaptor.forClass(String.class);
		verify(delivery).deliver(eq(owner), eq(id), pin.capture());
		return pin.getValue();
	}

	private String replacement(String current) {
		return current.equals("654321") ? "123456" : "654321";
	}

	private String pinBody(String current) {
		return "{\"currentPin\":\"" + current + "\",\"newPin\":\"" + replacement(current) + "\"}";
	}

	@Test
	void enforcesAuthenticationOwnershipAndCsrf() throws Exception {
		String path = "/api/cards/" + issue();
		mvc.perform(get(path).accept("application/json")).andExpect(status().isUnauthorized());
		mvc.perform(get(path).with(user(owner))).andExpect(status().isForbidden());
		mvc.perform(get(path).with(login("other"))).andExpect(status().isNotFound());
		mvc.perform(get("/api/cards").with(login("other"))).andExpect(jsonPath("$.length()").value(0));
		mvc.perform(post(path + "/deactivation").with(login(owner))).andExpect(status().isForbidden());
		mvc.perform(post(path + "/deactivation").with(login("other")).with(csrf())).andExpect(status().isNotFound());
	}

	@Test
	void failedAttemptsAndAuditsCommitAcrossRejectedRequests() throws Exception {
		long id = issue();
		String path = "/api/cards/" + id + "/activation";
		String correct = temporary(id);
		for (int i = 0; i < 4; i++) {
			String candidate = i == 3 ? correct : replacement(correct);
			mvc.perform(post(path).with(login(owner)).with(csrf()).contentType("application/json").content(pinBody(candidate)))
					.andExpect(status().isForbidden());
		}
		assertThat(cards.findById(id).orElseThrow().getPinLockedUntil()).isAfter(Instant.now());
		assertThat(jdbc.queryForObject("select count(*) from card_audit where card_id=? and action='PIN_FAILED'",
				Long.class, id)).isEqualTo(3L);
	}

	@Test
	void fullLifecyclePersistsAndMasksData() throws Exception {
		long id = issue();
		String path = "/api/cards/" + id;
		String pin = temporary(id);
		mvc.perform(get(path).with(login(owner))).andExpect(status().isOk())
				.andExpect(jsonPath("$.number").value(org.hamcrest.Matchers.startsWith("**** **** **** ")))
				.andExpect(jsonPath("$.pinHash").doesNotExist()).andExpect(jsonPath("$.ownerRef").doesNotExist());
		mvc.perform(post(path + "/activation").with(login(owner)).with(csrf()).contentType("application/json")
				.content(pinBody(pin))).andExpect(jsonPath("$.status").value("ACTIVE"));
		mvc.perform(put(path + "/pin").with(login(owner)).with(csrf()).contentType("application/json")
				.content(pinBody(replacement(pin)))).andExpect(status().isOk());
		mvc.perform(put(path + "/controls").with(login(owner)).with(csrf()).contentType("application/json")
				.content("{\"atm\":true,\"pos\":false,\"ecommerce\":true}")).andExpect(jsonPath("$.atm").value(true));
		mvc.perform(put(path + "/block").with(login(owner)).with(csrf())).andExpect(jsonPath("$.atm").value(false));
		mvc.perform(delete(path + "/block").with(login(owner)).with(csrf())).andExpect(jsonPath("$.atm").value(true));
		mvc.perform(post(path + "/limit-requests").with(login(owner)).with(csrf()).contentType("application/json")
				.content("{\"amount\":15000}")).andExpect(status().isAccepted());
		mvc.perform(post(path + "/upgrade-requests").with(login(owner)).with(csrf()).contentType("application/json")
				.content("{\"type\":\"GOLD\"}")).andExpect(status().isAccepted());
		mvc.perform(get(path + "/limit").with(login(owner))).andExpect(content().string("10000.00"));
		mvc.perform(post(path + "/deactivation").with(login(owner)).with(csrf()))
				.andExpect(jsonPath("$.status").value("DEACTIVATED"));
		mvc.perform(delete(path + "/block").with(login(owner)).with(csrf())).andExpect(status().isConflict());
	}
}
