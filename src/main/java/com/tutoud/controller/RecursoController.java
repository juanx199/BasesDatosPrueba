package com.tutoud.controller;

import com.tutoud.model.Recurso;
import com.tutoud.repository.RecursoRepository;


import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

@RestController 
@RequestMapping("/api/recursos")
public class RecursoController {

    private final RecursoRepository recursoRepository;

    public RecursoController(RecursoRepository recursoRepository) {
        this.recursoRepository = recursoRepository;
    }

    @GetMapping
    public List<Recurso> getAllRecursos() {
        return recursoRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> crearRecurso(@RequestBody Recurso rec) {
        int id = recursoRepository.insertarRecurso(rec);
        Map<String, Object> resp = new HashMap<>();
        resp.put("id",      id);
        resp.put("mensaje", "Recurso creado exitosamente");
        return ResponseEntity.status(HttpStatus.CREATED).body(resp);
    }

    @PutMapping("/{id}")
    public ResponseEntity<String> actualizarRecurso(@PathVariable int id,
                                                    @RequestBody Recurso rec) {
        int filas = recursoRepository.actualizarRecurso(id, rec);
        if (filas == 0) return ResponseEntity.notFound().build(); // 404
        return ResponseEntity.ok("Recurso actualizado correctamente");  // 200
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> eliminarRecurso(@PathVariable int id) {
        int filas = recursoRepository.eliminarRecurso(id);
        if (filas == 0) return ResponseEntity.notFound().build(); // 404
        return ResponseEntity.ok("Recurso eliminado correctamente");  // 200
    }
    
}
