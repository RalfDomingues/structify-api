package io.github.ralfdomingues.structify.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.handler.MappedInterceptor;

class LimiteUsoCalculosInterceptorTest {
  @AfterEach
  void limparAutenticacao() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void incluiRetryAfterAoBloquearChamadasAcimaDaCota() throws Exception {
    var limite =
        new LimiteUsoCalculosPorConta(new RelogioFalso(Instant.parse("2026-11-01T12:00:00Z")));
    var conta =
        UsernamePasswordAuthenticationToken.authenticated("conta-a", null, java.util.List.of());
    for (int chamada = 0; chamada < LimiteUsoCalculosPorConta.MAXIMO_CHAMADAS; chamada++)
      limite.validar(conta);
    SecurityContextHolder.getContext().setAuthentication(conta);

    var registro = new RegistroAcessivel();
    new LimiteUsoCalculosInterceptor(limite).addInterceptors(registro);
    var interceptor = (MappedInterceptor) registro.interceptors().get(0);
    var resposta = new MockHttpServletResponse();
    var requisicao = new MockHttpServletRequest("POST", "/api/analises-geometricas");
    var interceptorMvc = (HandlerInterceptor) interceptor.getInterceptor();

    assertThatThrownBy(() -> interceptorMvc.preHandle(requisicao, resposta, new Object()))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("429 TOO_MANY_REQUESTS");
    assertThat(resposta.getHeader("Retry-After")).isEqualTo("60");
  }

  @Test
  void aplicaCotaDeOperacoesAosLotesSeparadaDaCotaDeChamadasIndividuais() throws Exception {
    var limite =
        new LimiteUsoCalculosPorConta(new RelogioFalso(Instant.parse("2026-11-01T12:00:00Z")));
    var conta =
        UsernamePasswordAuthenticationToken.authenticated("conta-lote", null, java.util.List.of());
    for (int chamada = 0; chamada < LimiteUsoCalculosPorConta.MAXIMO_LOTES; chamada++)
      limite.validarLote(conta);
    SecurityContextHolder.getContext().setAuthentication(conta);

    var registro = new RegistroAcessivel();
    new LimiteUsoCalculosInterceptor(limite).addInterceptors(registro);
    var interceptor = (MappedInterceptor) registro.interceptors().get(0);
    var resposta = new MockHttpServletResponse();
    var requisicao = new MockHttpServletRequest("POST", "/api/analises-geometricas/lote");
    var interceptorMvc = (HandlerInterceptor) interceptor.getInterceptor();

    assertThatThrownBy(() -> interceptorMvc.preHandle(requisicao, resposta, new Object()))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("429 TOO_MANY_REQUESTS");
    assertThat(resposta.getHeader("Retry-After")).isEqualTo("60");
    assertThat(limite.validar(conta)).isZero();
  }

  @Test
  void aplicaCotaDeLotesAoPredimensionamentoDosPilares() throws Exception {
    var limite =
        new LimiteUsoCalculosPorConta(new RelogioFalso(Instant.parse("2026-11-01T12:00:00Z")));
    var conta =
        UsernamePasswordAuthenticationToken.authenticated(
            "conta-pilares-lote", null, java.util.List.of());
    for (int chamada = 0; chamada < LimiteUsoCalculosPorConta.MAXIMO_LOTES; chamada++)
      limite.validarLote(conta);
    SecurityContextHolder.getContext().setAuthentication(conta);

    var registro = new RegistroAcessivel();
    new LimiteUsoCalculosInterceptor(limite).addInterceptors(registro);
    var interceptor = (MappedInterceptor) registro.interceptors().get(0);
    var resposta = new MockHttpServletResponse();
    var requisicao =
        new MockHttpServletRequest("POST", "/api/pilares-compartilhados/predimensionamento/lote");
    var interceptorMvc = (HandlerInterceptor) interceptor.getInterceptor();

    assertThatThrownBy(() -> interceptorMvc.preHandle(requisicao, resposta, new Object()))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("429 TOO_MANY_REQUESTS");
    assertThat(resposta.getHeader("Retry-After")).isEqualTo("60");
  }

  private static final class RelogioFalso extends java.time.Clock {
    private final Instant agora;

    private RelogioFalso(Instant agora) {
      this.agora = agora;
    }

    @Override
    public java.time.ZoneId getZone() {
      return java.time.ZoneOffset.UTC;
    }

    @Override
    public java.time.Clock withZone(java.time.ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return agora;
    }
  }

  private static final class RegistroAcessivel extends InterceptorRegistry {
    private java.util.List<Object> interceptors() {
      return getInterceptors();
    }
  }
}
