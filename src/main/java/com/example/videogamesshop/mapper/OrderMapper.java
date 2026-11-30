package com.example.videogamesshop.mapper;

import com.example.videogamesshop.dto.order.OrderItemResponse;
import com.example.videogamesshop.dto.order.OrderResponse;
import com.example.videogamesshop.entity.Order;
import com.example.videogamesshop.entity.OrderItem;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class OrderMapper {

    public OrderResponse toResponse(Order order) {
        if (order == null) {
            return null;
        }
        List<OrderItemResponse> itemResponses = order.getItems() == null
                ? List.of()
                : order.getItems().stream()
                        .map(this::toItemResponse)
                        .toList();
        return new OrderResponse(
                order.getId(),
                order.getUser().getId(),
                order.getUser().getUsername(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                order.getPaidAt(),
                itemResponses
        );
    }

    public OrderItemResponse toItemResponse(OrderItem item) {
        if (item == null) {
            return null;
        }
        return new OrderItemResponse(
                item.getId(),
                item.getGame() != null ? item.getGame().getId() : null,
                item.getGameTitle(),
                item.getUnitPrice()
        );
    }
}
