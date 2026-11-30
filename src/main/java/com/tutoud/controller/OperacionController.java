package com.tutoud.controller;

import com.tutoud.model.Horario;
import com.tutoud.model.Recurso;
import com.tutoud.model.Reserva;
import com.tutoud.service.OperacionDominioService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/operaciones")
public class OperacionController {

    private final OperacionDominioService operacionDominioService;

    public OperacionController(OperacionDominioService operacionDominioService) {
        this.operacionDominioService = operacionDominioService;
    }

    // (1) POST /api/operaciones/reservar -> 201 Created, 400, 404 o 409
    @PostMapping("/reservar")
    public ResponseEntity<Map<String, Object>> agendarReserva(@RequestBody Map<String, Integer> body) {
        Integer idEstudiante = body != null ? body.get("idEstudiante") : null;
        Integer idHorario = body != null ? body.get("idHorario") : null;
        Reserva creada = operacionDominioService.agendarReserva(idEstudiante, idHorario);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "mensaje", "Reserva agendada exitosamente tras validar cupo disponible, duplicidad y cruce horario.",
                "reserva", creada
        ));
    }

    // (2) PUT /api/operaciones/reservas/{id}/reprogramar -> 200 OK, 400, 404 o 409
    @PutMapping("/reservas/{id}/reprogramar")
    public ResponseEntity<Map<String, Object>> reprogramarReserva(@PathVariable Integer id,
                                                                  @RequestBody Map<String, Integer> body) {
        Integer idHorarioNuevo = body != null ? body.get("idHorarioNuevo") : null;
        Reserva reprogramada = operacionDominioService.reprogramarReserva(id, idHorarioNuevo);
        return ResponseEntity.ok(Map.of(
                "mensaje", "Reserva reprogramada exitosamente de forma atómica.",
                "reservaAnteriorId", id,
                "reserva", reprogramada
        ));
    }

    // (3) DELETE /api/operaciones/horarios/{id}/cancelar -> 200 OK, 400 o 404
    @DeleteMapping("/horarios/{id}/cancelar")
    public ResponseEntity<Map<String, Object>> cancelarHorario(@PathVariable Integer id) {
        Map<String, Object> resultado = operacionDominioService.cancelarHorario(id);
        return ResponseEntity.ok(resultado);
    }

    // (4) POST /api/operaciones/horarios/publicar -> 201 Created, 400, 404 o 409
    @PostMapping("/horarios/publicar")
    public ResponseEntity<Map<String, Object>> publicarHorario(@RequestBody Horario horario) {
        Horario publicado = operacionDominioService.publicarHorario(horario);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "mensaje", "Horario publicado exitosamente tras validar habilitación del tutor y disponibilidad horaria.",
                "horario", publicado
        ));
    }

    // (5) POST /api/operaciones/recursos/publicar -> 201 Created, 400, 404 o 409
    @PostMapping("/recursos/publicar")
    public ResponseEntity<Map<String, Object>> publicarRecurso(@RequestBody Recurso recurso) {
        Recurso publicado = operacionDominioService.publicarRecurso(recurso);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "mensaje", "Recurso publicado exitosamente tras validar la materia y su autoría exclusiva.",
                "recurso", publicado
        ));
    }
}
