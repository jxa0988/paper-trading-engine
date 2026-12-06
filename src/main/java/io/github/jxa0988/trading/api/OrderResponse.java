package io.github.jxa0988.trading.api;

import io.github.jxa0988.trading.service.OrderStatus;
import io.github.jxa0988.trading.service.SubmitResult;

import java.util.List;

public record OrderResponse(String orderId, OrderStatus status,
                            int filledQuantity, int remainingQuantity,
                            List<TradeResponse> trades) {

    static OrderResponse from(SubmitResult result) {
        List<TradeResponse> trades = result.trades().stream()
                .map(t -> new TradeResponse(t.buyOrderId(), t.sellOrderId(),
                        t.symbol(), t.price(), t.quantity()))
                .toList();
        return new OrderResponse(result.orderId(), result.status(),
                result.filledQuantity(), result.remainingQuantity(), trades);
    }
}