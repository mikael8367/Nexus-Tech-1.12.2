# ProjectE Storage Bridge — estado do protótipo

**Integração de rede em implementação; ainda não validada em jogo.** O cabo agora contém um adaptador opcional para a capability `IConnectable` do Simple Storage Network 1.12.2-2.0.1 e mantém o ponteiro do controlador atribuído pela rede. A conexão com a bancada ProjectE continua sendo identificada pela adjacência à Transmutation Table. Não há inventário virtual, transferência de itens nem transação de EMC.

## Versões identificadas
A captura enviada pelo usuário mostra ProjectE `1.12.2-PE1.4.1` e Simple Storage Network `1.12.2-2.0.1`. A análise do código utilizou essas versões. Não foi verificada a identidade do conteúdo dos JARs do usuário por hash.

## Progresso
Foi criado um bloco experimental que abre GUI própria de diagnóstico e identifica IDs de blocos adjacentes e mods carregados. Proximidade não comprova conexão real. As versões, blocos e estados são apresentados em modo diagnóstico. Foi preparado código experimental para leitura do ProjectE, mas está deliberadamente bloqueado por `INTEGRATION_VERIFIED = false`, pois a injeção de capability e a implementação real ainda não foram testadas. Não lê EMC nem conhecimento em execução normal.

O adaptador SSN é carregado por reflexão somente quando a versão 2.0.1 está presente; versões desconhecidas e ausência do mod falham fechadas. O cabo não fornece inventário SSN (`IConnectableLink`), não transfere, converte, credita ou debita EMC. O modelo já possui braços visuais nos seis lados; o estado real de participação na rede é exibido separadamente na GUI. A integração continua separada da rede Forge Energy.

## Alterações locais
Base: main `618c67afb6bd226fa95314b0f4434822adc9f2cd`. Adições: classes `BridgeBlock`, `BridgeContainer`, `BridgeDiagnostics`, `BridgeGui`, `BridgeTile`, `ProjectEReadOnly`; modelos, blockstate e texturas da ponte; testes `BridgeDiagnosticsTest`, `ProjectEReadOnlyTest`. Modificados: `README.md`, `build.gradle`, `ClientProxy`, `MachineGuiHandler`, `ModRegistry`, idiomas `en_us` e `pt_br`. Veja o pacote de código para as alterações completas. O histórico Git documenta a publicação deste protótipo. Nenhum JAR foi gerado.

## Implementação SSN em andamento

- `BridgeTile` expõe a capability SSN `IConnectable` por proxy Java, sem dependência obrigatória de classes SSN no classpath do Nexus Tech.
- Compatibilidade deliberadamente limitada à versão Forge informada pelo mod container: `2.0.1`.
- `getPos`, `getMasterPos` e `setMasterPos` seguem o contrato da API; o ponteiro do master é salvo no NBT.
- Alterações de vizinhança, carregamento e descarregamento solicitam atualização da rede quando um master adjacente conhecido está disponível.
- A GUI distingue a mera presença de um cabo vizinho da participação confirmada em um master SSN.
- A suíte offline cobre persistência do ponteiro, mas não substitui um teste com o JAR real do SSN.

## Verificação feita
`gradle --offline --no-daemon --max-workers=1 -Dorg.gradle.jvmargs=-Xmx768m check -x jar -x reobfJar` com Java 8 e cache de ForgeGradle disponível: `BUILD SUCCESSFUL`; oito suítes standalone passaram, incluindo diagnóstico, testes com provedor ProjectE simulado e seis suítes preexistentes. Isso não é teste com ProjectE ou SSN reais. Uma tentativa anterior com cache errado falhou por ausência do ForgeGradle no cache; com o cache apropriado passou. Nenhum JAR foi construído.

## Auditoria e riscos
- A capability de conexão foi implementada no código, mas ainda não foi validada com o JAR real do SSN nem em mundo Minecraft. Não declarar a integração pronta até passar nesses testes.
- A tabela ProjectE não é baú: converte itens em EMC e conhecimento pertencentes a um jogador. A rede SSN tem estoque físico e sua API genérica não fornece a identidade do jogador a cada operação.
- Conversão de itens recebidos por qualquer parte da SSN e cobrança por retiradas externas não foram implementadas; podem ocorrer por automação e sem identidade segura.
- Dados do jogador e inventários podem ser salvos em tempos diferentes. Diário, lock e simulação, isoladamente, não provam recuperação atômica após crash. A conversão precisa permanecer bloqueada enquanto o requisito de integridade não for tratado e testado.
- Não foram executados testes em cliente ou servidor Minecraft, testes com os JARs reais, transferência, falhas, simultaneidade, multiplayer, interrupção ou reinicialização. Nada disso foi aprovado.
- Na auditoria foram corrigidos um centro visual potencialmente vazado no modelo e envio duplicado de propriedades ao abrir a GUI; a aparência e sincronização ainda não foram testadas no jogo.

## Próximos passos
Investigar e implementar conexão real com ProjectE e SSN, autenticação de jogador e semântica explícita de estoque físico versus transmutável, conversão e criação legítimas, e recuperação para operações que cruzem persistências. Assegurar que limites impossíveis de garantir sejam claros e bloquear operações em estado incerto. Testar cliente e servidor com os mods exatos, e executar testes de integridade e estresse reais antes de liberar.
