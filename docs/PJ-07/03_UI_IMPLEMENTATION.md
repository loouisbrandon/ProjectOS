# Implementação da Cinema Edition

A mudança mantém Kotlin, Compose Foundation, BasicText, a atividade única, o catálogo e as preferências locais do ProjectOS. A variante de ensaio tem o nome **ProjectOS Cinema** e o identificador termina em `.cinema`. Ela enxerga os aplicativos instalados e guarda suas próprias escolhas. Não importa as preferências da v0.7.0.

## Home

Em `ui/HomeScreen.kt`, a primeira seção visível define a fileira principal. Favoritos têm prioridade. A ordem de apps e entradas continua configurável. Cada cartão conserva sua chave mesmo quando muda de posição. O nome de contexto vem do pacote, atalho ou entrada em foco. A data, a saudação opcional e os acessos diretos ficam entre a marca e os cartões. A cápsula de status separa relógio e conexões, com clima apenas quando configurado e disponível.

`ui/TopShelf.kt` separa a paisagem, a bandeja e a faixa de título. O fundo Cinema é uma paisagem local fixa. Aurora usa cor derivada do cartão quando o perfil permite. Minimal prioriza o fundo liso. A escolha de foto ou cor sólida permanece independente. A faixa de título mede uma linha sob demanda e respeita o limite de largura. O desenho de foco em `ui/Tile.kt` preserva o banner oficial e o envolve com um anel exterior. Banners com proporções diferentes conservam o conteúdo. Ícones sem banner usam fundo derivado do próprio ícone. Atalhos do projetor recebem desenho e texto locais. Os cartões expõem nome, função e ações de clique curto e longo à acessibilidade.

A seta para cima na fileira principal alcança as ações de cabeçalho. Para baixo retorna à coluna de origem. Menu abre o controle rápido. OK longo oferece as operações permitidas por cartão. Ao mover uma peça, OK salva e Voltar desfaz. Voltar também retorna ao começo da grade ou da fileira deslocada. Na aplicação avulsa pode sair quando já está no início. No launcher padrão preserva o comportamento do HOME.

## Central, ajustes e diagnóstico

- `ControlCenter.kt` reúne status, volume, entradas, menus de hardware, aparência e perfil. O fundo escurecido mantém a posição espacial. Não há blur de janela. A existência de uma entrada HDMI é independente da presença de sinal.
- `SystemSettings.kt` apresenta categorias à esquerda e ações à direita. A categoria ativa continua indicada durante o uso das ações. Direita ou OK entram na lista, e Voltar sai de um nível. Os destinos vêm das interfaces disponíveis no firmware.
- `AppearanceScreen.kt`, `SettingsScreen.kt` e `CityScreen.kt` mantêm escolhas de tema, perfil, disposição, papel de parede, atualização de clima e gestão do catálogo. Uma alteração visual não troca o perfil automaticamente.
- `MaintenanceScreen.kt` organiza a leitura por páginas. A coleta depende de o painel estar aberto e o ciclo de vida ativo. A ausência de um sensor não vira um valor zero. A redefinição visual exige confirmação.
- `BootExperience.kt` usa recursos incluídos no APK para apresentar ProjectOS e “cineminha pai fideliza”. A tela pertence à atividade. Bootloader, animação do sistema e partições permanecem intactos.

## Arte original

Gerada com o ImageGen integrado, modo de criação de imagem nova, sem alteração dos screenshots de referência. Recurso final em `app/src/main/res/drawable-nodpi/cinema_horizon.jpg`, JPEG 960 × 540. A arte é decorativa e não representa um título disponível para reprodução. Prompt utilizado em inglês para a composição visual

> Use case: stylized-concept. Asset: wide 16:9 2048x1152 full-bleed cinematic landscape wallpaper for a premium home projector launcher, just the artwork. An original epic, photoreal, large format science-fiction film still at blue hour. A tiny solitary explorer wearing a windswept rust-orange cape stands on top of a jutting black basalt cliff at 68% across, 49% down, overlooking monumental, dark, jagged alpine mountain peaks and a lake of luminous mist. In the background behind the explorer, on the RIGHT side of the composition, a colossal partially shadowed planet with a thin warm amber crescent of sunlight around its rim, its bottom disappearing behind the peaks, in a richly textured inky midnight-blue sky. Low light, warm champagne golden rays through mountain fog, rich black and indigo, subtle film grain, strong dramatic silhouette, natural detail, atmospheric depth, painterly color grade. All the visual interest is in the upper right and center right. LEFT 45% is shadowed negative space of dark navy mist and faint mountain silhouettes, LOW contrast for white text to be overlaid separately later. Bottom 38 percent goes to almost black deep foreground rock shadows. Corners dark. No text or lettering, UI, frames, bars, icon, lens flares, logos, copyrighted characters or watermarks.
