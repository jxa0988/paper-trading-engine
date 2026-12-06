package io.github.jxa0988.trading.api;

import io.github.jxa0988.trading.service.OrderService;
import io.github.jxa0988.trading.service.SubmitResult;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> submit(@Valid @RequestBody SubmitOrderRequest request) {
        SubmitResult result = orderService.submit(request.symbol(), request.side(),
                request.type(), request.price(), request.quantity());
        return ResponseEntity.status(HttpStatus.CREATED).body(OrderResponse.from(result));
    }
}