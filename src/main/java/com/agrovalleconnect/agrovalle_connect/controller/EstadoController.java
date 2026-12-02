package com.agrovalleconnect.agrovalle_connect.controller;

import com.agrovalleconnect.agrovalle_connect.dto.EstadoResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/estado")
public class EstadoController {

    @GetMapping
    public ResponseEntity<EstadoResponse> consultar() {
        return ResponseEntity.ok(new EstadoResponse("UP", "agrovalle-connect"));
    }
}
