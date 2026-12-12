package com.freshcarrots.backend.controller;

import com.freshcarrots.backend.controller.dto.ErrorDTO;
import com.freshcarrots.backend.modelo.resena.ResenaNoEncontradaException;
import com.freshcarrots.backend.modelo.resena.FiltroDiarioInvalidoException;
import com.freshcarrots.backend.servicios.impl.excepciones.*;
import com.freshcarrots.backend.modelo.pelicula.CatalogoNoDisponibleException;
import com.freshcarrots.backend.modelo.pelicula.PeliculaNoEncontradaException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.stream.Collectors;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // 404
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorDTO> handlerRutaInexistente(NoResourceFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorDTO("RECURSO_NO_ENCONTRADO", "La ruta solicitada no existe."));
    }

    // 405
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorDTO> handlerMetodoNoPermitido(HttpRequestMethodNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(new ErrorDTO("METODO_NO_PERMITIDO", "El método " + ex.getMethod() + " no está permitido en esta ruta."));
    }

    // 401: el único header obligatorio de la API es Authorization
    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ErrorDTO> handlerFaltaHeader(MissingRequestHeaderException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ErrorDTO("TOKEN_REQUERIDO", "Falta el header " + ex.getHeaderName() + "."));
    }

    // 400
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorDTO> handlerCuerpoIlegible(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest()
                .body(new ErrorDTO("CUERPO_INVALIDO", "El cuerpo del pedido falta o no es un JSON válido."));
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorDTO> parametrosInvalidos(HandlerMethodValidationException ex) {
        // Ej.: "size: debe ser menor que o igual a 50"; un mensaje por parámetro que falló.
        String detalle = ex.getParameterValidationResults().stream()
                .flatMap(r -> r.getResolvableErrors().stream()
                        .map(e -> r.getMethodParameter().getParameterName() + ": " + e.getDefaultMessage()))
                .collect(Collectors.joining("; "));
        return ResponseEntity.badRequest().body(new ErrorDTO("PARAMETRO_INVALIDO",
                detalle.isEmpty() ? "Hay parámetros inválidos." : detalle));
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
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE)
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
    // 409: dos pedidos simultáneos pasan la verificación previa y la restricción única de la base frena al segundo
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorDTO> handlerConflicto(DataIntegrityViolationException ex) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(new ErrorDTO("CONFLICTO", "Los datos entran en conflicto con un registro existente. Revisalos e intentá de nuevo."));
    }
    // 429
    @ExceptionHandler(DemasiadosIntentosException.class)
    public ResponseEntity<ErrorDTO> handlerDemasiadosIntentos(DemasiadosIntentosException ex) {
        return ResponseEntity
                .status(HttpStatus.TOO_MANY_REQUESTS)
                .body(new ErrorDTO("DEMASIADOS_INTENTOS", ex.getMessage()));
    }

    // 500
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDTO> handlerErrorInesperado(Exception ex) {
        log.error("Error inesperado", ex);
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
