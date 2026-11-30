package com.tutoud.repository;

import com.tutoud.model.Recurso;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

<<<<<<< HEAD
=======
import java.sql.Types;
>>>>>>> 44a54fd45176b2656220460064f5482790f8f930
import java.util.List;
import java.util.Optional;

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
<<<<<<< HEAD
=======
        // getObject conserva el NULL (getInt lo convertiría en 0)
>>>>>>> 44a54fd45176b2656220460064f5482790f8f930
        rec.setIdTutor(rs.getObject("id_tutor", Integer.class));
        rec.setIdAdmin(rs.getObject("id_admin", Integer.class));
        return rec;
    };

    private MapSqlParameterSource parametros(Recurso rec) {
        return new MapSqlParameterSource()
                .addValue("url_drive", rec.getUrlDrive())
                .addValue("nom_archivo", rec.getNomArchivo())
                .addValue("id_materia", rec.getIdMateria(), Types.INTEGER)
                .addValue("id_tutor", rec.getIdTutor(), Types.INTEGER)
                .addValue("id_admin", rec.getIdAdmin(), Types.INTEGER);
    }

    public List<Recurso> findAll() {
        return jdbcTemplate.query("SELECT * FROM recursos ORDER BY id_recurso", recursosMapper);
    }

    public Optional<Recurso> findById(int idRecurso) {
        String sql = "SELECT * FROM recursos WHERE id_recurso = :id_recurso";
        return namedJdbc.query(sql, new MapSqlParameterSource("id_recurso", idRecurso), recursosMapper)
                .stream().findFirst();
    }

    public int insertarRecurso(Recurso rec) {
<<<<<<< HEAD
        String sql = "INSERT INTO recursos (url_drive, nom_archivo, id_materia, id_tutor, id_admin) " +
                     "VALUES (:url_drive, :nom_archivo, :id_materia, :id_tutor, :id_admin)";
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("url_drive", rec.getUrlDrive())
                .addValue("nom_archivo", rec.getNomArchivo())
                .addValue("id_materia", rec.getIdMateria())
                .addValue("id_tutor", rec.getIdTutor())
                .addValue("id_admin", rec.getIdAdmin());

=======
        String sql = "INSERT INTO recursos (url_drive, nom_archivo, id_materia, id_tutor, id_admin) "
                + "VALUES (:url_drive, :nom_archivo, :id_materia, :id_tutor, :id_admin)";
>>>>>>> 44a54fd45176b2656220460064f5482790f8f930
        KeyHolder keyHolder = new GeneratedKeyHolder();
        namedJdbc.update(sql, parametros(rec), keyHolder, new String[]{"id_recurso"});
        return keyHolder.getKey().intValue();
    }

<<<<<<< HEAD
    public int actualizarRecurso(int IdRecurso, Recurso rec) {
=======
    public int actualizarRecurso(int idRecurso, Recurso rec) {
>>>>>>> 44a54fd45176b2656220460064f5482790f8f930
        String sql = "UPDATE recursos "
                + "SET url_drive = :url_drive, "
                + "nom_archivo = :nom_archivo, "
                + "id_materia = :id_materia, "
                + "id_tutor = :id_tutor, "
                + "id_admin = :id_admin "
                + "WHERE id_recurso = :id_recurso";
<<<<<<< HEAD

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("url_drive", rec.getUrlDrive())
                .addValue("nom_archivo", rec.getNomArchivo())
                .addValue("id_materia", rec.getIdMateria())
                .addValue("id_tutor", rec.getIdTutor())
                .addValue("id_admin", rec.getIdAdmin())
                .addValue("id_recurso", IdRecurso);

        return namedJdbc.update(sql, params);
=======
        return namedJdbc.update(sql, parametros(rec).addValue("id_recurso", idRecurso));
>>>>>>> 44a54fd45176b2656220460064f5482790f8f930
    }

    public int eliminarRecurso(int idRecurso) {
        String sql = "DELETE FROM recursos WHERE id_recurso = :id_recurso";
        return namedJdbc.update(sql, new MapSqlParameterSource("id_recurso", idRecurso));
    }
<<<<<<< HEAD
}
=======
}
>>>>>>> 44a54fd45176b2656220460064f5482790f8f930
