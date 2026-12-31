package com.creditcard.system.card.controller;

import com.creditcard.system.card.dto.CardRequests.*;
import com.creditcard.system.card.dto.CardView;
import com.creditcard.system.card.service.CardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
public class CardController {
	private final CardService service;

	@PostMapping("/{id}/activation")
	public CardView activate(@PathVariable long id, @Valid @RequestBody Pin request) {
		return service.activate(id, request);
	}

	@PutMapping("/{id}/pin")
	public CardView changePin(@PathVariable long id, @Valid @RequestBody Pin request) {
		return service.changePin(id, request);
	}

	@PutMapping("/{id}/controls")
	public CardView controls(@PathVariable long id, @Valid @RequestBody Controls settings) {
		return service.controls(id, settings);
	}

	@PutMapping("/{id}/block")
	public CardView block(@PathVariable long id) {
		return service.block(id);
	}

	@DeleteMapping("/{id}/block")
	public CardView unblock(@PathVariable long id) {
		return service.unblock(id);
	}

	@PostMapping("/{id}/deactivation")
	public CardView deactivate(@PathVariable long id) {
		return service.deactivate(id);
	}

	@GetMapping("/{id}/limit")
	public BigDecimal limit(@PathVariable long id) {
		return service.limit(id);
	}

	@PostMapping("/{id}/limit-requests")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public CardView requestIncrease(@PathVariable long id, @Valid @RequestBody Increase request) {
		return service.requestIncrease(id, request);
	}

	@PostMapping("/{id}/upgrade-requests")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public CardView requestUpgrade(@PathVariable long id, @Valid @RequestBody Upgrade request) {
		return service.requestUpgrade(id, request);
	}

	@GetMapping
	public List<CardView> list() {
		return service.list();
	}

	@GetMapping("/{id}")
	public CardView get(@PathVariable long id) {
		return service.get(id);
	}

	@GetMapping("/{id}/activation-pin")
	public ActivationPin activationPin(@PathVariable long id) {
		return new ActivationPin(service.consumeActivationPin(id));
	}

	public record ActivationPin(String pin) {
		@Override public String toString() { return "ActivationPin[redacted]"; }
	}
}
