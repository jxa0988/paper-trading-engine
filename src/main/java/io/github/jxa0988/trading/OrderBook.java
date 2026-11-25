
package io.github.jxa0988.trading;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;

public class OrderBook {

    private final String symbol;

    // Tracks every order ID accepted by this order book.
    private final Set<String> acceptedOrderIds = new HashSet<>();

    // BUY: highest price first, then lowest sequence number
    private final PriorityQueue<Order> bids =
            new PriorityQueue<>(
                    Comparator.comparing(Order::getPrice)
                            .reversed()
                            .thenComparingLong(Order::getSequenceNumber)
            );

    // SELL: lowest price first, then lowest sequence number
    private final PriorityQueue<Order> asks =
            new PriorityQueue<>(
                    Comparator.comparing(Order::getPrice)
                            .thenComparingLong(Order::getSequenceNumber)
            );

    public OrderBook(String symbol) {
        this.symbol = Objects.requireNonNull(symbol, "symbol");

        if (symbol.isBlank()) {
            throw new IllegalArgumentException("symbol cannot be blank");
        }
    }

    public List<Trade> submitLimit(Order incoming) {
        Objects.requireNonNull(incoming, "incoming");

        if (!symbol.equals(incoming.getSymbol())) {
            throw new IllegalArgumentException(
                    "Order symbol " + incoming.getSymbol()
                            + " does not match order book symbol " + symbol
            );
        }

        // Reject duplicate IDs before modifying the order book.
        if (!acceptedOrderIds.add(incoming.getId())) {
            throw new IllegalArgumentException(
                    "Duplicate order ID: " + incoming.getId()
            );
        }

        PriorityQueue<Order> oppositeSide =
                incoming.getSide() == Side.BUY ? asks : bids;

        List<Trade> trades = new ArrayList<>();

        while (!incoming.isFilled() && !oppositeSide.isEmpty()) {

            Order resting = oppositeSide.peek();

            if (!crosses(incoming, resting)) {
                break;
            }

            int tradeQuantity = Math.min(
                    incoming.getRemainingQuantity(),
                    resting.getRemainingQuantity()
            );

            BigDecimal tradePrice = resting.getPrice();

            String buyOrderId =
                    incoming.getSide() == Side.BUY
                            ? incoming.getId()
                            : resting.getId();

            String sellOrderId =
                    incoming.getSide() == Side.SELL
                            ? incoming.getId()
                            : resting.getId();

            // Create the trade first so a failure can't leave orders partly filled.
            Trade trade = new Trade(
                    buyOrderId,
                    sellOrderId,
                    symbol,
                    tradePrice,
                    tradeQuantity
            );

            incoming.fill(tradeQuantity);
            resting.fill(tradeQuantity);

            trades.add(trade);

            if (resting.isFilled()) {
                oppositeSide.poll();
            }
        }

        if (!incoming.isFilled()) {
            addOrder(incoming);
        }

        return trades;
    }

    private boolean crosses(Order incoming, Order resting) {

        if (incoming.getSide() == Side.BUY) {
            return incoming.getPrice()
                    .compareTo(resting.getPrice()) >= 0;
        }

        return incoming.getPrice()
                .compareTo(resting.getPrice()) <= 0;
    }

    private void addOrder(Order order) {
        if (order.getSide() == Side.BUY) {
            bids.add(order);
        } else {
            asks.add(order);
        }
    }

    public Optional<Order> peekBestBid() {
        return Optional.ofNullable(bids.peek());
    }

    public Optional<Order> peekBestAsk() {
        return Optional.ofNullable(asks.peek());
    }
}
