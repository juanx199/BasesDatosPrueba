package com.tutoud.controller;

import com.tutoud.model.Horario;
import com.tutoud.model.Recurso;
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

    // (a) POST /api/operaciones/horarios/publicar -> 201 Created, 400, 404 o 409
    @PostMapping("/horarios/publicar")
    public ResponseEntity<Map<String, Object>> publicarHorario(@RequestBody Horario horario) {
        Horario publicado = operacionDominioService.publicarHorario(horario);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "mensaje", "Horario publicado exitosamente tras validar habilitación del tutor y disponibilidad horaria.",
                "horario", publicado
        ));
    }

    // (b) POST /api/operaciones/recursos/publicar -> 201 Created, 400, 404 o 409
    @PostMapping("/recursos/publicar")
    public ResponseEntity<Map<String, Object>> publicarRecurso(@RequestBody Recurso recurso) {
        Recurso publicado = operacionDominioService.publicarRecurso(recurso);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "mensaje", "Recurso publicado exitosamente tras validar la materia y su autoría exclusiva.",
                "recurso", publicado
        ));
    }
}
