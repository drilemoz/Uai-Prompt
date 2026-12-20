import br.com.uaiprompt.ia.core.*;
import java.util.*;
public final class TakePlannerTest{
    static void check(boolean ok,String reason){if(!ok)throw new AssertionError(reason);}
    static void reject(Runnable r){try{r.run();throw new AssertionError("Entrada inválida aceita");}catch(IllegalArgumentException expected){}}
    static int count(String text,String needle){int n=0,p=0;while((p=text.indexOf(needle,p))>=0){n++;p+=needle.length();}return n;}
    public static void main(String[] args){
        String script="TAKE 1: Pergunta\nAções: 0–7s: senhor asks.\n7–8s: senhor waits.\nFalas: senhor: Tudo bem, Louro?\nEstado final: Both wait in their original positions. No laughter yet.\n\nTAKE 2: Resposta\nAções: louro replies; then both laugh.\nFalas: louro: Uai, tudo ótimo!\nEstado final: Both remain laughing.";
        List<TakePlanner.Take> takes=TakePlanner.parse(script);
        check(takes.size()==2&&takes.get(0).title.equals("Take 1 — Pergunta")&&takes.get(1).text.contains("Uai, tudo ótimo!"),"two explicit takes");
        TakePlanner.Profile profile=new TakePlanner.Profile("senhor: Straw hat.\nlouro: Green parrot.","senhor: Deep voice.\nlouro: Playful voice.","Rural porch, sunset.");
        PromptEngine.Options opts=new PromptEngine.Options(true,true,1,false,true);
        List<TakePlanner.Planned> plan=TakePlanner.compile(takes,profile,opts,1,null);
        String a=plan.get(0).prompt,b=plan.get(1).prompt;
        check(a.startsWith("Use the provided image as the exact opening frame.")&&b.startsWith("Use the approved final frame from the previous clip"),"first image and exact continuation");
        for(String p:new String[]{a,b}){
            check(p.contains("senhor: Straw hat.")&&p.contains("Deep voice.")&&p.contains("louro: Green parrot.")&&p.contains("Playful voice.")&&p.contains("Rural porch, sunset."),"shared profile");
            check(p.contains("Mandatory final frame: return to a wide shot showing senhor and louro together"),"same cast final frame");
        }
        check(a.contains("Tudo bem, Louro?")&&!a.contains("Uai, tudo ótimo!")&&!b.contains("Tudo bem, Louro?")&&b.contains("Uai, tudo ótimo!"),"dialogue isolated by take");
        check(b.contains("At the opening frame only (previous take’s final state): Both wait in their original positions. No laughter yet.")&&b.contains("Both remain laughing."),"prior state scoped to opening, new ending preserved");
        check(count(a,"Tudo bem, Louro?")==1&&a.indexOf("0–7s:")<a.indexOf("Tudo bem, Louro?")&&a.indexOf("Tudo bem, Louro?")<a.indexOf("7–8s:"),"timed integrated turn");
        check(!b.contains("8s:")&&!b.contains("0–7s:"),"no invented or inherited timecode");
        String whole=TakePlanner.packageText(plan);check(whole.contains("=== Take 1 — Pergunta ===")&&whole.contains("=== Take 2 — Resposta ==="),"package");
        check(TakePlanner.parse("A fala literal\n---\nOutra fala literal").size()==2,"separator");
        check(TakePlanner.parse("Uma cena sem marcação").size()==1,"single take");
        reject(()->TakePlanner.parse("TAKE 1:\nTAKE 2:\nFala"));
        reject(()->TakePlanner.parse("TAKE 1:\nFala\nTAKE 2:"));
        reject(()->TakePlanner.parse("texto anterior\nTAKE 1:\nFala"));
        StringBuilder excess=new StringBuilder();for(int i=1;i<=31;i++)excess.append("TAKE ").append(i).append(":\nFala\n");
        reject(()->TakePlanner.parse(excess.toString()));
        List<TakePlanner.Take> override=TakePlanner.parse("TAKE 1:\nAções: A pessoa sorri.\nPersonagens: pessoa: roupa azul.");
        check(TakePlanner.compile(override,profile,opts,0,null).get(0).notes.stream().anyMatch(n->n.contains("elenco próprio")),"local profile override warning");
        List<TakePlanner.Take> ready=TakePlanner.parse("Use the provided image as the exact opening frame.\nSome instructions.");
        reject(()->TakePlanner.compile(ready,profile,opts,0,null));
        TakeProjectData data=new TakeProjectData("Louro — piada","senhor: chapéu","louro: voz mineira","Varanda",script,1,1,2,0,false);
        TakeProjectData read=TakeProjectData.decode(data.encode());
        check(read.title.equals(data.title)&&read.people.equals(data.people)&&read.voices.equals(data.voices)&&read.location.equals(data.location)&&read.script.equals(script)&&read.camera==2&&!read.reference,"persistência Unicode e configurações");
        reject(()->TakeProjectData.decode("version=99"));
        reject(()->new TakeProjectData("X","","","",script,9,1,1,0,true));
        System.out.println("PASS: estúdio de takes, perfil compartilhado, continuidade, estado inicial restrito ao quadro anterior, falas isoladas, limites, pacote e persistência.");
        System.out.println("\nEXEMPLO DE PROJETO (saída real):\n"+whole+"\nFIM DO EXEMPLO");
    }
}
