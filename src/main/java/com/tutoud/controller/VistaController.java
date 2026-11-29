package com.tutoud.controller;

import com.tutoud.repository.VistaRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/vistas")
public class VistaController {

    private final VistaRepository vistaRepository;

    public VistaController(VistaRepository vistaRepository) {
        this.vistaRepository = vistaRepository;
    }

    // GET /api/vistas/horarios-detallados?materia=... -> 200 OK
    @GetMapping("/horarios-detallados")
    public ResponseEntity<List<Map<String, Object>>> horariosDetallados(
            @RequestParam(required = false) String materia) {
        return ResponseEntity.ok(vistaRepository.findHorariosDetallados(materia));
    }

    // GET /api/vistas/demanda-materias -> 200 OK
    @GetMapping("/demanda-materias")
    public ResponseEntity<List<Map<String, Object>>> demandaMaterias() {
        return ResponseEntity.ok(vistaRepository.findDemandaMaterias());
    }

    // GET /api/vistas/horarios-amplios -> 200 OK
    @GetMapping("/horarios-amplios")
    public ResponseEntity<List<Map<String, Object>>> horariosAmplios() {
        return ResponseEntity.ok(vistaRepository.findHorariosAmplios());
    }

    // GET /api/vistas/estudiantes-publico -> 200 OK
    @GetMapping("/estudiantes-publico")
    public ResponseEntity<List<Map<String, Object>>> estudiantesPublico() {
        return ResponseEntity.ok(vistaRepository.findEstudiantesPublico());
    }
}
