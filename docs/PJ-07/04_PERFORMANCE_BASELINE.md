# Baseline e método

## Antes da implementação

A referência estável é a v0.7.0 instalada e verificada contra o APK oficial. O histórico MD-02 foi preservado no commit `c174b3d`. A auditoria incluiu documentação, scripts de implantação, caminhos de retorno, componentes visuais, coleta de diagnóstico, preferências, carregamento do catálogo e configuração dos manifests. Antes de alterar a UI foram gravadas as telas e rodadas do ProjectOS e do launcher do fabricante no Gourmet. Os dados da MD-02 são contexto e não entram nas diferenças percentuais desta missão.

| Histórico MD-02 | Fabricante | v0.7.0 |
|---|---:|---:|
| PSS em MiB | 78,3 | 37,0 |
| CPU ociosa mediana | 0% | 0% |
| P50 / P90 / P95 em ms | 34 / 53 / 69 | 44 / 77 / 101 |
| Atrasados | 14,37% | 59,57% |

Na série controlada anterior às mudanças, a v0.7.0 registrou 116 atrasados em 148 quadros e medianas de 61 / 125 / 150 ms. O PSS mediano foi de 29.117 KiB. A diferença para a MD-02 reforça a necessidade de repetir a mesma sequência. Os pilotos e a primeira série do fabricante evidenciaram que uma seta à esquerda no limite superior leva o foco à fileira inferior. O relatório de comparação separa as séries conforme a posição inicial registrada. O firmware e o APK oficial permaneceram instalados durante os ensaios.

## Protocolo

Um único Gourmet já acordado, API 33, ARMv7, saída de 1280 × 720, densidade 213 dpi. Os dois ProjectOS usam tema Cinema, perfil Desempenho, grade de cinco colunas sem favoritos, primeiro aplicativo no canto superior esquerdo. O fabricante tem quatro aplicativos na faixa superior e uma segunda faixa diferente. Não possui os mesmos temas, perfis nem a mesma política de animação. A equivalência é posicional.

```sh
python3 tools/measure-navigation.py "$SERIAL" "$BOOT_ID" "$MODEL" official .local/series/estavel --rounds 5
python3 tools/measure-navigation.py "$SERIAL" "$BOOT_ID" "$MODEL" stock .local/series/fabrica --rounds 5
python3 tools/measure-navigation.py "$SERIAL" "$BOOT_ID" "$MODEL" cinema .local/series/cinema --rounds 5
```

1. O script valida a identidade, abre a atividade explicitamente com `am start -W -S`, aguarda seis segundos e confirma o primeiro plano. O processo é novo e o cache do sistema permanece intacto. O TotalTime mede a primeira apresentação da atividade. Não mede a disponibilidade do catálogo, o boot completo ou a retomada do modo de espera.
2. Uma sequência de aquecimento precede a coleta. Antes de cada rodada o script reposiciona o foco, captura uma tela e zera os contadores de gfxinfo. Não há gravação contínua de tela.
3. Repete duas vezes **direita × 3, esquerda × 3, baixo, cima**, com 250 ms de pausa depois de cada comando de entrada no dispositivo. A geração dos eventos também leva tempo. Não se subtrai esse custo dos quadros do Android.
4. Confere a atividade, lê `dumpsys gfxinfo … framestats`, aguarda repouso, amostra CPU do processo em dois segundos por ticks de /proc, PSS via meminfo, MemAvailable e swap usada globais e temperatura da zona térmica 0. Registra também top. A zona não é tratada como temperatura de um núcleo específico.
5. P50, P90 e P95 vêm dos histogramas do Android, inclusive a discretização das faixas. A comparação usa a mediana dos percentis por rodada e a razão entre as somas de atrasados e quadros apresentados. As séries possuem quantidades diferentes de quadros por pressão. A tabela mantém os denominadores. Um evento pode provocar vários quadros ou ser agregado.
6. Para a estimativa de entrada, a diferença entre DisplayPresentTime e HandleInputStart usa o primeiro registro válido de cada InputEventId da rodada com Flags zero, duração positiva inferior a um segundo e sem os identificadores sentinela. O intervalo exclui a emissão do controle, a transmissão física, parte da fila e a resposta óptica do projetor. O número de eventos aceitos é informado. Pode haver tanto pressionamento como soltura.

As séries são consecutivas no mesmo aparelho. Cache do kernel, compilação do Android e processos de fundo não foram congelados. Não houve limpeza de dados, mudança térmica, overclock ou interrupção de serviços. As evidências brutas residem em diretório local ignorado. Os números são descritivos e não permitem inferência estatística para outros aparelhos.

## Ensaios complementares

O script de abertura alterna os três aplicativos, com o objetivo de não favorecer sempre o último. A segunda sequência abaixo reproduz somente a condição adicional do experimento. O comando de compilação age exclusivamente no pacote avulso e requer o dispositivo previamente validado. Nunca foi usado nos outros pacotes durante esta missão.

```sh
python3 tools/measure-startup.py "$SERIAL" "$BOOT_ID" "$MODEL" .local/series/abertura --rounds 3
tools/verify-device.sh "$SERIAL" "$BOOT_ID" "$MODEL" &&
  adb -s "$SERIAL" shell cmd package compile -m speed -f io.github.margantcovka.tvlauncher.projectos.cinema
python3 tools/measure-navigation.py "$SERIAL" "$BOOT_ID" "$MODEL" cinema .local/series/speed --rounds 5
```

## Cobertura dos arquivos de medição

O CSV de rodadas traz os contadores integrais de gfxinfo. O arquivo de quadros contém 3.144 registros com Flags zero ainda presentes no buffer de framestats das 52 rodadas, incluindo os pilotos. Neste firmware o buffer retornado atingiu 120 registros nas séries factory, factory2 e factory3. Assim, o começo das rodadas mais longas do fabricante não aparece nos dados individuais de entrada. Os histogramas e o total de atrasados foram lidos no resumo de cada rodada completa e não reconstruídos a partir desse buffer. Todas as contagens de eventos correlacionáveis foram conferidas contra os registros exportados. As durações por fase são diferenças de timestamps internos, em ms. O índice substitui os identificadores brutos.

Os nomes factory3, official e final correspondem ao fabricante na primeira fileira, à v0.7.0 e à Cinema sem forçar compilação. C1 a C4 são os candidatos intermediários. Speed identifica a condição ART adicional. Stock e v07 são pilotos. A coluna comparavel separa o protocolo definitivo dos ensaios auxiliares. cold_ms é o mesmo valor de abertura da série repetido nas linhas para facilitar a leitura. O CSV de abertura traz as nove aberturas alternadas independentes.
