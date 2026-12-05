package io.github.jxa0988.trading.service;

public enum OrderStatus {
    FILLED,     // nothing left to fill
    RESTING,    // a limit order with quantity left, now in the book
    DISCARDED   // a market order whose unfilled remainder was dropped
}