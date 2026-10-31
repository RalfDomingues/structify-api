package io.github.ralfdomingues.structify.config;

import io.github.ralfdomingues.structify.api.usuario.AutenticacaoController;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Revoga sessões antigas e aplica um prazo absoluto além do timeout de inatividade. */
@Component
public class ValidarSessaoAutenticadaFilter extends OncePerRequestFilter {
    public static final String ATRIBUTO_VERSAO_SESSAO = AutenticacaoController.ATRIBUTO_VERSAO_SESSAO;
    public static final String ATRIBUTO_AUTENTICADO_EM = AutenticacaoController.ATRIBUTO_AUTENTICADO_EM;

    private final JdbcTemplate banco;
    private final Duration duracaoMaxima;
    private final Clock relogio;

    @Autowired
    public ValidarSessaoAutenticadaFilter(ObjectProvider<JdbcTemplate> banco,
            @Value("${structify.security.session.absolute-timeout:12h}") Duration duracaoMaxima) {
        this(banco.getIfAvailable(), duracaoMaxima, Clock.systemUTC());
    }

    ValidarSessaoAutenticadaFilter(JdbcTemplate banco, Duration duracaoMaxima, Clock relogio) {
        if (duracaoMaxima.isNegative() || duracaoMaxima.isZero())
            throw new IllegalArgumentException("Prazo absoluto de sessão deve ser positivo");
        this.banco = banco;
        this.duracaoMaxima = duracaoMaxima;
        this.relogio = relogio;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao == null || !autenticacao.isAuthenticated()
                || autenticacao instanceof AnonymousAuthenticationToken) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession sessao = request.getSession(false);
        if (sessao == null || !sessaoValida(sessao, autenticacao.getName())) {
            SecurityContextHolder.clearContext();
            if (sessao != null) sessao.invalidate();
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Sessão inválida ou expirada");
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean sessaoValida(HttpSession sessao, String nomeAutenticado) {
        if (banco == null) return true; // Fatias MVC sem persistência não executam este filtro de segurança.
        final UUID usuarioId;
        try { usuarioId = UUID.fromString(nomeAutenticado); }
        catch (IllegalArgumentException invalido) { return false; }
        Object versaoNaSessao = sessao.getAttribute(ATRIBUTO_VERSAO_SESSAO);
        Object autenticadoEm = sessao.getAttribute(ATRIBUTO_AUTENTICADO_EM);
        if (!(versaoNaSessao instanceof Number versao) || !(autenticadoEm instanceof Instant inicio)) return false;
        if (!relogio.instant().isBefore(inicio.plus(duracaoMaxima))) return false;
        Integer versaoAtual = banco.query("select versao_sessao from contas where usuario_id = ?",
            resultado -> resultado.next() ? resultado.getInt(1) : null, usuarioId);
        return versaoAtual != null && versaoAtual == versao.intValue();
    }
}
