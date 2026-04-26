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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock OrderRepository     orderRepository;
    @Mock PortfolioRepository portfolioRepository;
    @Mock OrderMapper         orderMapper;
    @InjectMocks OrderService orderService;

    private PlaceOrderRequest buyRequest;

    @BeforeEach
    void setUp() {
        buyRequest = new PlaceOrderRequest();
        buyRequest.setTraderId("T001");
        buyRequest.setStock("AAPL");
        buyRequest.setSector("TECH");
        buyRequest.setQuantity(50);
        buyRequest.setSide(OrderSide.BUY);
    }

    // ── placeOrder ────────────────────────────────────────────────────────────

    @Test
    void placeOrder_buy_succeeds_whenUnderPendingLimit() {
        when(orderRepository.countByTraderIdAndStatusForUpdate("T001", OrderStatus.PENDING)).thenReturn(0L);
        Order saved = buildOrder(1L, OrderStatus.PENDING, OrderSide.BUY);
        when(orderRepository.save(any())).thenReturn(saved);
        OrderResponse expected = OrderResponse.builder().id(1L).status(OrderStatus.PENDING).build();
        when(orderMapper.toResponse(saved)).thenReturn(expected);

        OrderResponse response = orderService.placeOrder(buyRequest);

        assertThat(response.getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    void placeOrder_throwsBusinessRule_whenAlreadyThreePending() {
        when(orderRepository.countByTraderIdAndStatusForUpdate("T001", OrderStatus.PENDING)).thenReturn(3L);

        assertThatThrownBy(() -> orderService.placeOrder(buyRequest))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("3 pending");
    }

    @Test
    void placeOrder_sell_throwsBusinessRule_whenNoHoldings() {
        buyRequest.setSide(OrderSide.SELL);
        when(orderRepository.countByTraderIdAndStatusForUpdate("T001", OrderStatus.PENDING)).thenReturn(0L);
        when(portfolioRepository.findByTraderIdAndStock("T001", "AAPL")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.placeOrder(buyRequest))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("No holdings");
    }

    @Test
    void placeOrder_sell_throwsBusinessRule_whenInsufficientShares() {
        buyRequest.setSide(OrderSide.SELL);
        buyRequest.setQuantity(200);
        when(orderRepository.countByTraderIdAndStatusForUpdate("T001", OrderStatus.PENDING)).thenReturn(0L);
        Portfolio p = new Portfolio(); p.setQuantity(50);
        when(portfolioRepository.findByTraderIdAndStock("T001", "AAPL")).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> orderService.placeOrder(buyRequest))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Insufficient");
    }

    // ── fillOrder ─────────────────────────────────────────────────────────────

    @Test
    void fillOrder_buy_incrementsPortfolio() {
        Order pending = buildOrder(1L, OrderStatus.PENDING, OrderSide.BUY);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pending));
        Portfolio portfolio = buildPortfolio(100);
        when(portfolioRepository.findByTraderIdAndStock("T001", "AAPL")).thenReturn(Optional.of(portfolio));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        orderService.fillOrder(1L);

        assertThat(portfolio.getQuantity()).isEqualTo(150);   // 100 + 50
    }

    @Test
    void fillOrder_buy_createsNewPortfolioEntry_whenNoneExists() {
        Order pending = buildOrder(1L, OrderStatus.PENDING, OrderSide.BUY);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pending));
        when(portfolioRepository.findByTraderIdAndStock("T001", "AAPL")).thenReturn(Optional.empty());
        when(portfolioRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        orderService.fillOrder(1L);

        verify(portfolioRepository).save(argThat(p -> p.getQuantity() == 50));
    }

    @Test
    void fillOrder_sell_decreasesPortfolio() {
        Order sellOrder = buildOrder(2L, OrderStatus.PENDING, OrderSide.SELL);
        when(orderRepository.findById(2L)).thenReturn(Optional.of(sellOrder));
        Portfolio portfolio = buildPortfolio(100);
        when(portfolioRepository.findByTraderIdAndStock("T001", "AAPL")).thenReturn(Optional.of(portfolio));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        orderService.fillOrder(2L);

        assertThat(portfolio.getQuantity()).isEqualTo(50);    // 100 - 50
    }

    @Test
    void fillOrder_sell_throwsBusinessRule_whenInsufficientSharesAtFillTime() {
        Order sellOrder = buildOrder(2L, OrderStatus.PENDING, OrderSide.SELL);
        when(orderRepository.findById(2L)).thenReturn(Optional.of(sellOrder));
        Portfolio portfolio = buildPortfolio(10);  // only 10 shares, need 50
        when(portfolioRepository.findByTraderIdAndStock("T001", "AAPL")).thenReturn(Optional.of(portfolio));

        assertThatThrownBy(() -> orderService.fillOrder(2L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Insufficient shares at fill time");
    }

    @Test
    void fillOrder_throwsBusinessRule_whenAlreadyFilled() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(buildOrder(1L, OrderStatus.FILLED, OrderSide.BUY)));

        assertThatThrownBy(() -> orderService.fillOrder(1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("FILLED");
    }

    @Test
    void fillOrder_throwsNotFound_whenOrderMissing() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.fillOrder(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── cancelOrder ───────────────────────────────────────────────────────────

    @Test
    void cancelOrder_pending_succeeds() {
        Order pending = buildOrder(1L, OrderStatus.PENDING, OrderSide.BUY);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pending));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(orderMapper.toResponse(any())).thenReturn(
                OrderResponse.builder().status(OrderStatus.CANCELLED).build());

        OrderResponse resp = orderService.cancelOrder(1L);

        assertThat(resp.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void cancelOrder_throwsBusinessRule_whenAlreadyCancelled() {
        when(orderRepository.findById(1L)).thenReturn(
                Optional.of(buildOrder(1L, OrderStatus.CANCELLED, OrderSide.BUY)));

        assertThatThrownBy(() -> orderService.cancelOrder(1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("CANCELLED");
    }

    @Test
    void cancelOrder_throwsBusinessRule_whenAlreadyFilled() {
        when(orderRepository.findById(1L)).thenReturn(
                Optional.of(buildOrder(1L, OrderStatus.FILLED, OrderSide.BUY)));

        assertThatThrownBy(() -> orderService.cancelOrder(1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("FILLED");
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private Order buildOrder(Long id, OrderStatus status, OrderSide side) {
        Order o = Order.builder()
                .traderId("T001").stock("AAPL").sector("TECH")
                .quantity(50).side(side).status(status)
                .build();
        try {
            var f = Order.class.getDeclaredField("id");
            f.setAccessible(true);
            f.set(o, id);
        } catch (Exception e) { throw new RuntimeException(e); }
        return o;
    }

    private Portfolio buildPortfolio(int qty) {
        Portfolio p = new Portfolio();
        p.setTraderId("T001"); p.setStock("AAPL"); p.setSector("TECH"); p.setQuantity(qty);
        return p;
    }
}
