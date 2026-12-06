package io.github.jxa0988.trading.api;

import io.github.jxa0988.trading.engine.OrderType;
import io.github.jxa0988.trading.engine.Side;
import io.github.jxa0988.trading.service.OrderService;
import io.github.jxa0988.trading.service.OrderStatus;
import io.github.jxa0988.trading.service.SubmitResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    OrderService orderService;

    @Test
    void validRequestReturns201() throws Exception {
        when(orderService.submit(eq("AAPL"), eq(Side.BUY), eq(OrderType.LIMIT), any(), eq(10)))
                .thenReturn(new SubmitResult("id-1", OrderStatus.RESTING, 0, 10, List.of()));

        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"symbol":"AAPL","side":"BUY","type":"LIMIT","price":100.00,"quantity":10}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value("id-1"))
                .andExpect(jsonPath("$.status").value("RESTING"));
    }
}
