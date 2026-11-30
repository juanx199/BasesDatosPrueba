package com.tutoud.repository;

import com.tutoud.model.Materia;
import com.tutoud.model.Tutor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class TutorRepository {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Tutor> tutorRowMapper = (rs, rowNum) -> new Tutor(
            rs.getInt("id_tutor"),
            rs.getLong("cod_institucional"),
            rs.getString("nombre"),
            rs.getString("correo"),
            rs.getString("contrasena")
    );

    private final RowMapper<Materia> materiaRowMapper = (rs, rowNum) -> new Materia(
            rs.getInt("id_materia"),
            rs.getString("nom_materia")
    );

    public TutorRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Tutor> findAll() {
        String sql = "SELECT id_tutor, cod_institucional, nombre, correo, contrasena "
                + "FROM tutores ORDER BY id_tutor";
        return jdbcTemplate.query(sql, tutorRowMapper);
    }

    public Optional<Tutor> findById(Integer id) {
        String sql = "SELECT id_tutor, cod_institucional, nombre, correo, contrasena "
                + "FROM tutores WHERE id_tutor = ?";
        return jdbcTemplate.query(sql, tutorRowMapper, id)
                .stream()
                .findFirst();
    }

    public Tutor save(Tutor tutor) {
        String sql = "INSERT INTO tutores (cod_institucional, nombre, correo, contrasena) "
                + "VALUES (?, ?, ?, ?) RETURNING id_tutor";
        Integer nuevoId = jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                tutor.getCodInstitucional(),
                tutor.getNombre(),
                tutor.getCorreo(),
                tutor.getContrasena()
        );
        tutor.setIdTutor(nuevoId);
        return tutor;
    }

    public int update(Integer id, Tutor tutor) {
        String sql = "UPDATE tutores "
                + "SET cod_institucional = ?, nombre = ?, correo = ?, contrasena = ? "
                + "WHERE id_tutor = ?";
        return jdbcTemplate.update(
                sql,
                tutor.getCodInstitucional(),
                tutor.getNombre(),
                tutor.getCorreo(),
                tutor.getContrasena(),
                id
        );
    }

    // Relación N:M tutor_materia
    public List<Materia> findMateriasByTutorId(Integer idTutor) {
        String sql = "SELECT m.id_materia, m.nom_materia "
                + "FROM materias m "
                + "JOIN tutor_materia tm ON m.id_materia = tm.id_materia "
                + "WHERE tm.id_tutor = ? "
                + "ORDER BY m.id_materia";
        return jdbcTemplate.query(sql, materiaRowMapper, idTutor);
    }

    public int habilitarMateria(Integer idTutor, Integer idMateria) {
        String sql = "INSERT INTO tutor_materia (id_tutor, id_materia) VALUES (?, ?)";
        return jdbcTemplate.update(sql, idTutor, idMateria);
    }

    public int deshabilitarMateria(Integer idTutor, Integer idMateria) {
        String sql = "DELETE FROM tutor_materia WHERE id_tutor = ? AND id_materia = ?";
        return jdbcTemplate.update(sql, idTutor, idMateria);
    }
}
