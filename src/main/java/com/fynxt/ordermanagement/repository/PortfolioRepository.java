package com.fynxt.ordermanagement.repository;

import com.fynxt.ordermanagement.entity.Portfolio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PortfolioRepository extends JpaRepository<Portfolio, Long> {

    Optional<Portfolio> findByTraderIdAndStock(String traderId, String stock);

    List<Portfolio> findByTraderId(String traderId);
}
