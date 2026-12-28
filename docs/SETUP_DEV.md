# Setup de desenvolvimento — GameHunter

## 1. Clonar o repo

```bash
git clone https://github.com/Deivison-Costaa/gamehunter
cd gamehunter
```

## 2. Keystore (só para o build de release)

O build **debug** usa a chave debug padrão do Android de cada máquina (`~/.android/debug.keystore`, criada pelo Android Studio/Gradle) e **não precisa** do keystore do projeto.

Só o build **release** é assinado com a chave do projeto (`dealhunter-release.jks`). Quem não gera release pode pular este passo e o bloco `keystore.*` do `local.properties`. O `.jks` **não está no repositório** — fica com o responsável pelo projeto; `*.jks` e `*.p12` estão no `.gitignore`.

## 3. Configurar o `local.properties`

Na raiz do projeto, copie o arquivo de exemplo:

```bash
copy local.properties.example local.properties   # Windows
cp local.properties.example local.properties     # Mac/Linux
```

Edite o `local.properties` com seus dados:

```properties
sdk.dir=C\:\\Users\\SEU_USUARIO\\AppData\\Local\\Android\\Sdk

# Só para `assembleRelease`:
keystore.file=C\:\\Keys\\dealhunter-release.jks
keystore.password=SENHA_FORNECIDA
keystore.alias=dealhunter-release
keystore.keyPassword=SENHA_FORNECIDA
```

> `local.properties` está no `.gitignore` — nunca commite esse arquivo.

## 4. Buildar

```bash
.\gradlew.bat assembleDebug     # Windows
./gradlew assembleDebug         # Mac/Linux
```

Para instalar direto no device conectado:

```bash
.\gradlew.bat installDebug      # Windows
./gradlew installDebug          # Mac/Linux
```

## Observações

- O build debug tem o package `com.dealhunter.app.debug` e o release `com.dealhunter.app`: os dois instalam lado a lado no mesmo aparelho, **com dados separados** (chaves de API, lista e alertas do debug não aparecem no release e vice-versa).
- APKs debug gerados em máquinas diferentes têm assinaturas diferentes; para trocar de máquina, desinstale o debug antes de instalar.
- Apenas o `keystore.file` muda entre máquinas (caminho local onde você salvou o `.jks`), e só vale para release.
