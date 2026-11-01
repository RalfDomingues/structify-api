package io.github.ralfdomingues.structify.service.viga;

import io.github.ralfdomingues.structify.api.viga.SolicitacoesVigasCompartilhadasRequest;
import io.github.ralfdomingues.structify.api.viga.SolicitacoesVigasCompartilhadasResponse;
import io.github.ralfdomingues.structify.dominio.viga.CalculadoraSolicitacoesVigaCompartilhada;
import org.springframework.stereotype.Service;

@Service
public class SolicitacoesVigasCompartilhadasService {
  private final CalculadoraSolicitacoesVigaCompartilhada calculadora =
      new CalculadoraSolicitacoesVigaCompartilhada();

  public SolicitacoesVigasCompartilhadasResponse calcular(
      SolicitacoesVigasCompartilhadasRequest request) {
    return SolicitacoesVigasCompartilhadasResponse.de(calculadora.calcular(request.paraDominio()));
  }
}
