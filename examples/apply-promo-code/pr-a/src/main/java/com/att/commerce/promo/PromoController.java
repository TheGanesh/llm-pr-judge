package com.att.commerce.promo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** AC6 — POST /api/v1/carts/{cartId}/promo with body { "code": "SAVE10" }. */
@RestController
@RequestMapping("/api/v1/carts/{cartId}/promo")
public class PromoController {

    private final PromoService promoService;

    public PromoController(PromoService promoService) {
        this.promoService = promoService;
    }

    @PostMapping
    public ResponseEntity<CartTotal> apply(@PathVariable long cartId,
                                           @Valid @RequestBody PromoRequest request) {
        return ResponseEntity.ok(promoService.apply(cartId, request.code()));
    }

    // AC2 — map validation failures to 422 with a safe message only; no stack
    // trace or SQL ever reaches the client.
    @ExceptionHandler(PromoValidationException.class)
    public ResponseEntity<ErrorResponse> handle(PromoValidationException ex) {
        return ResponseEntity.unprocessableEntity().body(new ErrorResponse(ex.getMessage()));
    }

    public record PromoRequest(@NotBlank String code) {}

    public record ErrorResponse(String message) {}
}
