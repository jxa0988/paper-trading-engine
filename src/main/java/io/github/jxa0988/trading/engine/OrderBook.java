package io.github.jxa0988.trading.engine;

import java.math.BigDecimal;
import java.util.*;

public class OrderBook {

    private final String symbol;

    // Tracks every order ID accepted by this order book.
    private final Set<String> acceptedOrderIds = new HashSet<>();

    // Tracks orders currently resting in the order book.
    private final Map<String, Order> restingOrders = new HashMap<>();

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

    public List<Trade> submit(Order incoming) {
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
                restingOrders.remove(resting.getId());
            }
        }

        if (!incoming.isFilled()
                && incoming.getOrderType() == OrderType.LIMIT) {
            addOrder(incoming);
        }

        return trades;
    }

    private boolean crosses(Order incoming, Order resting) {

        if (incoming.getOrderType() == OrderType.MARKET) {
            return true;
        }

        if (incoming.getSide() == Side.BUY) {
            return incoming.getPrice()
                    .compareTo(resting.getPrice()) >= 0;
        }

        return incoming.getPrice()
                .compareTo(resting.getPrice()) <= 0;
    }

    private void addOrder(Order order) {
        if (order.getOrderType() == OrderType.MARKET) {
            throw new IllegalStateException("Market orders cannot be added to the order book");
        }
        if (order.getSide() == Side.BUY) {
            bids.add(order);
        } else {
            asks.add(order);
        }

        restingOrders.put(order.getId(), order);
    }

    public boolean cancel(String orderId) {
        Objects.requireNonNull(orderId, "orderId");

        Order order = restingOrders.remove(orderId);

        if (order == null) {
            return false;
        }

        if (order.getSide() == Side.BUY) {
            bids.remove(order);
        } else {
            asks.remove(order);
        }

        return true;
    }

    public Optional<Order> peekBestBid() {
        return Optional.ofNullable(bids.peek());
    }

    public Optional<Order> peekBestAsk() {
        return Optional.ofNullable(asks.peek());
    }
}
