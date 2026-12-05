
package io.github.jxa0988.trading.engine;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TradeTest {

    @Test
    void validTradeIsCreated() {
        Trade trade = new Trade(
                "BUY-001",
                "SELL-001",
                "AAPL",
                new BigDecimal("200.00"),
                10
        );

        assertEquals("BUY-001", trade.buyOrderId());
        assertEquals("SELL-001", trade.sellOrderId());
        assertEquals("AAPL", trade.symbol());
        assertEquals(new BigDecimal("200.00"), trade.price());
        assertEquals(10, trade.quantity());
    }

    @Test
    void nullBuyOrderIdIsRejected() {
        assertThrows(NullPointerException.class, () ->
                new Trade(null, "SELL-001", "AAPL",
                        new BigDecimal("200.00"), 10));
    }

    @Test
    void nullSellOrderIdIsRejected() {
        assertThrows(NullPointerException.class, () ->
                new Trade("BUY-001", null, "AAPL",
                        new BigDecimal("200.00"), 10));
    }

    @Test
    void nullSymbolIsRejected() {
        assertThrows(NullPointerException.class, () ->
                new Trade("BUY-001", "SELL-001", null,
                        new BigDecimal("200.00"), 10));
    }

    @Test
    void nullPriceIsRejected() {
        assertThrows(NullPointerException.class, () ->
                new Trade("BUY-001", "SELL-001", "AAPL",
                        null, 10));
    }

    @Test
    void zeroPriceIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new Trade("BUY-001", "SELL-001", "AAPL",
                        BigDecimal.ZERO, 10));
    }

    @Test
    void negativePriceIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new Trade("BUY-001", "SELL-001", "AAPL",
                        new BigDecimal("-200.00"), 10));
    }

    @Test
    void zeroQuantityIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new Trade("BUY-001", "SELL-001", "AAPL",
                        new BigDecimal("200.00"), 0));
    }

    @Test
    void negativeQuantityIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new Trade("BUY-001", "SELL-001", "AAPL",
                        new BigDecimal("200.00"), -5));
    }

    @Test
    void sameBuyAndSellOrderIdIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new Trade("ORDER-001", "ORDER-001", "AAPL",
                        new BigDecimal("200.00"), 10));
    }
}
