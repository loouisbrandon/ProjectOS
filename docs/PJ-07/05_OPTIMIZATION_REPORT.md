# Otimizações e regressões

## Resultado do APK sem pré-compilação forçada

Os dois pacotes do ProjectOS estavam no estado ART `verify`, motivo `install`. O fabricante também estava em `verify`, motivo `first-boot`. Em cinco rodadas por pacote, P50 passou de 61 a 44 ms, P90 de 125 a 69 ms e P95 de 150 a 73 ms frente à v0.7.0. A redução do P90 foi de 44,8%. PSS mediano subiu de 28,43 para 29,45 MiB. As medianas de CPU ociosa foram zero. Houve uma amostra de 1,42% na Cinema.

**Regressões que impedem a promoção.** Os atrasados passaram de 78,38% para 88,89%, aumento de 10,51 pontos percentuais. O novo desenho entrega menos quadros intermediários, 81 em vez de 148 para o mesmo número de comandos. Embora a contagem absoluta de atrasados tenha caído de 116 para 72, a fração aumentou. Mesmo o fabricante ficou em 45,17%, acima da meta de 15%. A estimativa interna de entrada subiu de 81,4 a 89,2 ms e a cobertura foi menor, 60 eventos válidos na Cinema. A amostra não permite atribuir 7,8 ms extras ao controle físico.

## Experimentos no aparelho

| Etapa | Alteração observada | Decisão |
|---|---|---|
| C1 | Arte original, novo foco e título, cartões locais, bandeja e painéis. P90 de 125 ms e título da grade cortado. | Refinar rolagem. |
| C2 | Salto para o início da seção, foco de retorno, painel opaco. O centramento automático iniciou nova rolagem. P90 de 150 ms. | Descartar combinação de duas rolagens. |
| C3 | Suprimir o centramento redundante, remover sobreposição da paisagem na grade rápida e completar bordas uniformes dos banners. | Corrigiu o corte, mas compor a página durante o evento custou caro. |
| C4 | Janela simétrica de cache de 307 dp na grade preguiçosa. P90 de 150 ms, mesmo número de quadros e atrasos de C3. | Retirar a janela de pré-carga. |
| C5 | No perfil Desempenho em grade, a mesma área de layout abrange a capa e a primeira página. A mudança de foco desloca uma camada existente. O restante continua preguiçoso. A observação de Voltar ficou isolada da árvore da Home. | Manter como experimento. A transição mais cara diminuiu. Os critérios de publicação seguem pendentes. |

## Evidências de renderização

Os intervalos a seguir usam o elemento de índice inteiro 0,90 × N da série ordenada em cada fase do framestats com Flags zero. São P90 por fase no conjunto de quadros, não os percentis por rodada de gfxinfo. Os intervalos não devem ser somados.

| Trecho em ms | v0.7.0 | C3 | C5 |
|---|---:|---:|---:|
| IntendedVsync → Vsync | 33,3 | 83,3 | 0,0 |
| AnimationStart → PerformTraversalsStart | 55,0 | 21,9 | 4,4 |
| DrawStart → SyncQueued | 14,3 | 90,2 | 13,4 |
| IssueDrawCommandsStart → SwapBuffers | 13,9 | 5,8 | 7,4 |
| SwapBuffers → FrameCompleted | 50,8 | 47,3 | 48,3 |

A etapa final entre troca de buffers e conclusão consome grande parte do orçamento. Ela inclui sincronização e espera. Não constitui medição isolada do tempo de GPU. Um intervalo de 33,3 ms corresponde a uma saída de 30 Hz. O contador de atrasados usado na comparação é o do Android, sem recalcular o prazo com base nessa frequência. O Perfetto foi executado com gfx e view e registrou referências à camada SurfaceFlinger. A captura curta não permitiu atribuir custos a funções ou a recomposições individuais. As decisões quantitativas usam os registros completos de gfxinfo.

## Memória e trabalho em repouso

- O catálogo ativo mantém uma imagem por aplicativo e busca a versão pelo pacote e pelas dimensões. O tamanho cai em passos de 16 px para um orçamento nominal de 8 MiB de pixels mais amostras. O tamanho mínimo é 32 × 18. É um orçamento para essas imagens e não um limite de PSS ou de alocações transitórias. O cache de símbolos tem 24 entradas. A sombra é compartilhada. O recorte ocorre no próprio bitmap privado.
- Decodificação da paisagem de 960 × 540, leitura de pacotes e preparação da arte ocorrem fora da thread principal. A amostra de cor de 32 × 14 para Aurora recebe tratamento prévio. Sem vídeo ou blur em tempo real. O perfil Desempenho usa foco imediato, fundo estático e uma base sólida no catálogo expandido. O título e os rótulos têm caches de medição de 16 e 32 entradas.
- O relógio e o clima conservam seus ciclos próprios. O clima pode ser desligado. A atividade remove observadores de rede e Bluetooth ao parar. O diagnóstico amostra a cada 2,5 s em IO apenas enquanto aberto e retomado. Não há serviço de medição em segundo plano.
- O log de C3 registrou salto de 55 quadros durante a abertura. Nas últimas coletas de C5 houve GCs explícitos com cerca de 0,7 MiB liberado e pausas individuais abaixo de 0,3 ms. A coleta inteira concorrente levou cerca de 120 ms. A leitura de meminfo pode induzir GC. Não foi possível atribuir os atrasos de navegação a GC. Não houve contagem instrumental de recomposições ou de overdraw pixel a pixel.

As próximas medições devem separar apresentação no compositor, processamento de cada evento e tempo até o primeiro cartão utilizável. É prioritário reduzir atrasos e conferir a resposta com controle físico antes de elevar o custo visual.

## Experimento adicional com ART

Depois de concluir a comparação e as aberturas alternadas, o gerenciador do Android pré-compilou somente o pacote experimental pelo modo speed. O estado verificado era speed com motivo cmdline. O APK é o mesmo e não contém essa escolha do sistema. Uma reinstalação ou atualização pode alterar o estado. O pacote oficial e o de fábrica não receberam o comando.

Nas cinco rodadas adicionais, as medianas P50/P90/P95 foram de **36/57/61 ms**, com **51/80 atrasados (63,75%)**. Frente ao mesmo APK em verify, o P90 caiu mais 12 ms e a proporção de atrasos caiu 25,14 pontos percentuais. O PSS mediano foi a **35,69 MiB**, 6,24 MiB acima do ensaio sem pré-compilação. A CPU ociosa mediana permaneceu em 0%. O intervalo de entrada subiu a **96,7 ms** pelos 60 eventos válidos. A série foi executada depois das demais e os estados de compilação são diferentes. Não atribuir essa diferença integralmente ao redesenho.

A condição speed foi mantida no experimento local para o ensaio visual. A abertura isolada de 1.248 ms não substitui as três rodadas alternadas de 06. A melhora de quadros não demonstra uma melhora na latência física. As metas de 50 ms no P90 e 15% de atrasados não foram atingidas em nenhuma condição da Cinema.
