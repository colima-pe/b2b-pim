-- Catálogo de b2b-pim. Flyway lo aplica en el esquema pim.

CREATE TABLE brand (
    id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name   VARCHAR(80) NOT NULL UNIQUE,
    active BOOLEAN     NOT NULL DEFAULT TRUE
);

CREATE TABLE category (
    id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(80) NOT NULL UNIQUE
);

CREATE TABLE product (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sku          VARCHAR(30)    NOT NULL UNIQUE,
    name         VARCHAR(150)   NOT NULL,
    description  VARCHAR(500),
    brand_id     BIGINT         NOT NULL REFERENCES brand (id),
    category_id  BIGINT         NOT NULL REFERENCES category (id),
    unit         VARCHAR(60)    NOT NULL,                                  -- presentación de venta
    price        NUMERIC(10, 2) NOT NULL CHECK (price >= 0),               -- soles, con IGV
    min_quantity INTEGER        NOT NULL DEFAULT 1 CHECK (min_quantity >= 1),
    stock        INTEGER        NOT NULL DEFAULT 0 CHECK (stock >= 0),
    image_url    VARCHAR(500),
    active       BOOLEAN        NOT NULL DEFAULT TRUE
);

CREATE INDEX product_brand_name_idx ON product (brand_id, name);
CREATE INDEX product_category_idx ON product (category_id);
