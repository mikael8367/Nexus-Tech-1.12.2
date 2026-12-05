# Inventário de integração da etapa 2 — 05/12/2026

Auditoria e integração das 7 branches designadas, feita diretamente sobre a `main`
(sem branches novas, sem merges cegos, sem exclusões). Estado da `main` verificado
imediatamente antes de cada commit.

## Branches auditadas e decisões

### `isolated/fazenda5-terreno-20261127` — INTEGRADA (parcial, itens seguros)

- Integrado em `13c1b5a`: `Fazenda5Candidate.java` (seletor offline 5x2x5),
  `Fazenda5CandidateTest.java` e `Fazenda5BorderTest.java` (suítes standalone Java puro,
  executadas automaticamente por `gradlew check`) e `NOTAS_FAZENDA5_TERRENO.md`.
- A classe é dormente: não lê `World`, não registra `IWorldGenerator`, não grava no mundo
  e não altera nenhum registro existente (padrão já usado por `NovaAnexoCandidate`).
- Não integrado: nada. Os 5 commits da branch são cobertos pelos arquivos acima;
  os testes dela exigem borda (`Border`) e fonte confirmada, e a versão da branch é a
  mais recente dessa linha (a main não tinha versão anterior: nenhum conflito).

### `experimental/fazenda5-primer-wip-20261127` — JÁ INTEGRADA (nenhuma ação)

- Os 3 arquivos (`Fazenda5ForgePrimer.java`, `Fazenda5ForgePrimerTest.java`, `LEIA-ME.md`)
  em `docs/experimentos/fazenda5-primer-wip-20261127/` são byte a byte idênticos na main.
- Permanecem fora do build, como prevê o LEIA-ME: o teste do primer depende de classes do
  Forge e não foi concluído na origem (NoClassDefFoundError de launchwrapper). Integrá-lo a
  `src/test` quebraria o `check`.

### `isolated/diesel-auditoria-20261128` — DESCARTADA (main estritamente mais nova)

- `DieselItems.java`: idêntico à main.
- `MachineTileLogic.java`: a branch NÃO tem o import `FluidStack` nem a lógica de fluidos
  que a main já usa; voltar para a versão da branch removeria suporte existente.
- `diesel_chain_contract_test.py`: a branch não cobre `OilWellTile`; a main sim.
- Conteúdo redundante/antigo em relação à cadeia diesel atual (PR #9). Nada a recuperar.

### `isolated/petroleum-fluid-20261128` — DESCARTADA (conteria o bug já corrigido)

- A branch cria `FLUID_BLOCK` em inicializador estático
  (`public static final Block FLUID_BLOCK = createBlock();`), ou seja, instancia
  `BlockFluidClassic` ANTES de registrar o fluido — exatamente o problema histórico.
- A main (`NexusPetroleum.java`) mantém a correção: `FLUID_BLOCK` só é construído dentro
  de `register()`, depois de `FluidRegistry.registerFluid` e `addBucketForFluid`,
  chamado no `preInit` (`NexusTech.java`), com `FluidRegistry.enableUniversalBucket()`
  no bloco estático da classe principal. Bug confirmado resolvido; não reintroduzir.
- A branch também usa a assinatura antiga de `IWorldGenerator.generate` (sem
  `IChunkGenerator`), que não compila no Forge 1.12.2 atual do projeto.
- O workflow `.github/workflows/petroleum-fluid-ci.yml` dela só dispara para a própria
  branch; na main seria configuração morta e duplicata de `build-jar.yml`.

### `isolated/poco-petroleo-20261128` — DESCARTADA (desenho antigo, substituído pelo PR #9)

- A branch implementa o poço dentro de `MachineTile/MachineBlock/ModRegistry` (8 barras de
  ferro, reserva finita de 4096 frascos). A main tem implementação dedicada e mais recente
  (`OilWellTile.java`, `docs/OIL_WELL.md`: 4 postes, bloco de ferro em Y+3, uso do bloco
  `oil_extractor` já registrado com blockstate, receita e assets próprios).
- Integrar duplicaria lógica de poço e conflitaria com o contrato atual.

### `isolated/normal-terrain-rejections-20261126` — DESCARTADA (evidência, não fonte)

- 30 commits de harnesses de laboratório (`patch.gz.b64.part*`, `StructureForgeHarness`,
  `instrument_test.py`, servidor Forge isolado). São evidência de diagnóstico de
  estruturas/worldgen, não implementação registrável; já catalogados em
  `docs/INTEGRACAO_BRANCHES_20261205.md`. Nenhum arquivo único recuperável sem arriscar
  registro duplicado ou código morto.

### `atualizacao-guia-livro-20261120` — DESCARTADA (receita fantasma; binários já preservados)

- A receita `guide_book.json` referencia o item `nexustech:guide_book`, que não existe em
  nenhum registro do código-fonte da main (`ModRegistry` e `lang` não o mencionam): ela só
  funciona dentro do JAR experimental compilado. Publicar só a receita criaria uma receita
  órfã no log do Forge.
- Os binários (`NexusTech-1.0-experimental-montagens-livro-1.12.2.jar` e o ZIP de projeto)
  já estão preservados na raiz da main desde 20/11. Nada foi removido.

## Verificações de auditoria

- Registro/inicialização de fluidos: OK (ordem fluido → bucket → bloco, ver item acima).
- Petróleo/poço/extração: cadeia atual da main é a mais recente (PR #9); sem duplicações.
- Diesel: `DieselItems` idêntico; lógica de fluidos e cobertura de teste da main superiores.
- Terreno/estruturas: candidato Fazenda5 integrado como dormente, com borda e fonte
  confirmada obrigatórias; `NovaPlacement.FORGE_GENERATION_ENABLED` permanece desativado.
- Receitas/inventário/energia: nenhum registro, receita, estrutura ou ID duplicado criado.
- Compatibilidade Forge 1.12.2: classes integradas usam apenas `java.util` e as convenções
  1.12.2 já presentes no projeto; suítes rodam via `gradlew check` (Java 8).

## Pendências (inalteradas)

1. Teste manual em cliente/servidor Forge 1.12.2 real continua sendo a condição para ativar
   qualquer worldgen (Fazenda5 continua dormente por decisão de projeto).
2. O item `guide_book` só existe no JAR experimental; se um dia for registrado no código,
   a receita desta branch pode ser revisitada.
