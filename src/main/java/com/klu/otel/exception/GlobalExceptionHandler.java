package com.klu.otel.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IsKuraliIhlaliException.class)
    public ResponseEntity<Map<String, Object>> isKuraliHatasi(IsKuraliIhlaliException ex) {
        return yanitOlustur(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(KaynakBulunamadiException.class)
    public ResponseEntity<Map<String, Object>> kaynakBulunamadi(KaynakBulunamadiException ex) {
        return yanitOlustur(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, Object>> hataliGiris(BadCredentialsException ex) {
        return yanitOlustur(HttpStatus.UNAUTHORIZED, "Kullanici kimligi veya sifre hatali.");
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, Object>> kimlikDogrulamaHatasi(AuthenticationException ex) {
        return yanitOlustur(HttpStatus.UNAUTHORIZED, "Kimlik dogrulamasi basarisiz: " + ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> yetkiHatasi(AccessDeniedException ex) {
        return yanitOlustur(HttpStatus.FORBIDDEN, "Bu islemi gerceklestirme yetkiniz yok.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> dogrulamaHatasi(MethodArgumentNotValidException ex) {
        String detay = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        return yanitOlustur(HttpStatus.BAD_REQUEST, detay);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> okunamayanIstek(HttpMessageNotReadableException ex) {
        return yanitOlustur(HttpStatus.BAD_REQUEST, "Gecersiz istek bicimi veya alan degeri.");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> eksikParametre(MissingServletRequestParameterException ex) {
        return yanitOlustur(HttpStatus.BAD_REQUEST, "Zorunlu parametre eksik: " + ex.getParameterName());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> tipUyusmazligi(MethodArgumentTypeMismatchException ex) {
        return yanitOlustur(HttpStatus.BAD_REQUEST, "Gecersiz parametre degeri: " + ex.getName());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> veriButunluguHatasi(DataIntegrityViolationException ex) {
        return yanitOlustur(HttpStatus.BAD_REQUEST, "Veri butunlugu veya benzersizlik kisiti ihlali.");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> gecersizArguman(IllegalArgumentException ex) {
        return yanitOlustur(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    private ResponseEntity<Map<String, Object>> yanitOlustur(HttpStatus durum, String mesaj) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("zaman", LocalDateTime.now().toString());
        body.put("durum", durum.value());
        body.put("hata", mesaj);
        return ResponseEntity.status(durum).body(body);
    }
}
