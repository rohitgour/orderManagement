-- ============================================================
-- schema.sql  –  Order Booking & Portfolio API
-- ============================================================
-- Designed for H2 (dev).  For PostgreSQL remove the H2-specific
-- AUTO_INCREMENT syntax and use SERIAL / GENERATED ALWAYS AS IDENTITY.
-- ============================================================

CREATE TABLE IF NOT EXISTS orders (
    id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    trader_id   VARCHAR(50)  NOT NULL,
    stock       VARCHAR(20)  NOT NULL,
    sector      VARCHAR(50)  NOT NULL,
    quantity    INT          NOT NULL CHECK (quantity > 0),
    side        VARCHAR(10)  NOT NULL CHECK (side IN ('BUY', 'SELL')),
    status      VARCHAR(20)  NOT NULL CHECK (status IN ('PENDING', 'FILLED', 'CANCELLED')),
    created_at  TIMESTAMP    NOT NULL
);

-- Fast lookups by trader + status (the hot path for the pending-count check)
CREATE INDEX IF NOT EXISTS idx_orders_trader_status ON orders (trader_id, status);

CREATE TABLE IF NOT EXISTS portfolio (
    id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    trader_id   VARCHAR(50)  NOT NULL,
    stock       VARCHAR(20)  NOT NULL,
    sector      VARCHAR(50)  NOT NULL,
    quantity    INT          NOT NULL CHECK (quantity >= 0),

    -- Enforces one row per (trader, stock) pair at the DB level
    CONSTRAINT uq_portfolio_trader_stock UNIQUE (trader_id, stock)
);

CREATE INDEX IF NOT EXISTS idx_portfolio_trader ON portfolio (trader_id);
