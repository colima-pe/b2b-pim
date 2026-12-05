-- One reservation per order; the order id makes every operation idempotent
CREATE TABLE stock_reservation (
    order_id   VARCHAR(15) PRIMARY KEY,
    site_id    BIGINT REFERENCES site (id),                  -- null when released before reserving
    status     VARCHAR(10) NOT NULL CHECK (status IN ('RESERVED', 'COMMITTED', 'RELEASED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE reservation_line (
    order_id   VARCHAR(15)    NOT NULL REFERENCES stock_reservation (order_id),
    product_id BIGINT         NOT NULL REFERENCES product (id),
    quantity   INTEGER        NOT NULL CHECK (quantity >= 1),
    unit_price NUMERIC(10, 2) NOT NULL,
    PRIMARY KEY (order_id, product_id)
);
