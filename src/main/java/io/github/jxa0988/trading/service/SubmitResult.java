package io.github.jxa0988.trading.service;

import io.github.jxa0988.trading.engine.Trade;

import java.util.List;

public record SubmitResult(String orderId, OrderStatus status,
                           int filledQuantity, int remainingQuantity,
                           List<Trade> trades) {}