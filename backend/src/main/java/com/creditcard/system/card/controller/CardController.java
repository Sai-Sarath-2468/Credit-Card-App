package com.creditcard.system.card.controller;

import com.creditcard.system.card.dto.CardView;
import com.creditcard.system.card.service.CardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
public class CardController {
	private final CardService service;

	@GetMapping
	public List<CardView> list() {
		return service.list();
	}

	@GetMapping("/{id}")
	public CardView get(@PathVariable long id) {
		return service.get(id);
	}
}
