package org.example.projeto.inventory.api;

import jakarta.validation.Valid;
import org.example.projeto.inventory.application.PlaceOrderCommand;
import org.example.projeto.inventory.application.PlaceOrderService;
import org.example.projeto.inventory.domain.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory/orders")
public class OrderController {

    private final PlaceOrderService placeOrderService;

    public OrderController(PlaceOrderService placeOrderService) {
        this.placeOrderService = placeOrderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse place(@Valid @RequestBody PlaceOrderRequest request) {
        var lines = request.items().stream()
                .map(item -> new PlaceOrderCommand.OrderLine(item.productId(), item.quantity()))
                .toList();
        Order order = placeOrderService.place(new PlaceOrderCommand(lines));
        return OrderResponse.from(order);
    }
}
