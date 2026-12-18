# Relatório de testes

## O que foi executado

**Nada foi executado.** O ambiente onde o projeto foi escrito não tem Android SDK, e o acesso a `maven.google.com`, `repo.maven.apache.org`, `services.gradle.org` e `dl.google.com` estava bloqueado. Por isso o projeto não foi compilado, não gerou APK e nenhum teste rodou, nem os unitários nem os de aparelho.

Nenhum item abaixo está aprovado. Todos estão **não testados**.

## Testes unitários (escritos, não executados)

`app/src/test/java/com/dpiswitcher/DpiRulesTest.kt`: validação do campo de DPI, leitura da saída de `wm density`, separação do retorno do UserService.
Rodar com: `./gradlew testDebugUnitTest`

## Roteiro para testar no aparelho (Shizuku ativo e autorizado)

| # | Teste | Como fazer | Resultado esperado | Status |
|---|-------|-----------|--------------------|--------|
| 1 | Aplicar 384 | App → botão 384 | Largura mínima = 384 dp e fonte no 7º nível; mensagem verde; `adb shell wm density` mostra `Override density: 384` | Não testado |
| 2 | Aplicar 675 | App → botão 675 | Largura mínima = 675 dp (elementos menores que no 384) e fonte no 9º nível | Não testado |
| 3 | Alteração manual | Digitar 500 → Aplicar | DPI = 500 e confirmação; digitar 50 ou 5000 mostra erro sem alterar | Não testado |
| 4 | Leitura da DPI atual | Abrir o app após alterar por ADB | Valor exibido = `wm density` | Não testado |
| 5 | Restaurar original | Botão "Restaurar DPI original" | Volta ao valor do rótulo; valor original não muda após várias alterações | Não testado |
| 6 | Botões do widget | Tocar 384 / 675 no widget | Aplica na hora, sem abrir o app | Não testado |
| 7 | Atualização do widget | Após o toque | DPI exibida muda e o botão ativo fica destacado (✓) | Não testado |
| 8 | App fechado | Remover o app dos recentes, tocar no widget | Funciona igual | Não testado |
| 9 | Reinício | Reiniciar, iniciar o Shizuku, tocar no widget | Funciona | Não testado |
| 10 | Sem autorização | Revogar o app no Shizuku, tocar no widget | Mensagem pedindo autorização/permissão; DPI não muda; app mostra o estado | Não testado |
| 11 | Shizuku parado | Parar o Shizuku, tocar no widget | Mensagem "Shizuku não está em execução" | Não testado |
| 12 | Shizuku ausente | Desinstalar o Shizuku | Mensagem "não está instalado" | Não testado |

## Pontos de maior risco (conferir primeiro)

1. Compilação: o código foi escrito sem compilador; pode haver erros de sintaxe/API a corrigir no primeiro build.
2. Entrega do binder ao processo do widget com o app fechado (teste 8).
3. Tempo total do clique no widget: usa `goAsync()` (~10 s); o orçamento interno é ~7 s.
