package com.tutoud.controller;

import com.tutoud.exception.ReglaNegocioException;
import com.tutoud.model.Horario;
import com.tutoud.repository.HorarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/horarios")
public class HorarioController {

    private final HorarioRepository horarioRepository;

    public HorarioController(HorarioRepository horarioRepository) {
        this.horarioRepository = horarioRepository;
    }

    // GET /api/horarios -> 200 OK
    @GetMapping
    public ResponseEntity<List<Horario>> listarTodos() {
        return ResponseEntity.ok(horarioRepository.findAll());
    }

    // GET /api/horarios/{id} -> 200 OK o 404 Not Found
    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable Integer id) {
        Optional<Horario> horario = horarioRepository.findById(id);
        if (horario.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "Horario no encontrado con id: " + id));
        }
        return ResponseEntity.ok(horario.get());
    }

    // POST /api/horarios -> 201 Created, 400 Bad Request o 409 Conflict
    @PostMapping
    public ResponseEntity<Horario> crear(@RequestBody Horario horario) {
        validarDatosHorario(horario);
        Horario creado = horarioRepository.save(horario);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    // PUT /api/horarios/{id} -> 200 OK, 400 Bad Request, 404 Not Found o 409 Conflict
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Integer id, @RequestBody Horario horario) {
        validarDatosHorario(horario);
        int filasAfectadas = horarioRepository.update(id, horario);
        if (filasAfectadas == 0) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "Horario no encontrado con id: " + id));
        }
        horario.setIdHorario(id);
        return ResponseEntity.ok(horario);
    }

    // DELETE /api/horarios/{id} -> 204 No Content, 404 Not Found o 409 Conflict
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Integer id) {
        int filasAfectadas = horarioRepository.deleteById(id);
        if (filasAfectadas == 0) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "Horario no encontrado con id: " + id));
        }
        return ResponseEntity.noContent().build();
    }

    private void validarDatosHorario(Horario horario) {
        if (horario.getFecha() == null || horario.getHoraInicio() == null || horario.getHoraFin() == null) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "La fecha, hora de inicio y hora de fin son obligatorias.");
        }
        if (!horario.getHoraFin().isAfter(horario.getHoraInicio())) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "La hora de fin debe ser posterior a la hora de inicio.");
        }
        if (horario.getCupoMax() == null || horario.getCupoMax() <= 0) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "El cupo máximo debe ser mayor a 0.");
        }
        if (horario.getIdTutor() == null || horario.getIdMateria() == null) {
            throw new ReglaNegocioException(HttpStatus.BAD_REQUEST,
                    "El id del tutor y el id de la materia son obligatorios.");
        }
    }
}
