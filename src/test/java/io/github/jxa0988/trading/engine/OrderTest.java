package io.github.jxa0988.trading.engine;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class OrderTest {

    // Helper so each test only spells out the parts it cares about
    private Order buyOrder(int quantity) {
        return new Order("o1", "ACME", Side.BUY, new BigDecimal("100.00"), quantity, 1);
    }

    // Pattern 1: check the starting state
    @Test
    void newOrderIsUnfilledWithFullRemainingQuantity() {
        Order order = buyOrder(10);

        assertEquals(10, order.getRemainingQuantity());
        assertFalse(order.isFilled());
    }

    // Pattern 2: do something, then check the result
    @Test
    void partialFillReducesRemainingQuantity() {
        Order order = buyOrder(10);

        order.fill(4);

        assertEquals(6, order.getRemainingQuantity());
        assertFalse(order.isFilled());
    }

    // Pattern 3: check that invalid input is rejected
    @Test
    void fillingMoreThanRemainingThrows() {
        Order order = buyOrder(10);

        assertThrows(IllegalArgumentException.class, () -> order.fill(11));
    }

    // Pattern 3 applied to the constructor
    @Test
    void zeroPriceIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new Order("o1", "ACME", Side.BUY, BigDecimal.ZERO, 10, 1));
    }

    // Filling the remaining quantity completes the order
    @Test
    void fillingRemainingQuantityMakesOrderFilled() {
        Order order = buyOrder(10);

        order.fill(10);

        assertEquals(0, order.getRemainingQuantity());
        assertTrue(order.isFilled());
    }

    // Filling zero shares throws an exception
    @Test
    void fillingZeroSharesThrows() {
        Order order = buyOrder(10);

        assertThrows(IllegalArgumentException.class, () -> order.fill(0));
    }

    // Filling a negative amount throws an exception
    @Test
    void fillingNegativeQuantityThrows() {
        Order order = buyOrder(10);

        assertThrows(IllegalArgumentException.class, () -> order.fill(-5));
    }

    @Test
    void negativePriceIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new Order("o1", "ACME", Side.BUY, new BigDecimal("-100.00"), 10, 1));
    }

    @Test
    void zeroQuantityIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new Order("o1", "ACME", Side.BUY, new BigDecimal("100.00"), 0, 1));
    }

    @Test
    void negativeQuantityIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new Order("o1", "ACME", Side.BUY, new BigDecimal("100.00"), -5, 1));
    }

    @Test
    void nullIdIsRejected() {
        assertThrows(NullPointerException.class, () ->
                new Order(null, "ACME", Side.BUY, new BigDecimal("100.00"), 10, 1));
    }

    @Test
    void marketOrderWithPriceIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new Order("o1", "ACME", Side.BUY, OrderType.MARKET,
                        new BigDecimal("100.00"), 10, 1));
    }

    @Test
    void limitOrderWithNullPriceIsRejected() {
        assertThrows(NullPointerException.class, () ->
                new Order("o1", "ACME", Side.BUY, OrderType.LIMIT, null, 10, 1));
    }

    @Test
    void sixArgumentConstructorWithNullPriceIsRejected() {
        assertThrows(NullPointerException.class, () ->
                new Order("o1", "ACME", Side.BUY, null, 10, 1));
    }

    @Test
    void marketOrderIsCreatedWithoutPrice() {
        Order order = new Order("o1", "ACME", Side.BUY, OrderType.MARKET, null, 10, 1);

        assertEquals(OrderType.MARKET, order.getOrderType());
        assertNull(order.getPrice());
        assertEquals(10, order.getRemainingQuantity());
    }

    @Test
    void sixArgumentConstructorCreatesLimitOrder() {
        assertEquals(OrderType.LIMIT, buyOrder(10).getOrderType());
    }

}