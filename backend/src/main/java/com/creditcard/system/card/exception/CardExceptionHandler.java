package com.creditcard.system.card.exception;

import com.creditcard.system.card.controller.CardController;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.NoSuchElementException;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = CardController.class)
public class CardExceptionHandler {
	@ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class,
			MethodArgumentTypeMismatchException.class, IllegalArgumentException.class})
	public ProblemDetail invalid() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid card request");
	}

	@ExceptionHandler({AccessDeniedException.class, PinRejected.class})
	public ProblemDetail denied() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Card operation denied");
	}

	@ExceptionHandler(NoSuchElementException.class)
	public ProblemDetail missing() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Card not found");
	}

	@ExceptionHandler({IllegalStateException.class, ConcurrencyFailureException.class, DataIntegrityViolationException.class})
	public ProblemDetail conflict() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Operation conflicts with current card state");
	}

	@ExceptionHandler(RuntimeException.class)
	public ProblemDetail unexpected() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Card operation failed");
	}
}
