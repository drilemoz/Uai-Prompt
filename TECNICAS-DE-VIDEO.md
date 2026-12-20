# Uai Prompt IA — biblioteca de técnicas de vídeo
Revisão: 19/12/2026. Os perfis implementam recomendações editoriais locais; não executam modelos remotos nem reproduzem seus recursos de API. As técnicas são adaptações, não transcrições dos guias.

## Perfis, fontes e aplicações

### Flow / Veo (padrão)
- [Google DeepMind — guia de prompts Veo 3](https://deepmind.google/models/veo/prompt-guide/)
- [Google Cloud — anatomia do prompt de vídeo (Gemini Omni Flash / Veo)](https://docs.cloud.google.com/gemini/platform/models/video/video-gen-prompt-guide)
- [Google Flow — criação com quadros iniciais e finais](https://support.google.com/flow/answer/16353334)
- [Google Cloud — guia Veo 3.1](https://cloud.google.com/blog/products/ai-machine-learning/ultimate-prompting-guide-for-veo-3-1)

Estratégia: identidade visual, ação específica, contexto, luz, enquadramento, fala e restrições de áudio. Com quadros fornecidos, descreva a transição entre eles. A abertura literal, os tempos fornecidos e o último plano conjunto permanecem no formato direto do aplicativo. Proporção e duração total são configuradas no Flow, não adicionadas pelo compositor.

### Seedance 2.x
- [BytePlus ModelArk — Dreamina-Seedance 2.0](https://docs.byteplus.com/en/docs/modelark/seedance-2-0-prompt-guide?redirect=1)
- [BytePlus ModelArk — técnicas Seedance 2.5](https://docs.byteplus.com/en/docs/ModelArk/seedance-2-5)

Estratégia: sujeito e movimento concretos, composição visual preservada, sequência de ações em ordem, câmera e áudio. O perfil usa a sequência informada e associa falas aos intervalos somente se houver correspondência inequívoca. Compacto reduz instruções geradas sem cortar texto do usuário. Se usar referências multimodais, identifique cada mídia e o elemento que deve ser preservado na própria plataforma; o compositor atual não anexa mídias nem presume a existência de etiquetas @Image, @Video ou @Audio.

### Kling
- [Kling AI — Image-to-Video Guide](https://kling.ai/quickstart/image-to-video-guide)
- [Kling AI — elementos e consistência no VIDEO 3.0](https://kling.ai/quickstart/klingai-video-3-model-user-guide)
- [Kling AI — keyframes no 4.0](https://kling.ai/quickstart/kling-4-model-user-guide)

Estratégia: destacar a pessoa/objeto que se move, o movimento visível e o movimento da câmera. Quando houver referência inicial, preservar características visuais e focar no que muda. Ações sem fala vêm antes dos detalhes estáticos. Quadros-chave e vinculação de elementos/vozes dependem do modo utilizado; configure-os no serviço, quando disponível.

### Runway Gen-4
- [Runway — Gen-4 Video Prompting Guide](https://help.runwayml.com/hc/en-us/articles/39789879462419-Gen-4-Video-Prompting-Guide)
- [Runway — Creating with Gen-4 Video](https://help.runwayml.com/hc/en-us/articles/37327109429011-Creating-with-Gen-4-Video)

Estratégia: movimento antes de detalhes estáticos, descrição afirmativa do quadro desejado (anatomia consistente, elenco original), enquadramento final claro, menor complexidade. A opção Compacto não acrescenta uma instrução genérica de tom se o movimento já estiver descrito. Não remove as falas do roteiro: o Gen-4 é o perfil visual, portanto prepare áudio e sincronização separadamente e confira os recursos do painel utilizado. A preferência do aplicativo por ausência de música e legendas permanece explícita.

### Sora 2
- [OpenAI Cookbook — Sora 2 Prompting Guide](https://developers.openai.com/cookbook/examples/sora/sora2_prompting_guide)

Estratégia: enquadramento, ações simples, luz e ritmo, turnos de diálogo com rótulos inequívocos. Quando não existem tempos associáveis à fala, o diálogo é um bloco separado das ações. Com intervalos explícitos e falante claro, o compositor mantém a fala no bloco temporal para preservar a relação original. O texto original da fala é mantido. O perfil não pressupõe que o produto esteja disponível em uma conta ou região.

## Procedimento de uso para reduzir retrabalho

1. Se usar imagem inicial, envie o quadro aprovado na plataforma de vídeo (selecionar a caixa no Uai apenas muda o texto).
2. Informe nome estável, roupa, posição e voz de cada personagem e as falas literais, uma por linha. Informe tempos apenas se tiver decidido os intervalos.
3. No fim de uma cena com mais de um personagem, prefira abrir o enquadramento para os personagens originais juntos; quando a ferramenta aceitar, use um quadro final de referência com essa composição.
4. Para continuar, extraia o último quadro que realmente contém os personagens corretos. Não use uma imagem na qual já houve troca de rosto ou personagem.
5. Se a câmera ou fala falhar, reduza os movimentos concorrentes e divida o roteiro em takes com uma ação principal. Revise um elemento de cada vez.
6. Compare os resultados com o mesmo roteiro e a mesma referência. O prompt é uma instrução, não uma garantia de execução.

## Vocabulário de câmera (seleção manual no campo Câmera)
- Close-up: aproxima o rosto/objeto, útil para fala ou reação.
- Medium shot: mostra parte do corpo e os gestos.
- Two-shot: enquadra dois personagens juntos.
- Wide/group shot: abre para o elenco e o ambiente.
- Locked-off shot: câmera fixa.
- Slow push-in: aproximação gradual.
- Pan: giro horizontal da câmera.
- Pull back / widen: abre o enquadramento preservando a composição.

Os termos são opções, não movimentos inseridos automaticamente. Um corte ou movimento explícito do roteiro continua prevalecendo durante a ação; a política do Uai exige o quadro conjunto no final quando houver vários personagens.

## Limites
O motor de prompts é determinístico e offline. Não traduz descrições livres, não inventa diálogos, não interpreta automaticamente a imagem e não chama geradores. Um prompt já pronto colado é preservado; para adaptação estrutural, separe em campos. A confiança de aderência às instruções, áudio, continuidade e funcionalidades varia por modelo e plataforma. Testes de vídeo exigem ferramentas externas.
