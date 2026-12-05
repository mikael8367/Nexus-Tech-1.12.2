# Inventário de integração das branches — 05/12/2026

## Estado desta integração

- Repositório: `mikael8367/Nexus-Tech-1.12.2`.
- Base da integração industrial: `main` em `9b6931852014cc2fea9a8275ed2f4fccb27f4966`.
- Branches de integração: `integracao-total-nexus-tech-20261205` e `integracao-restante-branches-20261205`.
- Nenhuma branch foi removida e a `main` não foi sobrescrita diretamente.
- A integração ampla de máquinas, energia sem fio, diesel e petróleo já está na `main` pelo PR #9.
- A auditoria experimental de máquinas foi integrada pelo PR #5.
- O conteúdo de mina digital, reator nuclear e minérios foi integrado pelo PR #10, após CI verde.

Este inventário distingue três coisas diferentes: commits que já estão na história da `main`, funcionalidades integradas por PR e código experimental que foi analisado mas não ativado. Não tratar uma branch experimental como funcionalidade pronta.

## Resultado por grupo

### Já pertenciam à história da main na comparação

Os heads abaixo não tinham commits exclusivos em relação à base `9b693185` (eram ancestrais ou cópias de estados já incluídos). Foram mantidos como branches e não precisaram de novo merge:

- `auditoria-maquinas-20261122` — também integrada pelo PR #5.
- `docs-action-ativa`
- `isolated/assets-auditoria-profunda-energia-20261128`
- `isolated/audit-integrado-20261128`
- `isolated/audit-machines-20261128-review`
- `isolated/build-fazenda5-20261127`
- `isolated/correcoes-desativado-20261125`
- `isolated/diesel-chain-20261128`
- `isolated/diesel-petroleum-integration-20261128`
- `isolated/diesel-well-implementation-20261128`
- `isolated/disabled-full-build-20261125-1914`
- `isolated/energia-integrada-ci-20261128`
- `isolated/estrutura-sem-vidro-forge-bloqueado-20261126`
- `isolated/estrutura-sem-vidro-plano-20261126`
- `isolated/estrutura-sem-vidro-transacional-20261126`
- `isolated/jar-teste-desativado-20261126`
- `isolated/machines-expansion-20261128` — integrada pelo PR #9.
- `isolated/maquinas-especiais-energia-20261128`
- `isolated/maquinas-especiais-geracao-20261128`
- `isolated/nova-5x2x5-3c17a590-20261127`
- `isolated/nova-anexo-11x14x11-sem-vidro-20261126`
- `isolated/nova-candidate-experimental-20261126`
- `isolated/nova-estrutura-sem-vidro-20261126`
- `isolated/nova-forge-laboratorio-20261126`
- `isolated/nova-placement-write-check-20261126`
- `isolated/nova-posicionamento-simulacao-20261126`
- `isolated/novas-fontes-energia-20261128`
- `isolated/novos-geradores-20261128`
- `isolated/pipeline-auditoria-sem-jar-20261126`
- `isolated/wireless-fe-20261128`
- `nexus-workflow-curseforge`

### Integradas ou em integração por PR

- `isolated/machines-expansion-20261128` → PR #9, integrado na `main`.
- `auditoria-maquinas-20261122` → PR #5, integrado na `main`; documentação e evidências experimentais, sem afirmar que as máquinas do experimento estejam ativadas.
- `industrial-expansion-wip` → PR #10, integrado na `main` com sobreposição cuidadosa dos registros, GUI e ciclo de vida. Inclui mina digital, reator nuclear, minérios, assets, traduções, receitas e testes.
- `auditoria-industrial-fe-20261122` → documentos, stubs e testes de auditoria foram preservados no PR #10. A alteração alternativa de `EnergyNetwork.java` não foi mantida: a regressão `NexusEndpointFailureTest` demonstrou que ela não contabilizava uma mutação ocorrida durante `getCapability()` antes de uma exceção, permitindo duplicação de FE. A versão conservadora da `main` foi restaurada.

### Conteúdo divergente preservado como experimento ou precisa de revisão específica

Essas branches tinham commits exclusivos e não foram ativadas no código principal por conflitos de projeto, regressões, sobreposição com funcionalidades mais novas, ausência de validação no Forge ou conteúdo de build que não é fonte do mod:

- `atualizacao-guia-livro-20261120` — alteração de guia/livro acompanhada de artefatos binários; não copiar JAR/ZIP antigo para o código-fonte.
- `build-jar-main-20261125-2123` — workflow/scripts de build; revisar contra a nova CI antes de substituir qualquer automação.
- `experimental/fazenda5-primer-offline-20261127` e `experimental/fazenda5-primer-wip-20261127` — experimentos de geração/posicionamento de estrutura.
- `isolated/audit-resources-20261128` e `isolated/audit-worldgen-20261128` — evidências de auditoria; revisar antes de ativar.
- `isolated/diesel-auditoria-20261128` — conteúdo redundante ou antigo em relação à cadeia de diesel atual; não substituir a versão posterior.
- `isolated/energia-futurista-20261128` — a classe experimental tenta registrar nomes já usados por blocos existentes, como `stellar_collector`, `singularity_generator` e `dark_matter_generator`; ativá-la causaria IDs duplicados. O caminho de GUI também não corresponde ao handler atual.
- `isolated/estrutura-primer-experimento-20261126`, `isolated/normal-terrain-rejections-20261126`, `isolated/structure-cascade-diagnosis-20261126`, `isolated/structure-forge-headless-20261126-test`, `isolated/structure-freq16-20261126`, `isolated/structure-guards-20261126`, `isolated/structure-normal-experiment-20261126` e `isolated/worldgen-forge-headless-20261126` — experimentos e harnesses de worldgen/estruturas. Os arquivos são evidência, não uma implementação pronta para registro em Forge.
- `isolated/fazenda5-terreno-20261127` — candidato experimental de terreno; não ativar sem teste de mundo real e proteção contra gravação parcial.
- `isolated/forge-classpath-evidencia-20261126` — documentação/ferramentas de diagnóstico de classpath.
- `isolated/infusor-compressor-fe-20261128` — proposta antiga de célula FE/compressor; sobrepõe o infusor existente. A implementação atual em `EnergyProcessorLogic` tem liquidação de energia e verificações de falha que não devem ser substituídas sem novos testes.
- `isolated/novel-generators-audit-20261128` — contém erro de compilação em `NovelGeneratorsContainer.java` (tipo `GeneratorTile`/construtor `NovelContainer` incompatíveis), além de GUI duplicada, queda de inventário sem transação e gerador cinético acionado pelo item na mão. Não ativar.
- `isolated/petroleum-fluid-20261128` e `isolated/poco-petroleo-20261128` — linhas anteriores da integração de petróleo; a implementação mais recente já entrou pelo PR #9. Revisar apenas diferenças específicas que ainda não estejam cobertas.
- `isolated/preflight-nova-sem-jar-20261126` — evidência/preflight de experimento, não fonte ativa.
- `nexus-expansao-experimental` — contém pacote JAR/ZIP experimental e é referenciado pelo fluxo manual de publicação; não substituir a origem da publicação por cópias antigas.

## Verificações

- O CI do PR #10 terminou com sucesso no commit `f9028b90cd0188efda7572c5201fe2e190bd0f32` (run `47523295358`).
- `bash ./gradlew --no-daemon --max-workers=2 --stacktrace clean check` passou com Java 8; todas as suítes Java listadas no log terminaram em PASS, incluindo energia, mina digital, reator nuclear, worldgen e minérios.
- Os validadores Python de assets/modelos/receitas passaram depois das correções em `diesel_generator.json`, `diesel_refinery.json` e `end_generator.json` e da instalação fixada de `Pillow==11.3.0`.
- Mesmo com CI verde, isso não equivale a teste dentro de um cliente/servidor Minecraft Forge 1.12.2 real.
- Não foram removidas branches, JARs, ZIPs ou outros arquivos do repositório.

## Próximas condições para concluir

1. Fazer teste manual em cliente e servidor Minecraft Forge 1.12.2 para validar registro, GUI, salvamento, carregamento de chunks, mineração e segurança do reator.
2. Antes de ativar qualquer snapshot experimental, corrigir suas falhas e adicionar testes específicos; não copiar versões arquivadas por cima do código atual.
3. Fazer uma revisão de gameplay com mundo novo e mundo já existente, especialmente geração de minérios e persistência de inventários.


## Consolidação das diferenças exclusivas — 05/12/2026

A contagem atual consultada antes de abrir a revisão final era de **61 branches** e **56 heads distintos**. Os heads duplicados e os heads que já eram ancestrais da `main` não precisaram de um novo merge: seus commits/conteúdo já estavam representados na história principal.

Para não ativar código incompatível apenas para forçar um merge, as diferenças exclusivas dos ramos experimentais foram incorporadas em documentação ou snapshots versionados:

- Pasta: `docs/branch-snapshots/`
- Conteúdo: **131 arquivos** arquivados, aproximadamente **12,9 MB**.
- Inclui versões alternativas de Java, JSON de modelos/receitas, workflows isolados, testes, scripts, patches e JARs/ZIPs experimentais.
- Documentos e evidências que não conflitam foram adicionados diretamente em `docs/experimentos/` e `docs/`.
- Arquivos removidos por uma branch não foram removidos da main.
- As branches originais continuam existentes.

Branches com snapshots/versionamento de diferenças exclusivas:
`atualizacao-guia-livro-20261120`, `auditoria-industrial-fe-20261122`, `build-jar-main-20261125-2123`, `isolated/audit-resources-20261128`, `isolated/diesel-auditoria-20261128`, `isolated/energia-futurista-20261128`, `isolated/fazenda5-terreno-20261127`, `isolated/infusor-compressor-fe-20261128`, `isolated/normal-terrain-rejections-20261126`, `isolated/novel-generators-audit-20261128`, `isolated/petroleum-fluid-20261128`, `isolated/poco-petroleo-20261128`, `isolated/structure-forge-headless-20261126-test`, `isolated/structure-freq16-20261126`, `isolated/structure-guards-20261126`, `isolated/structure-normal-experiment-20261126`, `isolated/worldgen-forge-headless-20261126` e `nexus-expansao-experimental`.

Os snapshots são **cópias de referência, não código ativo do mod**. Os motivos incluem IDs de bloco duplicados em geradores cósmicos, incompatibilidade de tipos/contêiner na proposta de geradores novos, versões antigas que substituiriam lógica de petróleo/energia já mais recente, workflows experimentais de worldgen e receitas que apontavam para itens ainda não registrados.

### Interpretação correta do resultado

O conteúdo exclusivo das branches foi consolidado na `main` como funcionalidades validadas, documentação/testes ou snapshots experimentais. Isso **não equivale a transformar toda proposta experimental em funcionalidade jogável**, nem a apagar ou reescrever o histórico das branches originais. A integração ativa continua condicionada aos testes dentro do Minecraft Forge real.
