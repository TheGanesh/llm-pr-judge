package com.att.commerce.promo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Applies promo codes to carts.
 *
 * <p>Illustrative slice for the llm-pr-judge example. Supporting domain types
 * ({@code Cart}, {@code PromoCode}, the repositories, {@code CartTotal},
 * {@code PromoValidationException}) are assumed to exist; the focus is the
 * service logic the judge evaluates.
 */
@Service
public class PromoService {

    private final PromoRepository promoRepository;
    private final CartRepository cartRepository;
    private final Clock clock;

    public PromoService(PromoRepository promoRepository,
                        CartRepository cartRepository,
                        Clock clock) {
        this.promoRepository = promoRepository;
        this.cartRepository = cartRepository;
        this.clock = clock;
    }

    /** Applies a promo code to a cart. Idempotent: re-applying is a no-op. (AC1–AC5) */
    @Transactional
    public CartTotal apply(long cartId, String rawCode) {
        String code = normalize(rawCode);

        Cart cart = cartRepository.findById(cartId)
                .orElseThrow(() -> new CartNotFoundException(cartId));

        // AC4 — idempotent: already applied is a no-op.
        if (cart.hasPromo(code)) {
            return new CartTotal(cartId, cart.total(), "Promo already applied");
        }

        // AC2 — unknown code rejected with a safe message (parameterised lookup).
        PromoCode promo = promoRepository.findByCode(code)
                .orElseThrow(() -> new PromoValidationException("Unknown promo code"));

        // AC3 — expired code rejected.
        if (promo.validTo().isBefore(LocalDate.now(clock))) {
            throw new PromoValidationException("Promo code has expired");
        }

        BigDecimal discount = applyDiscount(cart.subtotal(), promo.rate());
        cart.addPromo(code, discount);
        cartRepository.save(cart);
        return new CartTotal(cartId, cart.total(), "Promo applied");
    }

    // AC5 — exact money math: scale 2, HALF_UP. Never use double/float for money.
    private BigDecimal applyDiscount(BigDecimal subtotal, BigDecimal rate) {
        return subtotal.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    private String normalize(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            throw new PromoValidationException("Promo code is required");
        }
        return rawCode.trim().toUpperCase();
    }
}
