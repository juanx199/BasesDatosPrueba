package com.tutoud.controller;

import com.tutoud.model.Recurso;
import com.tutoud.repository.RecursoRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/recursos")
public class RecursoController {

    private final RecursoRepository recursoRepository;

    public RecursoController(RecursoRepository recursoRepository) {
        this.recursoRepository = recursoRepository;
    }

    // GET /api/recursos -> 200 OK
    @GetMapping

    public ResponseEntity<List<Recurso>> getAllRecursos() {
        return ResponseEntity.ok(recursoRepository.findAll());
    }

    // GET /api/recursos/{id} -> 200 OK o 404 Not Found
    @GetMapping("/{id}")
    public ResponseEntity<?> getRecursoById(@PathVariable int id) {
        Optional<Recurso> recurso = recursoRepository.findById(id);
        if (recurso.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "Recurso no encontrado con id: " + id));
        }
        return ResponseEntity.ok(recurso.get());
    }

    // POST /api/recursos -> 201 Created, 400 Bad Request o 409 Conflict
    @PostMapping

    public ResponseEntity<?> crearRecurso(@RequestBody Recurso rec) {
        String error = validarRecurso(rec);
        if (error != null) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", error));
        }
        rec.setUrlDrive(rec.getUrlDrive().trim());
        rec.setNomArchivo(rec.getNomArchivo().trim());
        int id = recursoRepository.insertarRecurso(rec);
        Map<String, Object> resp = new HashMap<>();
        resp.put("id", id);
        resp.put("idRecurso", id);
        resp.put("mensaje", "Recurso creado exitosamente");
        return ResponseEntity.status(HttpStatus.CREATED).body(resp);
    }

    // PUT /api/recursos/{id} -> 200 OK, 400 Bad Request, 404 Not Found o 409
    // Conflict
    @PutMapping("/{id}")

    public ResponseEntity<?> actualizarRecurso(@PathVariable int id,
            @RequestBody Recurso rec) {
        String error = validarRecurso(rec);
        if (error != null) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", error));
        }
        rec.setUrlDrive(rec.getUrlDrive().trim());
        rec.setNomArchivo(rec.getNomArchivo().trim());
        int filas = recursoRepository.actualizarRecurso(id, rec);
        if (filas == 0) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "Recurso no encontrado con id: " + id));
        }
        return ResponseEntity.ok(Map.of("mensaje", "Recurso actualizado correctamente"));
    }

    // DELETE /api/recursos/{id} -> 200 OK o 404 Not Found
    @DeleteMapping("/{id}")

    public ResponseEntity<?> eliminarRecurso(@PathVariable int id) {
        int filas = recursoRepository.eliminarRecurso(id);
        if (filas == 0) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "Recurso no encontrado con id: " + id));
        }
        return ResponseEntity.ok(Map.of("mensaje", "Recurso eliminado correctamente"));
    }

    private String validarRecurso(Recurso rec) {
        if (rec.getUrlDrive() == null || rec.getUrlDrive().isBlank()) {
            return "La URL de Drive del recurso es obligatoria.";
        }
        if (rec.getNomArchivo() == null || rec.getNomArchivo().isBlank()) {
            return "El nombre del archivo es obligatorio.";
        }
        if (rec.getIdMateria() == null) {
            return "El id de la materia es obligatorio.";
        }
        return null;
    }
}
