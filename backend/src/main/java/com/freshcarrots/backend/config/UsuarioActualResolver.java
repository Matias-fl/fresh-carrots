package com.freshcarrots.backend.config;

import com.freshcarrots.backend.modelo.usuario.Usuario;
import com.freshcarrots.backend.servicios.UsuarioService;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Component
public class UsuarioActualResolver implements HandlerMethodArgumentResolver, WebMvcConfigurer {
    private final UsuarioService usuarioService;

    public UsuarioActualResolver(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(this);
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(UsuarioActual.class)
                && parameter.getParameterType().equals(Usuario.class);
    }

    @Override
    public Usuario resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                   NativeWebRequest request, WebDataBinderFactory binderFactory) throws Exception {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null) {
            if (parameter.getParameterAnnotation(UsuarioActual.class).required()) {
                throw new MissingRequestHeaderException(HttpHeaders.AUTHORIZATION, parameter);
            }
            return null;
        }
        return usuarioService.recuperarPorToken(header);
    }
}
