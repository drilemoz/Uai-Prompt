package br.com.uaiprompt.ia.core;

/** Original fictional examples. Each call returns a fresh, editable scene. */
public final class PromptLibrary {
    private PromptLibrary() {}
    private static final String[][] DATA={
        {"1","O médico faz uma brincadeira com a paciente no corredor.","Os dois estão parados perto da entrada.","Médico adulto de jaleco branco; paciente adulta de blusa azul.","Corredor de hospital brasileiro, iluminação branca suave.","O médico pergunta se ela está boa. Ela responde. Ele faz uma brincadeira e ri. Ela vira em direção à saída e vai embora desconcertada.","Médico: Você está boa?\nPaciente: Estou.\nMédico: Pode ir embora então, você já tá curada.","Plano médio estável, acompanhando a saída.","A paciente sai pela entrada; o médico permanece no corredor."},
        {"1","Um robô confunde um vaso de planta com um colega de trabalho.","O robô está ao lado do vaso.","Pequeno robô de metal branco com visor azul.","Escritório claro com um vaso sobre a mesa.","O robô cumprimenta a planta, aguarda uma resposta e inclina a cabeça, confuso.","Robô: Uai, hoje você tá calado, hein?","Plano médio fixo.","O robô encara o vaso com expressão confusa."},
        {"1","Dois amigos fazem uma piada sobre café.","Ambos estão sentados à mesa.","Dois homens adultos, um de camisa xadrez e outro de camiseta cinza.","Boteco simples do interior, luz natural.","O primeiro olha para a xícara vazia, faz uma pergunta e o segundo responde. Os dois riem apenas no final.","Primeiro: Cadê o café?\nSegundo: Uai, você bebeu tudo!","Plano conjunto.","Os dois permanecem sentados, rindo."},
        {"0","Uma praça tranquila ao amanhecer.","A praça está vazia.","","Praça arborizada, bancos de madeira e luz suave do amanhecer.","As folhas balançam levemente ao vento.","","Plano aberto fixo.","A praça continua vazia e tranquila."},
        {"0","Uma bicicleta descansando junto à varanda.","A bicicleta está apoiada na parede.","","Varanda de casa simples, bicicleta azul e luz da tarde.","A câmera revela lentamente a bicicleta e a varanda.","","Movimento lateral suave.","A bicicleta permanece apoiada no mesmo lugar."},
        {"0","Uma cena cotidiana de preparo de café.","A xícara vazia está sobre a mesa.","Uma pessoa adulta com camiseta clara.","Cozinha simples iluminada pela janela.","A pessoa serve café na xícara e coloca a garrafa sobre a mesa.","","Plano de detalhe das mãos e da xícara.","A xícara cheia permanece na mesa."},
        {"2","Uma despedida emocionada entre amigos.","Os amigos estão perto de uma porta.","Dois adultos com roupas casuais.","Sala de uma casa, luz suave da manhã.","Eles se abraçam em silêncio, se afastam e um deles segue para a porta.","","Plano médio, sem cortes.","Um amigo está junto à porta e o outro permanece na sala."},
        {"2","Uma mulher sente saudade ao olhar uma fotografia.","Ela está sentada com a fotografia nas mãos.","Mulher adulta com suéter bege.","Quarto tranquilo, iluminação natural suave.","Ela observa a fotografia, sorri discretamente e respira fundo.","","Aproximação lenta do rosto.","Ela continua sentada segurando a fotografia."},
        {"2","Um reencontro emocionante depois de uma viagem.","Duas pessoas se avistam à distância.","Dois adultos, um com mochila azul.","Área de chegada de uma rodoviária, luz diurna.","Eles caminham um até o outro e se abraçam com emoção.","","Plano conjunto acompanhando o encontro.","Os dois permanecem abraçados."},
        {"3","Dois vizinhos conversam sobre o tempo.","Os vizinhos estão em frente ao portão.","Duas pessoas adultas com roupas casuais.","Rua residencial brasileira, manhã nublada.","Uma pessoa olha para o céu e pergunta. A outra responde.","Vizinho: Será que chove hoje?\nVizinha: Parece que sim.","Plano médio com ambos visíveis.","Os dois continuam diante do portão."},
        {"3","Um robô explica como funciona uma planta solar.","O robô está ao lado de um pequeno painel demonstrativo.","Robô branco com visor azul; visitante adulto.","Feira de ciência, ambiente claro.","O visitante faz uma pergunta. O robô aponta para o painel e responde.","Visitante: De onde vem a energia?\nRobô: Da luz do Sol.","Plano conjunto fixo.","Ambos permanecem diante do painel."},
        {"3","Uma conversa entre dois ciclistas durante uma pausa.","Os ciclistas estão parados ao lado das bicicletas.","Dois adultos com capacetes e roupas de ciclismo.","Área de descanso afastada do trânsito, luz natural.","Um ciclista pergunta sobre a próxima parada. O outro responde.","Ciclista 1: Vamos descansar mais um pouco?\nCiclista 2: Vamos sim.","Plano médio estável.","Os dois permanecem ao lado das bicicletas."},
        {"4","Um ciclista pedala por uma ciclovia e faz uma curva.","O ciclista já está pedalando.","Ciclista adulto com capacete, bicicleta azul.","Ciclovia vazia em um parque, luz da manhã.","Ele mantém velocidade moderada, faz uma curva suave e continua pedalando.","","Acompanhamento lateral estável.","O ciclista continua no percurso."},
        {"4","Um cachorro corre e brinca no jardim.","O cachorro está parado junto à grama.","Cachorro caramelo adulto.","Jardim cercado, luz natural.","Ele corre atrás de uma bola, para junto dela e abana a cauda.","","Plano aberto acompanhando o movimento.","O cachorro permanece junto à bola."},
        {"4","Um pássaro voa e pousa em um galho.","O pássaro está em voo.","Pequeno pássaro de plumagem verde.","Árvore em um jardim, luz suave.","O pássaro aproxima-se do galho, pousa e recolhe as asas.","","Acompanhamento suave até o pouso.","O pássaro permanece pousado no galho."}
    };
    private static final String[] VOICES={
        "Médico: voz masculina adulta, natural e descontraída. Paciente: voz feminina adulta, tranquila. Ambos com português brasileiro.",
        "Robô: voz sintética clara, amigável, com leve sotaque mineiro; mantenha timbre e ritmo constantes.",
        "Primeiro: voz masculina adulta, natural, sotaque do interior de Minas. Segundo: voz masculina adulta, bem-humorada, sotaque do interior de Minas.",
        "","","","","","",
        "Vizinho: voz adulta, casual. Vizinha: voz adulta, natural e clara.",
        "Visitante: voz adulta curiosa. Robô: voz sintética clara, ritmo didático.",
        "Ciclista 1: voz adulta, ritmo tranquilo. Ciclista 2: voz adulta, natural.",
        "","",""
    };
    public static int size(){return DATA.length;}
    public static int tone(int i){return Integer.parseInt(DATA[i][0]);}
    public static PromptEngine.Scene scene(int i){String[] a=DATA[i];PromptEngine.Scene s=new PromptEngine.Scene();s.idea=a[1];s.initial=a[2];s.people=a[3];s.location=a[4];s.actions=a[5];s.dialogue=a[6];s.camera=a[7];s.end=a[8];s.voices=VOICES[i];return s;}
    public static void train(TinyModel m,int epochs){for(int e=0;e<epochs;e++)for(int i=0;i<size();i++)m.train(scene(i).classifierText(),tone(i),.08f);}
    /** Low scores do not justify imposing a tone; neutral is the fallback. */
    public static int automaticTone(TinyModel m,PromptEngine.Scene s){float[] p=m.predict(s.classifierText());int k=TinyModel.best(p);return p[k]>=.55f?k:0;}
}
