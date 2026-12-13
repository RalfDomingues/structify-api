package io.github.ralfdomingues.structify.e2e.requisicoes;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.ralfdomingues.structify.e2e.constantes.RotasApi;
import java.net.http.HttpClient;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;

public final class RequisicoesApi {
  private static final HttpClient CLIENTE_HTTP = HttpClient.newHttpClient();

  private final TestRestTemplate cliente;

  public RequisicoesApi(TestRestTemplate cliente) {
    this.cliente = cliente;
    this.cliente
        .getRestTemplate()
        .setRequestFactory(new JdkClientHttpRequestFactory(CLIENTE_HTTP));
  }

  public ResponseEntity<JsonNode> consultar(String rota) {
    return enviar(HttpMethod.GET, rota, null, false);
  }

  public ResponseEntity<JsonNode> criar(String rota, Object corpo) {
    return enviar(HttpMethod.POST, rota, corpo, false);
  }

  public ResponseEntity<JsonNode> alterar(String rota, Object corpo) {
    return enviar(HttpMethod.PUT, rota, corpo, false);
  }

  public ResponseEntity<JsonNode> excluir(String rota) {
    return enviar(HttpMethod.DELETE, rota, null, true);
  }

  public ResponseEntity<JsonNode> preflight(String rota, HttpMethod metodo) {
    HttpHeaders headers = new HttpHeaders();
    headers.setOrigin(RotasApi.ORIGEM_FRONTEND);
    headers.set("Access-Control-Request-Method", metodo.name());
    return cliente.exchange(rota, HttpMethod.OPTIONS, new HttpEntity<>(headers), JsonNode.class);
  }

  private ResponseEntity<JsonNode> enviar(
      HttpMethod metodo, String rota, Object corpo, boolean comOrigem) {
    HttpHeaders headers = new HttpHeaders();
    if (corpo != null) headers.setContentType(MediaType.APPLICATION_JSON);
    if (comOrigem) headers.setOrigin(RotasApi.ORIGEM_FRONTEND);
    return cliente.exchange(rota, metodo, new HttpEntity<>(corpo, headers), JsonNode.class);
  }
}
