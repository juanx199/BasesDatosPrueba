package com.tutoud.controller;

import com.tutoud.model.Estudiante;
import com.tutoud.repository.EstudianteRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/estudiantes")
public class EstudianteController {

    private final EstudianteRepository estudianteRepository;

    public EstudianteController(EstudianteRepository estudianteRepository) {
        this.estudianteRepository = estudianteRepository;
    }

    // GET /api/estudiantes -> 200 OK
    @GetMapping
    public ResponseEntity<List<Estudiante>> listarTodos() {
        return ResponseEntity.ok(estudianteRepository.findAll());
    }

    // GET /api/estudiantes/{id} -> 200 OK o 404 Not Found
    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable Integer id) {
        Optional<Estudiante> estudiante = estudianteRepository.findById(id);
        if (estudiante.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "Estudiante no encontrado con id: " + id));
        }
        return ResponseEntity.ok(estudiante.get());
    }

    // POST /api/estudiantes -> 201 Created, 400 Bad Request o 409 Conflict
    @PostMapping
    public ResponseEntity<?> crear(@RequestBody Estudiante estudiante) {
        String error = validarEstudiante(estudiante);
        if (error != null) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", error));
        }
        try {
            limpiarCampos(estudiante);
            Estudiante creado = estudianteRepository.save(estudiante);
            return ResponseEntity.status(HttpStatus.CREATED).body(creado);
        } catch (DataIntegrityViolationException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("mensaje", "Ya existe un estudiante con ese código institucional o correo."));
        }
    }

    // PUT /api/estudiantes/{id} -> 200 OK, 400 Bad Request, 404 Not Found o 409 Conflict
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Integer id, @RequestBody Estudiante estudiante) {
        String error = validarEstudiante(estudiante);
        if (error != null) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", error));
        }
        try {
            limpiarCampos(estudiante);
            int filasAfectadas = estudianteRepository.update(id, estudiante);
            if (filasAfectadas == 0) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("mensaje", "Estudiante no encontrado con id: " + id));
            }
            estudiante.setIdEstudiante(id);
            return ResponseEntity.ok(estudiante);
        } catch (DataIntegrityViolationException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("mensaje", "Ya existe otro estudiante con ese código institucional o correo."));
        }
    }

    // DELETE /api/estudiantes/{id} -> 204 No Content o 404 Not Found
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Integer id) {
        try {
            int filasAfectadas = estudianteRepository.deleteById(id);
            if (filasAfectadas == 0) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("mensaje", "Estudiante no encontrado con id: " + id));
            }
            return ResponseEntity.noContent().build();
        } catch (DataIntegrityViolationException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("mensaje", "No se puede eliminar el estudiante por restricciones de integridad."));
        }
    }

    private String validarEstudiante(Estudiante estudiante) {
        if (estudiante.getCodInstitucional() == null || estudiante.getCodInstitucional() <= 0) {
            return "El código institucional es obligatorio y debe ser un número positivo.";
        }
        if (estudiante.getNombre() == null || estudiante.getNombre().isBlank()) {
            return "El nombre del estudiante es obligatorio.";
        }
        if (estudiante.getCorreo() == null || estudiante.getCorreo().isBlank()) {
            return "El correo del estudiante es obligatorio.";
        }
        if (estudiante.getContrasena() == null || estudiante.getContrasena().isBlank()) {
            return "La contraseña del estudiante es obligatoria.";
        }
        return null;
    }

    private void limpiarCampos(Estudiante estudiante) {
        estudiante.setNombre(estudiante.getNombre().trim());
        estudiante.setCorreo(estudiante.getCorreo().trim());
    }
}
