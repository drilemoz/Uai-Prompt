import br.com.uaiprompt.ia.core.*;
import java.util.*;
public final class VideoProfileTest {
    static void ok(boolean value,String label){if(!value)throw new AssertionError(label);}
    static PromptEngine.Options opt(VideoProfile p,boolean compact){return new PromptEngine.Options(true,compact,1,false,true,p);}
    public static void main(String[] args){
        PromptEngine.Scene louro=PromptLibrary.louro();
        Set<Integer> keys=new HashSet<>();
        Set<String> results=new HashSet<>();
        String line=louro.dialogue.substring(louro.dialogue.indexOf(':')+1).trim();
        for(VideoProfile p:VideoProfile.values()){
            PromptEngine.Options o=opt(p,false);
            ok(keys.add(o.key()),"unique key "+p);
            String result=PromptEngine.render(louro,1,o);
            ok(results.add(result),"model-specific output "+p);
            ok(result.startsWith("Use the provided image")&&result.contains("clothing")&&result.contains("lighting"),"reference "+p);
            ok(result.indexOf("0–7s:")<result.indexOf(line)&&result.indexOf(line)<result.indexOf("7–8s:")&&result.indexOf(line)==result.lastIndexOf(line),"timed literal speech "+p);
            ok(result.contains("Only senhor speaks.")&&result.contains("louro remains completely silent."),"single speaker "+p);
            ok(result.contains("Mandatory final frame:")&&result.contains("senhor and louro")&&result.toLowerCase(Locale.ROOT).contains("no music"),"final shot and soundtrack "+p);
            String compact=PromptEngine.render(louro,1,opt(p,true));
            ok(compact.contains(line)&&compact.contains("senhor and louro")&&compact.contains("Mandatory final frame"),"compact retains facts "+p);
            ok(PromptEngine.isVideoPrompt(result),"valid output "+p);
            PromptEngine.Scene untimed=new PromptEngine.Scene();
            untimed.idea="Two friends talk.";untimed.people="ana: Blue dress.\nbeto: Yellow shirt.";untimed.actions="ana asks a question. beto answers.";untimed.dialogue="ana: Uai?\nbeto: Ô trem bão!";
            String q=PromptEngine.render(untimed,3,opt(p,false));
            ok(!q.contains("0–")&&q.contains(untimed.dialogue),"no timestamps invented "+p);
            String prev=PromptEngine.render(untimed,3,new PromptEngine.Options(true,true,1,true,true,p));
            ok(prev.startsWith("Use the approved final frame from the previous clip"),"continuation "+p);
            String pasted=PromptEngine.render(louro,1,opt(VideoProfile.FLOW,true));PromptEngine.Scene original=new PromptEngine.Scene();original.idea=pasted;
            ok(PromptEngine.render(original,1,o).equals(pasted),"pasted stays literal "+p);
        }
        String run=PromptEngine.render(louro,1,opt(VideoProfile.RUNWAY,true));
        ok(run.contains("Clean frame")&&run.contains("Audio: only explicitly requested"),"Runway positive visual constraints");
        ok(PromptEngine.review(louro,opt(VideoProfile.RUNWAY,true)).stream().anyMatch(n->n.contains("ferramenta de áudio")),"audio warning");
        String script="TAKE 1:\nAções: The man waves.\nFalas: senhor: Bom dia!\nEstado final: Both wait.\nTAKE 2:\nAções: The parrot replies.\nFalas: louro: Uai!";
        var takes=TakePlanner.parse(script);var shared=new TakePlanner.Profile("senhor: White shirt.\nlouro: Green parrot.","","Porch.");
        var built=TakePlanner.compile(takes,shared,opt(VideoProfile.SEEDANCE,false),1,null);
        for(var take:built)ok(take.prompt.contains("Action sequence:")&&take.prompt.contains("original language"),"take profile propagated");
        ok(built.get(1).prompt.startsWith("Use the approved final frame"),"second take continuity");
        var clip=SubtitleEngine.stories(SubtitleEngine.parse("1\n00:00:00,000 --> 00:00:01,500\nsenhor: Uai!"),4000).get(0);
        String sub=SubtitleEngine.render(clip,1,0,0,1,"Porch",opt(VideoProfile.SORA,true));
        ok(sub.contains("Dialogue and source timings:")&&sub.contains("senhor: Uai!")&&sub.startsWith("Use the approved final frame"),"subtitle profile propagated");
        TakeProjectData data=new TakeProjectData("Teste","","","",script,1,1,1,0,true,VideoProfile.KLING.ordinal());
        ok(TakeProjectData.decode(data.encode()).videoProfile==VideoProfile.KLING.ordinal(),"profile persisted");
        ok(TakeProjectData.decode(data.encode().replaceAll("(?m)^videoProfile=.*\\R","")).videoProfile==0,"old snapshot defaults Flow");
        ok(VideoProfile.safeIndex(99)==0,"invalid saved preference defaults Flow");
        System.out.println("PASS: cinco perfis distintos, regras específicas, falas/tempos literais, referência, quadro final, takes, legendas, cache e projeto retrocompatível.");
    }
}
