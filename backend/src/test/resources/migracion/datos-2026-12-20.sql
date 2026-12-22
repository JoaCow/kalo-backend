-- Datos de ejemplo con la forma que tenían el 2026-12-20 (ver esquema-2026-12-20.sql): todo del usuario 1, con una
-- comida que viene de un producto del catálogo propio.
INSERT INTO productos_propios (usuario_id, codigo_barras, nombre, kcal_por_100_gramos, porcion_gramos)
    VALUES (1, '7861000000017', 'Avena', 389, 40), (1, '7861000000024', 'Agua', 0, NULL);
INSERT INTO comidas (usuario_id, nombre, kcal_por_100_gramos, gramos, consumida_en, codigo_barras)
    VALUES (1, 'Avena con leche', 389, 40, '2026-12-19 08:00', '7861000000017'), (1, 'Arroz', 130, 150, '2026-12-19 13:00', NULL);
