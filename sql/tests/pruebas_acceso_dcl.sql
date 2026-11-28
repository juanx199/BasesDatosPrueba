-- ============================================================================
-- TutoUD - Verificación y Pruebas de Acceso DCL (Script aislado)
-- Archivo: sql/tests/pruebas_acceso_dcl.sql
-- Prerrequisito: Ejecutar primero sql/tutoud.sql y sql/dcl.sql.
-- Nota: Las pruebas negativas están comentadas para no abortar ejecuciones en lote.
--       Descomentar y ejecutar cada bloque en pgAdmin para capturar evidencias.
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1. VERIFICACIÓN DE PERMISOS Y ROLES EN CATÁLOGOS DEL SISTEMA
-- ----------------------------------------------------------------------------

-- Privilegios asignados sobre tablas y vistas
SELECT grantee, table_name, privilege_type
FROM information_schema.role_table_grants
WHERE grantee IN ('usuario_app', 'usuario_reportes', 'rol_lectura')
  AND table_schema = 'public'
ORDER BY grantee, table_name, privilege_type;

-- Roles heredados por cada usuario
SELECT u.rolname AS usuario, r.rolname AS rol_heredado
FROM pg_auth_members m
JOIN pg_roles r ON m.roleid = r.oid
JOIN pg_roles u ON m.member = u.oid
WHERE u.rolname IN ('usuario_app', 'usuario_reportes')
ORDER BY u.rolname, r.rolname;

-- ----------------------------------------------------------------------------
-- 2. PRUEBAS DE ACCESO PARA usuario_app
-- ----------------------------------------------------------------------------
SET ROLE usuario_app;

-- Prueba permitida: agendar una reserva nueva sin duplicar datos semilla (y revertir con ROLLBACK)
BEGIN;
    INSERT INTO reservas (id_estudiante, id_horario) VALUES (3, 5);
    SELECT * FROM reservas WHERE id_estudiante = 3 AND id_horario = 5;
ROLLBACK;

-- Prueba permitida: consultar vista de simplificación
SELECT * FROM v_horarios_detallados;

-- [ERROR ESPERADO 42501] Prueba rechazada: intentar borrar un tutor
-- DELETE FROM tutores WHERE id_tutor = 1;

-- [ERROR ESPERADO 42501] Prueba rechazada: intentar leer la tabla administradores
-- SELECT * FROM administradores;

RESET ROLE;

-- ----------------------------------------------------------------------------
-- 3. PRUEBAS DE ACCESO PARA usuario_reportes (hereda rol_lectura)
-- ----------------------------------------------------------------------------
SET ROLE usuario_reportes;

-- Prueba permitida: consultar el reporte de demanda y la vista pública de estudiantes
SELECT * FROM v_demanda_materias;
SELECT * FROM v_estudiantes_publico;

-- [ERROR ESPERADO 42501] Prueba rechazada: intentar leer la tabla base estudiantes (contiene contraseñas)
-- SELECT * FROM estudiantes;

-- [ERROR ESPERADO 42501] Prueba rechazada: intentar insertar en reservas
-- INSERT INTO reservas (id_estudiante, id_horario) VALUES (4, 5);

RESET ROLE;
