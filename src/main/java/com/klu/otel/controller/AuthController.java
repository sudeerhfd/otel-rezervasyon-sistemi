package com.klu.otel.controller;

import com.klu.otel.dto.GirisIstegi;
import com.klu.otel.dto.GirisYaniti;
import com.klu.otel.dto.KayitIstegi;
import com.klu.otel.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/kayit")
    public ResponseEntity<GirisYaniti> kayitOl(@Valid @RequestBody KayitIstegi istek) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.musteriKayit(istek));
    }

    @PostMapping("/giris")
    public ResponseEntity<GirisYaniti> girisYap(@Valid @RequestBody GirisIstegi istek) {
        return ResponseEntity.ok(authService.girisYap(istek));
    }
}
