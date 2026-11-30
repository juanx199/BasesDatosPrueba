package com.tutoud.controller;

import com.tutoud.model.Materia;
import com.tutoud.model.Tutor;
import com.tutoud.repository.MateriaRepository;
import com.tutoud.repository.TutorRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/tutores")
public class TutorController {

    private final TutorRepository tutorRepository;
    private final MateriaRepository materiaRepository;

    public TutorController(TutorRepository tutorRepository, MateriaRepository materiaRepository) {
        this.tutorRepository = tutorRepository;
        this.materiaRepository = materiaRepository;
    }

    // GET /api/tutores -> 200 OK
    @GetMapping
    public ResponseEntity<List<Tutor>> listarTodos() {
        return ResponseEntity.ok(tutorRepository.findAll());
    }

    // GET /api/tutores/{id} -> 200 OK o 404 Not Found
    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable Integer id) {
        Optional<Tutor> tutor = tutorRepository.findById(id);
        if (tutor.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "Tutor no encontrado con id: " + id));
        }
        return ResponseEntity.ok(tutor.get());
    }

    // POST /api/tutores -> 201 Created, 400 Bad Request o 409 Conflict
    @PostMapping
    public ResponseEntity<?> crear(@RequestBody Tutor tutor) {
        String error = validarTutor(tutor);
        if (error != null) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", error));
        }
        try {
            limpiarCampos(tutor);
            Tutor creado = tutorRepository.save(tutor);
            return ResponseEntity.status(HttpStatus.CREATED).body(creado);
        } catch (DataIntegrityViolationException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("mensaje", "Ya existe un tutor con ese código institucional o correo."));
        }
    }

    // PUT /api/tutores/{id} -> 200 OK, 400 Bad Request, 404 Not Found o 409 Conflict
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Integer id, @RequestBody Tutor tutor) {
        String error = validarTutor(tutor);
        if (error != null) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", error));
        }
        try {
            limpiarCampos(tutor);
            int filas = tutorRepository.update(id, tutor);
            if (filas == 0) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("mensaje", "Tutor no encontrado con id: " + id));
            }
            tutor.setIdTutor(id);
            return ResponseEntity.ok(tutor);
        } catch (DataIntegrityViolationException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("mensaje", "Ya existe otro tutor con ese código institucional o correo."));
        }
    }

    // Nota de diseño DCL: No se expone DELETE /api/tutores/{id} porque usuario_app
    // no tiene permiso DELETE sobre la tabla tutores (principio de mínimo privilegio).

    // GET /api/tutores/{id}/materias -> 200 OK o 404 Not Found
    @GetMapping("/{id}/materias")
    public ResponseEntity<?> listarMateriasDelTutor(@PathVariable Integer id) {
        if (tutorRepository.findById(id).isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "Tutor no encontrado con id: " + id));
        }
        List<Materia> materias = tutorRepository.findMateriasByTutorId(id);
        return ResponseEntity.ok(materias);
    }

    // POST /api/tutores/{id}/materias/{idMateria} -> 201 Created, 404 Not Found o 409 Conflict
    @PostMapping("/{id}/materias/{idMateria}")
    public ResponseEntity<?> habilitarMateria(@PathVariable Integer id, @PathVariable Integer idMateria) {
        if (tutorRepository.findById(id).isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "Tutor no encontrado con id: " + id));
        }
        if (materiaRepository.findById(idMateria).isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "Materia no encontrada con id: " + idMateria));
        }
        try {
            tutorRepository.habilitarMateria(id, idMateria);
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "mensaje", "Tutor habilitado exitosamente para dictar la materia.",
                    "idTutor", id,
                    "idMateria", idMateria
            ));
        } catch (DataIntegrityViolationException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("mensaje", "El tutor ya está habilitado para esa materia."));
        }
    }

    // DELETE /api/tutores/{id}/materias/{idMateria} -> 204 No Content o 404 Not Found
    @DeleteMapping("/{id}/materias/{idMateria}")
    public ResponseEntity<?> deshabilitarMateria(@PathVariable Integer id, @PathVariable Integer idMateria) {
        int filas = tutorRepository.deshabilitarMateria(id, idMateria);
        if (filas == 0) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "No existe habilitación para el tutor " + id + " en la materia " + idMateria + "."));
        }
        return ResponseEntity.noContent().build();
    }

    private String validarTutor(Tutor tutor) {
        if (tutor.getCodInstitucional() == null || tutor.getCodInstitucional() <= 0) {
            return "El código institucional es obligatorio y debe ser un número positivo.";
        }
        if (tutor.getNombre() == null || tutor.getNombre().isBlank()) {
            return "El nombre del tutor es obligatorio.";
        }
        if (tutor.getCorreo() == null || tutor.getCorreo().isBlank()) {
            return "El correo del tutor es obligatorio.";
        }
        if (tutor.getContrasena() == null || tutor.getContrasena().isBlank()) {
            return "La contraseña del tutor es obligatoria.";
        }
        return null;
    }

    private void limpiarCampos(Tutor tutor) {
        tutor.setNombre(tutor.getNombre().trim());
        tutor.setCorreo(tutor.getCorreo().trim());
    }
}
