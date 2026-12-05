package io.github.jxa0988.trading.engine;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OrderBookTest {

    private Order order(String id, Side side, String price,
                        int quantity, long seq) {
        return new Order(
                id,
                "AAPL",
                side,
                new BigDecimal(price),
                quantity,
                seq
        );
    }

    private Order marketOrder(String id, Side side, int quantity, long seq) {
        return new Order(id, "AAPL", side, OrderType.MARKET, null, quantity, seq);
    }

    // Priority queue tests
    @Test
    void bestBidIsHighestPrice() {
        OrderBook book = new OrderBook("AAPL");

        Order lowBid = order("BID-1", Side.BUY, "99.00", 10, 1);
        Order highBid = order("BID-2", Side.BUY, "101.00", 10, 2);

        book.submit(lowBid);
        book.submit(highBid);

        assertEquals(highBid, book.peekBestBid().orElseThrow());
    }

    @Test
    void bestAskIsLowestPrice() {
        OrderBook book = new OrderBook("AAPL");

        Order highAsk = order("ASK-1", Side.SELL, "105.00", 10, 1);
        Order lowAsk = order("ASK-2", Side.SELL, "100.00", 10, 2);

        book.submit(highAsk);
        book.submit(lowAsk);

        assertEquals(lowAsk, book.peekBestAsk().orElseThrow());
    }

    @Test
    void bidsWithSamePriceUseLowestSequenceNumberFirst() {
        OrderBook book = new OrderBook("AAPL");

        Order laterBid = order("BID-2", Side.BUY, "100.00", 10, 2);
        Order earlierBid = order("BID-1", Side.BUY, "100.00", 10, 1);

        book.submit(laterBid);
        book.submit(earlierBid);

        assertEquals(earlierBid, book.peekBestBid().orElseThrow());
    }

    @Test
    void asksWithSamePriceUseLowestSequenceNumberFirst() {
        OrderBook book = new OrderBook("AAPL");

        Order laterAsk = order("ASK-2", Side.SELL, "105.00", 10, 2);
        Order earlierAsk = order("ASK-1", Side.SELL, "105.00", 10, 1);

        book.submit(laterAsk);
        book.submit(earlierAsk);

        assertEquals(earlierAsk, book.peekBestAsk().orElseThrow());
    }

    @Test
    void newOrderBookHasNoBestBidOrAsk() {
        OrderBook book = new OrderBook("AAPL");

        assertTrue(book.peekBestBid().isEmpty());
        assertTrue(book.peekBestAsk().isEmpty());
    }

    @Test
    void rejectsOrderWithDifferentSymbol() {
        OrderBook book = new OrderBook("AAPL");

        Order microsoftOrder = new Order(
                "MSFT-1",
                "MSFT",
                Side.BUY,
                new BigDecimal("100.00"),
                10,
                1
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> book.submit(microsoftOrder)
        );

        assertTrue(book.peekBestBid().isEmpty());
        assertTrue(book.peekBestAsk().isEmpty());
    }


    // Matching tests
    @Test
    void incomingBuyMatchesRestingSell() {
        OrderBook book = new OrderBook("AAPL");

        Order sell = order("SELL-1", Side.SELL, "100.00", 10, 1);
        Order buy = order("BUY-1", Side.BUY, "105.00", 10, 2);

        book.submit(sell);
        List<Trade> trades = book.submit(buy);

        assertEquals(1, trades.size());

        Trade trade = trades.get(0);

        assertEquals("BUY-1", trade.buyOrderId());
        assertEquals("SELL-1", trade.sellOrderId());
        assertEquals(new BigDecimal("100.00"), trade.price());
        assertEquals(10, trade.quantity());

        assertTrue(buy.isFilled());
        assertTrue(sell.isFilled());
        assertTrue(book.peekBestAsk().isEmpty());
    }

    @Test
    void incomingSellMatchesRestingBuy() {
        OrderBook book = new OrderBook("AAPL");

        Order buy = order("BUY-1", Side.BUY, "105.00", 10, 1);
        Order sell = order("SELL-1", Side.SELL, "100.00", 10, 2);

        book.submit(buy);
        List<Trade> trades = book.submit(sell);

        assertEquals(1, trades.size());

        Trade trade = trades.get(0);

        assertEquals("BUY-1", trade.buyOrderId());
        assertEquals("SELL-1", trade.sellOrderId());
        assertEquals(new BigDecimal("105.00"), trade.price());
        assertEquals(10, trade.quantity());

        assertTrue(buy.isFilled());
        assertTrue(sell.isFilled());
        assertTrue(book.peekBestBid().isEmpty());
    }

    @Test
    void partialFillLeavesRemainingQuantityOnRestingOrder() {
        OrderBook book = new OrderBook("AAPL");

        Order sell = order("SELL-1", Side.SELL, "100.00", 10, 1);
        Order buy = order("BUY-1", Side.BUY, "105.00", 4, 2);

        book.submit(sell);
        List<Trade> trades = book.submit(buy);

        assertEquals(1, trades.size());
        assertEquals(4, trades.get(0).quantity());

        assertTrue(buy.isFilled());
        assertEquals(6, sell.getRemainingQuantity());

        assertEquals(sell, book.peekBestAsk().orElseThrow());
    }

    @Test
    void incomingOrderMatchesMultipleRestingOrders() {
        OrderBook book = new OrderBook("AAPL");

        // Submit the worse price first.
        Order secondSell = order("SELL-2", Side.SELL, "101.00", 5, 2);
        Order firstSell = order("SELL-1", Side.SELL, "100.00", 5, 1);
        Order buy = order("BUY-1", Side.BUY, "105.00", 10, 3);

        book.submit(secondSell);
        book.submit(firstSell);

        List<Trade> trades = book.submit(buy);

        assertEquals(2, trades.size());

        assertEquals("SELL-1", trades.get(0).sellOrderId());
        assertEquals(new BigDecimal("100.00"), trades.get(0).price());
        assertEquals(5, trades.get(0).quantity());

        assertEquals("SELL-2", trades.get(1).sellOrderId());
        assertEquals(new BigDecimal("101.00"), trades.get(1).price());
        assertEquals(5, trades.get(1).quantity());

        assertTrue(buy.isFilled());
        assertTrue(firstSell.isFilled());
        assertTrue(secondSell.isFilled());
        assertTrue(book.peekBestAsk().isEmpty());
    }

    @Test
    void nonCrossingOrderRestsInTheBook() {
        OrderBook book = new OrderBook("AAPL");

        Order sell = order("SELL-1", Side.SELL, "105.00", 10, 1);
        Order buy = order("BUY-1", Side.BUY, "100.00", 10, 2);

        book.submit(sell);
        List<Trade> trades = book.submit(buy);

        assertTrue(trades.isEmpty());

        assertEquals(buy, book.peekBestBid().orElseThrow());
        assertEquals(sell, book.peekBestAsk().orElseThrow());

        assertEquals(10, buy.getRemainingQuantity());
        assertEquals(10, sell.getRemainingQuantity());
    }

    @Test
    void partiallyFilledIncomingOrderRestsWithRemainingQuantity() {
        OrderBook book = new OrderBook("AAPL");

        Order sell = order("SELL-1", Side.SELL, "100.00", 4, 1);
        Order buy = order("BUY-1", Side.BUY, "105.00", 10, 2);

        book.submit(sell);
        List<Trade> trades = book.submit(buy);

        assertEquals(1, trades.size());
        assertEquals(4, trades.get(0).quantity());

        assertTrue(sell.isFilled());
        assertEquals(6, buy.getRemainingQuantity());
        assertFalse(buy.isFilled());

        assertEquals(buy, book.peekBestBid().orElseThrow());
        assertTrue(book.peekBestAsk().isEmpty());
    }

    @Test
    void samePriceOrdersMatchInSequenceNumberOrder() {
        OrderBook book = new OrderBook("AAPL");

        Order laterSell = order("SELL-2", Side.SELL, "100.00", 10, 2);
        Order earlierSell = order("SELL-1", Side.SELL, "100.00", 10, 1);

        book.submit(laterSell);
        book.submit(earlierSell);

        Order buy = order("BUY-1", Side.BUY, "100.00", 5, 3);

        List<Trade> trades = book.submit(buy);

        assertEquals(1, trades.size());

        Trade trade = trades.get(0);

        assertEquals("SELL-1", trade.sellOrderId());
        assertEquals(5, trade.quantity());

        assertTrue(buy.isFilled());
        assertEquals(5, earlierSell.getRemainingQuantity());
        assertEquals(10, laterSell.getRemainingQuantity());

        assertEquals(earlierSell, book.peekBestAsk().orElseThrow());
    }

    @Test
    void sweepStopsWhenNextAskExceedsBuyLimitPrice() {
        OrderBook book = new OrderBook("AAPL");

        Order secondSell = order("SELL-2", Side.SELL, "101.00", 5, 2);
        Order firstSell = order("SELL-1", Side.SELL, "100.00", 5, 1);

        book.submit(secondSell);
        book.submit(firstSell);

        Order buy = order("BUY-1", Side.BUY, "100.50", 10, 3);

        List<Trade> trades = book.submit(buy);

        assertEquals(1, trades.size());

        Trade trade = trades.get(0);

        assertEquals("SELL-1", trade.sellOrderId());
        assertEquals(new BigDecimal("100.00"), trade.price());
        assertEquals(5, trade.quantity());

        assertTrue(firstSell.isFilled());
        assertEquals(5, secondSell.getRemainingQuantity());

        assertEquals(5, buy.getRemainingQuantity());
        assertFalse(buy.isFilled());

        assertEquals(buy, book.peekBestBid().orElseThrow());
        assertEquals(secondSell, book.peekBestAsk().orElseThrow());
    }

    // Duplicate ID test
    @Test
    void rejectsDuplicateOrderIdWithoutChangingBook() {
        OrderBook book = new OrderBook("AAPL");

        Order firstOrder = order("ORDER-001", Side.SELL, "100.00", 10, 1);
        Order duplicateOrder = order("ORDER-001", Side.BUY, "105.00", 10, 2);

        book.submit(firstOrder);

        assertThrows(
                IllegalArgumentException.class,
                () -> book.submit(duplicateOrder)
        );

        assertEquals(firstOrder, book.peekBestAsk().orElseThrow());
        assertTrue(book.peekBestBid().isEmpty());

        assertEquals(10, firstOrder.getRemainingQuantity());
        assertEquals(10, duplicateOrder.getRemainingQuantity());
    }

    @Test
    void cancelsRestingBuyOrder() {
        OrderBook book = new OrderBook("AAPL");

        Order buy = order("BUY-1", Side.BUY, "100.00", 10, 1);

        book.submit(buy);

        boolean cancelled = book.cancel("BUY-1");

        assertTrue(cancelled);
        assertTrue(book.peekBestBid().isEmpty());
    }

    @Test
    void cancelsRestingSellOrder() {
        OrderBook book = new OrderBook("AAPL");

        Order sell = order("SELL-1", Side.SELL, "105.00", 10, 1);

        book.submit(sell);

        boolean cancelled = book.cancel("SELL-1");

        assertTrue(cancelled);
        assertTrue(book.peekBestAsk().isEmpty());
    }

    @Test
    void returnsFalseWhenCancellingUnknownOrder() {
        OrderBook book = new OrderBook("AAPL");

        boolean cancelled = book.cancel("UNKNOWN-1");

        assertFalse(cancelled);
        assertTrue(book.peekBestBid().isEmpty());
        assertTrue(book.peekBestAsk().isEmpty());
    }

    @Test
    void returnsFalseWhenCancellingFilledOrder() {
        OrderBook book = new OrderBook("AAPL");

        Order sell = order("SELL-1", Side.SELL, "100.00", 10, 1);
        Order buy = order("BUY-1", Side.BUY, "105.00", 10, 2);

        book.submit(sell);
        book.submit(buy);

        boolean cancelled = book.cancel("SELL-1");

        assertFalse(cancelled);
        assertTrue(sell.isFilled());
        assertTrue(book.peekBestAsk().isEmpty());
    }

    @Test
    void returnsFalseWhenCancellingOrderTwice() {
        OrderBook book = new OrderBook("AAPL");

        Order buy = order("BUY-1", Side.BUY, "100.00", 10, 1);

        book.submit(buy);

        boolean firstCancellation = book.cancel("BUY-1");
        boolean secondCancellation = book.cancel("BUY-1");

        assertTrue(firstCancellation);
        assertFalse(secondCancellation);
        assertTrue(book.peekBestBid().isEmpty());
    }

    @Test
    void cancellingOrderBelowTopOfQueueDoesNotRemoveBestBid() {
        OrderBook book = new OrderBook("AAPL");

        Order firstBuy = order("BUY-1", Side.BUY, "100.00", 10, 1);
        Order secondBuy = order("BUY-2", Side.BUY, "99.00", 10, 2);

        book.submit(firstBuy);
        book.submit(secondBuy);

        boolean cancelled = book.cancel("BUY-2");

        assertTrue(cancelled);
        assertEquals(firstBuy, book.peekBestBid().orElseThrow());
        assertEquals(10, firstBuy.getRemainingQuantity());

        boolean secondCancellation = book.cancel("BUY-1");

        assertTrue(secondCancellation);
        assertTrue(book.peekBestBid().isEmpty());
    }

    @Test
    void cancelsPartiallyFilledOrder() {
        OrderBook book = new OrderBook("AAPL");

        Order sell = order("SELL-1", Side.SELL, "100.00", 10, 1);
        Order buy = order("BUY-1", Side.BUY, "105.00", 4, 2);

        book.submit(sell);
        book.submit(buy);

        assertEquals(6, sell.getRemainingQuantity());

        boolean cancelled = book.cancel("SELL-1");

        assertTrue(cancelled);
        assertTrue(book.peekBestAsk().isEmpty());
        assertEquals(6, sell.getRemainingQuantity());
    }

    @Test
    void cancelledOrderCannotBeMatched() {
        OrderBook book = new OrderBook("AAPL");

        Order sell = order("SELL-1", Side.SELL, "100.00", 10, 1);

        book.submit(sell);

        boolean cancelled = book.cancel("SELL-1");

        assertTrue(cancelled);

        Order buy = order("BUY-1", Side.BUY, "105.00", 10, 2);

        List<Trade> trades = book.submit(buy);

        assertTrue(trades.isEmpty());
        assertFalse(buy.isFilled());
        assertEquals(10, buy.getRemainingQuantity());

        assertEquals(buy, book.peekBestBid().orElseThrow());
        assertTrue(book.peekBestAsk().isEmpty());
    }

    @Test
    void rejectsNullOrderIdWhenCancelling() {
        OrderBook book = new OrderBook("AAPL");

        assertThrows(
                NullPointerException.class,
                () -> book.cancel(null)
        );
    }

    @Test
    void rejectsReusingCancelledOrderId() {
        OrderBook book = new OrderBook("AAPL");

        Order firstBuy = order("BUY-1", Side.BUY, "100.00", 10, 1);

        book.submit(firstBuy);
        assertTrue(book.cancel("BUY-1"));

        Order replacementBuy = order("BUY-1", Side.BUY, "99.00", 10, 2);

        assertThrows(
                IllegalArgumentException.class,
                () -> book.submit(replacementBuy)
        );

        assertTrue(book.peekBestBid().isEmpty());
    }

    // Market order tests
    @Test
    void marketBuyFillsCompletelyAgainstRestingSell() {
        OrderBook book = new OrderBook("AAPL");

        Order sell = order("SELL-1", Side.SELL, "100.00", 10, 1);
        Order buy = marketOrder("BUY-1", Side.BUY, 10, 2);

        book.submit(sell);
        List<Trade> trades = book.submit(buy);

        assertEquals(1, trades.size());
        assertEquals("BUY-1", trades.get(0).buyOrderId());
        assertEquals("SELL-1", trades.get(0).sellOrderId());
        assertEquals(new BigDecimal("100.00"), trades.get(0).price());
        assertEquals(10, trades.get(0).quantity());

        assertTrue(buy.isFilled());
        assertTrue(sell.isFilled());
        assertTrue(book.peekBestAsk().isEmpty());
        assertTrue(book.peekBestBid().isEmpty());
    }

    @Test
    void marketBuySweepsMultiplePriceLevels() {
        OrderBook book = new OrderBook("AAPL");

        // Submit the worse price first.
        Order secondSell = order("SELL-2", Side.SELL, "101.00", 5, 2);
        Order firstSell = order("SELL-1", Side.SELL, "100.00", 5, 1);
        Order buy = marketOrder("BUY-1", Side.BUY, 10, 3);

        book.submit(secondSell);
        book.submit(firstSell);

        List<Trade> trades = book.submit(buy);

        assertEquals(2, trades.size());

        assertEquals("SELL-1", trades.get(0).sellOrderId());
        assertEquals(new BigDecimal("100.00"), trades.get(0).price());
        assertEquals(5, trades.get(0).quantity());

        assertEquals("SELL-2", trades.get(1).sellOrderId());
        assertEquals(new BigDecimal("101.00"), trades.get(1).price());
        assertEquals(5, trades.get(1).quantity());

        assertTrue(buy.isFilled());
        assertTrue(book.peekBestAsk().isEmpty());
    }

    @Test
    void marketBuyLargerThanBookIsPartiallyFilledAndRemainderDiscarded() {
        OrderBook book = new OrderBook("AAPL");

        Order sell = order("SELL-1", Side.SELL, "100.00", 5, 1);
        Order buy = marketOrder("BUY-1", Side.BUY, 10, 2);

        book.submit(sell);
        List<Trade> trades = book.submit(buy);

        assertEquals(1, trades.size());
        assertEquals(5, trades.get(0).quantity());

        assertTrue(sell.isFilled());
        assertFalse(buy.isFilled());
        assertEquals(5, buy.getRemainingQuantity());

        // The unfilled part is discarded, never rested.
        assertTrue(book.peekBestBid().isEmpty());
        assertTrue(book.peekBestAsk().isEmpty());
    }

    @Test
    void discardedMarketOrderCannotBeCancelled() {
        OrderBook book = new OrderBook("AAPL");

        Order sell = order("SELL-1", Side.SELL, "100.00", 5, 1);
        Order buy = marketOrder("BUY-1", Side.BUY, 10, 2);

        book.submit(sell);
        book.submit(buy);

        assertFalse(book.cancel("BUY-1"));
    }

    @Test
    void marketOrderIntoEmptyBookProducesNoTradesAndDoesNotRest() {
        OrderBook book = new OrderBook("AAPL");

        Order buy = marketOrder("BUY-1", Side.BUY, 10, 1);

        List<Trade> trades = book.submit(buy);

        assertTrue(trades.isEmpty());
        assertEquals(10, buy.getRemainingQuantity());
        assertTrue(book.peekBestBid().isEmpty());
        assertTrue(book.peekBestAsk().isEmpty());
    }

    @Test
    void marketSellMatchesRestingBuyAtRestingPrice() {
        OrderBook book = new OrderBook("AAPL");

        Order buy = order("BUY-1", Side.BUY, "100.00", 10, 1);
        Order sell = marketOrder("SELL-1", Side.SELL, 4, 2);

        book.submit(buy);
        List<Trade> trades = book.submit(sell);

        assertEquals(1, trades.size());
        assertEquals("BUY-1", trades.get(0).buyOrderId());
        assertEquals("SELL-1", trades.get(0).sellOrderId());
        assertEquals(new BigDecimal("100.00"), trades.get(0).price());
        assertEquals(4, trades.get(0).quantity());

        assertTrue(sell.isFilled());
        assertEquals(6, buy.getRemainingQuantity());
        assertEquals(buy, book.peekBestBid().orElseThrow());
    }

    @Test
    void rejectsReusingMarketOrderId() {
        OrderBook book = new OrderBook("AAPL");

        book.submit(marketOrder("ORDER-1", Side.BUY, 10, 1));

        Order reused = order("ORDER-1", Side.BUY, "100.00", 10, 2);

        assertThrows(
                IllegalArgumentException.class,
                () -> book.submit(reused)
        );

        assertTrue(book.peekBestBid().isEmpty());
    }
}
