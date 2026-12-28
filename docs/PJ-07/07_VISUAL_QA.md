# Verificação visual e funcional no Gourmet

## Evidência

A revisão usa PNGs reais pela saída ADB em 1280 × 720. As imagens iniciais de Home e Central foram obtidas antes da implementação. As referências internas de Configurações e Manutenção vieram da MD-02 no mesmo projetor. A galeria local incorpora os arquivos originais e permite comparar as duas versões por sobreposição ou lado a lado. O relógio, a disponibilidade de aplicativos e as métricas variam entre as capturas. As imagens com favoritos exemplificam o estado personalizado, fora do protocolo de benchmark.

| Superfície | Observação na v0.7.0 | Resultado observado na Cinema |
|---|---|---|
| Home | Ilustração plana, nome e botões em extremos diferentes. | Cena com espaço escuro reservado ao texto, ações junto ao título, status no alto e primeira faixa em destaque. A fileira seguinte aparece parcialmente para sugerir a continuação. |
| Foco | Borda muito próxima da imagem. | Contorno externo com separação visível em cartões claros e escuros. O título responde ao deslocamento AirPin → AppInstaller → AirPin. |
| Grade | A composição inicial da PJ-07 cortava o topo do título ao descer. | Após a revisão, “Aplicativos” fica integralmente acima da primeira fileira, com margem. Em Desempenho o catálogo expandido usa fundo sólido. |
| Central | A tela cheia substituía a Home. | O painel à direita preserva a origem do foco. Fundo escurecido, alvo claro e ícones de rede, Bluetooth e volume. O painel opaco corrigiu o relógio subjacente visível em C1. |
| Configurações | Lista com indicação textual de destino. | Cabeçalho com símbolo e ação hierárquica. Ao entrar no conteúdo, a seleção da categoria fica em champanhe e o foco em branco. Todas as nove categorias cabem na altura. |
| Manutenção | Leituras próximas em bloco no fundo. | Seis leituras por página, divisórias, nomes destacados e valores à esquerda. Foram vistas as três páginas. O sensor soc_thermal apareceu com 53,3 °C em uma captura. O modelo de GPU não disponível na API foi indicado como tal. |

A largura dos cartões, a hierarquia da paisagem e a cápsula de status vêm da leitura da primeira referência. A segunda orientou o agrupamento lateral sem blur. Da terceira vieram o uso de espaço livre, o contraste de seleção e o padrão de navegação entre lista e detalhe. A comparação foi feita no framebuffer. A captura não prova luminosidade, foco, escala óptica ou legibilidade real a vários metros.

## Verificações automatizadas

`tools/test-cinema.py` passou nas 12 verificações no aparelho. Cada etapa exigiu a atividade da Cinema em primeiro plano e a presença de texto ou foco esperado na árvore de acessibilidade. Foram verificados o cartão inicial, a ida e a volta horizontal, o menu de OK longo, o controle rápido, o retorno ao cartão, o atalho de ajustes, Projeção, Sistema, o foco em Manutenção e diagnóstico, a página de hardware e o retorno a Configurações. A rotina saiu pelo HOME e confirmou a versão oficial em primeiro plano.

A compilação minificada de Cinema, a compilação de debug e a mesclagem do manifesto de release passaram. A tarefa lintCinema reportou zero erros e 36 avisos, incluindo sugestões de KTX, recursos fora de uso, atualização de ferramentas e leitura de índice da lista nas configurações. O projeto não oferece uma tarefa testCinemaUnitTest. A verificação executável desta entrega é a suíte em ADB e UIAutomator. O debug não foi instalado.

As capturas, os logs de ADB e os traces ficam fora do Git. As telas de rede e conteúdo de mídia não integram a galeria para evitar a exposição de dados da residência.

## Temas, perfis e navegação

Foram observadas as escolhas Desempenho → Cinema → Equilibrado, mantendo o tema Cinema. Em seguida, no perfil Equilibrado, o tema passou por Aurora e Minimal e voltou a Cinema. Aurora mostrou cor difusa baseada no cartão e Minimal exibiu fundo sólido. Em fileiras, a sexta seta à direita alcançou o sétimo cartão. Voltar recuperou AirPin(PRO) e a posição inicial da faixa. A escolha Fileiras horizontais persistiu depois de encerrar o processo e abri-lo de novo. Foram restaurados Grade e o perfil Desempenho. Na manutenção, a CPU passou de “Medindo…” a um valor após a segunda coleta. Os testes por ADB confirmaram as transições e os destinos de foco. A suavidade óptica continua pendente.

## Catálogo e atalhos reais

O teste deslocou AirPin(PRO) para a segunda posição e reiniciou o processo da Cinema. AppInstaller apareceu em primeiro. A ordem original foi restaurada. Em seguida a ocultação de AirPin(PRO) persistiu ao reabrir o aplicativo. A gestão do catálogo indicou “Oculto”, passou a “Visível” pelo OK e o cartão retornou ao início. O volume da mídia mudou de 64/100 para 63/100 e voltou a 64/100. A saída acústica não foi avaliada.

O foco de cada atalho foi conferido na árvore de acessibilidade antes do OK. A atividade retomada pelo Android foi verificada depois. A abertura de um painel confirma o encaminhamento pelo firmware. Funcionamento de periféricos, pareamento, reprodução, sinal e calibração requerem teste físico.

| Atalho | Atividade observada |
|---|---|
| Wi-Fi | com.android.tv.settings · NetworkActivity |
| Bluetooth | com.htc.htcsettings · BluetoothSettingActivity |
| Projeção | com.htc.htcsettings · ProjectionActivity, com zoom, método e correção Keystone |
| Imagem e áudio | com.android.tv.settings · DisplaySoundActivity |
| USB | com.droidlogic.FileBrower · FileBrower |
| HDMI1 | com.droidlogic.android.tv · com.android.tv.MainActivity |
| HDMI2 | com.droidlogic.android.tv · com.android.tv.MainActivity |

Os dois botões HDMI chegaram ao mesmo aplicativo de TV do fabricante. A identidade do sinal exibido em cada porta não foi comprovada. Um OK curto no cartão Navegador de Arquivos abriu FileBrower. Voltar retornou à mesma posição e manteve o foco. Não foram alteradas configurações de rede, óptica ou imagem.

## Estado entregue no Gourmet

Após as medições, foram incluídos e reorganizados cinco favoritos no experimento pelo menu de OK longo. A reabertura com o processo frio confirmou Netflix, YouTube, Prime Video, MX Player e Play Store nessa ordem. Essa fileira de demonstração ficou salva exclusivamente na instalação avulsa. Um APK recém-instalado em outra máquina começa sem os favoritos. O atalho de recuperação retornou à Home oficial, verificada em primeiro plano. O APK experimental não apareceu na lista de candidatos HOME.

Não foram observadas saídas inesperadas ou ANRs no percurso final. Essa observação se limita às sequências testadas. O ensaio não altera contas, não testa login ou streaming protegido, nem força calibração, pareamento ou desconexão. Não houve teste de exportação para o sistema de arquivos, redefinição de preferências ou seleção de foto pessoal.
