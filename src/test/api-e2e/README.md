# Testes de API ponta a ponta

Execute na raiz do backend, com a API manual parada. Nenhum banco externo ou arquivo `.env` é necessário:

```powershell
.\mvnw.cmd -Papi-e2e test
```

O perfil `api-e2e` executa somente as classes `*E2E`. O comando habitual `.\mvnw.cmd test` continua executando a suíte anterior. Os testes E2E iniciam o Spring Boot em uma porta aleatória dentro do processo de teste, fazem requisições HTTP reais e encerram o servidor ao terminar. Não é necessário iniciar a API na porta 8080.

`src/test/resources/application.yaml` direciona os testes para um H2 em memória. O banco nasce vazio em cada processo de testes e desaparece quando ele termina. Cada cenário remove seus próprios registros para continuar independente da ordem dentro da mesma execução. As migrations em `src/test/resources/db/test-migration` reproduzem o esquema necessário aos testes em H2; as migrations PostgreSQL de produção não são executadas por essa suíte. Validação de sintaxe e comportamento específicos do PostgreSQL exige uma verificação separada nesse banco.

Para executar as duas suítes numa única verificação de cobertura JaCoCo:

```powershell
.\mvnw.cmd -Papi-completo verify
```

Em Windows, caso o Java falhe ao criar a conexão local usada pelo servidor de testes, configure um diretório temporário gravável antes de executar:

```powershell
$env:JAVA_TOOL_OPTIONS='-Djdk.net.unixdomain.tmpdir=D:\tcc\tmp'
$env:TEMP='D:\tcc\tmp'
$env:TMP='D:\tcc\tmp'
.\mvnw.cmd -Papi-completo verify
```

Organização em `src/test/java/io/github/ralfdomingues/structify/e2e`:

- `cenarios`: fluxos completos e expectativas observáveis pelo cliente HTTP;
- `requisicoes`: métodos HTTP e cabeçalhos do navegador;
- `factory`: dados de entrada legíveis e reutilizáveis;
- `constantes`: rotas e origem do frontend;
- `suporte`: inicialização do cliente e remoção dos registros criados por cada teste.

## Como adicionar um cenário

1. Escolha um fluxo observável pelo cliente da API, por exemplo criar → salvar duas versões → carregar a atual. Escreva primeiro a expectativa HTTP e confirme a falha quando estiver corrigindo um defeito.
2. Acrescente o método a uma classe de `cenarios` existente ou crie `<Fluxo>E2E.java` no mesmo pacote. Estenda `SuporteApiE2E` para usar `api`, `criarPerfil()` e `criarProjeto(...)`. A classe nova entra automaticamente nos perfis Maven de teste.
3. Use `RotasApi` para URLs, `DadosTesteApi` para corpos compartilhados e `RequisicoesApi` para enviar requisições. Se apenas um cenário precisa de um dado, declare esse dado no próprio teste. Acrescente constantes ou factories somente quando houver reutilização real.
4. Verifique o status e o resultado que demonstram a regra. Para alterações de estado, consulte novamente pela API. Para erro do navegador, inclua o preflight CORS quando aplicável. Para persistência, teste também ausência inicial, leitura posterior e filtros por perfil. Não repita em HTTP toda a matriz de cálculos unitários.
5. Deixe a limpeza dos perfis e projetos criados com `SuporteApiE2E`. Se o novo cenário criar outra entidade persistida, estenda a limpeza no suporte. Não use IDs fixos nem registros já existentes.

Exemplo mínimo de arquivo em `cenarios`:

```java
package io.github.ralfdomingues.structify.e2e.cenarios;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.ralfdomingues.structify.e2e.constantes.RotasApi;
import io.github.ralfdomingues.structify.e2e.suporte.SuporteApiE2E;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ArquivamentoProjetoE2E extends SuporteApiE2E {
    @Test
    void removeProjetoDaListaAposArquivar() {
        UUID perfil = criarPerfil();
        UUID projeto = criarProjeto(perfil, "Projeto de teste");

        var resposta = api.excluir(RotasApi.projeto(perfil, projeto));

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(api.consultar(RotasApi.projetos(perfil)).getBody().toString())
            .doesNotContain(projeto.toString());
    }
}
```

Para uma regra matemática, crie um teste unitário próximo da classe de domínio com resultado manual ou invariante independente. Para um contrato de API, use o cenário HTTP acima. Quando a mesma mudança afetar os dois, mantenha os dois testes com responsabilidades distintas.

Os testes cobrem CORS para `PUT` e `DELETE`, criação/renomeação/arquivamento de perfis e projetos, versões imutáveis e concorrentes, leitura do snapshot atual, separação por perfil, entradas inválidas e análise de parede. Cada cenário cria seus próprios dados com nomes únicos e remove suas versões, projetos e perfis ao terminar.

Ao alterar um contrato da API, escreva primeiro o cenário HTTP que expressa o comportamento esperado, confirme que ele falha pelo motivo certo, implemente a correção e execute novamente as duas suítes. Prefira verificar status, cabeçalhos e dados relevantes da resposta; não duplique cada teste unitário em HTTP.
