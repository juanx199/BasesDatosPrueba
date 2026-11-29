package com.tutoud.repository;

import com.tutoud.model.Estudiante;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class EstudianteRepository {

    private final JdbcTemplate jdbcTemplate;

    // Convierte cada fila de PostgreSQL en un objeto Estudiante
    // (orden :idEstudiante, nombre, codInstitucional, correo, contrasena)
    private final RowMapper<Estudiante> estudianteRowMapper = (rs, rowNum) -> new Estudiante(
            rs.getInt("id_estudiante"),
            rs.getString("nombre"),
            rs.getLong("cod_institucional"),
            rs.getString("correo"),
            rs.getString("contrasena"));

    public EstudianteRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Estudiante> findAll() {
        String sql = "SELECT id_estudiante, cod_institucional, nombre, correo, contrasena "
                + "FROM estudiantes ORDER BY id_estudiante";
        return jdbcTemplate.query(sql, estudianteRowMapper);
    }

    public Optional<Estudiante> findById(Integer id) {
        String sql = "SELECT id_estudiante, cod_institucional, nombre, correo, contrasena "
                + "FROM estudiantes WHERE id_estudiante = ?";
        return jdbcTemplate.query(sql, estudianteRowMapper, id)
                .stream()
                .findFirst();
    }

    public Estudiante save(Estudiante estudiante) {
        String sql = "INSERT INTO estudiantes (cod_institucional, nombre, correo, contrasena) "
                + "VALUES (?, ?, ?, ?) RETURNING id_estudiante";
        Integer nuevoId = jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                estudiante.getCodInstitucional(),
                estudiante.getNombre(),
                estudiante.getCorreo(),
                estudiante.getContrasena());
        estudiante.setIdEstudiante(nuevoId);
        return estudiante;
    }

    public int update(Integer id, Estudiante estudiante) {
        String sql = "UPDATE estudiantes "
                + "SET cod_institucional = ?, nombre = ?, correo = ?, contrasena = ? "
                + "WHERE id_estudiante = ?";
        return jdbcTemplate.update(
                sql,
                estudiante.getCodInstitucional(),
                estudiante.getNombre(),
                estudiante.getCorreo(),
                estudiante.getContrasena(),
                id);
    }

    public int deleteById(Integer id) {
        String sql = "DELETE FROM estudiantes WHERE id_estudiante = ?";
        return jdbcTemplate.update(sql, id);
    }
}
