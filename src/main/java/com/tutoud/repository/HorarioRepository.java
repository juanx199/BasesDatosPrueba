package com.tutoud.repository;

import com.tutoud.model.Horario;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public class HorarioRepository {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Horario> horarioRowMapper = (rs, rowNum) -> {
        Date fechaSql = rs.getDate("fecha");
        Time inicioSql = rs.getTime("hora_inicio");
        Time finSql = rs.getTime("hora_fin");
        return new Horario(
                rs.getInt("id_horario"),
                fechaSql != null ? fechaSql.toLocalDate() : null,
                inicioSql != null ? inicioSql.toLocalTime() : null,
                finSql != null ? finSql.toLocalTime() : null,
                rs.getInt("cupo_max"),
                rs.getInt("id_tutor"),
                rs.getInt("id_materia"));
    };

    public HorarioRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Horario> findAll() {
        String sql = "SELECT id_horario, fecha, hora_inicio, hora_fin, cupo_max, id_tutor, id_materia " +
                "FROM horarios ORDER BY fecha ASC, hora_inicio ASC, id_horario ASC";
        return jdbcTemplate.query(sql, horarioRowMapper);
    }

    public Optional<Horario> findById(Integer id) {
        String sql = "SELECT id_horario, fecha, hora_inicio, hora_fin, cupo_max, id_tutor, id_materia " +
                "FROM horarios WHERE id_horario = ?";
        return jdbcTemplate.query(sql, horarioRowMapper, id)
                .stream()
                .findFirst();
    }

    public Horario save(Horario horario) {
        String sql = "INSERT INTO horarios (fecha, hora_inicio, hora_fin, cupo_max, id_tutor, id_materia) " +
                "VALUES (?, ?, ?, ?, ?, ?) RETURNING id_horario";
        Integer nuevoId = jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                Date.valueOf(horario.getFecha()),
                Time.valueOf(horario.getHoraInicio()),
                Time.valueOf(horario.getHoraFin()),
                horario.getCupoMax(),
                horario.getIdTutor(),
                horario.getIdMateria());
        horario.setIdHorario(nuevoId);
        return horario;
    }

    public int update(Integer id, Horario horario) {
        String sql = "UPDATE horarios SET fecha = ?, hora_inicio = ?, hora_fin = ?, " +
                "cupo_max = ?, id_tutor = ?, id_materia = ? WHERE id_horario = ?";
        return jdbcTemplate.update(
                sql,
                Date.valueOf(horario.getFecha()),
                Time.valueOf(horario.getHoraInicio()),
                Time.valueOf(horario.getHoraFin()),
                horario.getCupoMax(),
                horario.getIdTutor(),
                horario.getIdMateria(),
                id);
    }

    public int deleteById(Integer id) {
        String sql = "DELETE FROM horarios WHERE id_horario = ?";
        return jdbcTemplate.update(sql, id);
    }

    public boolean existeCruceHorarioTutor(Integer idTutor, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin,
            Integer idHorarioExcluir) {
        Integer count;
        if (idHorarioExcluir == null) {
            String sql = """
                    SELECT COUNT(*)
                    FROM horarios
                    WHERE id_tutor = ?
                      AND fecha = ?
                      AND hora_inicio < ?
                      AND hora_fin > ?
                    """;
            count = jdbcTemplate.queryForObject(
                    sql,
                    Integer.class,
                    idTutor,
                    Date.valueOf(fecha),
                    Time.valueOf(horaFin),
                    Time.valueOf(horaInicio));
        } else {
            String sql = """
                    SELECT COUNT(*)
                    FROM horarios
                    WHERE id_tutor = ?
                      AND fecha = ?
                      AND hora_inicio < ?
                      AND hora_fin > ?
                      AND id_horario <> ?
                    """;
            count = jdbcTemplate.queryForObject(
                    sql,
                    Integer.class,
                    idTutor,
                    Date.valueOf(fecha),
                    Time.valueOf(horaFin),
                    Time.valueOf(horaInicio),
                    idHorarioExcluir);
        }
        return count != null && count > 0;
    }
}
