package io.github.jxa0988.trading.service;

import io.github.jxa0988.trading.engine.OrderType;
import io.github.jxa0988.trading.engine.Side;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class OrderServiceTest {

    // JUnit creates a new test class instance for every test, so each test gets fresh, empty books.
    private final OrderService service = new OrderService();

    @Test
    void limitOrderIntoEmptyBookRests() {
        SubmitResult result = service.submit(
                "AAPL", Side.BUY, OrderType.LIMIT, new BigDecimal("100.00"), 10);

        assertEquals(OrderStatus.RESTING, result.status());
        assertEquals(0, result.filledQuantity());
        assertEquals(10, result.remainingQuantity());
        assertTrue(result.trades().isEmpty());
    }

    @Test
    void crossingSellFillsRestingBuyAndRemovesItFromBook() {
        SubmitResult buy = service.submit(
                "AAPL", Side.BUY, OrderType.LIMIT, new BigDecimal("100.00"), 10);

        SubmitResult sell = service.submit(
                "AAPL", Side.SELL, OrderType.LIMIT, new BigDecimal("100.00"), 10);

        assertEquals(OrderStatus.FILLED, sell.status());
        assertEquals(10, sell.filledQuantity());
        assertEquals(0, sell.remainingQuantity());
        assertEquals(1, sell.trades().size());
        assertEquals(buy.orderId(), sell.trades().getFirst().buyOrderId());
        assertEquals(sell.orderId(), sell.trades().getFirst().sellOrderId());
        assertEquals(new BigDecimal("100.00"), sell.trades().getFirst().price());
        assertEquals(10, sell.trades().getFirst().quantity());

        // The buy was fully filled, so it must be gone: a second sell at the same price has nothing to match.
        SubmitResult secondSell = service.submit(
                "AAPL", Side.SELL, OrderType.LIMIT, new BigDecimal("100.00"), 10);

        assertEquals(OrderStatus.RESTING, secondSell.status());
        assertTrue(secondSell.trades().isEmpty());
    }

    @Test
    void marketOrderIntoEmptyBookIsDiscarded() {
        SubmitResult result = service.submit(
                "AAPL", Side.BUY, OrderType.MARKET, null, 10);

        assertEquals(OrderStatus.DISCARDED, result.status());
        assertEquals(0, result.filledQuantity());
        assertEquals(10, result.remainingQuantity());
        assertTrue(result.trades().isEmpty());
    }

    @Test
    void unknownSymbolIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                service.submit("XYZ", Side.BUY, OrderType.LIMIT, new BigDecimal("100.00"), 10));
    }

    @Test
    void limitOrderWithoutPriceIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                service.submit("AAPL", Side.BUY, OrderType.LIMIT, null, 10));
    }

    @Test
    void marketOrderWithPriceIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                service.submit("AAPL", Side.BUY, OrderType.MARKET, new BigDecimal("100.00"), 10));
    }
}