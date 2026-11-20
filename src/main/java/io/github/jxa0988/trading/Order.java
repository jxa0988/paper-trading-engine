package io.github.jxa0988.trading;

import java.math.BigDecimal;
import java.util.Objects;

public class Order {

    private final String id;
    private final String symbol;
    private final Side side;
    private final BigDecimal price;
    private final int quantity;
    private int remainingQuantity;
    private final long sequenceNumber;

    public Order(String id, String symbol, Side side,
                 BigDecimal price, int quantity, long sequenceNumber) {

        this.id = Objects.requireNonNull(id, "id");            // if id is null, java throws a NullPointerException
        this.symbol = Objects.requireNonNull(symbol, "symbol");
        this.side = Objects.requireNonNull(side, "side");
        this.price = Objects.requireNonNull(price, "price");


        if (price.signum() <= 0) {
            throw new IllegalArgumentException("price must be positive: " + price);
        }

        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive: " + quantity);
        }

        if (sequenceNumber <= 0) {
            throw new IllegalArgumentException("sequenceNumber must be positive: " + sequenceNumber);
        }

        this.quantity = quantity;
        this.remainingQuantity = quantity;
        this.sequenceNumber = sequenceNumber;
    }

    public String getId() {
        return id;
    }

    public String getSymbol() {
        return symbol;
    }

    public Side getSide() {
        return side;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getQuantity() {
        return quantity;
    }

    public int getRemainingQuantity() {
        return remainingQuantity;
    }

    public long getSequenceNumber() {
        return sequenceNumber;
    }

    public void fill(int filledQuantity) {
        if (filledQuantity <= 0 || filledQuantity > remainingQuantity) {
            throw new IllegalArgumentException("Cannot fill " + filledQuantity +
                    " of order " + id + " with " + remainingQuantity + " remaining");
        }

        remainingQuantity -= filledQuantity;
    }

    public boolean isFilled() {
        return remainingQuantity == 0;
    }

    @Override
    public String toString() {
        return "Order{" +
                "id='" + id + '\'' +
                ", symbol='" + symbol + '\'' +
                ", side=" + side +
                ", price=" + price +
                ", quantity=" + quantity +
                ", remainingQuantity=" + remainingQuantity +
                ", sequenceNumber=" + sequenceNumber +
                '}';
    }

}
