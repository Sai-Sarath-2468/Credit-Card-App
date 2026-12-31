package com.creditcard.system.card.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CardDocsController {
	@GetMapping("/card-docs/csrf")
	public ResponseEntity<CsrfToken> token(CsrfToken csrf) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(csrf);
	}
}
