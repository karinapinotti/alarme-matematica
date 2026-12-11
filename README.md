# ⏰ Alarme Matemática

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)

Alarme simples, sem anúncios, sem conta, sem internet e sem nada bloqueado.
Feito para acordar de verdade: ele só desliga depois de resolver contas de
matemática, e fala a hora em voz alta enquanto toca.

## 📌 Visão Geral

Quem tem dificuldade para acordar sabe: um alarme comum é fácil de desligar
ainda dormindo. Este aplicativo resolve isso exigindo atenção de verdade
para parar de tocar — é preciso resolver contas simples, uma atrás da outra,
com o som repetindo sem parar até acertar.

## 🎯 Objetivos do Projeto

- Criar um alarme que não dá para desligar no piloto automático.
- Funcionar sem anúncios, sem conta, sem internet e sem funções pagas.
- Ser simples de usar: um horário, uma chave liga/desliga e pronto.
- Rodar de forma confiável durante a noite, mesmo com o celular em repouso.

## ⚙️ Como Funciona

- **Um alarme diário:** você escolhe o horário e ele toca todos os dias no
  mesmo horário. Tem um botão de ligar/desligar.
- **Quando toca:** abre uma tela em tela cheia (mesmo com o celular
  bloqueado), com a hora bem grande, e o som do alarme fica repetindo sem
  parar.
- **Voz:** o celular fala a hora em voz alta a cada 25 segundos, por
  exemplo: "São 7 horas e 5 minutos". Dá para desligar a voz na tela
  principal.
- **Para desligar, tem que resolver contas:** aparecem contas simples, tipo
  `12 + 31`, com um teclado numérico na tela. Você precisa acertar 3 contas
  **seguidas** (padrão; dá para mudar de 1 a 5). Errou uma, o contador zera
  e vem outra conta — e o alarme continua tocando. Não tem botão de soneca,
  não tem como desligar sem resolver, e o botão de voltar não desliga.
- **Dificuldade:** Fácil (somas até 50) ou Médio (somas e subtrações até 100).
- **Depois de reiniciar o celular** o alarme continua marcado — ele é
  reagendado sozinho ao ligar.

## 🏗️ Arquitetura

```
Usuário define o horário (MainActivity)
        │
        ▼
AlarmManager ──► AlarmReceiver ──► AlarmService (som + voz)
                                     │
                                     ▼
                              AlarmActivity (tela cheia + contas)

BootReceiver ──► reagenda o alarme após reiniciar o celular
```

## 📂 Estrutura do Projeto

```
alarme-matematica/
├── README.md
├── .gitignore
├── build.gradle.kts
├── settings.gradle.kts
├── build.sh
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/br/com/karina/despertador/
        │   ├── MainActivity.kt      # tela principal: horário e ajustes
        │   ├── AlarmActivity.kt     # tela do alarme: hora grande + contas
        │   ├── AlarmReceiver.kt     # dispara o alarme (inclui BootReceiver)
        │   ├── AlarmService.kt      # serviço em primeiro plano: som + voz
        │   ├── App.kt               # inicialização
        │   └── Prefs.kt             # configurações salvas
        └── res/
            ├── layout/
            │   ├── activity_main.xml
            │   └── activity_alarm.xml
            └── values/
                ├── strings.xml
                └── themes.xml
```

## 🛠️ Tecnologias Utilizadas

- Kotlin
- Android (API 28–34)
- Android SDK — aapt2, d8, zipalign, apksigner
- Text-to-Speech (voz em português)
- Sem dependências externas (só APIs do próprio Android)

## ▶️ Como Executar

Pré-requisitos: Android SDK com API 34, JDK 17 e kotlinc instalados.

```bash
# 1. Clonar o repositório
git clone https://github.com/karinapinotti/alarme-matematica.git
cd alarme-matematica

# 2. Gerar o APK (build manual, sem Gradle)
./build.sh
```

O APK gerado é o `despertador-matematica.apk`.

## 📱 Como Instalar no Celular

1. Passe o arquivo `despertador-matematica.apk` para o celular (WhatsApp
   para você mesma, cabo USB, Google Drive ou e-mail).
2. No celular, toque no arquivo APK para instalar. Na primeira vez o
   Android vai pedir para permitir **"instalar apps desconhecidos"** para o
   aplicativo que você usou para abrir o arquivo. Toque em **Permitir**.
3. Toque em **Instalar**. O aplicativo vai aparecer como
   **"Despertador Matemática"**.

### Permissões — deixe todas como "OK ✓"

Abra o aplicativo. Na parte de baixo da tela tem a seção **"Permissões
para o alarme tocar de verdade"**. Toque em **Permitir** em cada uma e
confirme. São 5:

1. **Notificações** — para o alarme aparecer na tela bloqueada.
2. **Alarmes exatos** — para tocar na hora certa, mesmo com o celular em
   repouso (Doze). Sem isso o Android pode atrasar o alarme.
3. **Bateria sem restrição** — para o sistema não matar o aplicativo
   durante a noite. No Samsung aparece como "Irrestrita" ou "Sem
   restrições".
4. **Aparecer sobre outros apps** — para a tela do alarme abrir por cima
   da tela de bloqueio.
5. **Alarme em tela cheia** — para a tela do alarme abrir sozinha quando
   tocar (Android 14/15).

Se alguma ficar como "Falta permitir", toque no botão dela e permita. O
alarme pode falhar se alguma estiver faltando — principalmente a de
**alarmes exatos** e a de **bateria**.

## 📝 Observações

- **Som do alarme:** usa o som de alarme padrão do seu celular (o mesmo do
  aplicativo Relógio). Para trocar, mude o som de alarme nas configurações
  do celular.
- **Voz:** usa a voz de texto-para-fala do celular em português. Se não
  falar nada, verifique em Configurações → Gerenciamento geral → Texto
  para fala se há uma voz em português instalada (Samsung TTS ou Google
  TTS).
- O aplicativo não usa internet, não tem anúncios, não pede conta e não
  coleta nada.
- O APK é assinado com uma chave de depuração (debug). Isso é normal para
  instalação direta e não afeta o uso; só significa que ele não veio da
  Play Store.

## 📊 Dados Técnicos

- Pacote: `br.com.karina.despertador` — versão 1.0
- Android mínimo: 8.0 (API 28) — funciona no S25 Ultra (Android 15)

## 👩‍💻 Autor

Karina Pinotti
