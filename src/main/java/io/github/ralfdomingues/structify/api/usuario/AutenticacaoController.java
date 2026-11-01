package io.github.ralfdomingues.structify.api.usuario;

import io.github.ralfdomingues.structify.dominio.usuario.Conta;
import io.github.ralfdomingues.structify.service.usuario.ContaService;
import io.github.ralfdomingues.structify.service.usuario.LimitePreAutenticacaoPorOrigem;
import io.github.ralfdomingues.structify.service.usuario.SenhaAtualIncorretaException;
import io.github.ralfdomingues.structify.service.usuario.TentativasLoginLimitador;
import io.github.ralfdomingues.structify.service.usuario.TrocaSenhaBloqueadaException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.UUID;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/autenticacao")
public class AutenticacaoController {
  public static final String ATRIBUTO_VERSAO_SESSAO = "structify.versao-sessao";
  public static final String ATRIBUTO_AUTENTICADO_EM = "structify.autenticado-em";
  private final ContaService contas;
  private final AuthenticationManager autenticador;
  private final SecurityContextRepository contextos;
  private final CsrfTokenRepository csrfRepository;
  private final TentativasLoginLimitador tentativasLogin;
  private final LimitePreAutenticacaoPorOrigem limitePorOrigem;
  private final boolean hospedagemPublica;

  public AutenticacaoController(
      ContaService contas,
      AuthenticationManager autenticador,
      SecurityContextRepository contextos,
      CsrfTokenRepository csrfRepository,
      TentativasLoginLimitador tentativasLogin,
      LimitePreAutenticacaoPorOrigem limitePorOrigem,
      Environment ambiente) {
    this.contas = contas;
    this.autenticador = autenticador;
    this.contextos = contextos;
    this.csrfRepository = csrfRepository;
    this.tentativasLogin = tentativasLogin;
    this.limitePorOrigem = limitePorOrigem;
    this.hospedagemPublica = ambiente.getProperty("structify.hosting.public", Boolean.class, false);
  }

  @GetMapping("/csrf")
  public java.util.Map<String, String> csrf(
      CsrfToken token, HttpServletRequest request, HttpServletResponse response) {
    csrfRepository.saveToken(token, request, response);
    return java.util.Map.of("token", token.getToken());
  }

  @PostMapping("/cadastro")
  @ResponseStatus(HttpStatus.CREATED)
  public ContaResponse cadastrar(
      @Valid @RequestBody CadastroContaRequest request,
      HttpServletRequest servletRequest,
      HttpServletResponse servletResponse) {
    if (hospedagemPublica) limitePorOrigem.validarCadastro(origem(servletRequest));
    Conta conta = contas.cadastrar(request.nome(), request.email(), request.senha());
    iniciarSessao(conta, servletRequest, servletResponse);
    return ContaResponse.de(conta);
  }

  @PostMapping("/login")
  public ContaResponse login(
      @Valid @RequestBody LoginRequest request,
      HttpServletRequest servletRequest,
      HttpServletResponse servletResponse) {
    if (hospedagemPublica) limitePorOrigem.validarLogin(origem(servletRequest));
    long segundosAguardar = tentativasLogin.segundosAguardar(request.email());
    if (segundosAguardar > 0) {
      servletResponse.setHeader("Retry-After", Long.toString(segundosAguardar));
      throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "E-mail ou senha inválidos");
    }
    if (ContaService.excedeLimiteBcrypt(request.senha())) {
      tentativasLogin.registrarFalha(request.email());
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos");
    }
    try {
      Authentication autenticacao =
          autenticador.authenticate(
              new UsernamePasswordAuthenticationToken(request.email(), request.senha()));
      UUID usuarioId = UUID.fromString(autenticacao.getName());
      tentativasLogin.registrarSucesso(request.email());
      Conta conta = contas.obter(usuarioId);
      iniciarSessao(conta, servletRequest, servletResponse);
      return ContaResponse.de(conta);
    } catch (BadCredentialsException erro) {
      tentativasLogin.registrarFalha(request.email());
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos");
    }
  }

  @GetMapping("/sessao")
  public ContaResponse sessao(Authentication autenticacao) {
    return ContaResponse.de(contas.obter(UUID.fromString(autenticacao.getName())));
  }

  @PostMapping("/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void logout(HttpServletRequest request) {
    SecurityContextHolder.clearContext();
    if (request.getSession(false) != null) request.getSession(false).invalidate();
  }

  @PutMapping("/senha")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void trocarSenha(
      Authentication autenticacao,
      @Valid @RequestBody TrocaSenhaRequest request,
      HttpServletRequest servletRequest,
      HttpServletResponse servletResponse) {
    final int versao;
    try {
      versao =
          contas.trocarSenha(
              UUID.fromString(autenticacao.getName()), request.senhaAtual(), request.novaSenha());
    } catch (SenhaAtualIncorretaException incorreta) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Senha atual incorreta");
    } catch (TrocaSenhaBloqueadaException bloqueada) {
      servletResponse.setHeader("Retry-After", Long.toString(bloqueada.getSegundosAguardar()));
      throw new ResponseStatusException(
          HttpStatus.TOO_MANY_REQUESTS, "Muitas tentativas. Tente novamente mais tarde.");
    }
    if (servletRequest.getSession(false) != null)
      servletRequest.getSession(false).setAttribute(ATRIBUTO_VERSAO_SESSAO, versao);
  }

  private void iniciarSessao(
      Conta conta, HttpServletRequest request, HttpServletResponse response) {
    if (request.getSession(false) != null) request.changeSessionId();
    var sessao = request.getSession(true);
    sessao.setAttribute(ATRIBUTO_VERSAO_SESSAO, conta.getVersaoSessao());
    sessao.setAttribute(ATRIBUTO_AUTENTICADO_EM, Instant.now());
    SecurityContext contexto = SecurityContextHolder.createEmptyContext();
    contexto.setAuthentication(
        new UsernamePasswordAuthenticationToken(
            conta.getUsuarioId().toString(), null, java.util.List.of(() -> "USUARIO")));
    SecurityContextHolder.setContext(contexto);
    contextos.saveContext(contexto, request, response);
  }

  private String origem(HttpServletRequest request) {
    String ipInformadoPeloProxy = request.getHeader("X-Structify-Client-IP");
    if (ipInformadoPeloProxy != null
        && !ipInformadoPeloProxy.isBlank()
        && ipInformadoPeloProxy.length() <= 64) return ipInformadoPeloProxy.trim();
    return request.getRemoteAddr();
  }
}
