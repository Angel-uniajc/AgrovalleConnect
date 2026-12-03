package com.agrovalleconnect.agrovalle_connect.controller;

import com.agrovalleconnect.agrovalle_connect.dto.EstadoResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/estado")
public class EstadoController {

    private final String commit;

    public EstadoController(@Value("${RENDER_GIT_COMMIT:}") String commit) {
        this.commit = commit;
    }

    @GetMapping
    public ResponseEntity<EstadoResponse> consultar() {
        return ResponseEntity.ok(new EstadoResponse("UP", "agrovalle-connect", commit));
    }
}
