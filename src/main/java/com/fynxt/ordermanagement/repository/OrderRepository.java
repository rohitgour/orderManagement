package com.fynxt.ordermanagement.repository;

import com.fynxt.ordermanagement.entity.Order;
import com.fynxt.ordermanagement.entity.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    /**
     * Counts PENDING orders for a trader.
     * Uses a PESSIMISTIC_WRITE lock so that concurrent transactions are
     * serialized at the DB level — prevents two threads from both reading
     * count = 2 and both inserting a 3rd order, violating the limit of 3.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT COUNT(o) FROM Order o WHERE o.traderId = :traderId AND o.status = :status")
    long countByTraderIdAndStatusForUpdate(@Param("traderId") String traderId,
                                           @Param("status") OrderStatus status);

    List<Order> findByTraderId(String traderId);
}
