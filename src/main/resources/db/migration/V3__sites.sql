-- Stock moves from product to each Colima site
CREATE TABLE site (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name         VARCHAR(80) NOT NULL UNIQUE,
    country_code VARCHAR(2)  NOT NULL CHECK (country_code ~ '^[A-Z]{2}$')
);

CREATE TABLE site_stock (
    site_id    BIGINT  NOT NULL REFERENCES site (id),
    product_id BIGINT  NOT NULL REFERENCES product (id),
    stock      INTEGER NOT NULL DEFAULT 0 CHECK (stock >= 0),
    PRIMARY KEY (site_id, product_id)
);

CREATE INDEX site_stock_product_idx ON site_stock (product_id);

-- Demo sites
INSERT INTO site (name, country_code) VALUES ('Lima', 'PE');
INSERT INTO site (name, country_code) VALUES ('Barranca', 'PE');

-- Barranca keeps the current stock
INSERT INTO site_stock (site_id, product_id, stock)
SELECT s.id, p.id, p.stock FROM site s CROSS JOIN product p WHERE s.name = 'Barranca';

-- Lima has no agriculture products
INSERT INTO site_stock (site_id, product_id, stock)
SELECT s.id, p.id, p.stock * 2
FROM site s CROSS JOIN product p
WHERE s.name = 'Lima' AND p.sku NOT LIKE 'AGR-%';

ALTER TABLE product DROP COLUMN stock;
