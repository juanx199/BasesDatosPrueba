package com.tutoud.repository;

import com.tutoud.model.Reserva;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class ReservaRepository {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Reserva> reservaRowMapper = (rs, rowNum) -> {
        Timestamp ts = rs.getTimestamp("fecha_transaccion");
        return new Reserva(
                rs.getInt("id_reserva"),
                ts != null ? ts.toLocalDateTime() : null,
                rs.getInt("id_estudiante"),
                rs.getInt("id_horario")
        );
    };

    public ReservaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Reserva> findAll() {
        String sql = "SELECT id_reserva, fecha_transaccion, id_estudiante, id_horario " +
                     "FROM reservas ORDER BY id_reserva ASC";
        return jdbcTemplate.query(sql, reservaRowMapper);
    }

    public Optional<Reserva> findById(Integer id) {
        String sql = "SELECT id_reserva, fecha_transaccion, id_estudiante, id_horario " +
                     "FROM reservas WHERE id_reserva = ?";
        return jdbcTemplate.query(sql, reservaRowMapper, id)
                .stream()
                .findFirst();
    }

    public Reserva save(Reserva reserva) {
        if (reserva.getFechaTransaccion() != null) {
            String sql = "INSERT INTO reservas (fecha_transaccion, id_estudiante, id_horario) " +
                         "VALUES (?, ?, ?) RETURNING id_reserva, fecha_transaccion";
            return jdbcTemplate.queryForObject(
                    sql,
                    (rs, rowNum) -> {
                        reserva.setIdReserva(rs.getInt("id_reserva"));
                        Timestamp ts = rs.getTimestamp("fecha_transaccion");
                        reserva.setFechaTransaccion(ts != null ? ts.toLocalDateTime() : null);
                        return reserva;
                    },
                    Timestamp.valueOf(reserva.getFechaTransaccion()),
                    reserva.getIdEstudiante(),
                    reserva.getIdHorario()
            );
        } else {
            String sql = "INSERT INTO reservas (id_estudiante, id_horario) " +
                         "VALUES (?, ?) RETURNING id_reserva, fecha_transaccion";
            return jdbcTemplate.queryForObject(
                    sql,
                    (rs, rowNum) -> {
                        reserva.setIdReserva(rs.getInt("id_reserva"));
                        Timestamp ts = rs.getTimestamp("fecha_transaccion");
                        reserva.setFechaTransaccion(ts != null ? ts.toLocalDateTime() : LocalDateTime.now());
                        return reserva;
                    },
                    reserva.getIdEstudiante(),
                    reserva.getIdHorario()
            );
        }
    }

    public int update(Integer id, Reserva reserva) {
        if (reserva.getFechaTransaccion() != null) {
            String sql = "UPDATE reservas SET fecha_transaccion = ?, id_estudiante = ?, id_horario = ? " +
                         "WHERE id_reserva = ?";
            return jdbcTemplate.update(
                    sql,
                    Timestamp.valueOf(reserva.getFechaTransaccion()),
                    reserva.getIdEstudiante(),
                    reserva.getIdHorario(),
                    id
            );
        } else {
            String sql = "UPDATE reservas SET id_estudiante = ?, id_horario = ? WHERE id_reserva = ?";
            return jdbcTemplate.update(
                    sql,
                    reserva.getIdEstudiante(),
                    reserva.getIdHorario(),
                    id
            );
        }
    }

    public int deleteById(Integer id) {
        String sql = "DELETE FROM reservas WHERE id_reserva = ?";
        return jdbcTemplate.update(sql, id);
    }

    public int contarPorHorario(Integer idHorario) {
        String sql = "SELECT COUNT(*) FROM reservas WHERE id_horario = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, idHorario);
        return count != null ? count : 0;
    }

    public boolean existeReservaEstudianteHorario(Integer idEstudiante, Integer idHorario) {
        String sql = "SELECT COUNT(*) FROM reservas WHERE id_estudiante = ? AND id_horario = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, idEstudiante, idHorario);
        return count != null && count > 0;
    }
}
