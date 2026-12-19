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
    /** Human-authored English equivalents of built-in example fields. User-edited content is not silently translated. */
    private static final String[][] EN={
        {"A doctor makes a joke with a patient in the corridor.","Both are standing near the entrance.","médico: Adult doctor in a white coat.\npaciente: Adult patient in a blue blouse.","Brazilian hospital corridor with soft white lighting.","The doctor asks if she is feeling well. She responds. He jokes and laughs. She turns toward the exit and walks away bewildered.","Stable medium shot following the exit.","The patient walks out through the entrance; the doctor remains in the corridor.","médico: Natural relaxed adult male voice, Brazilian Portuguese.\npaciente: Calm adult female voice, Brazilian Portuguese."},
        {"A robot mistakes a potted plant for a colleague.","The robot stands next to the pot.","robô: Small white metal robot with a blue visor.","Bright office with a flowerpot on a table.","The robot greets the plant, waits for an answer and tilts its head in confusion.","Fixed medium shot.","The robot stares at the pot with a confused expression.","robô: Clear friendly synthetic voice with a slight Minas Gerais accent; keep the same timbre and pace."},
        {"Two friends make a joke about coffee.","Both are sitting at the table.","primeiro: Adult man wearing a plaid shirt.\nsegundo: Adult man wearing a gray T-shirt.","Simple countryside bar in natural light.","The first looks at the empty cup and asks a question. The second replies. Both laugh only at the end.","Two-shot.","Both remain seated, laughing.","primeiro: Natural adult male voice, rural Minas Gerais accent.\nsegundo: Cheerful adult male voice, rural Minas Gerais accent."},
        {"A peaceful square at dawn.","The square is empty.","","Tree-lined square with wooden benches and gentle dawn lighting.","Leaves sway gently in the wind.","Fixed wide shot.","The square remains empty and quiet.",""},
        {"A bicycle resting beside a porch.","The bicycle is leaning against the wall.","","Porch of a simple house, blue bicycle and afternoon lighting.","The camera slowly reveals the bicycle and the porch.","Gentle lateral move.","The bicycle remains in the same position.",""},
        {"An everyday coffee-making scene.","An empty cup is on the table.","Adult wearing a light-colored T-shirt.","Simple kitchen illuminated by the window.","The person pours coffee into the cup and sets the flask on the table.","Close-up of hands and cup.","The full cup remains on the table.",""},
        {"An emotional farewell between friends.","The friends stand near a door.","Two adults in casual clothing.","Living room with soft morning lighting.","They embrace silently, separate and one heads toward the door.","Medium shot without cuts.","One friend stands by the door and the other remains in the room.",""},
        {"A woman feels nostalgic while looking at a photograph.","She is seated holding the photograph.","Adult woman wearing a beige sweater.","Quiet bedroom with soft natural lighting.","She looks at the photo, smiles subtly and takes a deep breath.","Slow push-in toward her face.","She remains seated holding the photograph.",""},
        {"An emotional reunion after a trip.","Two people spot each other from a distance.","Two adults, one carrying a blue backpack.","Bus station arrival area in daylight.","They walk toward each other and embrace emotionally.","Wide shot following the reunion.","They remain embraced.",""},
        {"Two neighbors talk about the weather.","The neighbors stand in front of the gate.","Two adults in casual clothes.","Brazilian residential street on a cloudy morning.","One person looks at the sky and asks a question. The other answers.","Medium shot with both visible.","Both remain in front of the gate.","vizinho: Casual adult voice.\nvizinha: Clear natural adult voice."},
        {"A robot explains how a solar installation works.","The robot is next to a small demonstration panel.","robô: White robot with blue visor.\nvisitante: Adult visitor.","Well-lit science fair.","The visitor asks a question. The robot points to the panel and replies.","Fixed two-shot.","Both remain in front of the panel.","visitante: Curious adult voice.\nrobô: Clear synthetic voice with an instructive pace."},
        {"Two cyclists talk during a break.","The cyclists have stopped beside their bicycles.","Two adults wearing helmets and cycling clothes.","Rest area away from traffic in natural light.","One cyclist asks about the next stop. The other replies.","Stable medium shot.","Both remain beside the bicycles.","ciclista 1: Calm adult voice.\nciclista 2: Natural adult voice."},
        {"A cyclist rides along a bike path and turns.","The cyclist is already riding.","Adult cyclist with helmet and blue bicycle.","Empty bike path in a park with morning lighting.","The cyclist maintains a moderate speed, takes a gentle turn and continues riding.","Stable lateral tracking shot.","The cyclist continues along the route.",""},
        {"A dog runs and plays in the garden.","The dog stands next to the grass.","Adult caramel-colored dog.","Fenced garden with natural light.","The dog chases a ball, stops next to it and wags its tail.","Wide shot following the movement.","The dog remains next to the ball.",""},
        {"A bird flies and lands on a branch.","The bird is already flying.","Small green-feathered bird.","Tree in a garden with soft lighting.","The bird approaches the branch, lands and folds its wings.","Smooth tracking shot until landing.","The bird remains perched on the branch.",""}
    };
    static String englishField(String raw,int field){
        if(raw==null||raw.isEmpty())return raw==null?"":raw;
        int col=field<5?field:field==6?5:field==7?6:7;
        for(int i=0;i<DATA.length;i++){
            String original=field==8?VOICES[i]:DATA[i][field+1];
            if(raw.equals(original))return EN[i][col];
        }
        return raw;
    }
    public static PromptEngine.Scene louro(){
        PromptEngine.Scene s=new PromptEngine.Scene();
        s.people="senhor: Elderly man wearing a straw hat and blue plaid shirt.\nlouro: Green parrot with yellow and blue feathers on his head.";
        s.voices="senhor: Deep, slightly raspy voice with a natural Minas Gerais accent.";
        s.location="Preserve the sunset lighting.";
        s.actions="0–7s: Cut to a close-up of the senhor's face as he asks:\n7–8s: The senhor closes his mouth and waits for the answer.";
        s.dialogue="senhor: Ô Louro, a vizinha agora tá fitness, só come salada... que que cê acha?";
        s.end="No laughter yet." ;
        return s;
    }
    public static int size(){return DATA.length;}
    public static int tone(int i){return Integer.parseInt(DATA[i][0]);}
    public static PromptEngine.Scene scene(int i){String[] a=DATA[i];PromptEngine.Scene s=new PromptEngine.Scene();s.idea=a[1];s.initial=a[2];s.people=a[3];s.location=a[4];s.actions=a[5];s.dialogue=a[6];s.camera=a[7];s.end=a[8];s.voices=VOICES[i];return s;}
    public static void train(TinyModel m,int epochs){for(int e=0;e<epochs;e++)for(int i=0;i<size();i++)m.train(scene(i).classifierText(),tone(i),.08f);}
    /** Low scores do not justify imposing a tone; neutral is the fallback. */
    public static int automaticTone(TinyModel m,PromptEngine.Scene s){float[] p=m.predict(s.classifierText());int k=TinyModel.best(p);return p[k]>=.55f?k:0;}
}
