# Uai Prompt IA — 0.1.0-alpha.10

Protótipo Android de IA especializada na composição de prompts para Google Flow. Criado do zero, sem modelo pré-treinado, sem API, sem permissões de internet e sem bibliotecas de aprendizado de máquina.

## Novidades alpha.10 — 19/12/2026

Estúdio de takes e revisão de falantes, usando a mesma interface nativa e compositor direto da alpha.9.

### Estúdio de takes
Abra **Início → Estúdio de takes**. Defina uma vez o elenco, as vozes e o cenário compartilhados. Depois cole um roteiro com divisões explícitas:

```
TAKE 1: Pergunta
Ações: 0–7s: senhor asks. 7–8s: senhor waits.
Falas: senhor: Tudo bem, Louro?
Estado final: Both remain in their original positions, silent.

TAKE 2: Resposta
Ações: louro replies. Both laugh after the reply.
Falas: louro: Uai, tudo ótimo!
Estado final: Both laugh together.
```

Também aceita CLIPE, PARTE ou uma linha --- como divisão. Sem separadores, considera um único take. Não cria divisões no meio de falas nem tempos inventados. Se existir texto antes do primeiro cabeçalho TAKE, coloque esse conteúdo no perfil compartilhado ou marque-o explicitamente como take. Limites: 30 takes, 64 mil caracteres de roteiro, pacote de 180 mil caracteres. Um take pode ter campos específicos; caso sobreponham o perfil compartilhado, a revisão indica a mudança.

A geração inclui a imagem exata na primeira abertura, se selecionada; os takes seguintes exigem o último quadro aprovado anterior. O estado final informado de um take passa à abertura do seguinte, somente como estado inicial se não houver um próprio. As falas não se repetem entre takes. Cada take mantém o quadro conjunto obrigatório quando houver mais de um personagem. O gerador de vídeo pode interpretar instruções de modo diferente; o app não analisa imagens nem valida o vídeo produzido.

A tela permite selecionar o take, gerar todos, copiar individualmente, navegar anterior/próximo, copiar ou salvar o pacote TXT. Há um exemplo de dois takes do Louro. O rascunho é salvo localmente ao sair; até 12 projetos nomeados podem ser salvos, abertos, atualizados ou excluídos com confirmação. Os resultados são regenerados quando abrir um projeto; não há armazenamento de imagens nem nuvem.

### Central de legendas
- Durações-alvo de 4, 6, 8, 10, 12 e 16 segundos. Blocos longos ou sobrepostos ficam intactos, com aviso.
- Em Planejar, escolha o bloco que não tem falante e confirme manualmente um nome. O Flow recebe a identificação e a restrição de fala isolada, mantendo o tempo e o texto original. Se houver sobreposição explícita, não se força silêncio contraditório. Blocos já rotulados ou aparentemente com múltiplas falas exigem revisão do texto. A confirmação pertence à sessão/documento atual e não modifica a legenda.
- Na tela Resultado, gere diretamente o clipe anterior/próximo. A cópia e a exportação preservam a saída inteira.
- Imagens, quadrinhos, transcrição e descrição limitada continuam disponíveis.

Sem dependências novas ou Internet. Núcleo neural de 98.885 parâmetros, pesos, exemplos anteriores e workflow preservados. SDK 36, versionCode 10. Testes Java/CI/Release e análise sintática/XML aprovados; APK e interface em aparelho continuam pendentes neste ambiente sem SDK/Gradle.

## Novidades alpha.9 — 19/12/2026

Compositor de direção direta, conforme o prompt real enviado pelo usuário. A saída não possui cabeçalho de relatório ("PROMPT PARA FLOW", "Tom da cena", "Elenco" etc.) e começa com a instrução para usar a imagem fornecida como abertura exata. Há opção de texto sem imagem e de continuidade a partir do quadro anterior.

- Inglês, modo compacto, câmera automática e referência de imagem passam a ser as configurações iniciais; a interface permanece em português. As preferências são editáveis. O texto original e as falas não são traduzidos automaticamente. Os 15 exemplos internos receberam versões inglesas correspondentes dos campos descritivos, com falas originais preservadas. Quando o usuário altera um campo, seu texto é mantido, sem fingir tradução.
- Personagens rotulados aparecem diretamente como `nome: descrição`, em minúsculas; quando o nome também existe no campo Vozes, as descrições ficam no mesmo parágrafo. As falas mantêm o texto original.
- Se todos os intervalos com fala puderem ser associados inequivocamente por nome e verbo de fala, a fala aparece logo abaixo do trecho cronometrado correspondente. Se a associação não for clara, a sequência e as falas são mantidas na ordem original, sem inventar segundos. A revisão orienta como esclarecer.
- Se o texto já começar com a instrução reconhecível de um prompt pronto (em português ou inglês), ele é preservado em seu idioma original. Campos de edição separados são desconsiderados nesse modo, com aviso na revisão. Acrescenta-se a instrução de quadro final obrigatório sem duplicá-la quando já estiver presente.
- **Regra obrigatória:** na última imagem, se houver mais de um personagem, todos os originais devem aparecer juntos, sem substituição, recriação ou duplicação. O motor cita os nomes quando foram explicitamente rotulados. Câmera explícita prevalece durante a ação; o plano conjunto final é obrigatório. Em cena cronometrada, a abertura do plano final ocorre no último intervalo fornecido, sem criar tempos. Se alguém sai intencionalmente, ajuste a cena para permitir o enquadramento conjunto sem desfazer a ação.
- **Exemplo: senhor e Louro:** botão separado, sem alterar as 15 cenas de treinamento. A saída real preserva a fala em português, integra 0–7s e 7–8s, mantém Louro em silêncio, não inclui risadas, música, legendas ou diálogos extras e termina no plano conjunto. Veja EXEMPLO_PROMPT_ALPHA9.txt.
- Flow na central de legendas também usa o formato direto e quadro final obrigatório; demais formatos permanecem. Tempos relativos continuam preservados.

O aplicativo continua offline e o motor é determinístico. Não é um tradutor de texto livre, não inspeciona a imagem enviada ao Flow e não pode garantir que o gerador de vídeo respeite as diretrizes. O classificador e seus pesos não mudaram. SDK 36, versionCode 9 e workflow APK individual preservados. Testes passaram; compilação Android/inspeção visual real continuam pendentes neste ambiente sem SDK/Gradle.

## Novidades alpha.8 — 19/12/2026

Novo compositor local de prompts cinematográficos (PromptEngine v2), sobre a interface da alpha.7.

- **Gerar automaticamente:** usa o classificador de tom e organiza seções explicitamente identificadas no texto colado (Personagens, Vozes, Falas, Ações, Câmera, Estado inicial e Estado final). Também há um botão independente "Organizar roteiro colado". Campos preenchidos pelo usuário não são sobrescritos; seções conflitantes permanecem na ideia para revisão.
- **Vozes:** campo para timbre, sotaque, ritmo e expressão por personagem; os exemplos que falam incluem descrições de voz.
- **Falas:** indica a ordem dos rótulos reconhecidos sem repetir o texto falado. Falas sem rótulos claros não recebem identificação inventada. Em legenda, rótulos aparentes exigem confirmação.
- **Câmera:** automático, foco no falante visível a cada fala com plano conjunto final, ou plano contínuo. Uma câmera explicitamente descrita sempre prevalece. O enquadramento final não adiciona risadas nem falas por conta própria.
- **Continuidade:** opção de usar o último quadro aprovado como abertura exata; preserve identidades, roupas, posições, objetos, cenário e luz. O app não analisa imagens nem gera frames.
- **Formato:** Cinematográfico ou Compacto; instruções Português ou Inglês. Inglês traduz as instruções pré-programadas, não faz tradução automática dos textos digitados. Os diálogos permanecem no idioma original.
- **Resultado:** verificação de campos que merecem revisão, separada do prompt copiado; alteração de qualquer configuração torna o resultado anterior indisponível para cópia até nova geração.
- **Central de legendas:** mesmas opções para Flow, com tempos relativos originais, continuidade por clipe, texto literal. Imagens, quadrinhos, descrição limitada a 100 caracteres e transcrição continuam disponíveis. Pacotes extensos podem exigir modo compacto ou clipes individuais.

A composição acrescenta sugestões de interpretação, movimento e câmera sem inventar fatos. Não é um LLM, tradutor de texto livre, nem gerador de vídeo. Uma ideia vaga continua exigindo detalhes do usuário se for necessária fidelidade visual ou diálogo específico. As restrições são instruções ao modelo de vídeo e não garantem que ele as siga. O classificador, seus 98.885 parâmetros, formato de pesos, permissões e dependências permanecem iguais. A atualização mantém os índices de rascunho antigos, acrescenta voz e opções, e regenera resultados válidos do motor anterior. SDK 36, versão 0.1.0-alpha.8, versionCode 8 e workflow de APK individual mantidos.

Leia EXEMPLO_PROMPT_ALPHA8.txt para uma saída real do teste do motor. Testes do núcleo, novas opções, scripts de CI e release simulada passaram. A análise Java/XML passou; falta compilação e validação Android real, pois o ambiente não possui SDK/Gradle.

## Novidades alpha.7 — 19/12/2026

Redesign nativo leve sobre a alpha.6. Sistema visual compartilhado em `StudioUi.java`, tema escuro azul-marinho, destaque violeta/azul, cartões, ícones vetoriais nativos e navegação inferior persistente.

- **Início:** acesso à criação, detalhes da cena, central de legendas, exemplos e modelo local. O último prompt vem do rascunho real; não há histórico fictício.
- **Criar:** ideia livre, geração automática, exemplos, nova ideia, detalhes expansíveis e tom manual/treinamento.
- **Resultado:** cópia visível no início da tela; a cópia fica indisponível após alterações até gerar um novo prompt.
- **Modelo:** informações reais do classificador e importação/exportação dos pesos originais.
- **Central de legendas:** etapas Importar → Planejar → Criar → Resultado. A análise bem-sucedida leva ao planejamento; a geração bem-sucedida leva ao resultado. Ações de copiar, compartilhar e salvar ficam acima da prévia longa.

Nenhuma biblioteca, permissão de Internet, WebView, peso neural ou formato de arquivo novo foi adicionado. O motor Java foi preservado byte a byte. A referência visual gerada é conceitual: os menus implementados correspondem aos recursos existentes; gerenciamento de personagens e histórico de múltiplos prompts ainda não foram adicionados.

Versão 0.1.0-alpha.7, versionCode 7, SDK/target 36. Pipeline do APK individual preservado e teste simulado de release atualizado. Os testes do núcleo e scripts passaram; também foi feita análise sintática Java e XML. Ainda não houve compilação Android nem teste visual em aparelho/emulador.

## Novidades alpha.6 — 19/12/2026

A Central de legendas é uma nova tela Android nativa separada, que usa o motor Java puro `SubtitleEngine` (reutilizável futuramente no AL Studio). Não adiciona dependências, permissões ou parâmetros neurais.

1. Importe SRT, VTT ou TXT pelo seletor Android, ou cole o texto. UTF-8 e UTF-16 com BOM são aceitos. Blocos inválidos de legendas temporizadas são sinalizados e ignorados; revise a contagem antes de criar. A ordem é cronológica. As falas são mantidas, inclusive eventuais marcações originais.
2. Separe possíveis histórias por pausas de 2, 4, 8 ou 15 segundos; escolha Uma história só para unir. TXT sem tempos usa parágrafos como divisões (ou uma história única). A contagem é apenas uma sugestão heurística, não compreensão semântica.
3. Planeje clipes de 4, 8 ou 16 segundos. A divisão preserva blocos de legenda completos, sem duplicação; sobreposição ou fala longa pode ultrapassar a meta. O aplicativo indica esse caso. Os tempos no prompt Flow são relativos ao começo do trecho, não uma duração total. TXT não recebe tempos inventados.
4. Informe opcionalmente os detalhes visuais e do quadro anterior. Escolha estilo ultra-realista, 3D, cartoon ou quadrinhos. A classificação de tom automática utiliza os pesos locais existentes, com fallback neutro; o usuário pode selecionar o tom manualmente.
5. Gere prompt para Flow, imagem de referência 9:16, quadrinhos 9:16, descrição com hashtags (até 100 unidades UTF-16) ou transcrição. A descrição é um recorte do diálogo, não um título criativo. O idioma original é preservado; não há tradução ou reescrita generativa. Imagens e vídeos não são gerados nesta tela.
6. Gere um clipe ou um pacote completo da história para Flow, imagem ou quadrinhos. Copie, compartilhe texto por outro aplicativo ou exporte TXT. A tela guarda o trabalho em memória durante seu uso; salve o resultado antes de sair. Compartilhamento depende do app escolhido.

Limites de projeto para aparelhos simples: arquivo de até 256 KiB, 3.000 blocos, 4.096 caracteres por bloco; pacote de até 50 clipes e 100 mil caracteres; prévia de saída limitada a 12 mil caracteres, cópia/exportação completas. Leitura, análise e classificação em thread de trabalho; a atualização da lista é feita na interface. Não há bibliotecas de IA externas, GPU obrigatória ou download de modelos. O foco de hardware é Android 8+ com 2 GB de RAM, porém não há benchmark real nem garantia de desempenho nesses aparelhos. O minSdk original (24) foi mantido. Os 98.885 parâmetros e o formato de pesos .uai não mudaram. SDK 36 e pipeline de distribuição APK sem ZIP mantidos.

Testes Java ampliados em `tests/SubtitleTest.java`. A execução local utilizou o compilador interno do Java 21 com alvo Java 17, pois este ambiente não contém o executável javac nem o SDK Android. O GitHub usa JDK 17. Não houve build Android, instalação, publicação remota ou teste de interface.

## Novidades alpha.5

- Ao abrir pela primeira vez, o aplicativo prepara os pesos e apresenta um prompt completo de exemplo. A biblioteca oferece 15 cenas originais, três por categoria, com todos os campos editáveis.
- Geração automática: escreva a ideia e toque no botão; o classificador escolhe o tom se o escore atingir 55%, senão usa neutro. O compositor preserva os campos preenchidos e não inventa detalhes ausentes.
- Use **Nova ideia** para limpar os campos de exemplo antes de escrever uma cena independente. Próximo prompt percorre a biblioteca, mediante confirmação. Os campos, o último resultado, o tom e o índice da biblioteca são salvos localmente ao sair da tela. Após editar, gere novamente antes de copiar.
- Instalações novas treinam também com os exemplos da biblioteca. Pesos já salvos/importados são preservados; o botão de ensino permanece disponível. Não há geração livre de texto nem GPU nesta versão.
- SDK 36, workflow de APK individual e Release mantidos. APK ainda assinado em debug.

## Correção alpha.2 — 15/12/2026

O primeiro workflow no GitHub passou nos testes do núcleo, mas falhou na instalação do SDK com `sdkmanager: command not found` (código 127). A alpha.2 configura o SDK por meio de `android-actions/setup-android@v4`, instala explicitamente a plataforma 36 e Build Tools 35.0.0, verifica os caminhos antes da compilação e habilita stacktrace do Gradle. A versão do aplicativo foi incrementada para alpha.2 (versionCode 2). O núcleo neural e o formato de pesos foram preservados. A configuração segue a documentação de https://github.com/android-actions/setup-android e https://developer.android.com/build/releases/agp-8-13-0-release-notes.

## Correção alpha.3 — 15/12/2026

O log da execução 3 confirma: SDK 36 e Build Tools 35.0.0 válidos, núcleo aprovado e Gradle interrompido por HTTP 429 (Maven Central), durante resolução de dependências. O runner agora é ubuntu-24.04. A detecção usa os arquivos reais do SDK e não exige sdkmanager; setup-android só roda quando necessário. O espelho do Maven Central hospedado pelo Google Cloud é prioritário após Google Maven. O script tenta novamente apenas para falhas transitórias, com espera de 30 e 60 segundos e Maven Central direto na última tentativa. Não há desativação de TLS ou de verificações de assinatura. Versões Gradle/AGP/SDK mantidas. O CI verifica a assinatura do APK debug, ausência de permissão INTERNET e gera SHA-256 e logs.

Fonte do espelho: https://docs.cloud.google.com/docs/buildpacks/java?hl=pt. A rede neural e o formato dos pesos são idênticos à alpha.2. Testes locais do núcleo e simulações de CI passaram; a resolução remota e a compilação Android real ainda não foram executadas neste ambiente.

## O que existe nesta versão

- Rede MLP própria, 1.024 entradas (hash de palavras e pares de palavras), 96 neurônios ocultos tanh, cinco saídas softmax: neutro, humor, drama, diálogo, ação. 98.885 pesos e vieses treináveis em FP32, inicializados aleatoriamente. Não é um Transformer nem um modelo generativo de linguagem.
- Treinamento inicial no próprio aparelho, a partir de 50 exemplos sintéticos escritos para o projeto; 35 épocas com SGD, seguidas de 15 épocas sobre as 15 cenas completas da biblioteca nas instalações novas. As operações são feitas em Java na CPU em uma thread separada.
- Botão para sugerir tom; abaixo de 55% de escore mantém a escolha atual. Escore não calibrado, não é garantia de precisão. O usuário pode escolher manualmente o tom.
- Botão Ensinar tom selecionado: treina os pesos reais, com uma época de revisão da base inicial e 12 passos no exemplo do usuário; salva o modelo atualizado localmente. Não modifica o texto do usuário. O histórico de exemplos personalizados não é armazenado separadamente nesta versão; treinamentos sucessivos podem esquecer exemplos antigos.
- Compositor determinístico de prompts: ideia livre, estado inicial, personagens, cenário, ações em ordem, falas exatas, câmera e estado final. Mantém campos preenchidos literalmente; não cria detalhes faltantes. Não interpreta automaticamente uma ideia livre em todos os campos, não verifica contradições semânticas, não analisa imagens nem valida o resultado do Flow.
- Regras para continuidade, não inventar ações/falas, não acrescentar música e não introduzir duração total ou orientação. O texto digitado é preservado, inclusive se houver instruções contraditórias nele; o usuário deve corrigir essas inconsistências.
- Copiar prompt, importar/exportar pesos `.uai` pelo seletor de arquivos do Android. Arquivo de 395.556 bytes (16 de cabeçalho e 395.540 de parâmetros), com checagem de formato, tamanho e pesos finitos. O formato não é GGUF/ONNX. Sem execução de código importado.

## Como testar

1. Abra o projeto no Android Studio com JDK 17, Android SDK 36 e Gradle 8.13 (plugin Android 8.13.2). Ou envie **o conteúdo completo da pasta** para a raiz de um repositório GitHub, incluindo `.github`.
2. No GitHub, em Actions, execute `Testar e gerar APK`. O workflow testa o núcleo e gera os artefatos individuais `UaiPromptIA.apk` e `UaiPromptIA.apk.sha256`, sem ZIP. Os logs são disponibilizados separadamente. Na branch padrão, a execução também publica uma pré-release `v0.1.0-alpha.10` com os mesmos arquivos. Pull requests não publicam releases. Releases existentes não são sobrescritas; incremente a versão para publicar outra. O workflow foi preparado, mas não executado neste ambiente; não há APK pré-compilado no ZIP. Não são necessários secrets.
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

## 0.1.0-alpha.11 — técnicas oficiais dos geradores de vídeo
Selecione Flow/Veo (padrão), Seedance 2.x, Kling, Runway Gen-4 ou Sora 2 antes de gerar.
O perfil muda a estrutura, o foco em movimento, o tratamento do diálogo e instruções geradas; as falas e os intervalos do roteiro não são reescritos.
Disponível também no Estúdio de takes e na Central de legendas. Projetos antigos continuam abrindo com o perfil Flow.
Em Modelo > Técnicas de vídeo, consulte os guias oficiais. Consulte TECNICAS-DE-VIDEO.md para o mapa das fontes, técnicas, vocabulário e limitações.
Não há conexão a APIs de vídeo, download de modelos ou permissões novas. No Runway Gen-4, use o texto de fala como roteiro e confira o áudio separadamente.
Amostras da geração real dos cinco perfis para a mesma cena do senhor e do Louro: EXEMPLOS-PERFIS.txt.

## 0.1.0-alpha.12 — interface compacta e tema claro
- Em **Modelo > Aparência**, escolha Claro ou Escuro. Escuro continua sendo o padrão; a preferência é local e vale para as três atividades.
- Botões agrupados em grades adaptativas de uma, duas ou três colunas: organização e exemplos, tom, cópia/edição, confirmação de falante, avanço, geração de clipe/pacote, operações de resultado, projetos e backup.
- A largura real e o tamanho do texto determinam quantas ações cabem na linha. Os botões podem quebrar texto e mantêm alvos de toque de no mínimo 48 dp. As ações principais isoladas continuam em largura total.
- Guias dos modelos de vídeo ficam em uma grade compacta; tocar no nome abre a técnica correspondente e permite consultar o guia oficial.
- Os componentes nativos e os diálogos usam as cores do tema escolhido. A troca no Modelo preserva o rascunho e o prompt atual e recarrega os pesos locais já salvos.
- Motor de geração, formatos de projeto, classificadores, SDK 36 e fluxo de APK individual permanecem inalterados.

## 0.1.0-alpha.13 — assinatura permanente
Em Settings > Secrets and variables > Actions, crie os quatro repository secrets: KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD. Use os valores do JSON de assinatura entregue separadamente; nunca envie o JSON ou keystore ao repositório. Guarde cópias privadas. Para versões publicadas, mantenha a mesma chave. Pull requests compilam debug sem secrets; demais builds exigem assinatura release e falham se faltarem secrets. O APK e SHA-256 continuam individuais. A primeira migração de debug para release pode exigir desinstalação; exporte seus dados antes. Para máxima privacidade, gere a chave localmente em vez de usar uma chave entregue pelo chat.
