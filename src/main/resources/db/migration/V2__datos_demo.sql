-- Datos de demostración. Marcas y productos ficticios.

INSERT INTO brand (name, active) VALUES
    ('Cumbre', TRUE),
    ('Ferrum', TRUE),
    ('TuboAndes', TRUE),
    ('CampoVerde', TRUE),
    ('Marca Retirada', FALSE);

INSERT INTO category (name) VALUES
    ('Cemento'),
    ('Fierro'),
    ('Tubería'),
    ('Agricultura');

INSERT INTO product (sku, name, description, brand_id, category_id, unit, price, min_quantity, stock, active)
SELECT v.sku, v.name, v.description, b.id, c.id, v.unit, v.price, v.min_quantity, v.stock, v.active
FROM (VALUES
    ('CEM-001', 'Cemento Portland Tipo I', 'Cemento de uso general en obra.', 'Cumbre',         'Cemento',     'bolsa 42.5 kg', 29.50, 10, 500, TRUE),
    ('CEM-002', 'Cemento antisalitre',     NULL,                              'Cumbre',         'Cemento',     'bolsa 42.5 kg', 33.00, 10, 120, TRUE),
    ('FIE-001', 'Fierro corrugado 1/2"',   NULL,                              'Ferrum',         'Fierro',      'varilla 9 m',   42.80, 20, 300, TRUE),
    ('FIE-002', 'Fierro corrugado 3/8"',   NULL,                              'Ferrum',         'Fierro',      'varilla 9 m',   24.90, 20,   0, TRUE),
    ('TUB-001', 'Tubo PVC desagüe 4"',     NULL,                              'TuboAndes',      'Tubería',     'tubo 3 m',      27.60,  5,  80, TRUE),
    ('TUB-002', 'Tubo PVC agua 1/2"',      NULL,                              'TuboAndes',      'Tubería',     'tubo 5 m',      12.40, 10, 210, TRUE),
    ('AGR-001', 'Manguera de riego 1"',    'Manguera para riego de campo.',   'CampoVerde',     'Agricultura', 'rollo 100 m',   96.00,  2,  40, TRUE),
    ('AGR-002', 'Malla raschel 65 %',      NULL,                              'CampoVerde',     'Agricultura', 'rollo 100 m',  310.00,  1,   1, TRUE),
    ('TUB-003', 'Tubo PVC descontinuado',  'Producto inactivo.',              'TuboAndes',      'Tubería',     'tubo 3 m',      10.00,  1,  15, FALSE),
    ('RET-001', 'Producto de marca retirada', 'Marca inactiva.',              'Marca Retirada', 'Fierro',      'unidad',         5.00,  1,  50, TRUE)
) AS v (sku, name, description, brand, category, unit, price, min_quantity, stock, active)
JOIN brand b ON b.name = v.brand
JOIN category c ON c.name = v.category;
