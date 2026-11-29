package com.tutoud.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class VistaRepository {

    private final JdbcTemplate jdbcTemplate;

    public VistaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Consulta la vista v_horarios_detallados (opcionalmente filtrada por nombre de materia)
    public List<Map<String, Object>> findHorariosDetallados(String materia) {
        if (materia == null || materia.isBlank()) {
            String sql = "SELECT id_horario, fecha, hora_inicio, hora_fin, cupo_max, nombre_tutor, nombre_materia "
                    + "FROM v_horarios_detallados "
                    + "ORDER BY fecha, hora_inicio";
            return jdbcTemplate.queryForList(sql);
        }
        String sql = "SELECT id_horario, fecha, hora_inicio, hora_fin, cupo_max, nombre_tutor, nombre_materia "
                + "FROM v_horarios_detallados "
                + "WHERE LOWER(nombre_materia) = LOWER(?) "
                + "ORDER BY fecha, hora_inicio";
        return jdbcTemplate.queryForList(sql, materia.trim());
    }

    // Consulta la vista v_demanda_materias (ranking de reservas por materia)
    public List<Map<String, Object>> findDemandaMaterias() {
        String sql = "SELECT materia, total_reservas FROM v_demanda_materias";
        return jdbcTemplate.queryForList(sql);
    }

    // Consulta la vista v_horarios_amplios (horarios con cupo_max >= 5)
    public List<Map<String, Object>> findHorariosAmplios() {
        String sql = "SELECT id_horario, fecha, hora_inicio, hora_fin, cupo_max, id_tutor, id_materia "
                + "FROM v_horarios_amplios "
                + "ORDER BY fecha, hora_inicio";
        return jdbcTemplate.queryForList(sql);
    }

    // Consulta la vista v_estudiantes_publico (datos de estudiantes sin contrasena)
    public List<Map<String, Object>> findEstudiantesPublico() {
        String sql = "SELECT id_estudiante, cod_institucional, nombre, correo "
                + "FROM v_estudiantes_publico "
                + "ORDER BY id_estudiante";
        return jdbcTemplate.queryForList(sql);
    }
}
