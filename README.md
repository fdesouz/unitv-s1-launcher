# UnitV S1 Launcher

Launcher Android TV leve, com visual inspirado no Google TV e **Home totalmente personalizável**, otimizada para a UnitV S1.

## Recursos

- Home escura no estilo Google TV
- Apps e fileiras totalmente personalizáveis
- Criar, renomear, mover e excluir fileiras
- Adicionar ou remover qualquer aplicativo instalado de uma fileira
- Ocultar aplicativos da Home
- Restaurar aplicativos ocultos
- Definir um aplicativo como destaque
- Busca de aplicativos
- Relógio, data e status de conexão
- Atalhos para Wi‑Fi, Bluetooth e Configurações
- Navegação completa por controle remoto
- Configurações salvas no aparelho

## Navegação pelo controle

| Botão | Ação |
|---|---|
| Cima/Baixo | Muda entre busca, destaque, fileiras e lista de apps |
| Esquerda/Direita | Move entre apps dentro da mesma fileira |
| OK | Abre o app, executa o atalho ou confirma uma ação |
| Voltar | Limpa a busca ou retorna à tela anterior |
| Menu | Abre **Personalizar Home** |
| Segurar OK sobre um app | Abre opções do aplicativo |

## Personalizar a Home

Na Home, pressione **Menu** ou selecione **Personalizar**.

Na tela de personalização é possível:

- Criar uma nova fileira
- Editar os apps de uma fileira
- Renomear uma fileira
- Mover uma fileira para cima ou para baixo
- Excluir uma fileira
- Escolher o aplicativo de destaque
- Ver e restaurar aplicativos ocultos

Para opções rápidas em um app da Home, mantenha **OK pressionado** sobre ele. O menu permite abrir, definir como destaque, adicionar/remover de fileira ou ocultar o aplicativo.

## Como compilar

1. Instale o Android Studio.
2. Abra a pasta do projeto.
3. Aguarde a sincronização do Gradle.
4. Selecione o módulo `app`.
5. Vá em **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
6. O APK será gerado em `app/build/outputs/apk/debug/`.

## Como instalar na UnitV S1

1. Copie o APK para um pendrive.
2. Conecte o pendrive à UnitV S1.
3. Abra um gerenciador de arquivos.
4. Selecione o APK e confirme a instalação.
5. Abra **UnitV Home**.

Também é possível instalar por ADB:

```bash
adb install -r app-debug.apk
```

## Definir como tela inicial

Após instalar, abra:

**Configurações > Apps > Padrões > App inicial**

Se o firmware da UnitV S1 permitir, escolha **UnitV Home** como tela inicial.

A disponibilidade dessa opção depende do firmware. Em alguns aparelhos, o sistema pode restringir a troca do launcher padrão.

## Compatibilidade

- Android 7.1 ou superior
- 1 GB de RAM
- 8 GB de armazenamento interno
- UnitV S1 e TV Boxes Android compatíveis
- Controle remoto com D-pad

## Licença

MIT
