# ProjectOS 0.8.0 · Cinema Edition

**Decisão de lançamento — NO-GO.** A Cinema pode ser usada como aplicativo de ensaio no Gourmet. O ProjectOS v0.7.0 continua instalado como HOME. A chave do Mac tem certificado diferente do original. O proprietário escolheu manter as duas instalações separadas. Nenhuma release foi publicada ou enviada ao repositório remoto.

## O que muda na sala

A Home ocupa a tela com arte local, marca ProjectOS, “cineminha pai fideliza” e identificação do cartão em foco. A primeira faixa recebe favoritos ou a primeira seção disponível. O controle rápido abre à direita sem ocultar a origem. Configurações separa categorias e ações do firmware. Manutenção exibe leituras por página enquanto aberta. Cinema, Aurora e Minimal permanecem independentes dos perfis Equilibrado, Desempenho e Cinema.

No menu de aplicativos, abra **ProjectOS Cinema**. A seta para cima alcança os ajustes e a central. Menu abre a central diretamente. OK longo dá acesso a favoritos, ordem e visibilidade. HOME volta ao ProjectOS oficial. A instalação avulsa tem preferências próprias. A fileira de demonstração com cinco favoritos ficou salva no Gourmet somente nessa variante. A v0.7.0 estava em primeiro plano no encerramento.

## O que as medições permitem concluir

| Indicador | ProjectOS 0.7.0 | Cinema em condição equivalente | Cinema com ART speed | Meta |
|---|---:|---:|---:|---:|
| P50 / P90 / P95 em ms | 61 / 125 / 150 | 44 / 69 / 73 | 36 / 57 / 61 | P90 ≤ 50 |
| Quadros atrasados | 116/148 | 72/81 | 51/80 | < 15% |
| Taxa de atrasados | 78,38% | 88,89% | 63,75% | < 15% |
| PSS mediano em MiB | 28,43 | 29,45 | 35,69 | ≤ 40 |
| CPU ociosa mediana | 0% | 0% | 0% | Próxima de zero |
| Entrada interna em ms | 81,4 | 89,2 | 96,7 | Minimizar |
| Abertura mediana em ms | 1.212 | 1.303 | Sem série alternada | Sem regressão |

A comparação direta mostra redução de **44,8% no P90**. A proporção de atrasos aumentou 10,51 pontos percentuais e a abertura levou 91 ms a mais. A pré-compilação local diminuiu o P90 mais 12 ms, com maior PSS e intervalo de entrada. É uma condição separada, não reproduzida pela simples instalação do APK. O fabricante registrou P90 de 93 ms e 45,17% de atrasos na primeira faixa. Não há medição óptica de latência, nem aprovação física do proprietário.

## Documentos

- [Referências visuais](01_VISUAL_REFERENCE_ANALYSIS.md), [sistema visual](02_DESIGN_SYSTEM.md) e [implementação com registro da arte original](03_UI_IMPLEMENTATION.md).
- [Protocolo e cobertura](04_PERFORMANCE_BASELINE.md), [otimizações e regressões](05_OPTIMIZATION_REPORT.md) e [52 rodadas de navegação mais nove aberturas alternadas](06_BENCHMARK_COMPARISON.md).
- [Testes e inspeção das telas](07_VISUAL_QA.md) e [assinatura, recuperação e checklist físico](08_RELEASE_READINESS.md).

A branch local é `feature/pj07-cinema-edition`, construída sobre o commit da MD-02. A assinatura original, os ajustes de desempenho e os ensaios físicos continuam como pré-requisitos da promoção.
