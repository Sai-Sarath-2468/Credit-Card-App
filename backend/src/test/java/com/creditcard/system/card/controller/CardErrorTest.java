package com.creditcard.system.card.controller;

import com.creditcard.system.card.exception.CardExceptionHandler;
import com.creditcard.system.card.exception.PinRejected;
import com.creditcard.system.card.service.CardService;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.NoSuchElementException;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CardErrorTest {
	private final CardService service = mock(CardService.class);
	private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new CardController(service))
			.setControllerAdvice(new CardExceptionHandler()).build();

	@Test
	void invalidPinNeverEchoesInput() throws Exception {
		mvc.perform(put("/api/cards/1/pin").contentType("application/json")
				.content("{\"currentPin\":\"12345\",\"newPin\":\"654321\"}"))
				.andExpect(status().isBadRequest()).andExpect(content().string(not(containsString("12345"))));
		verifyNoInteractions(service);
	}

	@Test
	void errorsAreSanitized() throws Exception {
		when(service.get(1)).thenThrow(new NoSuchElementException(), new IllegalStateException("private"),
				new PinRejected(), new RuntimeException("private"));
		for (int expected : new int[]{404, 409, 403, 500}) {
			mvc.perform(get("/api/cards/1")).andExpect(status().is(expected))
					.andExpect(jsonPath("$.status").value(expected))
					.andExpect(content().string(not(containsString("private"))));
		}
	}
}
