package com.att.commerce.promo

import spock.lang.Specification
import spock.lang.Subject

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class PromoServiceSpec extends Specification {

    def promoRepository = Mock(PromoRepository)
    def cartRepository = Mock(CartRepository)
    // Fixed clock so AC3 (expiry) is deterministic.
    def clock = Clock.fixed(Instant.parse("2026-06-01T00:00:00Z"), ZoneOffset.UTC)

    @Subject
    PromoService service = new PromoService(promoRepository, cartRepository, clock)

    def "AC1: a valid active code applies the discount (and normalises input)"() {
        given:
            def cart = new Cart(1L, new BigDecimal("100.00"))
            cartRepository.findById(1L) >> Optional.of(cart)
            promoRepository.findByCode("SAVE10") >> Optional.of(
                new PromoCode("SAVE10", new BigDecimal("0.10"), LocalDate.parse("2026-12-31")))
        when:
            def result = service.apply(1L, "save10")   // lowercase on purpose
        then:
            result.total() == new BigDecimal("90.00")
            1 * cartRepository.save(_)
    }

    def "AC2: an unknown code is rejected with a safe message"() {
        given:
            cartRepository.findById(1L) >> Optional.of(new Cart(1L, new BigDecimal("100.00")))
            promoRepository.findByCode("NOPE") >> Optional.empty()
        when:
            service.apply(1L, "NOPE")
        then:
            def ex = thrown(PromoValidationException)
            ex.message == "Unknown promo code"
            !ex.message.toLowerCase().contains("select")   // no SQL/internal leak
    }

    def "AC3: an expired code is rejected"() {
        given:
            cartRepository.findById(1L) >> Optional.of(new Cart(1L, new BigDecimal("100.00")))
            promoRepository.findByCode("OLD") >> Optional.of(
                new PromoCode("OLD", new BigDecimal("0.10"), LocalDate.parse("2025-01-01")))
        when:
            service.apply(1L, "OLD")
        then:
            thrown(PromoValidationException)
    }

    def "AC4: re-applying the same code is a no-op"() {
        given:
            def cart = new Cart(1L, new BigDecimal("100.00"))
            cart.addPromo("SAVE10", new BigDecimal("10.00"))
            cartRepository.findById(1L) >> Optional.of(cart)
        when:
            def result = service.apply(1L, "SAVE10")
        then:
            result.message() == "Promo already applied"
            0 * cartRepository.save(_)   // nothing persisted on a no-op
    }

    def "AC5: discount is rounded to the cent"() {
        given:
            def cart = new Cart(1L, new BigDecimal("99.99"))
            cartRepository.findById(1L) >> Optional.of(cart)
            promoRepository.findByCode("SAVE15") >> Optional.of(
                new PromoCode("SAVE15", new BigDecimal("0.15"), LocalDate.parse("2026-12-31")))
        when:
            def result = service.apply(1L, "SAVE15")
        then:
            // 99.99 * 0.15 = 14.9985 -> 15.00 discount -> 84.99 total
            result.total() == new BigDecimal("84.99")
    }
}
