-- ============================================================================
-- TutoUD - Pruebas de Integridad y Vistas (Script aislado de validación)
-- Archivo: sql/tests/pruebas_integridad_y_vistas.sql
-- Nota: Las pruebas negativas (sección 2) lanzan errores esperados a propósito.
--       Ejecutar bloque por bloque en pgAdmin o psql para verificar cada regla.
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1. PRUEBAS POSITIVAS SOBRE LAS 4 VISTAS Y DATOS SEMILLA
-- ----------------------------------------------------------------------------

-- Verificar que las reservas semilla ya tienen fecha_transaccion NOT NULL
SELECT id_reserva, id_estudiante, id_horario, fecha_transaccion
FROM reservas
ORDER BY id_reserva;

-- Vista 1: filtro por materia
SELECT * FROM v_horarios_detallados
WHERE nombre_materia = 'Bases de Datos';

-- Vista 1: agregación (cantidad de horarios por tutor)
SELECT nombre_tutor, COUNT(*) AS total_horarios
FROM v_horarios_detallados
GROUP BY nombre_tutor
ORDER BY total_horarios DESC;

-- Vista 2: reporte de demanda por materia (incluye materias con 0 reservas)
SELECT * FROM v_demanda_materias;

-- Vista 3: horarios con cupo amplio (>= 5)
SELECT * FROM v_horarios_amplios;

-- Vista 4: vista pública de estudiantes (sin columna contrasena)
SELECT * FROM v_estudiantes_publico;

-- ----------------------------------------------------------------------------
-- 2. PRUEBAS NEGATIVAS DE INTEGRIDAD (ejecutar una por una; deben fallar)
-- ----------------------------------------------------------------------------

-- [ERROR ESPERADO 23514] Violación de CHECK chk_horarios_cupo (cupo_max <= 0)
-- INSERT INTO horarios (fecha, hora_inicio, hora_fin, cupo_max, id_tutor, id_materia)
-- VALUES ('2026-11-10', '10:00:00', '12:00:00', 0, 1, 1);

-- [ERROR ESPERADO 23514] Violación de CHECK chk_horarios_rango_horas (hora_fin <= hora_inicio)
-- INSERT INTO horarios (fecha, hora_inicio, hora_fin, cupo_max, id_tutor, id_materia)
-- VALUES ('2026-11-10', '14:00:00', '12:00:00', 5, 1, 1);

-- [ERROR ESPERADO 23001] Violación de FK RESTRICT fk_reservas_horario (horario con reservas activas)
-- DELETE FROM horarios WHERE id_horario = 1;

-- [ERROR ESPERADO 23502] Violación de NOT NULL en estudiantes.nombre
-- INSERT INTO estudiantes (cod_institucional, correo, contrasena)
-- VALUES (20232020777, 'prueba_nulo@ud.edu.co', 'ash123');

-- [ERROR ESPERADO 23505] Violación de UNIQUE uq_estudiantes_cod_institucional
-- INSERT INTO estudiantes (cod_institucional, nombre, correo, contrasena)
-- VALUES (20232020026, 'Duplicado', 'duplicado@ud.edu.co', 'hash999');

-- [ERROR ESPERADO 23505] Violación de UNIQUE uq_reservas_estudiante_horario (reserva duplicada)
-- INSERT INTO reservas (id_estudiante, id_horario)
-- VALUES (1, 2);

-- [ERROR ESPERADO 44000] Violación de WITH CHECK OPTION en v_horarios_amplios (cupo 3 < 5)
-- INSERT INTO v_horarios_amplios (fecha, hora_inicio, hora_fin, cupo_max, id_tutor, id_materia)
-- VALUES ('2026-11-20', '10:00:00', '12:00:00', 3, 1, 1);
