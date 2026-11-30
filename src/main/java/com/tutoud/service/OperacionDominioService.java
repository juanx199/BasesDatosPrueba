package com.tutoud.service;

import com.tutoud.exception.ReglaNegocioException;
import com.tutoud.model.Horario;
import com.tutoud.model.Recurso;
import com.tutoud.repository.HorarioRepository;
import com.tutoud.repository.RecursoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OperacionDominioService {

        private final JdbcTemplate jdbcTemplate;
        private final HorarioRepository horarioRepository;
        private final RecursoRepository recursoRepository;

        public OperacionDominioService(JdbcTemplate jdbcTemplate,
                        HorarioRepository horarioRepository,
                        RecursoRepository recursoRepository) {
                this.jdbcTemplate = jdbcTemplate;
                this.horarioRepository = horarioRepository;
                this.recursoRepository = recursoRepository;
        }

        /**
         * Funcionalidad de dominio (a): Publicar horario con validación de habilitación
         * y cruce horario.
         * 1. Valida datos básicos del horario.
         * 2. Verifica existencia de tutor y materia.
         * 3. Valida que el tutor esté habilitado para dictar la materia en
         * tutor_materia.
         * 4. Valida que el tutor no tenga cruce de horario en la misma fecha y franja
         * horaria.
         * 5. Inserta el horario en la base de datos dentro de una transacción.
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

                // Validar existencia del tutor
                Integer existeTutor = jdbcTemplate.queryForObject(
                                "SELECT COUNT(*) FROM tutores WHERE id_tutor = ?",
                                Integer.class,
                                horario.getIdTutor());
                if (existeTutor == null || existeTutor == 0) {
                        throw new ReglaNegocioException(HttpStatus.NOT_FOUND,
                                        "No existe ningún tutor con id: " + horario.getIdTutor());
                }

                // Validar existencia de la materia
                Integer existeMateria = jdbcTemplate.queryForObject(
                                "SELECT COUNT(*) FROM materias WHERE id_materia = ?",
                                Integer.class,
                                horario.getIdMateria());
                if (existeMateria == null || existeMateria == 0) {
                        throw new ReglaNegocioException(HttpStatus.NOT_FOUND,
                                        "No existe ninguna materia con id: " + horario.getIdMateria());
                }

                // Validar que el tutor esté habilitado para dictar la materia en tutor_materia
                Integer habilitado = jdbcTemplate.queryForObject(
                                "SELECT COUNT(*) FROM tutor_materia WHERE id_tutor = ? AND id_materia = ?",
                                Integer.class,
                                horario.getIdTutor(),
                                horario.getIdMateria());
                if (habilitado == null || habilitado == 0) {
                        throw new ReglaNegocioException(HttpStatus.CONFLICT,
                                        "El tutor (id=" + horario.getIdTutor()
                                                        + ") no está habilitado para dictar la materia (id="
                                                        + horario.getIdMateria() + ") en tutor_materia.");
                }

                // Validar que el tutor no tenga cruce de horario en la misma fecha y franja
                // horaria
                boolean tieneCruce = horarioRepository.existeCruceHorarioTutor(
                                horario.getIdTutor(),
                                horario.getFecha(),
                                horario.getHoraInicio(),
                                horario.getHoraFin(),
                                null);
                if (tieneCruce) {
                        throw new ReglaNegocioException(HttpStatus.CONFLICT,
                                        "El tutor ya tiene otro horario programado que se cruza en la fecha "
                                                        + horario.getFecha()
                                                        + " dentro de la franja " + horario.getHoraInicio() + " - "
                                                        + horario.getHoraFin() + ".");
                }

                return horarioRepository.save(horario);
        }

        /**
         * Funcionalidad de dominio (b): Publicar recurso académico con autoría
         * exclusiva.
         * 1. Valida campos obligatorios del recurso (urlDrive, nomArchivo, idMateria).
         * 2. Valida existencia de la materia en materias.
         * 3. Valida autoría exclusiva: exactamente un tutor habilitado en tutor_materia
         * O un administrador válido,
         * rechazando si ambos vienen nulos o ambos vienen llenos.
         * 4. Inserta el recurso en la base de datos dentro de una transacción.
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

                // 1. Validar existencia de la materia
                Integer existeMateria = jdbcTemplate.queryForObject(
                                "SELECT COUNT(*) FROM materias WHERE id_materia = ?",
                                Integer.class,
                                recurso.getIdMateria());
                if (existeMateria == null || existeMateria == 0) {
                        throw new ReglaNegocioException(HttpStatus.NOT_FOUND,
                                        "No existe la materia con id: " + recurso.getIdMateria());
                }

                // 2. Validar autoría exclusiva (XOR: exactamente uno entre idTutor e idAdmin)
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
                                        recurso.getIdTutor());
                        if (existeTutor == null || existeTutor == 0) {
                                throw new ReglaNegocioException(HttpStatus.NOT_FOUND,
                                                "No existe el tutor con id: " + recurso.getIdTutor());
                        }

                        Integer habilitado = jdbcTemplate.queryForObject(
                                        "SELECT COUNT(*) FROM tutor_materia WHERE id_tutor = ? AND id_materia = ?",
                                        Integer.class,
                                        recurso.getIdTutor(),
                                        recurso.getIdMateria());
                        if (habilitado == null || habilitado == 0) {
                                throw new ReglaNegocioException(HttpStatus.CONFLICT,
                                                "El tutor (id=" + recurso.getIdTutor()
                                                                + ") no está habilitado en tutor_materia para publicar recursos de la materia (id="
                                                                + recurso.getIdMateria() + ").");
                        }
                }
                // Si el autor es un administrador, la llave foránea fk_recursos_admin valida su
                // existencia
                // sin consultar directamente la tabla administradores (respetando el mínimo
                // privilegio de usuario_app).

                int nuevoId = recursoRepository.insertarRecurso(recurso);
                recurso.setIdRecurso(nuevoId);
                return recurso;
        }
}
