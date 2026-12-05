
package io.github.jxa0988.trading.engine;

import java.math.BigDecimal;
import java.util.Objects;

public record Trade(String buyOrderId, String sellOrderId, String symbol,
                    BigDecimal price, int quantity) {

    public Trade {
        // 1.Make sure object fields are not null
        Objects.requireNonNull(buyOrderId, "buyOrderId");
        Objects.requireNonNull(sellOrderId, "sellOrderId");
        Objects.requireNonNull(symbol, "symbol");
        Objects.requireNonNull(price, "price");

        // 2.Price must be positive
        if (price.signum() <= 0) {
            throw new IllegalArgumentException("price must be positive: " + price);
        }

        // 3.Quantity must be positive
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive: " + quantity);
        }

        // 4.Buy and sell orders must be different
        if (buyOrderId.equals(sellOrderId)) {
            throw new IllegalArgumentException("buyOrderId and sellOrderId cannot be the same");
        }
    }
}
