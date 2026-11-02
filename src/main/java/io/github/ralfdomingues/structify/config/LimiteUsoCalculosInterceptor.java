package io.github.ralfdomingues.structify.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class LimiteUsoCalculosInterceptor implements WebMvcConfigurer {
  private final LimiteUsoCalculosPorConta limite;

  public LimiteUsoCalculosInterceptor(LimiteUsoCalculosPorConta limite) {
    this.limite = limite;
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry
        .addInterceptor(interceptor())
        .addPathPatterns(
            "/api/analises-geometricas/**",
            "/api/vigas-compartilhadas/**",
            "/api/pilares-compartilhados/**");
  }

  private HandlerInterceptor interceptor() {
    return new HandlerInterceptor() {
      @Override
      public boolean preHandle(
          jakarta.servlet.http.HttpServletRequest request,
          jakarta.servlet.http.HttpServletResponse response,
          Object handler) {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao != null
            && autenticacao.isAuthenticated()
            && !(autenticacao
                instanceof
                org.springframework.security.authentication.AnonymousAuthenticationToken)) {
          String caminho = request.getRequestURI();
          boolean ehLote =
              caminho.equals("/api/analises-geometricas/lote")
                  || caminho.equals("/api/pilares-compartilhados/predimensionamento/lote");
          long segundosAguardar =
              ehLote ? limite.validarLote(autenticacao) : limite.validar(autenticacao);
          if (segundosAguardar > 0) {
            response.setHeader("Retry-After", Long.toString(segundosAguardar));
            throw new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Limite temporário de análises por conta; a chamada pode ser repetida.");
          }
        }
        return true;
      }
    };
  }
}
