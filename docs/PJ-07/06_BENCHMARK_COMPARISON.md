# Comparação de desempenho

Cinco rodadas por referência e três por candidato intermediário. Os tempos estão em milissegundos. Cada célula agrega medianas por rodada, salvo as contagens acumuladas e a coluna de abertura, que é o TotalTime da abertura fria de processo antes da série. A seção final inclui os ensaios de ajuste do protocolo.

## Séries com partida no primeiro cartão superior

| Versão | n | P50 | P90 | P95 | Atrasados / total | % | PSS MiB | CPU ociosa % | Entrada | Abertura |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Fabricante · superior | 5 | 69 | 93 | 93 | 355/786 | 45,17 | 36,12 | 0,00 | 71,6 | 1828 |
| ProjectOS 0.7.0 | 5 | 61 | 125 | 150 | 116/148 | 78,38 | 28,43 | 0,00 | 81,4 | 1175 |
| C1 · composição inicial | 3 | 65 | 125 | 150 | 60/94 | 63,83 | 30,58 | 0,00 | 81,6 | 1519 |
| C2 · salto de página | 3 | 77 | 150 | 150 | 48/80 | 60,00 | 30,78 | 0,00 | 95,5 | 1311 |
| C3 · rolagem única | 3 | 65 | 150 | 150 | 46/60 | 76,67 | 29,77 | 0,00 | 96,1 | 1604 |
| C4 · pré-carga | 3 | 61 | 150 | 150 | 46/60 | 76,67 | 30,14 | 0,00 | 97,0 | 1474 |
| Cinema · janela única | 5 | 44 | 69 | 73 | 72/81 | 88,89 | 29,45 | 0,00 | 89,2 | 1315 |

## Ensaios auxiliares fora da comparação principal

| Versão | n | P50 | P90 | P95 | Atrasados / total | % | PSS MiB | CPU ociosa % | Entrada | Abertura |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Cinema · ART speed | 5 | 36 | 57 | 61 | 51/80 | 63,75 | 35,69 | 0,00 | 96,7 | 1248 |
| Piloto · fabricante | 5 | 73 | 93 | 93 | 285/596 | 47,82 | 33,77 | 0,00 | 81,5 | 1903 |
| Piloto · 0.7.0 | 5 | 57 | 125 | 133 | 117/145 | 80,69 | 26,51 | 0,00 | 82,3 | 1302 |
| Fabricante · inferior A | 5 | 69 | 93 | 93 | 326/693 | 47,04 | 38,10 | 0,00 | 80,5 | 1917 |
| Fabricante · inferior B | 5 | 69 | 93 | 93 | 322/686 | 46,94 | 37,68 | 0,00 | 81,6 | 1848 |

## Processo frio com ordem alternada

Além da abertura de cada série, foram feitas três rodadas adicionais por versão em estado ART verify. A ordem muda a cada rodada. Após am start -W -S o script espera cinco segundos e verifica a atividade. O teste mede TotalTime do Android, sem apagar dados ou reiniciar o projetor.

| Pacote | R1 | R2 | R3 | Mediana em ms |
|---|---:|---:|---:|---:|
| Fabricante | 1856 | 1833 | 1832 | 1833 |
| ProjectOS v0.7.0 | 1234 | 1188 | 1212 | 1212 |
| Cinema experimental | 1303 | 1259 | 1370 | 1303 |

A abertura mediana da Cinema levou 91 ms a mais que a estável, cerca de 7,5%. A meta de abertura sem regressões não foi atendida na condição comparável. Há apenas três amostras por aplicativo.

¹ RAM disponível corresponde a MemAvailable global. Swap também é global. CPU ociosa é a fração de um núcleo consumida pelo processo durante a amostra em repouso. A entrada mede o intervalo interno do Android explicado em 04. O painel do fabricante produz mais quadros por tecla. As duas séries auxiliares da faixa inferior começaram em Pedra angular. Na definitiva o primeiro cartão do fabricante foi Netflix. Nas variantes ProjectOS foi AirPin(PRO). Os pilotos anteriores ao registro individual de posições não entram no cálculo.

## Detalhe de cada rodada

### Fabricante · superior

| Rodada | P50 | P90 | P95 | Atrasados / total | Entrada | Eventos | PSS KiB | CPU % | RAM disp.¹ KiB | Swap KiB | °C |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 65 | 93 | 93 | 71/157 | 63,9 | 13 | 36196 | 0,0 | 1271032 | 676 | 54,2 |
| 2 | 69 | 93 | 93 | 72/156 | 78,7 | 15 | 36958 | 0,0 | 1269052 | 676 | 54,2 |
| 3 | 65 | 93 | 97 | 71/159 | 70,0 | 14 | 36990 | 0,0 | 1269828 | 676 | 54,0 |
| 4 | 69 | 93 | 97 | 69/158 | 71,6 | 14 | 37058 | 0,0 | 1270860 | 676 | 54,6 |
| 5 | 69 | 93 | 93 | 72/156 | 81,2 | 16 | 37018 | 0,0 | 1271752 | 676 | 54,4 |

### ProjectOS 0.7.0

| Rodada | P50 | P90 | P95 | Atrasados / total | Entrada | Eventos | PSS KiB | CPU % | RAM disp.¹ KiB | Swap KiB | °C |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 61 | 150 | 150 | 23/27 | 81,4 | 15 | 26669 | 0,0 | 1266400 | 676 | 53,6 |
| 2 | 69 | 150 | 150 | 23/29 | 92,5 | 17 | 29013 | 0,0 | 1265588 | 676 | 54,0 |
| 3 | 57 | 125 | 129 | 22/29 | 81,4 | 15 | 29117 | 0,0 | 1267484 | 676 | 53,9 |
| 4 | 57 | 121 | 150 | 25/31 | 80,2 | 17 | 29297 | 0,0 | 1267492 | 676 | 54,2 |
| 5 | 61 | 97 | 117 | 23/32 | 82,0 | 16 | 29377 | 0,0 | 1266356 | 676 | 53,5 |

### C1 · composição inicial

| Rodada | P50 | P90 | P95 | Atrasados / total | Entrada | Eventos | PSS KiB | CPU % | RAM disp.¹ KiB | Swap KiB | °C |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 65 | 150 | 150 | 20/31 | 85,5 | 15 | 29715 | 0,0 | 1276728 | 676 | 53,2 |
| 2 | 48 | 125 | 150 | 21/31 | 78,5 | 15 | 32470 | 0,0 | 1274580 | 676 | 53,7 |
| 3 | 69 | 113 | 150 | 19/32 | 81,6 | 16 | 31314 | 0,0 | 1278448 | 676 | 53,0 |

### C2 · salto de página

| Rodada | P50 | P90 | P95 | Atrasados / total | Entrada | Eventos | PSS KiB | CPU % | RAM disp.¹ KiB | Swap KiB | °C |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 73 | 150 | 150 | 16/26 | 95,5 | 15 | 30606 | 0,0 | 1271636 | 676 | 54,6 |
| 2 | 105 | 150 | 150 | 19/27 | 96,6 | 16 | 33043 | 0,0 | 1267100 | 676 | 53,4 |
| 3 | 77 | 150 | 150 | 13/27 | 81,5 | 15 | 31515 | 0,0 | 1268292 | 676 | 53,7 |

### C3 · rolagem única

| Rodada | P50 | P90 | P95 | Atrasados / total | Entrada | Eventos | PSS KiB | CPU % | RAM disp.¹ KiB | Swap KiB | °C |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 69 | 150 | 150 | 16/20 | 96,9 | 15 | 28715 | 0,0 | 1268272 | 676 | 53,7 |
| 2 | 61 | 150 | 150 | 16/20 | 96,1 | 14 | 30483 | 0,0 | 1267304 | 676 | 53,6 |
| 3 | 65 | 125 | 125 | 14/20 | 95,5 | 14 | 30675 | 0,0 | 1268800 | 676 | 53,7 |

### C4 · pré-carga

| Rodada | P50 | P90 | P95 | Atrasados / total | Entrada | Eventos | PSS KiB | CPU % | RAM disp.¹ KiB | Swap KiB | °C |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 61 | 150 | 150 | 16/20 | 97,0 | 14 | 30074 | 0,0 | 1268676 | 676 | 53,5 |
| 2 | 65 | 150 | 150 | 16/20 | 105,0 | 16 | 30862 | 0,0 | 1270300 | 676 | 53,4 |
| 3 | 44 | 150 | 150 | 14/20 | 93,8 | 14 | 30978 | 0,0 | 1268852 | 676 | 53,2 |

### Cinema · janela única

| Rodada | P50 | P90 | P95 | Atrasados / total | Entrada | Eventos | PSS KiB | CPU % | RAM disp.¹ KiB | Swap KiB | °C |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 44 | 73 | 77 | 15/17 | 89,2 | 12 | 28964 | 0,0 | 1265864 | 676 | 53,4 |
| 2 | 61 | 73 | 77 | 14/16 | 89,3 | 12 | 30157 | 0,0 | 1269696 | 676 | 53,5 |
| 3 | 42 | 69 | 73 | 13/16 | 88,7 | 12 | 30125 | 0,0 | 1267536 | 676 | 53,7 |
| 4 | 44 | 69 | 73 | 14/16 | 86,7 | 12 | 30301 | 1,42 | 1270832 | 676 | 53,4 |
| 5 | 65 | 65 | 73 | 16/16 | 96,7 | 12 | 30308 | 0,0 | 1265560 | 676 | 53,4 |

### Cinema · ART speed

| Rodada | P50 | P90 | P95 | Atrasados / total | Entrada | Eventos | PSS KiB | CPU % | RAM disp.¹ KiB | Swap KiB | °C |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 36 | 57 | 65 | 11/16 | 96,7 | 12 | 34775 | 0,0 | 1265532 | 676 | 54,2 |
| 2 | 34 | 57 | 61 | 10/16 | 89,2 | 12 | 36543 | 0,0 | 1265084 | 676 | 53,4 |
| 3 | 53 | 57 | 57 | 11/16 | 96,7 | 12 | 36587 | 0,0 | 1264520 | 676 | 53,2 |
| 4 | 32 | 57 | 61 | 8/16 | 81,7 | 12 | 36547 | 0,0 | 1265988 | 676 | 53,6 |
| 5 | 36 | 57 | 57 | 11/16 | 96,7 | 12 | 36547 | 0,0 | 1265600 | 676 | 52,9 |

### Piloto · fabricante

| Rodada | P50 | P90 | P95 | Atrasados / total | Entrada | Eventos | PSS KiB | CPU % | RAM disp.¹ KiB | Swap KiB | °C |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 73 | 93 | 93 | 59/119 | 82,1 | 14 | 33528 | 0,0 | 879720 | 676 | 53,8 |
| 2 | 73 | 93 | 93 | 57/118 | 89,3 | 16 | 34509 | 0,94 | 876236 | 676 | 54,0 |
| 3 | 69 | 93 | 93 | 56/119 | 81,5 | 14 | 34617 | 0,0 | 873364 | 676 | 53,2 |
| 4 | 73 | 93 | 93 | 58/120 | 80,0 | 16 | 34741 | 0,0 | 874476 | 676 | 54,0 |
| 5 | 73 | 93 | 93 | 55/120 | 80,0 | 13 | 34581 | 0,0 | 873220 | 676 | 54,4 |

### Piloto · 0.7.0

| Rodada | P50 | P90 | P95 | Atrasados / total | Entrada | Eventos | PSS KiB | CPU % | RAM disp.¹ KiB | Swap KiB | °C |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 48 | 150 | 150 | 23/27 | 95,0 | 16 | 26046 | 0,0 | 934656 | 676 | 52,2 |
| 2 | 61 | 150 | 150 | 24/28 | 91,8 | 17 | 27008 | 0,0 | 931576 | 676 | 53,0 |
| 3 | 57 | 125 | 133 | 22/28 | 82,3 | 16 | 27148 | 0,0 | 931776 | 676 | 52,8 |
| 4 | 65 | 101 | 129 | 24/31 | 82,0 | 17 | 27312 | 0,0 | 930332 | 676 | 52,5 |
| 5 | 40 | 89 | 117 | 24/31 | 81,5 | 16 | 27436 | 0,47 | 932976 | 676 | 52,7 |

### Fabricante · inferior A

| Rodada | P50 | P90 | P95 | Atrasados / total | Entrada | Eventos | PSS KiB | CPU % | RAM disp.¹ KiB | Swap KiB | °C |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 69 | 93 | 97 | 66/135 | 82,2 | 12 | 38948 | 0,0 | 1269972 | 676 | 54,6 |
| 2 | 69 | 93 | 93 | 65/139 | 80,2 | 12 | 38941 | 0,0 | 1271596 | 676 | 54,1 |
| 3 | 65 | 93 | 93 | 62/139 | 79,6 | 12 | 39025 | 0,0 | 1269280 | 676 | 54,7 |
| 4 | 69 | 93 | 93 | 67/140 | 80,5 | 14 | 39013 | 0,0 | 1266780 | 676 | 54,7 |
| 5 | 69 | 93 | 93 | 66/140 | 81,4 | 11 | 39073 | 0,0 | 1267644 | 676 | 55,3 |

### Fabricante · inferior B

| Rodada | P50 | P90 | P95 | Atrasados / total | Entrada | Eventos | PSS KiB | CPU % | RAM disp.¹ KiB | Swap KiB | °C |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 65 | 93 | 97 | 65/137 | 81,6 | 14 | 37108 | 0,0 | 1261656 | 676 | 53,6 |
| 2 | 69 | 93 | 93 | 67/138 | 81,8 | 13 | 38459 | 0,0 | 1258428 | 676 | 54,1 |
| 3 | 69 | 93 | 93 | 66/135 | 85,1 | 14 | 38583 | 0,0 | 1260608 | 676 | 53,8 |
| 4 | 69 | 93 | 93 | 62/138 | 78,2 | 16 | 38632 | 0,0 | 1260280 | 676 | 54,2 |
| 5 | 65 | 93 | 97 | 62/138 | 63,8 | 12 | 38716 | 0,0 | 1258408 | 676 | 54,6 |
