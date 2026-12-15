# Uai Prompt IA — 0.1.0-alpha.4

Protótipo Android de IA especializada na composição de prompts para Google Flow. Criado do zero, sem modelo pré-treinado, sem API, sem permissões de internet e sem bibliotecas de aprendizado de máquina.

## Correção alpha.2 — 15/12/2026

O primeiro workflow no GitHub passou nos testes do núcleo, mas falhou na instalação do SDK com `sdkmanager: command not found` (código 127). A alpha.2 configura o SDK por meio de `android-actions/setup-android@v4`, instala explicitamente a plataforma 36 e Build Tools 35.0.0, verifica os caminhos antes da compilação e habilita stacktrace do Gradle. A versão do aplicativo foi incrementada para alpha.2 (versionCode 2). O núcleo neural e o formato de pesos foram preservados. A configuração segue a documentação de https://github.com/android-actions/setup-android e https://developer.android.com/build/releases/agp-8-13-0-release-notes.

## Correção alpha.3 — 15/12/2026

O log da execução 3 confirma: SDK 36 e Build Tools 35.0.0 válidos, núcleo aprovado e Gradle interrompido por HTTP 429 (Maven Central), durante resolução de dependências. O runner agora é ubuntu-24.04. A detecção usa os arquivos reais do SDK e não exige sdkmanager; setup-android só roda quando necessário. O espelho do Maven Central hospedado pelo Google Cloud é prioritário após Google Maven. O script tenta novamente apenas para falhas transitórias, com espera de 30 e 60 segundos e Maven Central direto na última tentativa. Não há desativação de TLS ou de verificações de assinatura. Versões Gradle/AGP/SDK mantidas. O CI verifica a assinatura do APK debug, ausência de permissão INTERNET e gera SHA-256 e logs.

Fonte do espelho: https://docs.cloud.google.com/docs/buildpacks/java?hl=pt. A rede neural e o formato dos pesos são idênticos à alpha.2. Testes locais do núcleo e simulações de CI passaram; a resolução remota e a compilação Android real ainda não foram executadas neste ambiente.

## O que existe nesta versão

- Rede MLP própria, 1.024 entradas (hash de palavras e pares de palavras), 96 neurônios ocultos tanh, cinco saídas softmax: neutro, humor, drama, diálogo, ação. 98.885 pesos e vieses treináveis em FP32, inicializados aleatoriamente. Não é um Transformer nem um modelo generativo de linguagem.
- Treinamento inicial no próprio aparelho, a partir de 50 exemplos sintéticos escritos para o projeto; 35 épocas com SGD. As operações são feitas em Java na CPU em uma thread separada.
- Botão para sugerir tom; abaixo de 55% de escore mantém a escolha atual. Escore não calibrado, não é garantia de precisão. O usuário pode escolher manualmente o tom.
- Botão Ensinar tom selecionado: treina os pesos reais, com uma época de revisão da base inicial e 12 passos no exemplo do usuário; salva o modelo atualizado localmente. Não modifica o texto do usuário. O histórico de exemplos personalizados não é armazenado separadamente nesta versão; treinamentos sucessivos podem esquecer exemplos antigos.
- Compositor determinístico de prompts: ideia livre, estado inicial, personagens, cenário, ações em ordem, falas exatas, câmera e estado final. Mantém campos preenchidos literalmente; não cria detalhes faltantes. Não interpreta automaticamente uma ideia livre em todos os campos, não verifica contradições semânticas, não analisa imagens nem valida o resultado do Flow.
- Regras para continuidade, não inventar ações/falas, não acrescentar música e não introduzir duração total ou orientação. O texto digitado é preservado, inclusive se houver instruções contraditórias nele; o usuário deve corrigir essas inconsistências.
- Copiar prompt, importar/exportar pesos `.uai` pelo seletor de arquivos do Android. Arquivo de 395.556 bytes (16 de cabeçalho e 395.540 de parâmetros), com checagem de formato, tamanho e pesos finitos. O formato não é GGUF/ONNX. Sem execução de código importado.

## Como testar

1. Abra o projeto no Android Studio com JDK 17, Android SDK 36 e Gradle 8.13 (plugin Android 8.13.2). Ou envie **o conteúdo completo da pasta** para a raiz de um repositório GitHub, incluindo `.github`.
2. No GitHub, em Actions, execute `Testar e gerar APK`. O workflow testa o núcleo e gera os artefatos individuais `UaiPromptIA.apk` e `UaiPromptIA.apk.sha256`, sem ZIP. Os logs são disponibilizados separadamente. Na branch padrão, a execução também publica uma pré-release `v0.1.0-alpha.4` com os mesmos arquivos. Pull requests não publicam releases. Releases existentes não são sobrescritas; incremente a versão para publicar outra. O workflow foi preparado, mas não executado neste ambiente; não há APK pré-compilado no ZIP. Não são necessários secrets.
3. Instale o APK debug gerado. Abra o aplicativo; na primeira execução ele cria e treina os pesos locais. Descreva sua ideia, peça uma sugestão, ajuste o tom e gere o prompt. Use Ensinar para corrigir o classificador. Exporte os pesos para fazer backup.
4. Para testar apenas o núcleo em um computador com JDK: `bash tests/run.sh`.
5. Para compilar localmente, instale o Gradle 8.13 e SDK 36, configure `ANDROID_HOME`/`local.properties` e rode `gradle :app:assembleDebug`. Não há Gradle wrapper incluído; o CI provisiona Gradle.

## Verificação offline no celular

Após instalar, ative modo avião e desligue Wi-Fi antes da primeira abertura. Aguarde o treinamento inicial, escreva uma ideia, use Sugerir tom com IA, escolha o tom correto e use Ensinar tom selecionado. Gere e copie o prompt, feche e abra o app e confirme que os pesos foram carregados. Exportação local funciona pelo seletor de arquivos; destinos em nuvem dependem do respectivo provedor. Flow é um serviço externo e não integra este APK.

## Limitações e próximas etapas

Esta versão é experimental. O teste local foi feito com javac/Java, não em Android. Não há SDK/Gradle neste ambiente, portanto não houve compilação do APK nem teste no Moto G60. Não implementa aceleração GPU, geração livre de texto, compreensão semântica ampla, treinamento de LLM, criação de imagens ou vídeos. A escolha da CPU simplifica a primeira prova de conceito; medir CPU, temperatura e latência no aparelho antes de considerar Vulkan/OpenCL. A rede é pequena e o dataset inicial também; os testes não demonstram precisão em situações reais amplas. Não existe garantia de que o Flow siga o prompt.

Próximos passos: corpus rotulado maior e separado em treino/validação/teste, histórico com replay dos exemplos personalizados, sugestões de campos por extração conservadora, suporte a personagens reutilizáveis e histórico de cenas, benchmark no Android, opção de desfazer treino. Avaliar se uma rede maior ou GPU traz ganho antes de aumentar o custo. A arquitetura é própria e pode ser ampliada sem depender de pesos externos.

## Distribuição alpha.4

O APK individual utiliza upload-artifact v7 (`archive: false`) e download-artifact v8. O job de publicação usa o token automático do GitHub com `contents: write`; não exige secrets adicionais. A assinatura continua debug: o runner pode gerar outra chave a cada execução, exigindo desinstalar a versão anterior (exporte os pesos antes). Uma chave de assinatura persistente será necessária para atualizações confiáveis. A publicação depende da compilação e verificação do APK e das permissões do repositório.
