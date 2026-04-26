package com.fynxt.ordermanagement.service;

import com.fynxt.ordermanagement.dto.OrderResponse;
import com.fynxt.ordermanagement.dto.PlaceOrderRequest;
import com.fynxt.ordermanagement.entity.Order;
import com.fynxt.ordermanagement.entity.OrderSide;
import com.fynxt.ordermanagement.entity.OrderStatus;
import com.fynxt.ordermanagement.entity.Portfolio;
import com.fynxt.ordermanagement.exception.BusinessRuleException;
import com.fynxt.ordermanagement.exception.ResourceNotFoundException;
import com.fynxt.ordermanagement.mapper.OrderMapper;
import com.fynxt.ordermanagement.repository.OrderRepository;
import com.fynxt.ordermanagement.repository.PortfolioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private static final int MAX_PENDING_ORDERS = 3;

    private final OrderRepository orderRepository;
    private final PortfolioRepository portfolioRepository;
    private final OrderMapper orderMapper;

    @Transactional
    public OrderResponse placeOrder(PlaceOrderRequest request) {
        log.info("Placing {} order for trader={} stock={} qty={}",
                request.getSide(), request.getTraderId(), request.getStock(), request.getQuantity());

        long pendingCount = orderRepository
                .countByTraderIdAndStatusForUpdate(request.getTraderId(), OrderStatus.PENDING);

        if (pendingCount >= MAX_PENDING_ORDERS) {
            throw new BusinessRuleException(
                    "Trader " + request.getTraderId() + " already has " + MAX_PENDING_ORDERS
                            + " pending orders. Cancel or fill an existing order first.");
        }

        if (request.getSide() == OrderSide.SELL) {
            Portfolio position = portfolioRepository
                    .findByTraderIdAndStock(request.getTraderId(), request.getStock())
                    .orElseThrow(() -> new BusinessRuleException(
                            "No holdings found for stock " + request.getStock()
                                    + " — cannot SELL what you don't own."));

            if (position.getQuantity() < request.getQuantity()) {
                throw new BusinessRuleException(
                        "Insufficient shares: have " + position.getQuantity()
                                + ", tried to SELL " + request.getQuantity());
            }
        }

        Order order = Order.builder()
                .traderId(request.getTraderId())
                .stock(request.getStock())
                .sector(request.getSector())
                .quantity(request.getQuantity())
                .side(request.getSide())
                .status(OrderStatus.PENDING)
                .build();

        Order saved = orderRepository.save(order);
        log.info("Order created id={}", saved.getId());
        return orderMapper.toResponse(saved);
    }

    @Transactional
    public OrderResponse fillOrder(Long orderId) {
        log.info("Filling order id={}", orderId);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: id=" + orderId));

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new BusinessRuleException(
                    "Order " + orderId + " is " + order.getStatus() + " and cannot be filled. "
                            + "Only PENDING orders may be filled.");
        }

        Portfolio portfolio = portfolioRepository
                .findByTraderIdAndStock(order.getTraderId(), order.getStock())
                .orElse(null);

        if (order.getSide() == OrderSide.BUY) {
            if (portfolio == null) {
                portfolio = new Portfolio();
                portfolio.setTraderId(order.getTraderId());
                portfolio.setStock(order.getStock());
                portfolio.setSector(order.getSector());
                portfolio.setQuantity(order.getQuantity());
            } else {
                portfolio.setQuantity(portfolio.getQuantity() + order.getQuantity());
            }
        } else {
            if (portfolio == null || portfolio.getQuantity() < order.getQuantity()) {
                int held = portfolio == null ? 0 : portfolio.getQuantity();
                throw new BusinessRuleException(
                        "Insufficient shares at fill time: have " + held
                                + ", need " + order.getQuantity());
            }
            portfolio.setQuantity(portfolio.getQuantity() - order.getQuantity());
        }

        portfolioRepository.save(portfolio);
        order.setStatus(OrderStatus.FILLED);
        orderRepository.save(order);

        log.info("Order {} filled.", orderId);
        return orderMapper.toResponse(order);
    }

    @Transactional
    public OrderResponse cancelOrder(Long orderId) {
        log.info("Cancelling order id={}", orderId);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: id=" + orderId));

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new BusinessRuleException(
                    "Order " + orderId + " is " + order.getStatus() + " and cannot be cancelled. "
                            + "Only PENDING orders may be cancelled.");
        }

        order.setStatus(OrderStatus.CANCELLED);
        orderRepository.save(order);

        log.info("Order {} cancelled.", orderId);
        return orderMapper.toResponse(order);
    }
}
