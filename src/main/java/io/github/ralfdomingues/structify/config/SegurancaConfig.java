package io.github.ralfdomingues.structify.config;

import io.github.ralfdomingues.structify.service.usuario.ContaRepository;
import io.github.ralfdomingues.structify.service.usuario.ContaService;
import jakarta.servlet.DispatcherType;
import java.util.Arrays;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
public class SegurancaConfig {
  @Bean
  PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  UserDetailsService detalhesConta(ContaRepository contas) {
    return email ->
        contas
            .findByEmail(ContaService.normalizarEmail(email))
            .map(
                conta ->
                    User.withUsername(conta.getUsuarioId().toString())
                        .password(conta.getSenhaHash())
                        .authorities("USUARIO")
                        .build())
            .orElseThrow(() -> new UsernameNotFoundException("Conta não encontrada"));
  }

  @Bean
  AuthenticationManager gerenciadorAutenticacao(
      UserDetailsService detalhesConta, PasswordEncoder encoder) {
    DaoAuthenticationProvider provider = new DaoAuthenticationProvider(detalhesConta);
    provider.setPasswordEncoder(encoder);
    return new ProviderManager(provider);
  }

  @Bean
  SecurityContextRepository repositorioContextoSeguranca() {
    return new HttpSessionSecurityContextRepository();
  }

  @Bean
  CsrfTokenRepository repositorioCsrf(Environment ambiente) {
    CookieCsrfTokenRepository repositorio = new CookieCsrfTokenRepository();
    String mesmoSite = ambiente.getProperty("server.servlet.session.cookie.same-site", "lax");
    boolean seguro =
        ambiente.getProperty("server.servlet.session.cookie.secure", Boolean.class, true);
    repositorio.setCookieCustomizer(cookie -> cookie.sameSite(mesmoSite).secure(seguro));
    return repositorio;
  }

  @Bean
  SecurityFilterChain seguranca(
      HttpSecurity http,
      Environment ambiente,
      SecurityContextRepository repositorioContextoSeguranca,
      CsrfTokenRepository repositorioCsrf,
      ObjectProvider<ValidarSessaoAutenticadaFilter> validarSessao)
      throws Exception {
    boolean modoLocal =
        Arrays.stream(ambiente.getActiveProfiles())
                .anyMatch(perfil -> perfil.equals("local") || perfil.equals("test"))
            && ambiente.getProperty("structify.perfis-locais.enabled", Boolean.class, false);
    String[] rotasCalculo = {
      "/api/analises-geometricas/**",
      "/api/vigas-compartilhadas/**",
      "/api/pilares-compartilhados/**"
    };
    boolean hospedagemPublica =
        ambiente.getProperty("structify.hosting.public", Boolean.class, false);
    String[] csrfDispensado =
        hospedagemPublica
            ? (modoLocal ? new String[] {"/api/perfis-locais/**"} : new String[0])
            : (modoLocal
                ? new String[] {
                  rotasCalculo[0], rotasCalculo[1], rotasCalculo[2], "/api/perfis-locais/**"
                }
                : rotasCalculo);
    http.cors(Customizer.withDefaults())
        .csrf(
            csrf ->
                csrf.csrfTokenRepository(repositorioCsrf)
                    .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                    .ignoringRequestMatchers(csrfDispensado))
        .securityContext(
            contexto -> contexto.securityContextRepository(repositorioContextoSeguranca))
        .authorizeHttpRequests(
            autorizacao -> {
              autorizacao.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
              autorizacao.requestMatchers(HttpMethod.OPTIONS, "/api/**").permitAll();
              autorizacao
                  .requestMatchers(
                      "/api/health",
                      "/api/materiais/**",
                      "/api/autenticacao/csrf",
                      "/api/autenticacao/cadastro",
                      "/api/autenticacao/login")
                  .permitAll();
              if (!hospedagemPublica) autorizacao.requestMatchers(rotasCalculo).permitAll();
              if (modoLocal) autorizacao.requestMatchers("/api/perfis-locais/**").permitAll();
              autorizacao.anyRequest().authenticated();
            })
        .exceptionHandling(
            excecao ->
                excecao.authenticationEntryPoint(
                    (request, response, erro) ->
                        response.sendError(401, "Autenticação necessária")));
    validarSessao.ifAvailable(
        filtro ->
            http.addFilterAfter(
                filtro,
                org.springframework.security.web.context.SecurityContextHolderFilter.class));
    return http.build();
  }
}
