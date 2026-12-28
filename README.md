# ProjectOS — Cinema Edition

Esta branch implementa a **v0.8.0 experimental**. A versão oficial estável permanece na v0.7.0. Abra **ProjectOS Cinema** na lista de aplicativos. A variante avulsa não disputa o HOME e mantém preferências próprias. Consulte a [decisão de lançamento](docs/PJ-07/08_RELEASE_READINESS.md), o [sistema visual](docs/PJ-07/02_DESIGN_SYSTEM.md) e as [medições por rodada](docs/PJ-07/06_BENCHMARK_COMPARISON.md).

## ProjectOS Foco

O [guia de calibração](tools/focus/README.md) explica como comparar a nitidez do topo, do centro e da base e verificar os cantos da projeção. O aplicativo funciona separadamente do launcher. Você ajusta a lente pelo controle e marca as posições que parecem mais nítidas. O aplicativo sugere uma posição intermediária e não move a lente ao ligar.

Para testar e compilar o aplicativo, entre em `tools/focus` e execute `./test.sh` e `./build.sh`. O APK é gerado em `tools/focus/build/ProjectOS-Foco.apk` a partir da raiz do repositório.

## Versão estável

Launcher Android TV com temas Cinema, Aurora e Minimal, central de configurações, manutenção e controle rápido. A v0.7.0 foi testada no T950S BE311 com Android 13; a integração de HDMI, USB, projeção e HOME varia conforme o firmware.

## Instalar em outro projetor

1. Baixe `projectos-launcher-v0.7.0.apk` na [release v0.7.0](https://github.com/loouisbrandon/ProjectOS/releases/tag/v0.7.0).
2. Com o ADB instalado no outro PC, habilite a depuração no projetor e conecte-o. Identifique o aparelho com `adb devices -l`.
3. Execute `adb -s SERIAL_DO_PROJETOR install -r projectos-launcher-v0.7.0.apk`, trocando `SERIAL_DO_PROJETOR` pelo valor listado pelo ADB.
4. Abra o ProjectOS pelo menu de aplicativos e teste o controle e os atalhos antes de escolhê-lo como tela inicial, se o firmware oferecer essa opção.

A instalação do APK não aplica as alterações de HOME, serviços do fabricante ou boot feitas no T950S. Não reutilize scripts de implantação do modelo anterior em outro aparelho. O APK requer Android 8 ou superior; os recursos deste projeto foram validados principalmente em Android TV 13.

## Compilar

Instale JDK 21 e Android SDK com plataforma `android-37`, Build Tools `37.0.0` e Platform Tools. Configure `ANDROID_HOME` ou `sdk.dir` em `local.properties`. Para gerar o experimento na raiz do repositório, execute

```sh
./gradlew assembleCinema
```

O APK sai em `app/build/outputs/apk/cinema/app-cinema.apk`. A compilação usa a chave de debug local. Os tipos `debug` e `release` preservam o identificador oficial e o filtro HOME. A publicação exige a assinatura original conferida e homologação. Não use esses dois tipos para instalar o experimento.

[Guia para outro projetor: histórico e roteiro](docs/GUIA_OUTRO_PROJETOR.md) · [Design System](docs/PJ-03_DESIGN_SYSTEM.md) · [Checkpoints de desempenho](docs/PJ-05_CHECKPOINTS.md) · [Projeto de origem](docs/UPSTREAM.md) · [Licença](LICENSE)
