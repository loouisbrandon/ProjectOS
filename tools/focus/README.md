# ProjectOS Foco · ajuste assistido no Gourmet

O aplicativo instalado é independente do ProjectOS estável e da Cinema Edition. Abra **ProjectOS Foco** na lista de aplicativos. Ele roda sem Mac, câmera ou acesso à rede. Não assume HOME. A leitura da posição é específica do driver deste firmware. Se estiver indisponível, os desenhos continuam utilizáveis.

## Como usar

1. Na tela de foco, a seta esquerda ou direita abre o mapa dos cantos. As nove áreas mostram as mesmas letras, círculos e barras. Observe a projeção na parede. Uma captura de tela feita pelo Android só verifica o desenho digital.
2. Para voltar às faixas, use a seta lateral. Se a imagem estiver satisfatória, use Voltar para sair. A calibração é opcional.
3. Para comparar as posições, ajuste com as teclas físicas de foco do controle até enxergar melhor as linhas do **topo**. Espere a posição parar de mudar. Pressione OK. Repita no **centro** e na **base**. As setas verticais permitem revisar cada faixa.
4. O aplicativo calcula o meio entre a menor e a maior posição marcada. Se houver empate entre dois inteiros, escolhe o mais próximo da posição do centro. É uma estimativa de compromisso em passos do motor. A relação entre passos e nitidez pode variar. O aplicativo não mede luz ou distância.
5. Se quiser, aproxime a lente do valor sugerido usando o controle, avalie as três áreas e pressione OK para salvar a posição que realmente preferir. O valor salvo serve como lembrete no aparelho. Menu limpa as três marcações de trabalho. Voltar sai. Não há movimento automático na inicialização.

## Observação no Gourmet

O proprietário confirmou que a posição 437 ficou boa no centro e embaixo, com leve desfoque no alto, mais intenso à direita. **A recomendação é preservar essa posição e a geometria atual enquanto o alinhamento não for conferido.** O zoom estava em 94%. As correções dos cantos já eram assimétricas e foram preservadas. Elas não medem o ângulo real da lente.

A correção digital muda o contorno da imagem e pode reduzir o detalhe. Ela não muda a distância óptica até cada trecho da parede. A diferença entre as regiões pode envolver alinhamento horizontal ou vertical, planicidade da superfície ou a própria lente. O mapa não distingue sozinho essas causas. A [Panasonic, seção sobre controle da lente](https://help.na.panasonic.com/wp-content/uploads/2023/02/PT-AE8000_TQBJ0466_ENG.pdf#page=73) descreve como a inclinação afeta o foco nas bordas. A [Epson](https://epson.com/faq/SPT_V11H728022~faq-0000400-bl696ui) alerta para perda de qualidade na correção digital. São princípios gerais, não especificações do Gourmet.

O motor de foco foi confirmado pelo controle e pelo contador. O Android informou zero câmeras conectadas. O [SC7A20](https://www.alldatasheet.com/datasheet-pdf/pdf/2138341/SILAN/SC7A20.html) é um acelerômetro. Não foi identificado um sensor de distância acessível. Uma câmera apontada para a projeção poderia avaliar o contraste das linhas. A [XGIMI descreve esse princípio de foco automático](https://us.xgimi.com/blogs/projectors-101/know-about-xgimi-isa-technology/). A posição do motor não equivale a uma leitura da nitidez óptica.

## Retorno aproximado opcional pelo Mac

O perfil privado do Mac mantém **437** como referência desta instalação. Ele é separado do lembrete que o aplicativo salva no projetor. O comando local não acompanha automaticamente alterações no lembrete. Não use o retorno se mudar a posição física do projetor ou preferir outra referência.

O programa `recall.py` consulta apenas o aparelho cadastrado, exige dois contadores estáveis e iguais, confere o firmware, o estado dos dois indicadores de limite e o aplicativo em primeiro plano. Não grava no driver, nas propriedades ou na geometria. A consulta padrão é somente leitura. Para permitir a aproximação pelo Mac, abra o aplicativo no Gourmet e então execute o atalho de retorno. A opção de movimento exige digitar AJUSTAR. Não há rotina em segundo plano.

- Diferença menor que 42 passos ou maior que 120 impede o movimento. O intervalo é conservador. Comando curto não garante deslocamento curto.
- Quando autorizado, envia até dois toques de 85 ms na direção da referência, usando o comando de teclado do Android. A tecla modificadora exigida pela combinação temporizada é consumida pelo alvo, sem ação visual. Verifica a posição após cada toque. Interrompe se os sensores mudam de estado, se falta resposta ou se o sentido ou deslocamento é inesperado. Nunca alterna direções para perseguir um único passo.
- **Não garante retorno exato.** O par de teste saiu de 431, chegou a 473 e voltou a 437. Nas tentativas seguintes de retorno, o contador passou por 408, 433, 419, 441, 407 e ficou em 437. A intervenção terminou seis passos acima da posição inicial. A volta automática por este programa foi testada por simulação. No aparelho foram verificados os eventos das teclas, o contador e o bloqueio por proximidade.
- O recurso exige Mac com ADB autorizado e o perfil local deste Gourmet. O arquivo privado não integra o código distribuído. Não foi usada permissão de administrador nem relaxada a segurança do Android.

## Código e validação

No diretório `tools/focus`, rode `./test.sh` para os testes Java e Python e `./build.sh` para gerar o APK separado com as ferramentas do Android SDK e a chave de desenvolvimento local. O teste aritmético cobre 17.576 combinações. O controle de posição tem seis testes simulados com casos de falha. O APK foi compilado, instalado e inspecionado em 1280 × 720. A tela de ajuste consulta a leitura durante a exibição e para ao sair. Nenhum resultado de foco óptico foi inferido de screenshot.
