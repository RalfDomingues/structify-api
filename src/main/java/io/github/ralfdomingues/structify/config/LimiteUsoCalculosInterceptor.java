package io.github.ralfdomingues.structify.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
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
                org.springframework.security.authentication.AnonymousAuthenticationToken))
          limite.validar(autenticacao);
        return true;
      }
    };
  }
}
