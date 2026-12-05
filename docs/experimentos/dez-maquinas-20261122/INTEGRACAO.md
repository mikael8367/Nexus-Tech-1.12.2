# Estado da integração das dez máquinas

Integração local na branch de trabalho a partir de `a82bac5997c90bcf2de7f2b1df9dab08bb13e0ab`. O snapshot experimental original permanece intacto.

## O que foi integrado

- Dez blocos e itens registrados em `ModRegistry`, dez TileEntities com IDs próprios registrados no preInit e modelos registrados somente no evento cliente.
- Receitas de criação, blockstates, modelos, traduções mescladas sem substituir chaves ativas e texturas em Base64 ligadas ao pipeline de validação/decodificação do Gradle.
- Os itens usam handlers Forge: máquinas aceitam itens por slots de entrada/saída e energia FE recebida por push. Processamento custa 20 FE/tick por 100 ticks (2.000 FE/ciclo); buffer de 20.000 FE, até 1.000 FE por chamada. Não há geração infinita nem receita de duplicação.
- Conjunto de regressão isolado `TenMachinesTest` adicionado aos testes standalone do projeto.

## Limitações ainda abertas

- Não há GUI/inserção manual; exige automação `IItemHandler` compatível. O cabo Nexus é transporte de energia, não transporte de itens; use automação de itens compatível.
- Os testes de integração com mundo real, cliente e servidor dedicado continuam necessários. Nenhuma validação visual ou teste dentro do Minecraft foi feito nesta integração.
- A auditoria encontrou risco de duplicação se a remoção do bloco reentrasse durante `insertItem`/`extractItem`: a pilha transferida podia ser devolvida ao automator e também cair no mundo. A integração agora detecta remoção reentrante durante uma chamada externa de inventário e, em modo fail-closed, limpa o inventário sem gerar drops. Isso evita esse caminho de duplicação, mas pode perder os itens guardados naquela remoção rara; rejeição/falha de spawn de drops também pode causar perda. Não é garantia contra crashes ou callbacks arbitrários de terceiros.
- Faça backup antes de testar em mundos existentes. Ainda não houve teste no Minecraft; compilação Java/Forge não foi concluída: o Gradle offline não encontrou uma dependência em cache, apesar de Java 8 estar disponível.
- A suíte standalone inclui cobertura funcional das dez receitas, FE, persistência, slots, drops e regressão para remoção reentrante durante inserção/extração. A correção nova ainda precisa ser executada com Java e validada no Minecraft; nada disso foi testado no jogo.
