package br.com.uaiprompt.ia.core;
import java.util.*;
public final class SeedData {
    // Original synthetic examples, not scraped or user history.
    public static final String[][] EXAMPLES={
        {"Mostre uma praça ao amanhecer", "Uma pessoa observa a paisagem", "A câmera mostra uma sala vazia", "Registro de uma rotina no mercado", "Apresente o cenário sem exageros", "Uma bicicleta encostada na parede", "Mostre o robô em repouso", "Cena cotidiana de uma caminhada", "Uma vista tranquila da janela", "Demonstração de um objeto sobre a mesa"},
        {"Uma piada de vizinho com final engraçado", "O médico conta uma piada e ri", "Dois amigos fazem uma brincadeira", "Humor absurdo com um robô", "Uma confusão cômica no mercado", "A personagem fica desconcertada com a piada", "Um mal-entendido divertido", "O papagaio faz uma resposta engraçada", "Uma situação de comédia", "A punchline provoca risadas"},
        {"Uma despedida triste e silenciosa", "A mulher chora de emoção", "Cena dramática de reencontro", "O personagem sente saudade", "Uma conversa com tensão emocional", "Um momento de perda e tristeza", "Expressão melancólica olhando a janela", "Uma decisão difícil com emoção", "O amigo está decepcionado", "Cena emocionante de esperança"},
        {"Dois personagens conversam no corredor", "O rapaz pergunta e o velho responde", "Diálogo entre médico e paciente", "A mulher diz bom dia e o homem responde", "Uma entrevista com perguntas e respostas", "Conversa casual entre vizinhos", "Os amigos discutem uma ideia em voz alta", "O robô fala com a criança", "Uma troca de falas sem movimento", "O personagem explica e o outro responde"},
        {"O ciclista pedala e faz uma curva", "O robô corre até a porta", "O cachorro pula e corre pelo jardim", "Uma perseguição de bicicleta", "O atleta salta sobre um obstáculo", "A personagem gira e sai caminhando depressa", "Movimentos rápidos durante uma corrida", "O carro passa e a câmera acompanha", "Uma sequência de movimentos intensos", "O pássaro voa e pousa no galho"}
    };
    public static float train(TinyModel m,int epochs){
        List<int[]> order=new ArrayList<>();for(int i=0;i<EXAMPLES.length;i++)for(int j=0;j<EXAMPLES[i].length;j++)order.add(new int[]{i,j});
        Random r=new Random(42);float mean=0;for(int e=0;e<epochs;e++){Collections.shuffle(order,r);mean=0;for(int[] id:order)mean+=m.train(EXAMPLES[id[0]][id[1]],id[0],0.12f);mean/=order.size();}return mean;
    }
}
