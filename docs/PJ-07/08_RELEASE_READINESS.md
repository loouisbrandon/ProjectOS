# Decisão de lançamento

**GO para ensaio local como aplicativo separado. NO-GO para publicar ou substituir a v0.7.0.** O certificado original não está disponível no Mac, a taxa de atrasos permanece fora da meta e falta a validação física. O proprietário optou pelo APK experimental avulso. Nenhum artefato final de distribuição foi criado.

## Integridade e assinatura

- O pacote estável é `io.github.margantcovka.tvlauncher.projectos`. O APK instalado coincidiu com a v0.7.0 oficial. SHA-256 do arquivo `0f9db7002994a2e1c5e368cce64cc88bbfb8eb641c46519bc6fb4b1542659933`. SHA-256 do certificado `fd1b1bab16a40f3b5aae500b5f6f47ce4e527953b748d9fc02670fe53fd408c0`.
- O experimento é `io.github.margantcovka.tvlauncher.projectos.cinema`, código 18, versão 0.8.0-experimental, assinatura local de desenvolvimento. SHA-256 do certificado `83044abfa682726ea2d01965eb5ad4598f1077ba31c72b446399e31825c5c552`. O manifesto de Cinema admite abertura pelo menu de apps e não declara HOME. Os manifests de release e debug preservam HOME e o identificador estável. Não instalar debug sobre o oficial.
- O arquivo experimental instalado e o APK entregue coincidem. SHA-256 do arquivo `71bf07d048e8f6b44a6fd3be5efafacdffff1ed19ea171dd5776b569c5e06826`. A v0.7.0 conservou seu hash antes e depois do ensaio.
- Verificações com aapt e apksigner. A atividade declara directBootAware e conserva o tratamento do armazenamento bloqueado. O boot real confirmado na MD-02 pertence à v0.7.0. Inicialização automática, Direct Boot em armazenamento bloqueado e recuperação após boot da futura atualização continuam sem homologação na v0.8.0.
- A reconexão depois da suspensão da MD-02 foi observada no mesmo Gourmet em estado Awake. O evento de despertar era posterior ao de suspensão, com a atividade oficial retomada e HOME preservado. Não se atribuiu o despertar a um botão físico. Não houve nova suspensão.
- Nenhum serviço, mecanismo de segurança, partição, configuração térmica ou bootloader foi alterado. O primeiro projetor ficou fora da execução. Capturas e identificadores do aparelho foram excluídos dos commits.

## Compilação, ensaio e retorno

Com JDK 21 e o SDK local, a partir da raiz do projeto, a compilação usa `./gradlew assembleCinema`. O script `tools/install.sh` usa SERIAL, BOOT_ID, MODEL, AAPT e APKSIGNER fornecidos localmente. Verifica o identificador e a ausência de HOME antes de instalar a variante de ensaio. Na falta da chave local correspondente a um experimento já instalado, não o desinstale para contornar o conflito. A sequência abaixo pressupõe a variante já instalada, interface em português e o HOME estável.

```sh
tools/verify-device.sh "$SERIAL" "$BOOT_ID" "$MODEL"
tools/test-cinema.py "$SERIAL" "$BOOT_ID" "$MODEL" .local/qa/nova-execucao
tools/return-to-stable.sh "$SERIAL" "$BOOT_ID" "$MODEL"
```

O teste exige uma pasta nova. Confere o primeiro plano, o texto e o foco via UIAutomator e captura PNGs locais. Falha se não puder comprovar uma etapa. O retorno também é executado ao sair do teste. O atalho cotidiano de recuperação é HOME. O script verifica a associação antes de enviar a tecla e confirma a atividade retomada. Não altera o padrão, não limpa dados e não remove pacotes.

Caso a associação mude no futuro, `tools/set-home.sh` permite selecionar a versão estável após conferir identidade e elegibilidade. O retorno opcional ao fabricante preparado na MD-02 permanece privado em `.local/projector-gourmet/md02/restore.sh`. Esses caminhos de reatribuição não foram necessários. A atualização futura deve passar por `tools/deploy-projectos.sh` com o SHA-256 esperado e certificado idêntico ao pacote já instalado. Não há autorização de publicação implícita nestes passos.

## Critérios para reconsiderar a decisão

- [ ] Conferir o certificado público do ambiente Linux original sob controle do proprietário. Configurar assinatura fora do repositório. Recusar o fluxo de publicação com a assinatura local de debug.
- [ ] Validar atualização sobre v0.7.0 assinada, inclusive preservação de favoritos, ocultos, ordem, clima, perfil e tema.
- [ ] Resolver ou aceitar explicitamente os desvios de P90, proporção de atrasados, abertura e estimativa de entrada, com nova medição comparável.
- [ ] Confirmar o aparelho na área gourmet, legibilidade à distância, limites de projeção e resposta rápida à repetição de setas.
- [ ] No controle físico, conferir OK curto e longo, Menu, Voltar, HOME a partir de outros apps e retorno de suspensão.
- [ ] Conferir Wi-Fi funcional, Bluetooth com dispositivo pareado, saída de áudio, volume e silêncio.
- [ ] Validar HDMI com fonte ativa, USB com mídia e reprodução real nos serviços do proprietário.
- [ ] Conferir foco óptico, orientação, zoom, correção trapezoidal, imagem e áudio sem perder a calibração.
- [ ] Após resolver a assinatura e autorizar a atualização, validar Direct Boot, boot frio sem ADB, retomada e recuperação. Não promover a variante avulsa.
