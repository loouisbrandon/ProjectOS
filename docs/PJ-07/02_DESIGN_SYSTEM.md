# Cinema Edition • sistema visual

O quadro de trabalho é de 960 × 540 dp. Na saída do gourmet, 1280 × 720 a 213 dpi, 1 dp equivale a aproximadamente 1,33 px. A zona segura começa a 48 dp das laterais e 25 dp do topo. O espaço entre controles é 10 dp. As superfícies maiores arredondam em 24 dp, as linhas em 14 e os cartões de app em 13. A base comum está em `ui/Tokens.kt` e as variações em `ui/ProjectPalette.kt`.

## Hierarquia e cor

Inter Display em 48 sp para o nome contextual, 26 para títulos de painel, 22 para a marca, 21 para o relógio, 16–17 para ações e 13–15 para informação secundária. Mantenha valores curtos ao lado de ações. Títulos longos respeitam o recorte antes da área focal da arte. A leitura principal usa #F8FAFF, a secundária #C2CBD8 sobre grafite #080D16. A linha de foco clara recebe texto #0A1220. Em painéis, contornos brancos a 19% e superfícies brancas a 9% dispensam blur.

Cinema tem fundo azul profundo e acento champanhe #FFD39A. Aurora usa petróleo e menta, com cor derivada do app nos perfis decorativos. Minimal usa grafite sólido e prata. Ícones coloridos têm rótulos ou descrição de acessibilidade. Um valor de hardware ausente recebe estado indisponível ou omissão da ação. A seleção continua indicada quando o foco sai da categoria.

## Interação

A fileira principal usa cartões 16:9, intervalos de 20 dp e opção de 4 a 6 colunas. O anel claro destaca o item sem cobrir a imagem. A elevação de foco usa escala instantânea ou transição com saída suave de 75/115 ms, conforme perfil e preferência. O modo Desempenho corta interpolação, sombra e mudança dinâmica de fundo. Cinema admite transição discreta e Equilibrado respeita a preferência de movimento. Nenhum perfil depende de vídeo, blur ao vivo ou atualização periódica da paisagem.

Setas percorrem cartões e botões. OK abre, OK longo gerencia, Menu acessa o controle lateral e Voltar sai de uma camada por vez. Os botões de ajustes e controle oferecem uma rota alternativa para controles sem Menu. Em modo de organização, as setas deslocam a peça e Voltar cancela. A imagem de fundo é decorativa. Nenhum título é derivado da ilustração.
