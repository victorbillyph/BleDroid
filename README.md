# BLE Tool — Scanner e Gerenciador Bluetooth LE 📡

Aplicativo Android que escaneia dispositivos BLE, conecta, descobre os
serviços GATT automaticamente e renderiza uma interface amigável baseada
em **presets de UI** para serviços conhecidos.

## Funcionalidades

- 🔍 **Scanner de dispositivos BLE** (Bluetooth Low Energy)
- 🔗 **Conexão automática** ao tocar no dispositivo
- 🧩 **Descoberta automática de serviços** (GATT) e características
- 🎛️ **UI adaptativa por presets**:
  - **Bateria** → barra de progresso (0–100%)
  - **GPS / Localização** → coordenadas e velocidade
  - **UART (Nordic UART Service)** → campo de envio + monitor de dados recebidos
  - **Frequência cardíaca** → batimentos por minuto
  - **Informações do dispositivo** → fabricante, modelo, firmware
  - **Serviços desconhecidos** → listagem genérica (hex/leitura)
- 🔔 **Notificações automáticas** habilitadas para características relevantes
- 📶 Força do sinal (RSSI) ao lado de cada dispositivo

## Como adicionar novos presets

Edite `app/src/main/java/com/bletool/ble/UiPresetRegistry.kt`:

1. Adicione o UUID do serviço e das características.
2. Crie um `UiPreset` com os `UiField` descrevendo cada característica.
3. Se quiser notificações automáticas, adicione o UUID em `isNotifyTarget()`.

## Estrutura

```
app/src/main/java/com/bletool/
├── ble/
│   ├── BleManager.kt          # Scan + conexão + GATT
│   ├── UiPreset.kt            # Modelo de presets e campos
│   └── UiPresetRegistry.kt    # Registro de UUIDs conhecidos
└── ui/
    ├── MainActivity.kt        # Scanner
    ├── DeviceActivity.kt      # Serviços + UI adaptativa
    ├── DeviceAdapter.kt       # Lista de dispositivos
    ├── HeadingView.kt         # Cabeçalho de seção
    └── FieldView.kt           # Campo individual (progresso/input/monitor/etc.)
```

## Compilando

Requisitos: **Android Studio** (ou Gradle + Android SDK) e **JDK 17**.

```bash
# Na pasta do projeto
./gradlew assembleDebug
# ou, com android studio:
# File > Open > selecione a pasta ble-tool
```

O APK sai em `app/build/outputs/apk/debug/app-debug.apk`.

> Nota: o `gradle-wrapper.jar` e o Gradle wrapper não estão incluídos
> (gerados automaticamente pelo Android Studio). Basta abrir o projeto no
> Android Studio, que ele resolve tudo.

## Versionamento

O projeto usa versionamento automático via GitHub Actions (release-please),
baseado em convenção de commits:

| Tipo de mudança | Padrão de commit | Bump de versão |
|---|---|---|
| Impactante | `feat!:` ou `BREAKING CHANGE` | **x.0.0** |
| Média | `feat:` | **0.x.0** |
| Mini correção | `fix:` / `chore:` / `docs:` | **0.0.x** |

Ao dar push na branch `main`, o workflow:
1. Analisa os commits e calcula a nova versão
2. Compila o APK
3. Cria um **GitHub Release** com o APK anexado (se houve mudança de versão)

O histórico de versões fica no [`CHANGELOG.md`](CHANGELOG.md).

## Permissões

O app solicita em tempo de execução (Android 6+):
- `BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT` (Android 12+)
- `ACCESS_FINE_LOCATION` (Android < 12)

Garanta que o Bluetooth e a localização estejam ativos.
