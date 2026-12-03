# Submissão ao F-Droid

Este documento descreve como submeter o **BleDroid** ao repositório F-Droid.

## Checklist de conformidade

- [x] Repositório público com código-fonte real: https://github.com/victorbillyph/BleDroid
- [x] Licença FOSS: [GPL-3.0](../LICENSE)
- [x] Dependências FOSS (AndroidX, Material, Kotlin — todas Apache-2.0/Apache-compatível)
- [x] Sem Firebase/GMS/rastreamento/ads
- [x] Metadados Fastlane na raiz do repo (`fastlane/metadata/...`)
- [x] Tags de versão (`v0.1.1`, etc.)
- [ ] Screenshots (pendente — adicionar antes da submissão)

## Metadados já preparados

```
fastlane/metadata/android/en-US/
├── short_description.txt
├── full_description.txt
├── changelogs/1.txt
└── images/
    ├── icon.png (512x512)
    └── phoneScreenshots/   (adicionar 1.png, 2.png, ...)
```

## Metadado de build do F-Droid

O arquivo [`metadata/com.bletool.yml`](com.bletool.yml) é o metadado de build.
Ele deve ser enviado para o repositório `fdroiddata`:

https://gitlab.com/fdroid/fdroiddata

## Passos para submeter

1. **Fork** o repositório `fdroiddata` no GitLab.
2. Clone e crie uma branch `com.bletool`:
   ```bash
   git clone https://gitlab.com/SEU_USUARIO/fdroiddata.git
   cd fdroiddata
   git checkout -b com.bletool
   ```
3. Copie o `com.bletool.yml` para `metadata/com.bletool.yml`:
   ```bash
   cp /public/ble-tool/metadata/com.bletool.yml metadata/com.bletool.yml
   ```
4. Commit e push:
   ```bash
   git add metadata/com.bletool.yml
   git commit -m "New App: com.bletool"
   git push origin com.bletool
   ```
5. Crie um **merge request** no GitLab para `fdroid/fdroiddata`.

## Acionar CI de teste

O pipeline do fdroiddata roda automaticamente após o push. Se passar,
a submissão está pronta para revisão.

## Sistema de versionamento

- **x.0.0** → mudança impactante (`feat!` / `BREAKING CHANGE`)
- **0.x.0** → mudança média (`feat`)
- **0.0.x** → mini correção (`fix` / `chore` / `docs`)

O GitHub Actions gera a tag e o release automaticamente. O F-Droid usa
`UpdateCheckMode: Tags`, então basta publicar um novo release para o
F-Droid detectar a atualização.

## Notas importantes para o F-Droid

- O `versionCode` e `versionName` devem ser **valores estáticos** no
  `app/build.gradle.kts` (não calculados dinamicamente), pois o F-Droid
  os extrai via regex sem executar o Gradle.
- O build usa `gradle: yes` que roda `./gradlew assembleRelease`.
- Sem ABI split (o app não tem código nativo — só Kotlin/Java).
