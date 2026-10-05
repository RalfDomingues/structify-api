# Especificação de resistência preliminar — lote L1–L6

Atualizado em 29/09/2026; especificação inicial de 26/09/2026. Esta especificação registra os perfis internos de projeto selecionados após consultar os originais pelo índice local. Os perfis são hipóteses computacionais explicitadas, não alegações sobre peças já construídas.

## Resultado da decisão

O sistema calcula flexão de seção usando **perfis internos propostos**, identificados como configurações hipotéticas de projeto. Para madeira, usa a classe estrutural C14 tabelada para coníferas, umidade 4 e longa duração, conforme NBR 7190-1:2022. C14 é a menor classe tabulada; isso não classifica Araucaria nem peças reais. Para concreto, calcula uma configuração hipotética de armadura CA-50 e a capacidade correspondente. Nenhum resultado descreve a armadura realmente instalada.

Os momentos são comparados no ELU com combinações documentadas. A configuração física ausente permanece identificada como hipótese. Atender à resistência calculada para o perfil hipotético não significa que a peça construída seja segura ou verificada.

## Fontes primárias conferidas

### Madeira

- **ABNT NBR 7190-1:2022**, original `workspace/fontes-originais/01-normas-abnt/02-madeira/abnt-nbr-7190-1-2022-dimensionamento-madeira.pdf`.
  - 5.7–5.7.1, p. 11 impressa/PDF 23: a classe do lote/peça decorre de caracterização/classificação; a norma descreve a atribuição de propriedades características e remete à classificação conforme NBR 7190-2. Não se pode deduzir classe estrutural da espécie, da densidade ou da média de ensaios.
  - 6.1, p. 16 impressa/PDF 28: ações e combinações últimas seguem a ABNT NBR 8681; a duração do carregamento afeta a resistência da madeira.
  - 6.2.6, p. 18 impressa/PDF 30: `fwd = kmod × fwk / γw`; `kmod` depende da classe de carregamento e da classe de umidade, e `γw` é especificado na norma.
  - 6.3.4, p. 21 impressa/PDF 33: flexão reta exige `Md / W ≤ fm,d`; o vão teórico é o menor entre distância entre eixos e vão livre acrescido da altura da seção (limitado a 10 cm); a seção também requer verificação de instabilidade conforme 6.5.5.
  - Consequência: a seção retangular permite obter `W` da geometria existente, mas não `fm,d`, `Md` compatível, nem a conclusão da peça sem instabilidade. A fonte não autoriza criar um perfil de resistência de araucária a partir de espécie/densidade.

- **Beltrame et al. (2010)**, original `workspace/fontes-originais/04-madeira/beltrame-et-al-2010-propriedades-araucaria-tres-estratos.pdf`, pp. 57–66 impressas/PDF 4–13; Tabelas 2, 4 e 5, pp. 63–65/PDF 10–12. Foram ensaiadas 15 árvores de povoamento implantado, em três estratos, com corpos de prova e métodos descritos no artigo. As tabelas publicam médias de MOR e compressão axial e médias de módulo de elasticidade; não publicam a caracterização/classificação das peças estruturais do modelo, nem a resistência característica/de cálculo diretamente aplicável aos baldrames, frechais, barrotes e esteios atuais. Não derivar uma resistência característica das médias nem escolher o menor resultado como fator de segurança.
- A NBR 7190-1:2022, Tabela 3, p. 12 impressa/PDF 24, fornece propriedades características padronizadas para classes de peças estruturais, inclusive coníferas C14 a C50. O perfil interno adota C14: `f_m,k = 14 MPa`, menor classe tabulada de coníferas. A classe permanece uma hipótese de projeto explicitada, não uma classificação inferida para a Araucaria do estudo.
- Para o perfil didático, adotar classe de umidade 4 (`kmod,2 = 0,70`) e longa duração (`kmod,1 = 0,70`) conforme Tabelas 4 e 5, pp. 14–15 impressas/PDF 26–27; `γw = 1,4` para tensões normais, 5.8.5, p. 15/PDF 27. Logo `f_m,d = 14 × 0,70 × 0,70 / 1,4 = 4,9 MPa`. Umidade 4 e longa duração são condições adotadas pelo perfil; não são medições da peça real.
- Para vigas retangulares, `W = b h²/6` e `M_Rd = f_m,d W`; converter MPa·m³ para kN·m multiplicando por 1000. A verificação é da seção em flexão reta (6.3.4, p. 21/PDF 33). A norma exige também estabilidade da peça; ela permanece fora do estado calculado e deve ser descrita como limitação.
- Ações de madeira: NBR 7190-1:2022, 6.1, p. 16/PDF 28 recomenda `γG=1,3` para madeira estrutural em combinação normal. Para ação variável em edifício tipo 2, NBR 8681:2003 versão corrigida 2004, Tabela 5, p. 12/PDF 16 estabelece `γQ=1,4`; use a edição disponível e identifique sua data. Com parcelas separadas, `M_d = 1,3 M_G,k + 1,4 M_Q,k`. A comparação com a NBR 8681 identifica uma edição disponível, não afirma vigência atual.

### Concreto armado

- **ABNT NBR 6118:2023 + Emenda 1:2026**, originais `workspace/fontes-originais/01-normas-abnt/07-concreto/abnt-nbr-6118-2023-concreto.pdf` e `.../abnt-nbr-6118-2023-emenda-1-2026.pdf`. O prefácio da emenda, p. iii/PDF 3, informa que o conjunto equivale à NBR 6118:2026. A emenda deve ser aplicada sobre o texto-base, não usada isoladamente.
  - 17.2.1–17.2.2, NBR 6118:2023, p. 120 impressa/PDF 138: os esforços resistentes da seção dependem do conjunto de armaduras e devem envolver as solicitações de cálculo da análise estrutural; as hipóteses incluem compatibilidade de deformações e equilíbrio da seção.
  - A emenda, p. 4/PDF 8, atualiza 8.3.1 e referências de aços; p. 10/PDF 14 atualiza requisitos de armadura mínima e transversal. Não fornece a armadura efetivamente existente nas vigas e pilares do produto.
  - O cálculo da viga usa 17.2.1–17.2.2 (equilíbrio e compatibilidade) e 17.3.5.2.1/Tabela 17.3 para a armadura mínima. `x/d ≤ 0,45` é aplicado ao perfil C20–C50. A seção retangular usa bloco equivalente `λ=0,8`, `αc=0,85`; a armadura inferior proposta é selecionada de diâmetros comerciais tabulados no código, com cobrimento CAA II, estribo e agregados explicitados. A Emenda 1:2026 foi lida junto ao texto-base, inclusive alterações de detalhamento e armadura mínima.
  - NBR 8681:2003, versão corrigida 2004, Tabela 1 (ação permanente direta: concreto moldado no local, `γG=1,35`; demais elementos, `γG=1,50`) e Tabela 4 (`γQ=1,50` para ação variável geral) fundamenta a combinação usada na viga. É a edição local disponível; não se declara que seja a edição vigente.

### Ações

- A NBR 7190-1:2022, 6.1, recomenda `γG=1,3` para madeira; para edifício tipo 2, NBR 8681:2003 corrigida 2004, Tabela 5, dá `γQ=1,4`. A aplicação está limitada às combinações normais de flexão descritas nesta nota.
- A NBR 8681 local é a versão corrigida 2004 e sua vigência não foi confirmada. Os cálculos registram essa edição e não alegam atualização normativa.
- A NBR 6120:2019 local não incorpora a Errata 1:2019 segundo `workspace/documentacao/fontes/FONTES-BACKLOG.md`; não introduzir neste lote carga normativa nova afetada pela errata.

## Matriz fechada por mecanismo

| Mecanismo | Geometria/ações reutilizáveis | Informação resistente faltante | Estado para este lote |
|---|---|---|---|
| Flexão reta de viga de concreto | seção retangular preliminar, `fck`, parcelas permanentes/variáveis e `M_k` | configuração proposta de armadura, cobrimento e combinações | Implementada por equilíbrio do bloco equivalente, armadura mínima, espaçamento e limite de ductilidade; resultado é seção hipotética. |
| Flexão reta de baldrame, frechal e barrote | seções, eixos, reações e parcelas G/Q | perfil interno C14 e condições de uso | Implementada com `M_d=1,3M_G+1,4M_Q`, vão teórico NBR 7190-1 e `M_Rd=f_m,d W`; instabilidade e configuração real permanecem fora. |
| Compressão axial de seção de pilar/esteio | dimensões preliminares, reação axial e perfil interno | concreto: 2% de CA-50; madeira: C14 com umidade 4 e longa duração | Implementada como limite axial centrado da seção. Excentricidade, interação N–M, esbeltez, estabilidade e ligações permanecem fora. |
| Cortante de vigas | `V_k` disponível no concreto; `V_k` existente onde aplicável à madeira | concreto: armadura transversal e estado de cálculo; madeira: resistência característica de cisalhamento e estado de cálculo | Fora do mecanismo numérico deste lote. |
| Vedação | material, geometria e peso | modelo resistente do conjunto de vedação | Fora do escopo resistente deste lote. |

## Contrato para continuação

Cada resposta identifica grandeza/unidade, perfil adotado, memória, fonte e limites. Se as cargas não permitirem separar as parcelas exigidas pelo mecanismo, o estado é `DADOS_INSUFICIENTES`, sem substituir ausência por zero. Não consolidar resistência de seção como segurança da peça ou do conjunto.

Para concreto, os limites são: seção retangular, flexão simples, momento positivo, armadura inferior proposta, fck C20–C50 em múltiplos de 5 MPa e combinação normal. Não verifica momento negativo, cortante, ancoragem, emendas, fissuração, flecha, estabilidade, interação N–M ou a armadura instalada. Para madeira, verifica flexão das vigas e compressão axial da seção dos esteios; não verifica estabilidade lateral, esbeltez, flexocompressão, cisalhamento ou ligações. A divisão `G/Q` permanece até o frechal. O peso próprio da viga e da laje é separado das demais permanentes, e a reação considera o vão físico, embora o momento use o vão teórico normativo de madeira.

## Oráculos independentes e testes

- Madeira, retângulo `b=0,06 m`, `h=0,16 m`: `W=0,000256 m³`; `f_m,d=4,9 MPa`; `M_Rd=1,2544 kN·m`. Com `M_G,k=2,5035936 kN·m`, `M_Q,k=0`, `M_d=3,25467168 kN·m`. O teste confirma valores, comparação e monotonicidade com `h²`.
- Concreto C25, `b=120 mm`, `h=400 mm`, duas barras Ø8: `A_s=100,5309649 mm²`; `d=359,7 mm`; `f_cd=25/1,4`; `f_yd=500/1,15`; `x=A_s f_yd/(0,85×0,8×b)`; `M_Rd=A_s f_yd(d−0,4x)=15,19772139 kN·m`. O teste compara com esse oráculo independente e confere classe fora do perfil como dado insuficiente.
- O backend preserva cobertura da API e cenários integrados. O frontend tipa a resposta e apresenta a proposta com suas limitações; testes visuais manuais devem confirmar a tela final.

## Validação permitida sem perfil resistente

São verificáveis como cálculo de software: preservação de `G` e `Q` nas parcelas já conhecidas; coerência dimensional; transferências existentes sem duplicidade; atualização da memoria e do estado quando um mecanismo tiver entradas ausentes; e paridade de apresentação entre materiais. Não criar oráculo numérico de resistência a partir de média experimental nem teste de aprovação estrutural para resultado sem resistência comparável.

## Consulta ao índice local

O índice foi usado para localizar NBR 7190-1, NBR 7190-2, NBR 6118 e material de pré-dimensionamento. As páginas indicadas acima foram então conferidas nos PDFs originais, conforme `workspace/ferramentas/conhecimento/README.md`. O índice e o OCR serviram somente à descoberta; não substituem as fontes.

## Consolidação de 29/09/2026

A implementação foi ampliada do mecanismo inicial de flexão para o par simples **carga solicitante de cálculo × limite resistente do perfil**, sempre em kN e com perfil interno independente da solicitação.

- **Pilares de concreto:** compressão axial centrada da seção adotada com perfil interno de 2% de aço CA-50. `N_Rd = 0,85 f_cd A_c + f_yd A_s`. O resultado não cobre excentricidade, interação N–M, esbeltez, ligações ou segurança global.
- **Esteios de madeira:** compressão axial da seção C14. `f_c0,d = 16 × 0,70 × 0,70 / 1,4 = 5,6 MPa` e `N_c,Rd = A f_c0,d`. O resultado não cobre estabilidade, flexocompressão ou ligações.
- **Vergas:** perfil fixo C20, duas barras CA-50 de 6,3 mm e cobrimento de 20 mm; peso próprio e alvenaria acima do vão são ponderados separadamente. O `M_Rd` é convertido por `8 M_Rd/L`.
- **Lajes de concreto:** faixa unidirecional biapoiada de 1 m; armadura inferior CA-50 a cada 20 cm, com o menor diâmetro do perfil que atende à armadura mínima da geometria. A faixa não cobre punção, continuidade, flecha, fissuração, cortante ou armadura superior.
- **Piso de madeira:** a carga e o limite do piso são as somas das faixas tributárias e dos limites equivalentes dos barrotes que trabalham em paralelo.
- **Contravergas, vedações, aberturas e apoios sem perfil:** o contrato explicita `NAO_SE_APLICA` ou `DADOS_INSUFICIENTES`. Esses objetos não recebem limite numérico artificial.

A revisão também corrigiu a transferência das reações dos frechais aos esteios: a reação `qL/2`, que já era por apoio, não é mais dividida novamente. A separação de ações permanentes e variáveis agora considera somente os frechais adjacentes ao esteio.
