package com.att.commerce.promo;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PromoController {

    private final PromoService promoService;

    public PromoController(PromoService promoService) {
        this.promoService = promoService;
    }

    @PostMapping("/promo/apply")
    public double apply(@RequestParam long cartId, @RequestParam String code) {
        return promoService.apply(cartId, code);
    }
}
