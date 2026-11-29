package com.tutoud.controller;

import com.tutoud.repository.ReporteRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reportes")
public class ReporteController {

    private final ReporteRepository reporteRepository;

    public ReporteController(ReporteRepository reporteRepository) {
        this.reporteRepository = reporteRepository;
    }

    // GET /api/reportes/horarios-sobre-promedio -> 200 OK
    @GetMapping("/horarios-sobre-promedio")
    public ResponseEntity<List<Map<String, Object>>> obtenerHorariosSobrePromedio() {
        return ResponseEntity.ok(reporteRepository.findHorariosSobrePromedio());
    }

    // GET /api/reportes/estudiantes-sin-reservas -> 200 OK
    @GetMapping("/estudiantes-sin-reservas")
    public ResponseEntity<List<Map<String, Object>>> obtenerEstudiantesSinReservas() {
        return ResponseEntity.ok(reporteRepository.findEstudiantesSinReservas());
    }
}
