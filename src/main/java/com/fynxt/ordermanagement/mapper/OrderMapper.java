package com.fynxt.ordermanagement.mapper;

import com.fynxt.ordermanagement.dto.OrderResponse;
import com.fynxt.ordermanagement.entity.Order;
import org.springframework.stereotype.Component;

/**
 * Maps Order entities to OrderResponse DTOs.
 * Keeps conversion logic out of both the entity and the service layer.
 */
@Component
public class OrderMapper {

    public OrderResponse toResponse(Order order) {
        return OrderResponse.builder()
                .id(order.getId())
                .traderId(order.getTraderId())
                .stock(order.getStock())
                .sector(order.getSector())
                .quantity(order.getQuantity())
                .side(order.getSide())
                .status(order.getStatus())
                .createdAt(order.getCreatedAt())
                .build();
    }
}
