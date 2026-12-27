# ProjectOS — Performance Edition

Launcher Android TV com temas Cinema, Aurora e Minimal, central de configurações, manutenção e controle rápido. A v0.7.0 foi testada no T950S BE311 com Android 13; a integração de HDMI, USB, projeção e HOME varia conforme o firmware.

## Instalar em outro projetor

1. Baixe `projectos-launcher-v0.7.0.apk` na [release v0.7.0](https://github.com/loouisbrandon/ProjectOS/releases/tag/v0.7.0).
2. Com o ADB instalado no outro PC, habilite a depuração no projetor e conecte-o. Identifique o aparelho com `adb devices -l`.
3. Execute `adb -s SERIAL_DO_PROJETOR install -r projectos-launcher-v0.7.0.apk`, trocando `SERIAL_DO_PROJETOR` pelo valor listado pelo ADB.
4. Abra o ProjectOS pelo menu de aplicativos e teste o controle e os atalhos antes de escolhê-lo como tela inicial, se o firmware oferecer essa opção.

A instalação do APK não aplica as alterações de HOME, serviços do fabricante ou boot feitas no T950S. Não reutilize scripts de implantação do modelo anterior em outro aparelho. O APK requer Android 8 ou superior; os recursos deste projeto foram validados principalmente em Android TV 13.

## Compilar

Instale JDK 21 e Android SDK com plataforma `android-37`, Build Tools `37.0.0` e Platform Tools. Configure `ANDROID_HOME` ou `sdk.dir` em `local.properties`. Na raiz do repositório:

```sh
./gradlew assembleRelease
```

O APK sai em `app/build/outputs/apk/release/app-release.apk`. A compilação usa a chave de debug local: um APK compilado no outro PC normalmente não atualiza o APK da release sobre uma instalação existente. Para manter os dados numa atualização, use um APK assinado com o mesmo certificado.

[Guia para outro projetor: histórico e roteiro](docs/GUIA_OUTRO_PROJETOR.md) · [Design System](docs/PJ-03_DESIGN_SYSTEM.md) · [Checkpoints de desempenho](docs/PJ-05_CHECKPOINTS.md) · [Projeto de origem](docs/UPSTREAM.md) · [Licença](LICENSE)
