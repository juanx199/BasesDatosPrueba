package com.tutoud.controller;

import com.tutoud.exception.ReglaNegocioException;
import com.tutoud.model.Horario;
import com.tutoud.model.Reserva;
import com.tutoud.repository.HorarioRepository;
import com.tutoud.repository.ReservaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/reservas")
public class ReservaController {

    private final ReservaRepository reservaRepository;
    private final HorarioRepository horarioRepository;

    public ReservaController(ReservaRepository reservaRepository, HorarioRepository horarioRepository) {
        this.reservaRepository = reservaRepository;
        this.horarioRepository = horarioRepository;
    }

    // GET /api/reservas -> 200 OK
    @GetMapping
    public ResponseEntity<List<Reserva>> listarTodas() {
        return ResponseEntity.ok(reservaRepository.findAll());
    }

    // GET /api/reservas/{id} -> 200 OK o 404 Not Found
    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable Integer id) {
        Optional<Reserva> reserva = reservaRepository.findById(id);
        if (reserva.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "Reserva no encontrada con id: " + id));
        }
        return ResponseEntity.ok(reserva.get());
    }

    // POST /api/reservas -> 201 Created, 400 Bad Request, 404 Not Found o 409 Conflict
    @PostMapping
    public ResponseEntity<Reserva> crear(@RequestBody Reserva reserva) {
        if (reserva.getIdEstudiante() == null || reserva.getIdHorario() == null) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "El id del estudiante y el id del horario son obligatorios.");
        }

        Horario horario = horarioRepository.findById(reserva.getIdHorario())
                .orElseThrow(() -> new ReglaNegocioException(HttpStatus.NOT_FOUND,
                        "No existe el horario con id: " + reserva.getIdHorario()));

        int inscritos = reservaRepository.contarPorHorario(horario.getIdHorario());
        if (inscritos >= horario.getCupoMax()) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT,
                    "El horario seleccionado ya alcanzó su cupo máximo (" + horario.getCupoMax() + ").");
        }

        Reserva creada = reservaRepository.save(reserva);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    // PUT /api/reservas/{id} -> 200 OK, 400 Bad Request, 404 Not Found o 409 Conflict
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Integer id, @RequestBody Reserva reserva) {
        if (reserva.getIdEstudiante() == null || reserva.getIdHorario() == null) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "El id del estudiante y el id del horario son obligatorios.");
        }

        Reserva actual = reservaRepository.findById(id)
                .orElseThrow(() -> new ReglaNegocioException(HttpStatus.NOT_FOUND,
                        "Reserva no encontrada con id: " + id));

        Horario horarioDestino = horarioRepository.findById(reserva.getIdHorario())
                .orElseThrow(() -> new ReglaNegocioException(HttpStatus.NOT_FOUND,
                        "No existe el horario con id: " + reserva.getIdHorario()));

        if (!actual.getIdHorario().equals(reserva.getIdHorario())) {
            int inscritos = reservaRepository.contarPorHorario(horarioDestino.getIdHorario());
            if (inscritos >= horarioDestino.getCupoMax()) {
                throw new ReglaNegocioException(HttpStatus.CONFLICT,
                        "El nuevo horario seleccionado no tiene cupos disponibles.");
            }
        }

        int filasAfectadas = reservaRepository.update(id, reserva);
        if (filasAfectadas == 0) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "Reserva no encontrada con id: " + id));
        }

        return ResponseEntity.ok(reservaRepository.findById(id).orElse(reserva));
    }

    // DELETE /api/reservas/{id} -> 204 No Content o 404 Not Found
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Integer id) {
        int filasAfectadas = reservaRepository.deleteById(id);
        if (filasAfectadas == 0) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "Reserva no encontrada con id: " + id));
        }
        return ResponseEntity.noContent().build();
    }
}
