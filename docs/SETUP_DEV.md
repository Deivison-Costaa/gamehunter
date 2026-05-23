# Setup de desenvolvimento — GameHunter

## 1. Clonar o repo

```bash
git clone https://github.com/Deivison-Costaa/gamehunter
cd gamehunter
```

## 2. Keystore

O projeto usa um keystore compartilhado entre os devs para que os APKs de todos sejam intercambiáveis no celular (sem conflito de certificado na instalação).

Peça ao responsável pelo projeto o arquivo `dealhunter-release.jks` e a senha. Salve o arquivo em qualquer lugar na sua máquina (ex: `C:\Keys\`).

> O `.jks` **não está no repositório** por segurança — é passado por canal privado.

## 3. Configurar o `local.properties`

Na raiz do projeto, copie o arquivo de exemplo:

```bash
copy local.properties.example local.properties   # Windows
cp local.properties.example local.properties     # Mac/Linux
```

Edite o `local.properties` com seus dados:

```properties
sdk.dir=C\:\\Users\\SEU_USUARIO\\AppData\\Local\\Android\\Sdk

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

- Apenas o `keystore.file` muda entre máquinas (caminho local onde você salvou o `.jks`)
- Todos os outros campos do keystore são iguais para todos os devs
- Como o keystore é compartilhado, APKs gerados por qualquer dev instalam por cima uns dos outros sem precisar desinstalar
