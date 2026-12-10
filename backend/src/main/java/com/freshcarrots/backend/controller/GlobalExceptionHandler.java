package com.freshcarrots.backend.controller;

import com.freshcarrots.backend.controller.dto.ErrorDTO;
import com.freshcarrots.backend.modelo.resena.ResenaNoEncontradaException;
import com.freshcarrots.backend.modelo.resena.FiltroDiarioInvalidoException;
import com.freshcarrots.backend.servicios.impl.excepciones.*;
import com.freshcarrots.backend.modelo.pelicula.CatalogoNoDisponibleException;
import com.freshcarrots.backend.modelo.pelicula.PeliculaNoEncontradaException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import com.freshcarrots.backend.servicios.impl.excepciones.AvatarInvalidoException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorDTO> parametrosInvalidos(HandlerMethodValidationException ex) {
        return ResponseEntity.badRequest().body(new ErrorDTO("PARAMETRO_INVALIDO",
                "La página debe ser mayor o igual a 0 y el tamaño debe estar entre 1 y 50."));
    }

    @ExceptionHandler(FiltroDiarioInvalidoException.class)
    public ResponseEntity<ErrorDTO> handlerFiltroDiarioInvalido(FiltroDiarioInvalidoException ex) {
        return ResponseEntity.badRequest().body(new ErrorDTO("PARAMETRO_INVALIDO", ex.getMessage()));
    }

    @ExceptionHandler(AvatarInvalidoException.class)
    public ResponseEntity<ErrorDTO> handlerAvatarInvalido(AvatarInvalidoException ex) {
        return ResponseEntity.badRequest().body(new ErrorDTO("AVATAR_INVALIDO", ex.getMessage()));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorDTO> handlerArchivoDemasiadoGrande(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(new ErrorDTO("ARCHIVO_DEMASIADO_GRANDE", "La imagen no puede superar 2 MB."));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErrorDTO> handlerFaltaArchivo(MissingServletRequestPartException ex) {
        return ResponseEntity.badRequest().body(new ErrorDTO("ARCHIVO_REQUERIDO", "Enviá la imagen en el campo archivo."));
    }

    // 400
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDTO> handlerValidaciones(MethodArgumentNotValidException ex) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorDTO("DATOS_INVALIDOS", "Los datos enviados no cumplen con el formato requerido."));
    }

    @ExceptionHandler(TypeMismatchException.class)
    public ResponseEntity<ErrorDTO> handlerParametroInvalido(TypeMismatchException ex) {
        String parametro = ex instanceof MethodArgumentTypeMismatchException m
                ? m.getName() : ex.getPropertyName();
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(  new ErrorDTO("PARAMETRO_INVALIDO",
                "El parámetro '" + parametro + "' tiene un formato inválido."));
    }

    // 401
    @ExceptionHandler(TokenInvalidoException.class)
    public ResponseEntity<ErrorDTO> handlerTokenInvalido(TokenInvalidoException ex) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(new ErrorDTO("TOKEN_INVALIDO", ex.getMessage()));
    }

    // 401
    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<ErrorDTO> handlerCredencialesInvalidas(CredencialesInvalidasException ex) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(new ErrorDTO("CREDENCIALES_INVALIDAS", ex.getMessage()));
    }

    // 401
    @ExceptionHandler(TokenRecuperacionInvalidoException.class)
    public ResponseEntity<ErrorDTO> handlerTokenRecuperacionInvalido(TokenRecuperacionInvalidoException ex) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(new ErrorDTO("TOKEN_RECUPERACION_INVALIDO", ex.getMessage()));
    }

    // 404
    @ExceptionHandler(ResenaNoEncontradaException.class)
    public ResponseEntity<ErrorDTO> handlerResenaNoEncontrada(ResenaNoEncontradaException ex) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(new ErrorDTO("RESENA_NO_ENCONTRADA", ex.getMessage()));
    }

    // 404
    @ExceptionHandler(PeliculaNoEncontradaException.class)
    public ResponseEntity<ErrorDTO> handlerNoEncontrada(PeliculaNoEncontradaException e) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(new ErrorDTO("PELICULA_NO_ENCONTRADA", "No se encontro la pelicula con id dado"  ));
    }
    //409
    @ExceptionHandler(IdentificadorEnUsoException.class)
    public ResponseEntity<ErrorDTO> handlerIdentificadorEnUso(IdentificadorEnUsoException ex) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(new ErrorDTO("IDENTIFICADOR_EN_USO", ex.getMessage()));
    }
    // 500
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDTO> handlerErrorInesperado(Exception ex) {
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorDTO("ERROR_INTERNO", "Ocurrió un error interno en el servidor."));
    }

    // 503
    @ExceptionHandler(CatalogoNoDisponibleException.class)
    public ResponseEntity<ErrorDTO> handlerCatalogoNoDisponible(CatalogoNoDisponibleException ex) {
        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ErrorDTO("CATALOGO_NO_DISPONIBLE",
                        "El catálogo de películas no está disponible. Intentá de nuevo más tarde."));
    }
}
