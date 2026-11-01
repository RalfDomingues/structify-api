package io.github.ralfdomingues.structify.api.error;

import io.github.ralfdomingues.structify.dominio.analisegeometrica.AnaliseGeometricaInvalidaException;
import io.github.ralfdomingues.structify.dominio.material.MaterialNaoEncontradoException;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(MethodArgumentNotValidException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public RespostaErroApi tratarArgumentoInvalido(MethodArgumentNotValidException exception) {
    List<ErroCampoResponse> campos =
        exception.getBindingResult().getFieldErrors().stream()
            .map(this::paraErroCampoResponse)
            .toList();

    return new RespostaErroApi(
        HttpStatus.BAD_REQUEST.value(),
        HttpStatus.BAD_REQUEST.getReasonPhrase(),
        "Validação falhou",
        campos);
  }

  @ExceptionHandler(MaterialNaoEncontradoException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public RespostaErroApi tratarMaterialNaoEncontrado(MaterialNaoEncontradoException exception) {
    return new RespostaErroApi(
        HttpStatus.BAD_REQUEST.value(),
        HttpStatus.BAD_REQUEST.getReasonPhrase(),
        "Material não reconhecido",
        List.of());
  }

  @ExceptionHandler(AnaliseGeometricaInvalidaException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public RespostaErroApi tratarAnaliseGeometricaInvalida(
      AnaliseGeometricaInvalidaException exception) {
    return new RespostaErroApi(
        HttpStatus.BAD_REQUEST.value(),
        HttpStatus.BAD_REQUEST.getReasonPhrase(),
        exception.getMessage(),
        List.of());
  }

  @ExceptionHandler(ConstraintViolationException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public RespostaErroApi tratarViolacaoDeRestricao(ConstraintViolationException exception) {
    List<ErroCampoResponse> campos =
        exception.getConstraintViolations().stream()
            .map(
                violacao ->
                    new ErroCampoResponse(
                        violacao.getPropertyPath().toString(), violacao.getMessage()))
            .toList();

    return new RespostaErroApi(
        HttpStatus.BAD_REQUEST.value(),
        HttpStatus.BAD_REQUEST.getReasonPhrase(),
        "Validação falhou",
        campos);
  }

  private ErroCampoResponse paraErroCampoResponse(FieldError fieldError) {
    return new ErroCampoResponse(fieldError.getField(), fieldError.getDefaultMessage());
  }
}
