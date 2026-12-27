# PJ-05 — Checkpoints de engenharia

## A — Diagnóstico

A baseline homologada é `fdbabd5` (v0.6.0). As versões v0.5.2,
v0.6.0 e v0.6.1 foram medidas no mesmo T950S, com compilação AOT,
16 eventos D-pad e três rodadas por versão. A v0.6.0 produziu 156
quadros atrasados em 296, com mediana de P90 de 125 ms.

No diretório pai ProjectOS, `tools/benchmark-pj05.sh` coleta os
dados em `backups/pj05/`; `docs/PJ-05_REPORT.md` contém o comparativo.

## B — Serviço publicitário

`BootCompletedReceiver` do pacote HTC reinicia `AdServices`.
A desativação seletiva retirou o processo durante o ensaio,
mas não se confirmou persistência no armazenamento observado.
O componente voltou a `default`; nenhuma desativação foi mantida.

## C — Memória e armazenamento

A ZRAM usava `lz4`, com cerca de 1,25 MiB ocupados num
dispositivo de 1.221 MiB no início. A baixa pressão observada
não justificou alterar swappiness, LMK ou configurações térmicas.
Não foram limpos caches nem alterados parâmetros de armazenamento.

## G — Escolha da release

Mantida a v0.7.0 com rolagem original: no perfil Desempenho, P90
de 101 ms e mediana de entrada até apresentação de 81,4 ms.
O candidato de 75 ms de animação elevou esta última métrica
para 113,9 ms, embora tenha reduzido o P90 para 97 ms.
O APK está associado ao código `3ddb55c`; o roteiro de retorno
reinstalou com sucesso o APK estável original da v0.6.0.
