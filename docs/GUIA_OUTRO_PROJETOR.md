# ProjectOS — histórico e roteiro para outro projetor

**Ponto de partida:** [ProjectOS v0.7.0 — Performance Edition](https://github.com/loouisbrandon/ProjectOS/releases/tag/v0.7.0). O desenvolvimento foi feito num T950S BE311 (Amlogic TXHD2, Android 13, ARMv7, 2 GB, Mali-450, saída reportada 1280×720 a 30 Hz). Use o histórico como referência; atividades nativas, botões e modos de hardware podem mudar em outro firmware.

## Instrução pronta para copiar no outro PC

> Continue o ProjectOS deste repositório e leia `README.md` e `docs/GUIA_OUTRO_PROJETOR.md`. Use a release v0.7.0 como ponto de partida. Identifique o projetor conectado e use exclusivamente `adb -s SERIAL` com o serial confirmado. Registre a configuração HOME atual, resolução, versão do Android, ABI e memória. Instale o APK assinado como app adicional, valide o controle e as funções normais e só então considere defini-lo como HOME. Descubra os controles de hardware por APIs públicas ou atividades nativas realmente disponíveis. Meça antes e depois de cada otimização, documente a reversão e diferencie testes via ADB de testes físicos. Não reaplique intervenções de boot, serviços ou fabricante do T950S automaticamente; não modifique firmware, bootloader, partições, proteções térmicas ou dados pessoais.

## O que foi feito

| Fase | Trabalho e resultado |
|---|---|
| **PJ-01 — Avaliação** | Teste do launcher Android TV em ARMv7, Android 13 e 720p. Navegação por D-pad e abertura do app de TV confirmadas. Baseline de memória do launcher original registrada. O protótipo foi instalado como app adicional, e a associação HOME original foi restaurada ao fim do ensaio. |
| **PJ-02 / A / B / D — Integração** | Ajustes na grade, no foco e nas entradas nativas; imagens de cartões pré-renderizadas e fundos leves. No T950S, o botão Home passa pelo launcher intermediário do fabricante. A solução preservou esse fluxo, limitou mudanças aos candidatos HOME conflitantes e acrescentou suporte a Direct Boot: nada de ler preferências ou imagens protegidas antes do desbloqueio. A v0.4.3 ficou como baseline funcional, com retorno documentado. |
| **PJ-03 — Identidade visual** | Temas Cinema, Aurora e Minimal, panorama original, bandeja flutuante, marca ProjectOS e slogan `cineminha pai fideliza`. Grade/fileiras, reorganização, favoritos, ocultação, cartões, relógio, clima, conectividade, animações e papel de parede persistentes. O protetor de tela foi investigado; não foi encontrada uma tela nativa compatível no modelo. |
| **v0.5.1 / v0.5.2 — Refinamentos** | Cartões com degradês e símbolos maiores, mantendo os ícones e banners fornecidos pelos apps. O fundo passou a ocupar a tela durante a rolagem. Indicador de temperatura, condição e cidade no topo, com localização aproximada por IP ou cidade escolhida manualmente. |
| **PJ-04A — Configurações** | Menu lateral e painel de conteúdo em português para projeção, imagem, áudio, rede, Bluetooth, entradas, aplicativos, aparência e sistema. Volume e silêncio pelo Android. Recursos do fabricante abrem telas nativas validadas, em vez de simular ajustes de hardware. |
| **PJ-04B — Inicialização** | Tela escura com vetor de projetor, marca, slogan e carregamento indeterminado durante a espera real. A v0.6.1 centralizou o texto sob o símbolo. No T950S, a imagem inicial `SMART PROJECTOR` foi confirmada separadamente no recurso `bootup` da partição `logo`; nenhum byte foi gravado nessa partição. Um ZIP de animação do Android foi preparado e instalado separadamente no aparelho de desenvolvimento; os logs não confirmaram sua exibição. Nada disso é aplicado pelo APK em outro projetor. |
| **PJ-04C / D — Manutenção e controle rápido** | Diagnóstico em tempo real somente com o painel aberto, indicação explícita de métricas indisponíveis, exportação de relatório e redefinição de aparência com confirmação. Central rápida com relógio, rede, Bluetooth, volume, HDMI, USB, ajustes e tema. Aberta pelo cabeçalho ou pela tecla Menu quando o firmware a entrega ao launcher. Sem sobreposição em outros apps. A v0.6.0 foi homologada fisicamente pelo proprietário. |
| **PJ-05A / B / C — Diagnóstico** | Mesma sequência D-pad em três rodadas por versão, coleta HWUI, PSS, CPU, RAM, swap, armazenamento e temperatura. A desativação seletiva do serviço publicitário teve efeito imediato, mas não persistiu de forma confiável e foi revertida. Não houve mudança permanente em ZRAM, LMK, clocks, térmica ou armazenamento. |
| **PJ-05D / E / F / G — Performance Edition** | Perfis persistentes Equilibrado, Desempenho e Cinema no Controle rápido e em Configurações → Aparência. Desempenho simplifica efeitos de foco e fundo; Equilibrado preserva o visual padrão; Cinema privilegia movimento discreto. Rótulos são preparados quando precisam aparecer; atualização de clima espera o carregamento inicial do catálogo. A variante que encurtava a rolagem piorou a resposta medida à entrada e foi descartada. O downgrade para v0.6.0 foi exercitado no T950S userdebug. |

### Resultados da PJ-05 no T950S

| Métrica | v0.6.0 | v0.7.0 Desempenho |
|---|---:|---:|
| P90 de renderização | 125 ms | 101 ms |
| Entrada processada → apresentação registrada, mediana | 138 ms | 81 ms |
| Quadros atrasados | 156/296 (52,7%) | 97/196 (49,5%) |
| PSS do launcher em repouso | 25,0 MiB | 31,8 MiB |
| CPU ociosa do launcher | 0,0% | 0,0% |

O aparelho abriu o ProjectOS após reiniciar. YouTube, Netflix, Prime Video e Google Play chegaram às próprias atividades; HDMI e USB abriram as interfaces nativas. Isso não substitui testes de login, reprodução, controle físico ou sinal de periféricos. Não ficou demonstrada queda no tempo de boot nem ganho sustentado de RAM disponível. **PJ-06: NO-GO** até homologar a versão e autorizar a próxima fase.

## Etapas para repetir em outro aparelho

1. **Identifique o alvo e registre o estado inicial.** Instale Android Platform Tools, habilite a depuração com autorização e liste os aparelhos. Para ADB pela rede, use o endereço e a porta mostrados pelo próprio aparelho, nunca o endereço do projetor anterior.

   ```sh
   adb devices -l
   DEVICE='SERIAL_DO_PROJETOR'
   adb -s "$DEVICE" shell getprop ro.build.version.release
   adb -s "$DEVICE" shell getprop ro.product.cpu.abilist
   adb -s "$DEVICE" shell wm size
   adb -s "$DEVICE" shell cmd package resolve-activity --brief \
     -a android.intent.action.MAIN -c android.intent.category.HOME
   ```

2. **Instale sem substituir o HOME.** Baixe o APK e o arquivo `.sha256` da release no mesmo diretório. Se já existir uma instalação assinada com outra chave, interrompa a atualização para preservar os dados.

   ```sh
   sha256sum -c projectos-v0.7.0.sha256
   adb -s "$DEVICE" install -r projectos-launcher-v0.7.0.apk
   ```

3. **Teste o launcher e os recursos do modelo.** Abra pelo menu de apps. Teste D-pad, OK curto/longo, Voltar, Menu, grade/fileiras, temas, configurações e manutenção. Confira HDMI e USB com periféricos, Wi-Fi, Bluetooth, áudio e os ajustes ópticos. Verifique os aplicativos de streaming por reprodução real, quando o proprietário puder testar. Mantenha um registro separado de atividades abertas via ADB e ações verificadas fisicamente.

4. **Só então configure o HOME.** Prefira o seletor oficial de tela inicial do aparelho. Antes de experimentar, confirme como reabrir o menu original. Teste Home a partir de outro app, suspensão/retorno e reinicialização. Se o firmware ignorar a escolha, investigue a rota daquele modelo antes de desativar componentes. A instalação por si só não torna o ProjectOS o HOME.

5. **Compare desempenho com condições equivalentes.** Fixe tema, perfil, resolução, posição inicial e sequência D-pad; use ao menos três rodadas. Salve PSS/CPU em repouso e `gfxinfo` para o mesmo roteiro. Compare `Janky frames` com o total, além de P50/P90/P95. Se medir a apresentação pelo Android, não confunda isso com a latência física do controle. Se um experimento piorar a resposta ou não tiver ganho reproduzível, reverta-o.

   ```sh
   PACKAGE='io.github.margantcovka.tvlauncher.projectos'
   adb -s "$DEVICE" shell dumpsys meminfo "$PACKAGE"
   adb -s "$DEVICE" shell dumpsys gfxinfo "$PACKAGE" reset
   # Execute a sequência D-pad definida, a partir da mesma tela inicial.
   adb -s "$DEVICE" shell dumpsys gfxinfo "$PACKAGE" framestats
   ```

6. **Compile apenas se precisar modificar o código.** Siga o [README](../README.md) para instalar JDK/SDK e executar `./gradlew assembleRelease`. Para atualizar sem perder dados, o novo APK precisa do mesmo certificado e de um código de versão compatível. A chave de debug gerada por outro PC não é a chave utilizada na release.

7. **Prepare a reversão antes de alterar o aparelho.** Guarde o APK anterior, o hash e o HOME escolhido. Para voltar ao launcher anterior, use primeiro a seleção nativa de HOME. A possibilidade de downgrade sem perda de dados depende do firmware e da assinatura; a aceitação no T950S não garante que outro modelo aceitará. Não desinstale o app para contornar erro de assinatura se precisar manter as preferências.

## Nitidez de vídeo

O perfil Desempenho acelera o launcher, sem modificar o processamento do YouTube. Ajuste foco e alinhamento físico primeiro, evite zoom digital e trapézio excessivos e compare a qualidade do vídeo em uma mesma cena. No T950S, 720p é o modo reportado pelo Android; uma faixa 1080p pode reduzir artefatos de compressão, mas não aumenta a resolução física de saída. Use o ajuste nativo de nitidez somente se disponível e evite halos nas bordas.
