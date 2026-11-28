-- ============================================================================
-- TutoUD - Script principal de Base de Datos (PostgreSQL)
-- Archivo: sql/tutoud.sql
-- Propósito: Creación limpia desde cero de tablas, restricciones, datos semilla
--            y vistas comentadas. Ejecutable sin errores sobre una BD vacía.
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1. LIMPIEZA INICIAL (en orden seguro de dependencias)
-- ----------------------------------------------------------------------------
DROP VIEW IF EXISTS
    v_estudiantes_publico,
    v_horarios_amplios,
    v_demanda_materias,
    v_horarios_detallados
CASCADE;

DROP TABLE IF EXISTS
    recursos,
    reservas,
    horarios,
    tutor_materia,
    materias,
    administradores,
    tutores,
    estudiantes
CASCADE;

-- ----------------------------------------------------------------------------
-- 2. DDL - CREACIÓN DE TABLAS CON TODAS LAS RESTRICCIONES EXPLÍCITAS
--    (PK, FK con ON DELETE / ON UPDATE, UNIQUE, CHECK y DEFAULT)
-- ----------------------------------------------------------------------------

CREATE TABLE estudiantes (
    id_estudiante     SERIAL,
    cod_institucional BIGINT       NOT NULL,
    nombre            VARCHAR(100) NOT NULL,
    correo            VARCHAR(100) NOT NULL,
    contrasena        VARCHAR(100) NOT NULL,
    CONSTRAINT pk_estudiantes PRIMARY KEY (id_estudiante),
    CONSTRAINT uq_estudiantes_cod_institucional UNIQUE (cod_institucional),
    CONSTRAINT uq_estudiantes_correo UNIQUE (correo)
);

CREATE TABLE tutores (
    id_tutor          SERIAL,
    cod_institucional BIGINT       NOT NULL,
    nombre            VARCHAR(100) NOT NULL,
    correo            VARCHAR(100) NOT NULL,
    contrasena        VARCHAR(100) NOT NULL,
    CONSTRAINT pk_tutores PRIMARY KEY (id_tutor),
    CONSTRAINT uq_tutores_cod_institucional UNIQUE (cod_institucional),
    CONSTRAINT uq_tutores_correo UNIQUE (correo)
);

CREATE TABLE administradores (
    id_admin          SERIAL,
    cod_institucional BIGINT       NOT NULL,
    nombre            VARCHAR(100) NOT NULL,
    correo            VARCHAR(100) NOT NULL,
    contrasena        VARCHAR(100) NOT NULL,
    CONSTRAINT pk_administradores PRIMARY KEY (id_admin),
    CONSTRAINT uq_admin_cod_institucional UNIQUE (cod_institucional),
    CONSTRAINT uq_admin_correo UNIQUE (correo)
);

CREATE TABLE materias (
    id_materia  SERIAL,
    nom_materia VARCHAR(100) NOT NULL,
    CONSTRAINT pk_materias PRIMARY KEY (id_materia),
    CONSTRAINT uq_materias_nombre UNIQUE (nom_materia)
);

CREATE TABLE tutor_materia (
    id_tutor   INT NOT NULL,
    id_materia INT NOT NULL,
    CONSTRAINT pk_tutor_materia PRIMARY KEY (id_tutor, id_materia),
    CONSTRAINT fk_tm_tutor FOREIGN KEY (id_tutor)
        REFERENCES tutores (id_tutor)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT fk_tm_materia FOREIGN KEY (id_materia)
        REFERENCES materias (id_materia)
        ON DELETE CASCADE
        ON UPDATE CASCADE
);

CREATE TABLE horarios (
    id_horario  SERIAL,
    fecha       DATE NOT NULL,
    hora_inicio TIME NOT NULL,
    hora_fin    TIME NOT NULL,
    cupo_max    INT  NOT NULL,
    id_tutor    INT  NOT NULL,
    id_materia  INT  NOT NULL,
    CONSTRAINT pk_horarios PRIMARY KEY (id_horario),
    CONSTRAINT chk_horarios_cupo CHECK (cupo_max > 0),
    CONSTRAINT chk_horarios_rango_horas CHECK (hora_fin > hora_inicio),
    CONSTRAINT fk_horarios_tutor FOREIGN KEY (id_tutor)
        REFERENCES tutores (id_tutor)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT fk_horarios_materia FOREIGN KEY (id_materia)
        REFERENCES materias (id_materia)
        ON DELETE RESTRICT
        ON UPDATE CASCADE
);

CREATE TABLE reservas (
    id_reserva        SERIAL,
    fecha_transaccion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_estudiante     INT       NOT NULL,
    id_horario        INT       NOT NULL,
    CONSTRAINT pk_reservas PRIMARY KEY (id_reserva),
    CONSTRAINT uq_reservas_estudiante_horario UNIQUE (id_estudiante, id_horario),
    CONSTRAINT fk_reservas_estudiante FOREIGN KEY (id_estudiante)
        REFERENCES estudiantes (id_estudiante)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT fk_reservas_horario FOREIGN KEY (id_horario)
        REFERENCES horarios (id_horario)
        ON DELETE RESTRICT
        ON UPDATE CASCADE
);

CREATE TABLE recursos (
    id_recurso  SERIAL,
    url_drive   VARCHAR(299) NOT NULL,
    nom_archivo VARCHAR(100) NOT NULL,
    id_materia  INT          NOT NULL,
    id_tutor    INT,
    id_admin    INT,
    CONSTRAINT pk_recursos PRIMARY KEY (id_recurso),
    CONSTRAINT fk_recursos_materia FOREIGN KEY (id_materia)
        REFERENCES materias (id_materia)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT fk_recursos_tutor FOREIGN KEY (id_tutor)
        REFERENCES tutores (id_tutor)
        ON DELETE SET NULL
        ON UPDATE CASCADE,
    CONSTRAINT fk_recursos_admin FOREIGN KEY (id_admin)
        REFERENCES administradores (id_admin)
        ON DELETE SET NULL
        ON UPDATE CASCADE
);

-- ----------------------------------------------------------------------------
-- 3. DML - DATOS SEMILLA (insertados DESPUÉS de definir restricciones y DEFAULT)
-- ----------------------------------------------------------------------------

-- 3.1 Estudiantes (incluye un estudiante sin reservas para pruebas de LEFT JOIN)
INSERT INTO estudiantes (cod_institucional, nombre, correo, contrasena) VALUES
    (20232020026, 'Juan Camilo Carvajal', 'jcarvajal@ud.edu.co', 'hash123'),
    (20232020067, 'Jenny Vanesa Leon',    'jleon@ud.edu.co',     'hash456'),
    (20232020111, 'Carlos Perez',         'cperez@ud.edu.co',    'hash789'),
    (20232020222, 'Maria Gomez',          'mgomez@ud.edu.co',    'hashabc'),
    (20232020999, 'Estudiante Fantasma',  'fantasma@ud.edu.co',  'hash000');

-- 3.2 Tutores (incluye un tutor sin horarios programados)
INSERT INTO tutores (cod_institucional, nombre, correo, contrasena) VALUES
    (20232020052, 'Manuel Arturo Rueda',  'mrueda@ud.edu.co',     'tut123'),
    (20232020055, 'Juan Esteban Galindo', 'jgalindo@ud.edu.co',   'tut456'),
    (20232020333, 'Laura Sanchez',        'lsanchez@ud.edu.co',   'tut789'),
    (20232020444, 'Andres Felipe',        'afelipe@ud.edu.co',    'tutabc'),
    (20232020888, 'Tutor SinHorario',     'sinhorario@ud.edu.co', 'tut000');

-- 3.3 Administradores
INSERT INTO administradores (cod_institucional, nombre, correo, contrasena) VALUES
    (20211020001, 'Admin Principal',  'admin1@ud.edu.co',  'adm123'),
    (20211020002, 'Admin Secundario', 'admin2@ud.edu.co',  'adm456'),
    (20211020003, 'Soporte Tecnico',  'soporte@ud.edu.co', 'adm789'),
    (20211020004, 'Coordinador',      'coord@ud.edu.co',   'admabc'),
    (20211020005, 'Auditor',          'auditor@ud.edu.co', 'admxyz');

-- 3.4 Materias (incluye 'Inglés I' sin horarios ni tutores asignados)
INSERT INTO materias (nom_materia) VALUES
    ('Bases de Datos'),
    ('Cálculo Diferencial'),
    ('Física Mecánica'),
    ('Programación Orientada a Objetos'),
    ('Cálculo Integral'),
    ('Inglés I');

-- 3.5 Relación Tutor - Materia
INSERT INTO tutor_materia (id_tutor, id_materia) VALUES
    (1, 1), (1, 4), -- Manuel enseña Bases de Datos y POO
    (2, 2), (2, 5), -- Juan Esteban enseña Cálculo Diferencial e Integral
    (3, 3),         -- Laura enseña Física Mecánica
    (4, 1);         -- Andres enseña Bases de Datos

-- 3.6 Horarios (incluye el horario 5 sin reservas a propósito)
INSERT INTO horarios (fecha, hora_inicio, hora_fin, cupo_max, id_tutor, id_materia) VALUES
    ('2026-11-01', '10:00:00', '12:00:00',  5, 1, 1),
    ('2026-11-02', '14:00:00', '16:00:00', 10, 2, 2),
    ('2026-11-03', '08:00:00', '10:00:00',  3, 3, 3),
    ('2026-11-04', '16:00:00', '18:00:00', 15, 1, 4),
    ('2026-11-05', '12:00:00', '14:00:00',  4, 4, 1);

-- 3.7 Reservas (toman fecha_transaccion automáticamente con CURRENT_TIMESTAMP)
INSERT INTO reservas (id_estudiante, id_horario) VALUES
    (1, 1),
    (2, 1),
    (1, 2),
    (2, 3),
    (3, 4);

-- 3.8 Recursos académicos (subidos por tutores y administradores)
INSERT INTO recursos (url_drive, nom_archivo, id_materia, id_tutor, id_admin) VALUES
    ('drive.com/bd1',    'Taller SQL',          1, 1,    NULL),
    ('drive.com/calc1',  'Derivadas',           2, 2,    NULL),
    ('drive.com/fis1',   'Leyes Newton',        3, 3,    NULL),
    ('drive.com/poo1',   'Guia Java',           4, 1,    NULL),
    ('drive.com/reglas', 'Reglamento Tutorias', 1, NULL, 1);

-- ----------------------------------------------------------------------------
-- 4. VISTAS (documentadas según requerimiento de comentarios SQL)
-- ----------------------------------------------------------------------------

-- VISTA: v_horarios_detallados (Simplificación)
-- Combina las tablas horarios, tutores y materias mediante INNER JOIN.
-- Expone los datos de cada sesión junto con el nombre legible del tutor y la materia,
-- evitando repetir los JOIN en las consultas de agenda de la aplicación.
-- Usada en el endpoint GET /api/vistas/horarios-detallados.
CREATE VIEW v_horarios_detallados AS
SELECT
    h.id_horario,
    h.fecha,
    h.hora_inicio,
    h.hora_fin,
    h.cupo_max,
    t.nombre      AS nombre_tutor,
    m.nom_materia AS nombre_materia
FROM horarios h
JOIN tutores  t ON h.id_tutor   = t.id_tutor
JOIN materias m ON h.id_materia = m.id_materia;

-- VISTA: v_demanda_materias (Reporte)
-- Combina las tablas materias, horarios y reservas mediante LEFT JOIN.
-- Agrupa por materia y calcula el total de reservas agendadas (incluyendo materias con 0 reservas),
-- ordenadas de mayor a menor demanda para análisis académico.
-- Usada en el endpoint GET /api/vistas/demanda-materias.
CREATE VIEW v_demanda_materias AS
SELECT
    m.nom_materia       AS materia,
    COUNT(r.id_reserva) AS total_reservas
FROM materias m
LEFT JOIN horarios h ON m.id_materia = h.id_materia
LEFT JOIN reservas r ON h.id_horario = r.id_horario
GROUP BY m.id_materia, m.nom_materia
ORDER BY total_reservas DESC, m.nom_materia ASC;

-- VISTA: v_horarios_amplios (Filtro actualizable con WITH CHECK OPTION)
-- Filtra únicamente los horarios de la tabla horarios cuya capacidad sea de 5 o más cupos.
-- La cláusula WITH CHECK OPTION impide insertar o actualizar registros a través de esta vista
-- que incumplan la condición cupo_max >= 5.
CREATE VIEW v_horarios_amplios AS
SELECT
    id_horario,
    fecha,
    hora_inicio,
    hora_fin,
    cupo_max,
    id_tutor,
    id_materia
FROM horarios
WHERE cupo_max >= 5
WITH CHECK OPTION;

-- VISTA: v_estudiantes_publico (Seguridad)
-- Expone únicamente los datos no sensibles de la tabla estudiantes (excluyendo contrasena).
-- Permite que el rol de reportes consulte información básica de estudiantes sin acceso
-- a la tabla base ni a credenciales almacenadas.
-- Usada en el endpoint GET /api/vistas/estudiantes-publico.
CREATE VIEW v_estudiantes_publico AS
SELECT
    id_estudiante,
    cod_institucional,
    nombre,
    correo
FROM estudiantes;
