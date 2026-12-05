# Integração adaptada das branches descartadas — 05/12/2026

Complemento de `docs/INTEGRACAO_ETAPA2_20261205.md`: as 5 branches sem merge direto
foram reavaliadas para integração adaptada (sem duplicar registros, sem quebrar a main).

## O que entrou de código

### `atualizacao-guia-livro-20261120` — item do guia agora existe no código

- Novo `GuideBookItem.java`: registra `nexustech:guide_book` (aba Nexus Tech), seguindo
  o padrão de `DieselItems`/`NexusFuelItems` (`@Mod.EventBusSubscriber` + `RegistryEvent`).
- `recipes/guide_book.json` copiado da branch (bancada 3x1: livro + redstone + barra de ferro).
- Modelo `models/item/guide_book.json` reutilizando a textura vanilla do livro,
  no mesmo estilo dos itens existentes.
- Traduções em `en_us.lang` e `pt_br.lang` (dois estilos de chave, como o resto do projeto).
- `ClientProxy`: modelo de item registrado na lista existente de itens simples.
- Os binários experimentais da raiz (JAR/ZIP) permanecem intocados: agora a receita tem
  um item real, e o guia compilado e o código-fonte apontam para o mesmo ID.

## O que já estava na main (verificado arquivo a arquivo, sem duplicar)

- `isolated/petroleum-fluid-20261128`: conteúdo suplantado pela versão corrigida da main
  (ordem fluido → bucket → `BlockFluidClassic`). Copiar a classe da branch reintroduziria
  o bug; o workflow de CI dela só dispara para a própria branch.
- `isolated/poco-petroleo-20261128`: implementação antiga do poço dentro de
  `MachineTile/MachineBlock`; a main tem `OilWellTile` dedicado, e o modelo
  `oil_extractor.json` é idêntico nas duas. Nada a recuperar sem duplicar.
- `isolated/diesel-auditoria-20261128`: `DieselItems` idêntico; as outras duas diferenças
  são regressões (`MachineTileLogic` sem `FluidStack`, teste sem cobertura de `OilWellTile`).
- `isolated/normal-terrain-rejections-20261126`: todas as evidências
  (`docs/experimentos/estrutura-normal-20261126/` e `estrutura-forge-test/`, incluindo os
  `.patch.gz.b64.part*`, `StructureForgeHarness` e `instrument_test.py`) já estão na main
  byte a byte idênticas.

## Verificações

- Nenhum registro, receita, modelo ou estrutura duplicado: `guide_book` não existia na main.
- Ordem de registro do fluido de petróleo inalterada.
- Item registrado via evento de registro padrão do Forge 1.12.2; sem dependências novas.
- Pendência inalterada: validação manual em cliente/servidor Forge real.
