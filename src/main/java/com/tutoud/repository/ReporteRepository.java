package com.tutoud.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class ReporteRepository {

    private final JdbcTemplate jdbcTemplate;

    public ReporteRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Subconsulta escalar en cláusula WHERE:
     * Obtiene los horarios detallados (con nombre de tutor y materia) cuyo cupo máximo
     * supera el promedio global de cupos de todos los horarios registrados en el sistema.
     */
    public List<Map<String, Object>> findHorariosSobrePromedio() {
        String sql = """
                -- Subconsulta escalar: calcula el promedio general de cupo_max en la tabla horarios
                -- y filtra únicamente las sesiones cuya capacidad es estrictamente mayor a dicho promedio.
                SELECT
                    h.id_horario,
                    h.fecha,
                    h.hora_inicio,
                    h.hora_fin,
                    h.cupo_max,
                    t.nombre      AS nombre_tutor,
                    m.nom_materia AS nombre_materia,
                    (SELECT ROUND(AVG(cupo_max), 2) FROM horarios) AS promedio_cupo_global
                FROM horarios h
                JOIN tutores  t ON h.id_tutor   = t.id_tutor
                JOIN materias m ON h.id_materia = m.id_materia
                WHERE h.cupo_max > (
                    -- Subconsulta escalar que retorna el valor promedio de cupo_max
                    SELECT AVG(cupo_max)
                    FROM horarios
                )
                ORDER BY h.cupo_max DESC, h.fecha ASC, h.hora_inicio ASC
                """;
        return jdbcTemplate.queryForList(sql);
    }

    /**
     * Subconsulta correlacionada con NOT EXISTS:
     * Obtiene los estudiantes registrados (sin exponer su contraseña) que aún no tienen
     * ninguna reserva asociada en la tabla reservas.
     */
    public List<Map<String, Object>> findEstudiantesSinReservas() {
        String sql = """
                -- Subconsulta correlacionada NOT EXISTS: verifica por cada estudiante si existe
                -- al menos un registro en reservas con su id_estudiante; si no existe, lo incluye.
                SELECT
                    e.id_estudiante,
                    e.cod_institucional,
                    e.nombre,
                    e.correo
                FROM estudiantes e
                WHERE NOT EXISTS (
                    -- Subconsulta correlacionada que evalúa la existencia de reservas del estudiante
                    SELECT 1
                    FROM reservas r
                    WHERE r.id_estudiante = e.id_estudiante
                )
                ORDER BY e.id_estudiante ASC
                """;
        return jdbcTemplate.queryForList(sql);
    }
}
