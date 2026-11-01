package io.github.ralfdomingues.structify.api.viga;

import io.github.ralfdomingues.structify.dominio.viga.CalculadoraSolicitacoesVigaCompartilhada;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record SolicitacoesVigasCompartilhadasRequest(
    @NotEmpty @Size(max = 100, message = "a solicitação não pode exceder 100 tramos")
        List<@NotNull @Valid TramoRequest> tramos) {
  public List<CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo> paraDominio() {
    return tramos.stream().map(TramoRequest::paraDominio).toList();
  }

  public record TramoRequest(
      @NotBlank String identificador,
      @NotNull @Positive BigDecimal comprimento,
      @NotNull @Positive BigDecimal largura,
      @NotNull @Positive BigDecimal altura,
      @NotNull @DecimalMin("20.0") BigDecimal fck,
      @NotEmpty @Size(max = 100, message = "um tramo não pode exceder 100 trechos")
          List<@NotNull @Valid TrechoRequest> trechos) {
    public CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo paraDominio() {
      return new CalculadoraSolicitacoesVigaCompartilhada.EntradaTramo(
          identificador,
          comprimento,
          largura,
          altura,
          fck,
          trechos.stream().map(TrechoRequest::paraDominio).toList());
    }
  }

  public record TrechoRequest(
      @NotNull @DecimalMin("0.0") BigDecimal inicio,
      @NotNull @DecimalMin("0.0") BigDecimal fim,
      @NotNull @DecimalMin("0.0") BigDecimal permanenteInicio,
      @NotNull @DecimalMin("0.0") BigDecimal permanenteFim,
      @NotNull @DecimalMin("0.0") BigDecimal variavelInicio,
      @NotNull @DecimalMin("0.0") BigDecimal variavelFim) {
    public CalculadoraSolicitacoesVigaCompartilhada.TrechoCarga paraDominio() {
      return new CalculadoraSolicitacoesVigaCompartilhada.TrechoCarga(
          inicio, fim, permanenteInicio, permanenteFim, variavelInicio, variavelFim);
    }
  }
}
