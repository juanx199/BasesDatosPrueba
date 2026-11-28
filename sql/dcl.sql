-- ============================================================================
-- TutoUD - Script DCL (Roles, Usuarios y Principio de Mínimo Privilegio)
-- Archivo: sql/dcl.sql
-- Prerrequisito: Ejecutar primero sql/tutoud.sql como superusuario (postgres).
-- Nota de seguridad: Reemplazar las contraseñas de marcador de posición antes
--                    de ejecutar en su entorno local (no subir claves reales a Git).
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1. LIMPIEZA IDEMPOTENTE DE ROLES (funciona tanto en BD limpia como existente)
-- ----------------------------------------------------------------------------
DO $$
DECLARE
    v_rol TEXT;
BEGIN
    FOREACH v_rol IN ARRAY ARRAY['usuario_app', 'usuario_reportes', 'rol_lectura']
    LOOP
        IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = v_rol) THEN
            EXECUTE format('DROP OWNED BY %I', v_rol);
            EXECUTE format('DROP ROLE %I', v_rol);
        END IF;
    END LOOP;
END $$;

-- ----------------------------------------------------------------------------
-- 2. CREACIÓN DE ROLES Y USUARIOS
-- ----------------------------------------------------------------------------
CREATE ROLE rol_lectura;

-- Cambiar estas contraseñas localmente antes de ejecutar y configurarlas en application-local.properties
CREATE USER usuario_app      WITH PASSWORD 'CAMBIAR_PASSWORD_APP';
CREATE USER usuario_reportes WITH PASSWORD 'CAMBIAR_PASSWORD_REPORTES';

-- Herencia de rol de solo lectura para el usuario de reportes
GRANT rol_lectura TO usuario_reportes;

-- Acceso al esquema public
GRANT USAGE ON SCHEMA public TO usuario_app, rol_lectura;

-- ----------------------------------------------------------------------------
-- 3. PERMISOS DEL USUARIO DE OPERACIÓN (usuario_app) - SIN GRANT ALL
--    Alineado con mínimo privilegio y los requerimientos de la API REST:
--    * CRUD completo en las 5 entidades principales:
--      estudiantes, materias, horarios, reservas, recursos.
--    * Gestión controlada en tutores (sin DELETE para proteger historial)
--      y relación tutor_materia.
--    * Sin acceso a la tabla administradores.
--    * Lectura sobre las vistas expuestas por la API.
-- ----------------------------------------------------------------------------
GRANT SELECT, INSERT, UPDATE, DELETE ON
    estudiantes,
    materias,
    horarios,
    reservas,
    recursos
TO usuario_app;

GRANT SELECT, INSERT, UPDATE ON tutores TO usuario_app;
GRANT SELECT, INSERT, DELETE ON tutor_materia TO usuario_app;

GRANT SELECT ON
    v_horarios_detallados,
    v_demanda_materias,
    v_horarios_amplios,
    v_estudiantes_publico
TO usuario_app;

-- Permisos explícitos sobre secuencias SERIAL requeridos para operaciones INSERT
GRANT USAGE, SELECT ON SEQUENCE
    estudiantes_id_estudiante_seq,
    tutores_id_tutor_seq,
    materias_id_materia_seq,
    horarios_id_horario_seq,
    reservas_id_reserva_seq,
    recursos_id_recurso_seq
TO usuario_app;

-- ----------------------------------------------------------------------------
-- 4. PERMISOS DE SOLO LECTURA (rol_lectura / usuario_reportes)
--    Solo consulta vistas; NINGÚN acceso a tablas base ni a contraseñas.
-- ----------------------------------------------------------------------------
GRANT SELECT ON
    v_demanda_materias,
    v_estudiantes_publico,
    v_horarios_detallados
TO rol_lectura;
