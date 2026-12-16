# DPI Switcher

Aplicativo Android nativo (Kotlin) que altera a densidade global da tela (`wm density`) por um widget na tela inicial, usando o **Shizuku**. Não precisa de root.

> **Status:** o código-fonte está completo, mas **este projeto ainda não foi compilado nem executado** (o ambiente em que foi escrito não tinha Android SDK nem acesso ao Maven/Gradle). Veja `TESTES.md`.

## Como gerar o APK

**Opção A: Android Studio (recomendado)**
1. Abra a pasta do projeto no Android Studio (Ladybug ou mais novo, JDK 17+).
2. Aguarde o sync do Gradle (baixa o SDK 35 se faltar).
3. Menu **Build → Build APK(s)**, ou no terminal: `./gradlew assembleRelease`.
4. APK: `app/build/outputs/apk/release/app-release.apk` (assinado com a chave de debug, instalável direto).

**Opção B: GitHub Actions**
Envie a pasta para um repositório seu no GitHub. O workflow `.github/workflows/build-apk.yml` roda os testes unitários, compila e publica o APK como artefato da execução.

## Instalar e configurar

1. Instale o **Shizuku** (Play Store ou GitHub RikkaApps/Shizuku) e inicie o serviço:
   - Android 11+: Opções do desenvolvedor → Depuração sem fio → no Shizuku, "Iniciar via depuração sem fio" (pareie quando pedido); ou
   - Com root: "Iniciar (root)".
2. Instale o `app-release.apk` do DPI Switcher e abra o app.
3. No cartão **Shizuku**, toque em **Autorizar** e permita. (A autorização só é pedida quando você toca em Autorizar ou tenta alterar a DPI.)
4. Adicione o widget **DPI Switcher** à tela inicial (toque longo → Widgets). Ele é redimensionável.

Pronto: os botões **384** e **675** do widget aplicam a DPI na hora, sem abrir o app.

## Uso

- **Widget:** mostra a DPI atual; o botão da DPI ativa fica destacado (✓).
- **App:** DPI atual, atalhos 384/675, campo para qualquer valor (72 a 1000), restaurar DPI original e estado do Shizuku.
- **DPI original:** gravada na primeira execução (densidade em uso naquele momento) e nunca sobrescrita. Se o aparelho já estava com a densidade alterada ao instalar, esse valor é o "original" guardado. Para voltar à densidade de fábrica por ADB: `adb shell wm density reset`.

## Limitações conhecidas

- Depois de **reiniciar o aparelho**, o Shizuku precisa ser iniciado de novo (depuração sem fio não persiste sem root). Enquanto isso, o widget exibirá "Shizuku não está em execução".
- Valores extremos podem deixar a interface difícil de usar. Os botões 384/675 do widget servem para recuperar; ou use o comando ADB acima.
- minSdk 28: a partir do Android 9 o Shizuku entrega o binder a processos iniciados em segundo plano, como o do widget.

## Estrutura

```
app/src/main/
  aidl/.../IUserService.aidl      contrato do serviço executado no processo do Shizuku
  java/com/dpiswitcher/
    UserService.kt                roda como shell/root; executa `sh -c <comando>`
    ShizukuClient.kt              estado, autorização, bind do UserService
    DpiController.kt              `wm density N`, confirmação por leitura, mensagens
    DpiWidgetProvider.kt          RemoteViews + PendingIntent imutável
    DpiActionReceiver.kt          cliques do widget (não exportado, goAsync)
    DpiStore.kt                   DPI original, valor confirmado, feedback
    DpiRules.kt                   validação e parsing (puros, com testes unitários)
    MainActivity.kt               tela principal (Material 3, tema escuro)
```
