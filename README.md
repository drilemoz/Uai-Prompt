# Uai Prompt IA — 0.1.0-alpha.2

Protótipo Android de IA especializada na composição de prompts para Google Flow. Criado do zero, sem modelo pré-treinado, sem API, sem permissões de internet e sem bibliotecas de aprendizado de máquina.

## Correção alpha.2 — 15/12/2026

O primeiro workflow no GitHub passou nos testes do núcleo, mas falhou na instalação do SDK com `sdkmanager: command not found` (código 127). A alpha.2 configura o SDK por meio de `android-actions/setup-android@v4`, instala explicitamente a plataforma 36 e Build Tools 35.0.0, verifica os caminhos antes da compilação e habilita stacktrace do Gradle. A versão do aplicativo foi incrementada para alpha.2 (versionCode 2). O núcleo neural e o formato de pesos foram preservados. A configuração segue a documentação de https://github.com/android-actions/setup-android e https://developer.android.com/build/releases/agp-8-13-0-release-notes.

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
2. No GitHub, em Actions, execute `Testar e gerar APK`. O workflow testa o núcleo e gera o artefato `UaiPromptIA-debug` contendo o APK de depuração. O workflow foi preparado, mas não executado neste ambiente; não há APK pré-compilado no ZIP. Não são necessários secrets.
3. Instale o APK debug gerado. Abra o aplicativo; na primeira execução ele cria e treina os pesos locais. Descreva sua ideia, peça uma sugestão, ajuste o tom e gere o prompt. Use Ensinar para corrigir o classificador. Exporte os pesos para fazer backup.
4. Para testar apenas o núcleo em um computador com JDK: `bash tests/run.sh`.
5. Para compilar localmente, instale o Gradle 8.13 e SDK 36, configure `ANDROID_HOME`/`local.properties` e rode `gradle :app:assembleDebug`. Não há Gradle wrapper incluído; o CI provisiona Gradle.

## Limitações e próximas etapas

Esta versão é experimental. O teste local foi feito com javac/Java, não em Android. Não há SDK/Gradle neste ambiente, portanto não houve compilação do APK nem teste no Moto G60. Não implementa aceleração GPU, geração livre de texto, compreensão semântica ampla, treinamento de LLM, criação de imagens ou vídeos. A escolha da CPU simplifica a primeira prova de conceito; medir CPU, temperatura e latência no aparelho antes de considerar Vulkan/OpenCL. A rede é pequena e o dataset inicial também; os testes não demonstram precisão em situações reais amplas. Não existe garantia de que o Flow siga o prompt.

Próximos passos: corpus rotulado maior e separado em treino/validação/teste, histórico com replay dos exemplos personalizados, sugestões de campos por extração conservadora, suporte a personagens reutilizáveis e histórico de cenas, benchmark no Android, opção de desfazer treino. Avaliar se uma rede maior ou GPU traz ganho antes de aumentar o custo. A arquitetura é própria e pode ser ampliada sem depender de pesos externos.
