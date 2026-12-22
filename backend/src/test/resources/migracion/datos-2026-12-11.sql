-- Datos de ejemplo con la forma que tenían el 2026-12-11 (ver esquema-2026-12-11.sql).
INSERT INTO productos_propios (codigo_barras, nombre, kcal_por_100_gramos) VALUES ('7861000000017', 'Avena', 389);
INSERT INTO comidas (nombre, kcal_por_100_gramos, gramos, consumida_en) VALUES ('Arroz', 130, 150, '2026-12-10 13:00');
INSERT INTO registros_peso (kilos, fecha) VALUES (72.5, '2026-12-10');
INSERT INTO ajustes (id, meta_kcal_diaria, modificado_en) VALUES (1, 2100, '2026-12-10 08:00');
INSERT INTO rutinas (nombre) VALUES ('Piernas');
INSERT INTO ejercicios (rutina_id, nombre, series, repeticiones)
    VALUES ((SELECT id FROM rutinas), 'Sentadilla', 4, 10), ((SELECT id FROM rutinas), 'Press  Banca', 3, 8);
INSERT INTO series_realizadas (ejercicio, ejercicio_nombre, kilos, repeticiones, realizada_en) VALUES
    ('sentadilla', 'SENTADILLA', 60, 10, '2026-12-10 18:00'),
    ('sentadilla', 'sentadilla', 62.5, 10, '2026-12-11 18:00'),
    ('dominadas', 'Dominadas', 0, 8, '2026-12-11 18:30');
