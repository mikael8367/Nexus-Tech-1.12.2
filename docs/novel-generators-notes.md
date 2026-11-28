# Geradores isolados: biocombustível, cinético e radioativo

Esta branch contém somente três máquinas novas, seus recursos, receitas e traduções; não inclui o gerador ou a cadeia a diesel em desenvolvimento separado. A implementação registra blocks/items e TileEntities pelo subscriber comum do Forge, e os modelos pelo subscriber client-side. Os GUI IDs novos são tratados por um handler multiplexador, que encaminha os IDs antigos ao handler existente.

| Máquina | Insumo | Produção | Capacidade |
|---|---|---:|---:|
| Biocombustível | Briquete próprio (200 ticks) | 12 FE/tick | 24.000 FE |
| Cinético | Um ponto de durabilidade por golpe de manivela | 240 FE/golpe | 12.000 FE |
| Radioativo | Célula radioativa própria (600 ticks) | 100 FE/tick | 120.000 FE |

A energia usa Forge Energy somente para extração: sem entrada, até 1.000 FE por chamada. Exporta até 100 FE/tick para capacidades vizinhas que recebem, sem carregar chunks. O combustível é limitado ao item esperado e não é aceito no gerador cinético. A energia, o progresso de queima e o inventário são salvos em NBT; valores de energia/queima são limitados na leitura, e itens inválidos ou stacks acima do limite do slot são sanitizados. Quebrar uma máquina devolve o combustível restante.

Os testes Python em `src/test/python/novel_generators_contract_test.py` cobrem contratos estáticos de registro, IDs/GUI, limites FE, NBT, segurança, receitas, modelos e idiomas. Isso não substitui compilação Java/Forge nem teste dentro do Minecraft.
