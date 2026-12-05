# Geradores experimentais adicionais (28-11-2026)

Quatro máquinas foram acrescentadas de forma append-only, sem alterar os IDs/ordem dos blocos anteriores, os arquivos do schematic ou APIs de mods externos. Todos os recursos e combustíveis são itens/blocos vanilla existentes; não há worldgen, risco de explosão, radiação, alteração de terreno, geração criativa ou entrada de energia externa nessas fontes.

| Máquina | Fonte/combustível | Saída / duração | Armazenamento | Limite prático |
|---|---|---:|---:|---|
| Gerador Cinético | Faces adjacentes com água corrente (nível > 0), até seis faces | 12 FE/t por face, no máximo 48 FE/t | 20.000 FE | Água parada/fonte não conta; vizinhos descarregados não são consultados |
| Gerador de Singularidade | 1 estrela do Nether | 80 FE/t por 500 ticks (40.000 FE por estrela) | 80.000 FE | Combustível raro consumido uma vez; inicia/continua somente se cabe um tick inteiro |
| Gerador Quântico | 1 diamante | 16 FE/t por 200 ticks (3.200 FE por diamante) | 20.000 FE | Consumo finito, sem reaproveitamento do item |
| Gerador de Matéria Escura | 1 lágrima de ghast | 30 FE/t por 200 ticks (6.000 FE por unidade) | 30.000 FE | Consumo finito, sem reaproveitamento do item |

São abstrações de gameplay; a nomenclatura não afirma que esses materiais tenham propriedades físicas reais. Não implementei gerador radioativo: o projeto não tem combustível isotópico/uraniano modelado, portanto usar carvão, pó de redstone ou outro material como se fosse radioativo seria enganoso. Também não criei um segundo gerador cósmico passivo: o coletor estelar preexistente já ocupa essa função e sua lógica foi preservada.

Receitas usam somente ingredientes vanilla e cada máquina tem recipe, blockstate, modelo de bloco/item e rótulos pt-BR/en-US. A autoria dos testes cobre registro/tile mapping, validação e consumo dos combustíveis, pausas por falta de espaço, potência/capacidade e níveis de água. A validação JSON dos 16 recursos novos e o teste Python preexistente da cadeia diesel passaram. O Gradle `check` com Java 8 não chegou a compilar: o daemon encerrou inesperadamente durante `compileJava`, sem diagnóstico do compilador (a causa não foi confirmada; o runner disponibiliza cerca de 1 GiB de RAM). Portanto os testes Java não foram executados. Verificação em servidor dedicado, mundo real, multiplayer e outros mods também continua pendente.
