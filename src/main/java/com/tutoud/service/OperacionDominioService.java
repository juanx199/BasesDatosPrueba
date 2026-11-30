package com.tutoud.service;

import com.tutoud.exception.ReglaNegocioException;
import com.tutoud.model.Horario;
import com.tutoud.model.Recurso;
import com.tutoud.model.Reserva;
import com.tutoud.repository.HorarioRepository;
import com.tutoud.repository.RecursoRepository;
import com.tutoud.repository.ReservaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.sql.Time;
import java.util.List;
import java.util.Map;

@Service
public class OperacionDominioService {

    private final JdbcTemplate jdbcTemplate;
    private final HorarioRepository horarioRepository;
    private final RecursoRepository recursoRepository;
    private final ReservaRepository reservaRepository;

    public OperacionDominioService(JdbcTemplate jdbcTemplate,
                                   HorarioRepository horarioRepository,
                                   RecursoRepository recursoRepository,
                                   ReservaRepository reservaRepository) {
        this.jdbcTemplate = jdbcTemplate;
        this.horarioRepository = horarioRepository;
        this.recursoRepository = recursoRepository;
        this.reservaRepository = reservaRepository;
    }

    /**
     * Funcionalidad de dominio (1): Agendar reserva con control de cupo, duplicidad y cruce horario.
     * Bloquea el horario (FOR UPDATE) dentro de la transacción para evitar sobreventa concurrente.
     */
    @Transactional
    public Reserva agendarReserva(Integer idEstudiante, Integer idHorario) {
        if (idEstudiante == null || idHorario == null) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "El idEstudiante y el idHorario son obligatorios para agendar una reserva.");
        }

        // 1. Verificar que el estudiante exista
        Integer existeEstudiante = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM estudiantes WHERE id_estudiante = ?",
                Integer.class,
                idEstudiante
        );
        if (existeEstudiante == null || existeEstudiante == 0) {
            throw new ReglaNegocioException(HttpStatus.NOT_FOUND,
                    "No existe ningún estudiante con id: " + idEstudiante);
        }

        // 2. Bloquear la fila del horario (SELECT ... FOR UPDATE) para controlar concurrencia de cupos
        Horario horario = bloquearYObtenerHorario(idHorario);

        // 3. Verificar duplicidad (el estudiante no puede reservar dos veces el mismo horario)
        if (reservaRepository.existeReservaEstudianteHorario(idEstudiante, idHorario)) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT,
                    "El estudiante ya tiene una reserva registrada en este horario.");
        }

        // 4. Verificar cupo disponible
        int inscritos = reservaRepository.contarPorHorario(idHorario);
        if (inscritos >= horario.getCupoMax()) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT,
                    "El horario seleccionado ya alcanzó su cupo máximo (" + horario.getCupoMax() + ").");
        }

        // 5. Verificar que el estudiante no tenga otra reserva que se cruce en fecha y franja horaria
        if (existeCruceHorarioEstudiante(idEstudiante, horario)) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT,
                    "El estudiante ya tiene otra reserva que se cruza el " + horario.getFecha()
                            + " en la franja " + horario.getHoraInicio() + " - " + horario.getHoraFin() + ".");
        }

        // 6. Insertar la reserva dentro de la transacción
        return reservaRepository.save(new Reserva(null, null, idEstudiante, idHorario));
    }

    /**
     * Funcionalidad de dominio (2): Reprogramar una reserva de horario de forma atómica.
     * Elimina la reserva actual y valida/inserta la nueva dentro de una única transacción @Transactional:
     * si cualquier validación falla (cupo lleno, duplicidad o cruce horario), PostgreSQL hace ROLLBACK
     * automático y la reserva original se conserva intacta.
     */
    @Transactional
    public Reserva reprogramarReserva(Integer idReserva, Integer idHorarioNuevo) {
        if (idReserva == null || idHorarioNuevo == null) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "El id de la reserva y el idHorarioNuevo son obligatorios.");
        }

        // 1. Verificar que la reserva original exista
        Reserva actual = reservaRepository.findById(idReserva)
                .orElseThrow(() -> new ReglaNegocioException(HttpStatus.NOT_FOUND,
                        "No existe ninguna reserva con id: " + idReserva));

        if (actual.getIdHorario().equals(idHorarioNuevo)) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "El nuevo horario debe ser diferente al horario actual de la reserva.");
        }

        // 2. Bloquear el horario destino (FOR UPDATE)
        Horario horarioDestino = bloquearYObtenerHorario(idHorarioNuevo);

        // 3. Paso de escritura 1: eliminar la reserva anterior dentro de la transacción
        //    (Si falla cualquiera de los pasos siguientes, @Transactional dispara ROLLBACK y la restaura)
        reservaRepository.deleteById(idReserva);

        // 4. Validar duplicidad en el nuevo horario
        if (reservaRepository.existeReservaEstudianteHorario(actual.getIdEstudiante(), idHorarioNuevo)) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT,
                    "El estudiante ya tiene una reserva registrada en el horario destino (se revirtió la operación).");
        }

        // 5. Validar cupo disponible en el nuevo horario
        int inscritosDestino = reservaRepository.contarPorHorario(idHorarioNuevo);
        if (inscritosDestino >= horarioDestino.getCupoMax()) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT,
                    "El horario destino no tiene cupos disponibles (cupo máximo: " + horarioDestino.getCupoMax()
                            + "). La reserva original fue conservada.");
        }

        // 6. Validar cruce horario del estudiante con otras reservas activas
        if (existeCruceHorarioEstudiante(actual.getIdEstudiante(), horarioDestino)) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT,
                    "El horario destino se cruza con otra reserva del estudiante el " + horarioDestino.getFecha()
                            + " en la franja " + horarioDestino.getHoraInicio() + " - " + horarioDestino.getHoraFin()
                            + ". La reserva original fue conservada.");
        }

        // 7. Paso de escritura 2: insertar la nueva reserva (COMMIT atómico al terminar el método)
        return reservaRepository.save(new Reserva(null, null, actual.getIdEstudiante(), idHorarioNuevo));
    }

    /**
     * Funcionalidad de dominio (3): Cancelar horario con limpieza atómica de reservas.
     * Como fk_reservas_horario usa ON DELETE RESTRICT, esta operación elimina primero las reservas
     * asociadas y luego el horario en una sola transacción @Transactional.
     */
    @Transactional
    public Map<String, Object> cancelarHorario(Integer idHorario) {
        if (idHorario == null) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "El id del horario es obligatorio.");
        }

        // 1. Bloquear y confirmar que el horario exista
        bloquearYObtenerHorario(idHorario);

        // 2. Eliminar todas las reservas dependientes de ese horario
        int reservasEliminadas = jdbcTemplate.update(
                "DELETE FROM reservas WHERE id_horario = ?",
                idHorario
        );

        // 3. Eliminar el horario ahora que no tiene dependencias activas
        int horariosEliminados = horarioRepository.deleteById(idHorario);
        if (horariosEliminados == 0) {
            throw new ReglaNegocioException(HttpStatus.NOT_FOUND,
                    "No se pudo eliminar el horario con id: " + idHorario);
        }

        return Map.of(
                "mensaje", "Horario cancelado exitosamente junto con " + reservasEliminadas + " reserva(s) asociada(s).",
                "idHorario", idHorario,
                "reservasCanceladas", reservasEliminadas
        );
    }

    /**
     * Funcionalidad de dominio (4): Publicar horario con validación de habilitación y cruce horario.
     */
    @Transactional
    public Horario publicarHorario(Horario horario) {
        if (horario.getFecha() == null || horario.getHoraInicio() == null || horario.getHoraFin() == null) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "La fecha, hora de inicio y hora de fin son obligatorias.");
        }
        if (!horario.getHoraFin().isAfter(horario.getHoraInicio())) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "La hora de fin debe ser estrictamente posterior a la hora de inicio.");
        }
        if (horario.getCupoMax() == null || horario.getCupoMax() <= 0) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "El cupo máximo debe ser mayor a 0.");
        }
        if (horario.getIdTutor() == null || horario.getIdMateria() == null) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "Debe especificar el tutor y la materia para publicar el horario.");
        }

        Integer existeTutor = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tutores WHERE id_tutor = ?",
                Integer.class,
                horario.getIdTutor()
        );
        if (existeTutor == null || existeTutor == 0) {
            throw new ReglaNegocioException(HttpStatus.NOT_FOUND,
                    "No existe ningún tutor con id: " + horario.getIdTutor());
        }

        Integer existeMateria = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM materias WHERE id_materia = ?",
                Integer.class,
                horario.getIdMateria()
        );
        if (existeMateria == null || existeMateria == 0) {
            throw new ReglaNegocioException(HttpStatus.NOT_FOUND,
                    "No existe ninguna materia con id: " + horario.getIdMateria());
        }

        Integer habilitado = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tutor_materia WHERE id_tutor = ? AND id_materia = ?",
                Integer.class,
                horario.getIdTutor(),
                horario.getIdMateria()
        );
        if (habilitado == null || habilitado == 0) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT,
                    "El tutor (id=" + horario.getIdTutor() + ") no está habilitado para dictar la materia (id="
                            + horario.getIdMateria() + ") en tutor_materia.");
        }

        boolean tieneCruce = horarioRepository.existeCruceHorarioTutor(
                horario.getIdTutor(),
                horario.getFecha(),
                horario.getHoraInicio(),
                horario.getHoraFin(),
                null
        );
        if (tieneCruce) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT,
                    "El tutor ya tiene otro horario programado que se cruza en la fecha " + horario.getFecha()
                            + " dentro de la franja " + horario.getHoraInicio() + " - " + horario.getHoraFin() + ".");
        }

        return horarioRepository.save(horario);
    }

    /**
     * Funcionalidad de dominio (5): Publicar recurso académico con autoría exclusiva.
     */
    @Transactional
    public Recurso publicarRecurso(Recurso recurso) {
        if (recurso.getUrlDrive() == null || recurso.getUrlDrive().isBlank()) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "La URL de Drive del recurso es obligatoria.");
        }
        if (recurso.getNomArchivo() == null || recurso.getNomArchivo().isBlank()) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "El nombre del archivo es obligatorio.");
        }
        if (recurso.getIdMateria() == null) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "El id de la materia es obligatorio.");
        }

        recurso.setUrlDrive(recurso.getUrlDrive().trim());
        recurso.setNomArchivo(recurso.getNomArchivo().trim());

        Integer existeMateria = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM materias WHERE id_materia = ?",
                Integer.class,
                recurso.getIdMateria()
        );
        if (existeMateria == null || existeMateria == 0) {
            throw new ReglaNegocioException(HttpStatus.NOT_FOUND,
                    "No existe la materia con id: " + recurso.getIdMateria());
        }

        boolean tieneTutor = recurso.getIdTutor() != null;
        boolean tieneAdmin = recurso.getIdAdmin() != null;

        if (!tieneTutor && !tieneAdmin) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "Autoría inválida: debe especificar exactamente un autor (idTutor o idAdmin); ambos llegaron nulos.");
        }
        if (tieneTutor && tieneAdmin) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT,
                    "Autoría exclusiva violada: un recurso no puede ser publicado simultáneamente por un tutor y un administrador.");
        }

        if (tieneTutor) {
            Integer existeTutor = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM tutores WHERE id_tutor = ?",
                    Integer.class,
                    recurso.getIdTutor()
            );
            if (existeTutor == null || existeTutor == 0) {
                throw new ReglaNegocioException(HttpStatus.NOT_FOUND,
                        "No existe el tutor con id: " + recurso.getIdTutor());
            }

            Integer habilitado = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM tutor_materia WHERE id_tutor = ? AND id_materia = ?",
                    Integer.class,
                    recurso.getIdTutor(),
                    recurso.getIdMateria()
            );
            if (habilitado == null || habilitado == 0) {
                throw new ReglaNegocioException(HttpStatus.CONFLICT,
                        "El tutor (id=" + recurso.getIdTutor() + ") no está habilitado en tutor_materia para publicar recursos de la materia (id="
                                + recurso.getIdMateria() + ").");
            }
        }
        // Si el autor es un administrador, la llave foránea fk_recursos_admin valida su existencia
        // sin consultar directamente la tabla administradores (respetando el mínimo privilegio de usuario_app).

        int nuevoId = recursoRepository.insertarRecurso(recurso);
        recurso.setIdRecurso(nuevoId);
        return recurso;
    }

    private Horario bloquearYObtenerHorario(Integer idHorario) {
        String sql = "SELECT id_horario, fecha, hora_inicio, hora_fin, cupo_max, id_tutor, id_materia "
                + "FROM horarios WHERE id_horario = ? FOR UPDATE";
        List<Horario> resultados = jdbcTemplate.query(sql, (rs, rowNum) -> {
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
                    rs.getInt("id_materia")
            );
        }, idHorario);

        if (resultados.isEmpty()) {
            throw new ReglaNegocioException(HttpStatus.NOT_FOUND,
                    "No existe ningún horario con id: " + idHorario);
        }
        return resultados.get(0);
    }

    private boolean existeCruceHorarioEstudiante(Integer idEstudiante, Horario horarioObjetivo) {
        String sql = """
                SELECT COUNT(*)
                FROM reservas r
                JOIN horarios h ON r.id_horario = h.id_horario
                WHERE r.id_estudiante = ?
                  AND h.fecha = ?
                  AND h.hora_inicio < ?
                  AND h.hora_fin > ?
                """;
        Integer cruces = jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                idEstudiante,
                Date.valueOf(horarioObjetivo.getFecha()),
                Time.valueOf(horarioObjetivo.getHoraFin()),
                Time.valueOf(horarioObjetivo.getHoraInicio())
        );
        return cruces != null && cruces > 0;
    }
}
