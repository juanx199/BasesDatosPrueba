package com.tutoud.config;

import java.util.Map;

import org.postgresql.util.PSQLException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.tutoud.exception.ReglaNegocioException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<Map<String, Object>> manejarReglaNegocio(ReglaNegocioException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(Map.of("mensaje", ex.getMessage()));
    }

    @ExceptionHandler(EmptyResultDataAccessException.class)
    public ResponseEntity<Map<String, Object>> manejarNoEncontrado(EmptyResultDataAccessException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("mensaje", "No se encontró el registro solicitado en la base de datos."));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> manejarIntegridadDatos(DataIntegrityViolationException ex) {
        PSQLException psqlEx = extraerPSQLException(ex);
        if (psqlEx != null && psqlEx.getSQLState() != null) {
            String sqlState = psqlEx.getSQLState();
            String constraint = psqlEx.getServerErrorMessage() != null
                    && psqlEx.getServerErrorMessage().getConstraint() != null
                    ? psqlEx.getServerErrorMessage().getConstraint()
                    : "";

            switch (sqlState) {
                case "23505": // unique_violation
                    return ResponseEntity.status(HttpStatus.CONFLICT)
                            .body(Map.of("mensaje", traducirUnique(constraint)));
                case "23503": // foreign_key_violation
                    return ResponseEntity.status(HttpStatus.CONFLICT)
                            .body(Map.of("mensaje", traducirForeignKey(constraint)));
                case "23001": // restrict_violation
                    return ResponseEntity.status(HttpStatus.CONFLICT)
                            .body(Map.of("mensaje", "No se puede eliminar o modificar el registro porque tiene registros dependientes asociados (RESTRICT)."));
                case "23514": // check_violation
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                            .body(Map.of("mensaje", traducirCheck(constraint)));
                default:
                    break;
            }
        }
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("mensaje", "Operación rechazada por restricción de integridad en la base de datos."));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Map<String, Object>> manejarDataAccess(DataAccessException ex) {
        PSQLException psqlEx = extraerPSQLException(ex);
        if (psqlEx != null && psqlEx.getSQLState() != null) {
            String sqlState = psqlEx.getSQLState();
            if ("23505".equals(sqlState)) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                        .body(Map.of("mensaje", "Ya existe un registro duplicado con los mismos datos únicos."));
            }
            if ("23503".equals(sqlState) || "23001".equals(sqlState)) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                        .body(Map.of("mensaje", "Violación de llave foránea o restricción referencial en la base de datos."));
            }
            if ("23514".equals(sqlState)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("mensaje", "Los valores enviados incumplen una restricción CHECK de la base de datos."));
            }
        }
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("mensaje", "Error de acceso a datos en PostgreSQL: " + ex.getMostSpecificCause().getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> manejarJsonInvalido(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("mensaje", "El cuerpo de la petición JSON tiene un formato inválido o tipos de fecha/hora incorrectos (use YYYY-MM-DD y HH:mm:ss)."));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> manejarTipoParametro(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("mensaje", "Parámetro inválido en la URL: " + ex.getName()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> manejarArgumentoInvalido(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("mensaje", ex.getMessage()));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> manejarRutaNoEncontrada(NoResourceFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("mensaje", "Endpoint no encontrado: /" + ex.getResourcePath()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> manejarGeneral(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("mensaje", "Error inesperado en el servidor: " + ex.getMessage()));
    }

    private PSQLException extraerPSQLException(Throwable throwable) {
        Throwable actual = throwable;
        while (actual != null) {
            if (actual instanceof PSQLException psql) {
                return psql;
            }
            actual = actual.getCause();
        }
        return null;
    }

    private String traducirUnique(String constraint) {
        return switch (constraint) {
            case "uq_reservas_estudiante_horario" ->
                    "El estudiante ya tiene una reserva registrada en este horario.";
            case "uq_materias_nombre" ->
                    "Ya existe una materia registrada con ese nombre.";
            case "uq_estudiantes_cod_institucional", "uq_tutores_cod_institucional", "uq_admin_cod_institucional" ->
                    "Ya existe un usuario registrado con ese código institucional.";
            case "uq_estudiantes_correo", "uq_tutores_correo", "uq_admin_correo" ->
                    "Ya existe un usuario registrado con ese correo electrónico.";
            default ->
                    "Ya existe un registro con valores duplicados (violación de restricción UNIQUE).";
        };
    }

    private String traducirForeignKey(String constraint) {
        return switch (constraint) {
            case "fk_horarios_tutor" ->
                    "El tutor especificado no existe en la base de datos.";
            case "fk_horarios_materia" ->
                    "La materia especificada no existe o tiene horarios asociados que impiden su eliminación.";
            case "fk_reservas_estudiante" ->
                    "El estudiante especificado no existe en la base de datos.";
            case "fk_reservas_horario" ->
                    "El horario especificado no existe o tiene reservas activas que impiden su eliminación.";
            case "fk_recursos_materia" ->
                    "La materia asociada al recurso no existe.";
            case "fk_recursos_tutor" ->
                    "El tutor autor especificado no existe.";
            case "fk_recursos_admin" ->
                    "El administrador autor especificado no existe.";
            default ->
                    "La operación viola una restricción de llave foránea (registro referenciado inexistente o con dependencias activas).";
        };
    }

    private String traducirCheck(String constraint) {
        return switch (constraint) {
            case "chk_horarios_cupo" ->
                    "El cupo máximo del horario debe ser mayor a 0.";
            case "chk_horarios_rango_horas" ->
                    "La hora de fin debe ser estrictamente posterior a la hora de inicio.";
            default ->
                    "Los datos enviados no cumplen con las restricciones de validación (CHECK) de la tabla.";
        };
    }
}
