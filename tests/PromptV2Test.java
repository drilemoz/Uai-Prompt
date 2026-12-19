import br.com.uaiprompt.ia.core.*;
import java.util.*;
public final class PromptV2Test{
    static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    static int count(String value,String needle){int n=0,p=0;while((p=value.indexOf(needle,p))>=0){n++;p+=needle.length();}return n;}
    public static void main(String[] args){
        PromptEngine.Scene s=new PromptEngine.Scene();
        s.idea="Uma conversa na varanda";s.initial="Velho à esquerda; rapaz à direita.";
        s.people="velho: camisa xadrez; rapaz: camisa bege.";s.voices="velho: voz grave mineira; rapaz: voz calma.";
        s.location="Varanda rural com pôr do sol.";s.actions="0–3 s: pergunta. 3–7 s: resposta. No final, os dois riem.";
        s.dialogue="velho: Uai, cadê o café?\nrapaz: Tá na garrafa!\nvelho: Ah, sô!";s.end="Os dois permanecem sentados e rindo.";
        PromptEngine.Options cinema=new PromptEngine.Options(false,false,1,true);
        String pt=PromptEngine.render(s,1,cinema);
        for(String v:new String[]{s.idea,s.initial,s.people,s.voices,s.location,s.actions,s.dialogue,s.end})check(pt.contains(v),"fonte literal");
        check(pt.contains("velho → rapaz → velho")&&pt.contains("enquadre seu rosto")&&pt.contains("plano conjunto"),"ordem e câmera");
        check(pt.contains("último quadro aprovado como quadro inicial exato")&&pt.contains("Não duplique")&&pt.contains("Não acrescente música"),"continuidade e restrições");
        check(count(pt,"Uai, cadê o café?")==1&&count(pt,"Tá na garrafa!")==1,"fala copiada somente uma vez");
        check(!pt.contains("9:16")&&!pt.contains("10 segundos"),"Flow sem duração total/orientação não solicitadas");
        String en=PromptEngine.render(s,1,new PromptEngine.Options(true,false,1,true));
        check(PromptEngine.isVideoPrompt(en)&&en.startsWith("PROMPT FOR FLOW")&&en.contains("Speaking order")&&en.contains(s.dialogue)&&en.contains(s.voices)&&en.contains("Do not add music"),"instruções em inglês e conteúdo original");
        String compact=PromptEngine.render(s,1,new PromptEngine.Options(false,true,1,true));
        check(compact.length()<pt.length()&&compact.contains(s.dialogue)&&compact.contains(s.end)&&compact.contains(s.actions),"compacto sem cortar fatos");
        s.camera="Plano médio fixo, sem cortes.";
        String fixed=PromptEngine.render(s,1,cinema);
        check(fixed.contains(s.camera)&&!fixed.contains("enquadre seu rosto")&&!fixed.contains("volte ao plano conjunto"),"câmera explícita prevalece");
        check(PromptEngine.review(s,cinema).stream().anyMatch(t->t.contains("prevalece")),"aviso de configuração");
        PromptEngine.Scene ambiguous=new PromptEngine.Scene();ambiguous.idea="Conversa";ambiguous.dialogue="Não sei quem disse.\nEu falei: tudo bem.";
        String raw=PromptEngine.render(ambiguous,3);
        check(raw.contains(ambiguous.dialogue)&&!raw.contains("Ordem de fala")&&raw.contains("sem identificação inequívoca"),"falante não inventado");
        PromptEngine.Scene noSpeech=new PromptEngine.Scene();noSpeech.idea="Uma bicicleta azul no jardim";
        String empty=PromptEngine.render(noSpeech,0);
        check(!empty.contains("Diálogos exatos")&&!empty.contains("Ordem de fala")&&!empty.contains("velho:"),"não inventa fala ou personagens");
        PromptEngine.Scene pasted=new PromptEngine.Scene();
        pasted.idea="Dois vizinhos conversam.\nPersonagens: rapaz de chapéu\nVozes: rapaz: voz calma\nFalas:\nrapaz: Bom dia!\nvelho: Tudo bem?\nAções: sentados, conversam.\nCâmera: plano conjunto\nEstado final: ambos sentados.";
        PromptEngine.Scene parsed=PromptEngine.organize(pasted);
        check(parsed!=pasted&&parsed.idea.equals("Dois vizinhos conversam.")&&parsed.people.equals("rapaz de chapéu")&&parsed.voices.equals("rapaz: voz calma")&&parsed.dialogue.equals("rapaz: Bom dia!\nvelho: Tudo bem?"),"organização de seções sem reescrita");
        check(parsed.actions.equals("sentados, conversam.")&&parsed.camera.equals("plano conjunto")&&parsed.end.equals("ambos sentados."),"seções de continuidade/ações");
        check(count(PromptEngine.render(parsed,1),"Bom dia!")==1,"organizar sem duplicar falas");
        pasted.people="Pessoa confirmada";PromptEngine.Scene collision=PromptEngine.organize(pasted);
        check(collision.people.equals("Pessoa confirmada")&&collision.idea.contains("Personagens: rapaz de chapéu"),"não sobrescrever campo já preenchido");
        check(PromptEngine.organize(noSpeech)==noSpeech,"não altera ideia livre");
        for(int i=0;i<PromptLibrary.size();i++){
            PromptEngine.Scene e=PromptLibrary.scene(i);String p=PromptEngine.render(e,PromptLibrary.tone(i));if(!e.voices.isEmpty())check(p.contains(e.voices),"voz de exemplo");
        }
        String subs="1\n00:00:10,000 --> 00:00:11,500\nvelho: Bom dia!\n\n2\n00:00:12,000 --> 00:00:13,000\nrapaz: Uai!";
        SubtitleEngine.Segment clip=SubtitleEngine.stories(SubtitleEngine.parse(subs),4000).get(0);
        String sub=SubtitleEngine.render(clip,1,1,0,1,"Varanda original",new PromptEngine.Options(true,false,1,false));
        check(sub.contains("PROMPT FOR FLOW")&&sub.contains("3D animation")&&sub.contains("[00:00:00.000 – 00:00:01.500]")&&sub.contains("CONTINUITY")&&sub.contains("velho: Bom dia!")&&sub.contains("rapaz: Uai!")&&sub.contains("confirm speakers"),"legendas: novas opções, tempos e confirmação");
        check(count(sub,"Bom dia!")==1,"legenda não repete fala");
        System.out.println("PASS: composição cinematográfica/compacta PT/EN, falas literais, ordem de vozes, câmera, continuidade, revisão, organização de roteiro e legendas.");
        System.out.println("\nEXEMPLO DE SAÍDA (PT):\n"+pt);
    }
}
