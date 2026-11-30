package com.ivan.analytics.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record SaleItem(
        String rawName,
        String productName,
        String unit,
        BigDecimal quantity,
        BigDecimal amount
) {
    public BigDecimal unitPrice() {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return amount.divide(quantity, 2, RoundingMode.HALF_UP);
    }
}