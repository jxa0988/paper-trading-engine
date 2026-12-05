package io.github.jxa0988.trading.service;

import io.github.jxa0988.trading.engine.Order;
import io.github.jxa0988.trading.engine.OrderBook;
import io.github.jxa0988.trading.engine.OrderType;
import io.github.jxa0988.trading.engine.Side;
import io.github.jxa0988.trading.engine.Trade;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class OrderService {

    private final Map<String, OrderBook> books;
    private final AtomicLong sequence = new AtomicLong();

    public OrderService() {
        books = Map.of(
                "AAPL", new OrderBook("AAPL"),
                "MSFT", new OrderBook("MSFT"),
                "TSLA", new OrderBook("TSLA"));
    }

    public SubmitResult submit(String symbol, Side side, OrderType type,
                               BigDecimal price, int quantity) {
        Objects.requireNonNull(symbol, "symbol");
        Objects.requireNonNull(side, "side");
        Objects.requireNonNull(type, "type");

        OrderBook book = books.get(symbol);
        if (book == null) {
            throw new IllegalArgumentException("Unknown symbol: " + symbol);
        }

        if (type == OrderType.LIMIT && price == null) {
            throw new IllegalArgumentException("Limit orders require a price");
        }

        synchronized (book) {
            // Taken inside the lock so sequence order always matches arrival order at this book.
            long seq = sequence.incrementAndGet();

            Order order = new Order(UUID.randomUUID().toString(), symbol, side,
                    type, price, quantity, seq);

            List<Trade> trades = book.submit(order);

            // Built inside the lock: once it's released, another request can fill this order.
            OrderStatus status;
            if (order.isFilled()) {
                status = OrderStatus.FILLED;
            } else if (type == OrderType.LIMIT) {
                status = OrderStatus.RESTING;
            } else {
                status = OrderStatus.DISCARDED;
            }

            return new SubmitResult(
                    order.getId(),
                    status,
                    quantity - order.getRemainingQuantity(),
                    order.getRemainingQuantity(),
                    List.copyOf(trades));
        }
    }
}