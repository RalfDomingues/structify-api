package io.github.ralfdomingues.structify.api.usuario;

import io.github.ralfdomingues.structify.service.cenario.CenarioService;
import io.github.ralfdomingues.structify.service.cenario.VersaoCenarioService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projetos")
public class ProjetoContaController {
    private final CenarioService cenarios;
    private final VersaoCenarioService versoes;

    public ProjetoContaController(CenarioService cenarios, VersaoCenarioService versoes) {
        this.cenarios = cenarios;
        this.versoes = versoes;
    }

    @GetMapping
    public List<CenarioResponse> listar(Authentication autenticacao) {
        return cenarios.listar(identidade(autenticacao)).stream().map(CenarioResponse::de).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CenarioResponse criar(Authentication autenticacao, @Valid @RequestBody CenarioRequest request) {
        return CenarioResponse.de(cenarios.criar(identidade(autenticacao), request.nome()));
    }

    @PutMapping("/{cenarioId}")
    public CenarioResponse renomear(Authentication autenticacao, @PathVariable UUID cenarioId,
            @Valid @RequestBody CenarioRequest request) {
        return CenarioResponse.de(cenarios.renomear(identidade(autenticacao), cenarioId, request.nome()));
    }

    @DeleteMapping("/{cenarioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void arquivar(Authentication autenticacao, @PathVariable UUID cenarioId) {
        cenarios.arquivar(identidade(autenticacao), cenarioId);
    }

    @PostMapping("/{cenarioId}/arquivar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void arquivarPost(Authentication autenticacao, @PathVariable UUID cenarioId) {
        arquivar(autenticacao, cenarioId);
    }

    @PostMapping("/{cenarioId}/versoes")
    @ResponseStatus(HttpStatus.CREATED)
    public VersaoCenarioResponse salvar(Authentication autenticacao, @PathVariable UUID cenarioId,
            @Valid @RequestBody SalvarVersaoCenarioRequest request) {
        return VersaoCenarioResponse.de(versoes.salvar(identidade(autenticacao), cenarioId,
            request.snapshot(), request.versaoBaseId()));
    }

    @GetMapping("/{cenarioId}/versoes/atual")
    public VersaoCenarioResponse versaoAtual(Authentication autenticacao, @PathVariable UUID cenarioId) {
        return VersaoCenarioResponse.de(versoes.atual(identidade(autenticacao), cenarioId));
    }

    @GetMapping("/{cenarioId}/versoes")
    public List<VersaoCenarioResponse> listarVersoes(Authentication autenticacao, @PathVariable UUID cenarioId) {
        return versoes.listar(identidade(autenticacao), cenarioId).stream().map(VersaoCenarioResponse::de).toList();
    }

    @PutMapping("/{cenarioId}/versoes/{versaoId}/atual")
    public VersaoCenarioResponse selecionarVersao(Authentication autenticacao, @PathVariable UUID cenarioId,
            @PathVariable UUID versaoId) {
        return VersaoCenarioResponse.de(versoes.selecionar(identidade(autenticacao), cenarioId, versaoId));
    }

    private UUID identidade(Authentication autenticacao) {
        return UUID.fromString(autenticacao.getName());
    }
}
