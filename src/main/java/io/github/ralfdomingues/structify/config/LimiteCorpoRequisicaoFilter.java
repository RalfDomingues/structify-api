package io.github.ralfdomingues.structify.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Limita corpos JSON da API também quando o cliente não informa Content-Length. */
@Component
public class LimiteCorpoRequisicaoFilter extends OncePerRequestFilter {
    private final int maximoBytes;

    public LimiteCorpoRequisicaoFilter(
            @Value("${structify.http.max-body-bytes:2097152}") int maximoBytes) {
        if (maximoBytes < 1024) throw new IllegalArgumentException("Limite de corpo deve ser de pelo menos 1024 bytes");
        this.maximoBytes = maximoBytes;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        if (!request.getRequestURI().startsWith(request.getContextPath() + "/api/")
                || !isJson(request.getContentType()) || !temCorpo(request)) {
            chain.doFilter(request, response);
            return;
        }
        if (request.getContentLengthLong() > maximoBytes) {
            rejeitar(response);
            return;
        }
        byte[] corpo;
        try (var entrada = request.getInputStream(); var buffer = new ByteArrayOutputStream()) {
            byte[] bloco = new byte[8192];
            int total = 0;
            int lidos;
            while ((lidos = entrada.read(bloco)) != -1) {
                total += lidos;
                if (total > maximoBytes) {
                    rejeitar(response);
                    return;
                }
                buffer.write(bloco, 0, lidos);
            }
            corpo = buffer.toByteArray();
        }
        chain.doFilter(new CorpoEmMemoriaRequest(request, corpo), response);
    }

    private boolean isJson(String contentType) {
        if (contentType == null) return false;
        try { return MediaType.parseMediaType(contentType).isCompatibleWith(MediaType.APPLICATION_JSON); }
        catch (IllegalArgumentException invalido) { return false; }
    }

    private boolean temCorpo(HttpServletRequest request) {
        String metodo = request.getMethod();
        return metodo.equals("POST") || metodo.equals("PUT") || metodo.equals("PATCH") || metodo.equals("DELETE");
    }

    private void rejeitar(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
        response.setContentLength(0);
    }

    private static final class CorpoEmMemoriaRequest extends HttpServletRequestWrapper {
        private final byte[] corpo;

        CorpoEmMemoriaRequest(HttpServletRequest request, byte[] corpo) {
            super(request);
            this.corpo = corpo;
        }

        @Override public int getContentLength() { return corpo.length; }
        @Override public long getContentLengthLong() { return corpo.length; }
        @Override public ServletInputStream getInputStream() {
            ByteArrayInputStream entrada = new ByteArrayInputStream(corpo);
            return new ServletInputStream() {
                @Override public int read() { return entrada.read(); }
                @Override public boolean isFinished() { return entrada.available() == 0; }
                @Override public boolean isReady() { return true; }
                @Override public void setReadListener(ReadListener listener) {
                    throw new IllegalStateException("Leitura assíncrona não suportada neste filtro");
                }
            };
        }
        @Override public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }
    }
}
