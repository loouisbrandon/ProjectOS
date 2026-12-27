# ProjectOS — Design System v0.5

**ProjectOS** · **cineminha pai fideliza**

## Linguagem visual

- Cinema: base `#08090C`, acento quente `#EFC994` e contraste alto. Aurora: azul profundo `#10141F`, acento menta `#9BE8DB` e luz azul-esverdeada. Minimal: base sólida `#0B0C0E`, acento cinza-claro `#D6DDE6` e sem arte decorativa por padrão.
- Inter Display: título cinematográfico 43 sp, marca 21 sp, relógio 28 sp e texto secundário 15 sp. Margens laterais de 48 dp e separação de 22 dp entre cartões. O contorno usa o acento do tema. O cartão permanece 16:9 em todos os tamanhos.
- Cabeçalho: marca e slogan, saudação e data, relógio e ícones de conectividade. Sem permissão de Bluetooth, seu ícone fica atenuado. O primeiro conjunto de cartões repousa sobre uma bandeja translúcida, desenhada sem blur; a aparência continua acessível pelo controle.
- Cinema abre com um panorama de tela inteira e escurecimento integrado à imagem original `upstream/artwork/cinema-ridge.svg`, exportada a 640×360 em `drawable-nodpi`. O foco empresta uma tonalidade discreta a esse panorama. Aurora usa a arte em destaque e a cor já disponíveis no banner ou ícone local. Nenhuma marca, pôster ou imagem dos exemplos foi reaproveitada.
- Fundo dinâmico: panorama ou arte precomputada e reutilizada. Sem arte, há gradiente estático nos temas decorativos. Fundo personalizado: imagem escolhida pelo usuário pelo seletor, reduzida localmente a 640×360 e combinada com uma camada escura para leitura. Fundo sólido: apenas a cor do tema.

## Controle remoto e personalização

Use as setas para navegar e **OK** para abrir. Segure **OK** no cartão para mover, ocultar ou favoritar. Em **Aparência**, use OK para alternar a opção e **Voltar** para visualizar. **Gerenciar aplicativos e atalhos** mantém controle de visibilidade, ordenação, clima e permissão de Bluetooth.

A grade quebra as seções em fileiras. O modo fileiras usa uma faixa horizontal por seção; as setas esquerda/direita percorrem toda a faixa. Favoritos ficam no início quando configurados. Entradas podem aparecer antes dos apps. Densidade de quatro, cinco ou seis cartões; o controle de tamanho distingue cartões compactos, padrão e grandes dentro desse espaçamento.

Configurações são persistidas nas preferências locais após o desbloqueio. O foco imediato é o padrão; os dois níveis opcionais animam apenas a escala, por 75 ou 135 ms. Imagens e geometrias permanecem em cache. Não há vídeo, blur em tempo real ou serviço de conteúdo.
