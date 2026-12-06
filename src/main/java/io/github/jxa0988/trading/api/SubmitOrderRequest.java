package io.github.jxa0988.trading.api;

import io.github.jxa0988.trading.engine.OrderType;
import io.github.jxa0988.trading.engine.Side;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record SubmitOrderRequest(
        @NotBlank String symbol,
        @NotNull Side side,
        @NotNull OrderType type,
        @Positive BigDecimal price,   // optional here; the service requires it for LIMIT orders
        @Positive int quantity) {}