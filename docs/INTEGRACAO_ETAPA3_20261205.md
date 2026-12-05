# Integração seletiva — etapa 3 — 05/12/2026

Esta etapa foi executada diretamente na `main`, a partir do commit-base `011246c` (`Documenta auditoria e integracao da etapa 2 (7 branches)`). Nenhuma branch foi criada, apagada, renomeada ou sobrescrita. A `main` foi atualizada antes da auditoria e as sete branches autorizadas foram comparadas individualmente contra o estado corrente.

## Resultado

A única integração ativa desta etapa veio de `build-jar-main-20261125-2123`, e foi aplicada seletivamente. Nenhuma implementação de worldgen foi ativada. A decisão preserva a arquitetura já existente, na qual `NovaPlacement.FORGE_GENERATION_ENABLED` permanece `false` e os candidatos de estrutura operam como seletores/verificadores offline, sem registro de `IWorldGenerator`, gravação de mundo ou alteração de distribuição.

## Branch integrada

### `build-jar-main-20261125-2123` — integrada parcialmente

Foi recuperada a melhoria estável do contrato de `logoFile`:

- `logoFile: ""` agora é aceito somente quando o `mcmod.info` de origem também declara string vazia;
- tipos não-string continuam inválidos;
- valores não vazios continuam submetidos às validações existentes de caminho seguro, extensão PNG, correspondência com a fonte, existência e assinatura PNG;
- foi adicionado `test_main_logo.py`, com casos para campos ausentes, tipos inválidos, divergências, caminhos inseguros, PNG inválido e logo vazio;
- o workflow principal passou a executar os testes offline dos validadores, sem substituir actions, permissões, cache, Java 8, build Gradle ou publicação de artefato.

Não foi copiado o `build-isolado-main.yml`: ele é específico do snapshot da branch, substitui o fluxo principal e não é necessário para a CI atual.

## Branches não integradas como código ativo

### `isolated/structure-cascade-diagnosis-20261126`

Não integrada. É um harness/snapshot de diagnóstico de cascatas e recursão, com patches comprimidos, reconstrução de projeto e execução experimental. Serve como evidência para manter guardas contra reentrada e geração excessiva, mas não constitui implementação Forge pronta para registro.

### `isolated/structure-forge-headless-20261126-test`

Não integrada. Contém teste headless e infraestrutura temporária para montar um projeto experimental e iniciar servidor Forge. Não há justificativa para copiar workflow, ZIP/patch ou classes experimentais para o código produtivo; a integração criaria código morto ou uma segunda cadeia de build.

### `isolated/structure-freq16-20261126`

Não integrada. O foco é frequência/distribuição experimental, sem validação suficiente em mundo Forge real. Ativar a proposta poderia alterar a densidade de estruturas e introduzir geração excessiva. A frequência permanece deliberadamente fora do registro ativo.

### `isolated/structure-guards-20261126`

Não integrada como gerador. Os guards são evidência útil para a auditoria, mas a branch é um snapshot/harness sobre árvore antiga. Não foi copiada uma implementação alternativa por risco de duplicar registros, divergir da API atual ou reintroduzir caminhos de geração parcial.

### `isolated/structure-normal-experiment-20261126`

Não integrada. É um experimento de terreno/estrutura normal com patches e servidor de laboratório, não um componente compatível e validado para `WorldGenEvent`/Forge 1.12.2. As rejeições e proteções já estão representadas pelos seletores conservadores da `main` quando aplicável.

### `isolated/worldgen-forge-headless-20261126`

Não integrada. É uma execução headless de worldgen experimental, com montagem por ZIP/patch e classes temporárias. Não foi promovida a fonte ativa porque não há validação de persistência, carregamento de mundo, gravação transacional, desempenho em mundo real e ausência de cascatas.

## Proteções preservadas

- Nenhum novo gerador Forge ou registro de estrutura foi adicionado.
- Nenhuma classe experimental foi sobrescrita sobre a implementação atual.
- `NovaPlacement.FORGE_GENERATION_ENABLED` continua desativado.
- Os experimentos continuam documentados/arquivados como evidência, não como funcionalidade jogável.
- O workflow `build-jar.yml` mantém actions pinadas por SHA, permissões `contents: read`, cache, Java 8, Gradle/ForgeGradle e upload condicional do artefato.
- ZIPs, patches, JARs e snapshots das branches não foram apagados.

## Verificações executadas

Foram executados os testes Python offline dos validadores, incluindo `test_validate_jar`, `test_main_logo`, `test_check_preservation` e `test_publish_curseforge`, com `PYTHONDONTWRITEBYTECODE=1`; também foram removidos eventuais `__pycache__` gerados durante a verificação.

Foi tentado `sh gradlew clean build check`. O build local fica condicionado ao ambiente: este sandbox possui Java 21 e não possui `javac`/JDK 8 compatível com ForgeGradle 1.12.2. Portanto, uma eventual falha de inicialização do Gradle/ForgeGradle por Java ausente ou incompatível é bloqueio ambiental, não evidência de regressão do código. O workflow remoto continua configurado para Temurin Java 8.

O teste manual com cliente/servidor Forge 1.12.2 real continua pendente antes de qualquer ativação de worldgen. Também permanece pendente a confirmação de CI remota após o commit local, caso seja feito push posteriormente.
