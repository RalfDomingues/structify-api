package io.github.ralfdomingues.structify.service.pilar;

import io.github.ralfdomingues.structify.api.pilar.PilarCompartilhadoRequest;
import io.github.ralfdomingues.structify.dominio.pilar.AcaoCaracteristicaPilar;
import io.github.ralfdomingues.structify.dominio.pilar.CalculadoraPilarConcreto;
import io.github.ralfdomingues.structify.dominio.pilar.EntradaPilar;
import io.github.ralfdomingues.structify.dominio.pilar.ResultadoPilar;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class PilarCompartilhadoService {
  private final CalculadoraPilarConcreto calculadora = new CalculadoraPilarConcreto();

  public ResultadoPilar calcular(PilarCompartilhadoRequest request) {
    List<AcaoCaracteristicaPilar> acoes =
        request.acoes().stream()
            .map(
                acao ->
                    new AcaoCaracteristicaPilar(
                        acao.codigo(),
                        acao.descricao(),
                        acao.valorCaracteristico(),
                        acao.natureza()))
            .toList();
    return calculadora.calcular(
        new EntradaPilar(request.alturaLivre(), request.posicao(), null), request.fck(), acoes);
  }
}
