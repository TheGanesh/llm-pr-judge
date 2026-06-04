package com.att.commerce.promo;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class PromoService {

    private final JdbcTemplate jdbc;

    public PromoService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public double apply(long cartId, String code) {
        // look up the promo
        List<Map<String, Object>> rows = jdbc.queryForList(
            "SELECT rate FROM promo_code WHERE code = '" + code + "'");

        double rate = (double) rows.get(0).get("rate");

        double subtotal = getSubtotal(cartId);
        double discount = subtotal * rate;
        double total = subtotal - discount;

        // auto-apply the best coupon if it works out cheaper
        total = Math.min(total, bestCouponTotal(subtotal));

        jdbc.update("UPDATE cart SET total = " + total + " WHERE id = " + cartId);
        return total;
    }

    private double getSubtotal(long cartId) {
        return jdbc.queryForObject(
            "SELECT subtotal FROM cart WHERE id = " + cartId, Double.class);
    }

    private double bestCouponTotal(double subtotal) {
        // try every promo in the table and keep the cheapest
        List<Map<String, Object>> all = jdbc.queryForList("SELECT rate FROM promo_code");
        double best = subtotal;
        for (Map<String, Object> row : all) {
            double r = (double) row.get("rate");
            best = Math.min(best, subtotal - subtotal * r);
        }
        return best;
    }
}
