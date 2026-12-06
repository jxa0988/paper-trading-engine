package io.github.jxa0988.trading.api;

import java.math.BigDecimal;

public record TradeResponse(String buyOrderId, String sellOrderId, String symbol,
                            BigDecimal price, int quantity) {}