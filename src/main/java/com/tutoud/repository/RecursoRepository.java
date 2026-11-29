package com.tutoud.repository;

import com.tutoud.model.Recurso;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class RecursoRepository {

    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbc;

    public RecursoRepository(JdbcTemplate jdbcTemplate,
                             NamedParameterJdbcTemplate namedJdbc) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedJdbc = namedJdbc;
    }

    private final RowMapper<Recurso> recursosMapper = (rs, rowNum) -> {
        Recurso rec = new Recurso();
        rec.setIdRecurso(rs.getInt("id_recurso"));
        rec.setUrlDrive(rs.getString("url_drive"));
        rec.setNomArchivo(rs.getString("nom_archivo"));
        rec.setIdMateria(rs.getInt("id_materia"));
        rec.setIdTutor(rs.getObject("id_tutor", Integer.class));
        rec.setIdAdmin(rs.getObject("id_admin", Integer.class));
        return rec;
    };

    public List<Recurso> findAll() {
        String sql = "SELECT * FROM recursos";
        return jdbcTemplate.query(sql, recursosMapper);
    }

    public int insertarRecurso(Recurso rec) {
        String sql = "INSERT INTO recursos (url_drive, nom_archivo, id_materia, id_tutor, id_admin) " +
                     "VALUES (:url_drive, :nom_archivo, :id_materia, :id_tutor, :id_admin)";
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("url_drive", rec.getUrlDrive())
                .addValue("nom_archivo", rec.getNomArchivo())
                .addValue("id_materia", rec.getIdMateria())
                .addValue("id_tutor", rec.getIdTutor())
                .addValue("id_admin", rec.getIdAdmin());

        KeyHolder keyHolder = new GeneratedKeyHolder();
        namedJdbc.update(sql, params, keyHolder, new String[]{"id_recurso"});
        return keyHolder.getKey().intValue();
    }

    public int actualizarRecurso(int IdRecurso, Recurso rec) {
        String sql = "UPDATE recursos "
                + "SET url_drive = :url_drive, "
                + "nom_archivo = :nom_archivo, "
                + "id_materia = :id_materia, "
                + "id_tutor = :id_tutor, "
                + "id_admin = :id_admin "
                + "WHERE id_recurso = :id_recurso";

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("url_drive", rec.getUrlDrive())
                .addValue("nom_archivo", rec.getNomArchivo())
                .addValue("id_materia", rec.getIdMateria())
                .addValue("id_tutor", rec.getIdTutor())
                .addValue("id_admin", rec.getIdAdmin())
                .addValue("id_recurso", IdRecurso);

        return namedJdbc.update(sql, params);
    }

    public int eliminarRecurso(int IdRecurso) {
        String sql = "DELETE FROM recursos WHERE id_recurso = :id_recurso";
        return namedJdbc.update(sql, new MapSqlParameterSource("id_recurso", IdRecurso));
    }
}
