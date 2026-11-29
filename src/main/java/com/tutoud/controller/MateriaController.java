package com.tutoud.controller;

import com.tutoud.model.Materia;
import com.tutoud.repository.MateriaRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/materias")
public class MateriaController {

    private final MateriaRepository materiaRepository;

    public MateriaController(MateriaRepository materiaRepository) {
        this.materiaRepository = materiaRepository;
    }

    // GET /api/materias -> 200 OK
    @GetMapping
    public ResponseEntity<List<Materia>> listarTodas() {
        return ResponseEntity.ok(materiaRepository.findAll());
    }

    // GET /api/materias/{id} -> 200 OK o 404 Not Found
    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable Integer id) {
        Optional<Materia> materia = materiaRepository.findById(id);
        if (materia.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "Materia no encontrada con id: " + id));
        }
        return ResponseEntity.ok(materia.get());
    }

    // POST /api/materias -> 201 Created, 400 Bad Request o 409 Conflict
    @PostMapping
    public ResponseEntity<?> crear(@RequestBody Materia materia) {
        if (materia.getNomMateria() == null || materia.getNomMateria().isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", "El nombre de la materia es obligatorio."));
        }
        try {
            materia.setNomMateria(materia.getNomMateria().trim());
            Materia creada = materiaRepository.save(materia);
            return ResponseEntity.status(HttpStatus.CREATED).body(creada);
        } catch (DataIntegrityViolationException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("mensaje", "Ya existe una materia con el nombre: " + materia.getNomMateria()));
        }
    }

    // PUT /api/materias/{id} -> 200 OK, 400 Bad Request, 404 Not Found o 409 Conflict
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Integer id, @RequestBody Materia materia) {
        if (materia.getNomMateria() == null || materia.getNomMateria().isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", "El nombre de la materia es obligatorio."));
        }
        try {
            materia.setNomMateria(materia.getNomMateria().trim());
            int filasAfectadas = materiaRepository.update(id, materia);
            if (filasAfectadas == 0) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("mensaje", "Materia no encontrada con id: " + id));
            }
            materia.setIdMateria(id);
            return ResponseEntity.ok(materia);
        } catch (DataIntegrityViolationException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("mensaje", "Ya existe otra materia con el nombre: " + materia.getNomMateria()));
        }
    }

    // DELETE /api/materias/{id} -> 204 No Content, 404 Not Found o 409 Conflict
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Integer id) {
        try {
            int filasAfectadas = materiaRepository.deleteById(id);
            if (filasAfectadas == 0) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("mensaje", "Materia no encontrada con id: " + id));
            }
            return ResponseEntity.noContent().build();
        } catch (DataIntegrityViolationException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("mensaje", "No se puede eliminar la materia porque tiene horarios activos asociados."));
        }
    }
}
