package com.tutoud.repository;

import com.tutoud.model.Materia;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class MateriaRepository {

    private final JdbcTemplate jdbcTemplate;

    // Convierte cada fila devuelta por PostgreSQL en un objeto Java Materia
    private final RowMapper<Materia> materiaRowMapper = (rs, rowNum) ->
            new Materia(
                    rs.getInt("id_materia"),
                    rs.getString("nom_materia")
            );

    public MateriaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Materia> findAll() {
        String sql = "SELECT id_materia, nom_materia FROM materias ORDER BY id_materia";
        return jdbcTemplate.query(sql, materiaRowMapper);
    }

    public Optional<Materia> findById(Integer id) {
        String sql = "SELECT id_materia, nom_materia FROM materias WHERE id_materia = ?";
        return jdbcTemplate.query(sql, materiaRowMapper, id)
                .stream()
                .findFirst();
    }

    public Materia save(Materia materia) {
        String sql = "INSERT INTO materias (nom_materia) VALUES (?) RETURNING id_materia";
        Integer nuevoId = jdbcTemplate.queryForObject(sql, Integer.class, materia.getNomMateria());
        materia.setIdMateria(nuevoId);
        return materia;
    }

    public int update(Integer id, Materia materia) {
        String sql = "UPDATE materias SET nom_materia = ? WHERE id_materia = ?";
        return jdbcTemplate.update(sql, materia.getNomMateria(), id);
    }

    public int deleteById(Integer id) {
        String sql = "DELETE FROM materias WHERE id_materia = ?";
        return jdbcTemplate.update(sql, id);
    }
}
