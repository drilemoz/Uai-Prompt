import br.com.uaiprompt.ia.core.*;
import java.util.*;
public final class PromptV2Test {
    static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    static int count(String value,String needle){int n=0,p=0;while((p=value.indexOf(needle,p))>=0){n++;p+=needle.length();}return n;}
    public static void main(String[] args){
        PromptEngine.Scene s=PromptLibrary.louro();
        PromptEngine.Options en=new PromptEngine.Options(true,true,1,false,true);
        String p=PromptEngine.render(s,1,en);
        check(p.startsWith("Use the provided image as the exact opening frame."),"opening");
        check(p.contains("senhor: Elderly man wearing a straw hat and blue plaid shirt.")&&p.contains("Deep, slightly raspy voice")&&p.contains("louro: Green parrot"),"cast and voice");
        String spoken="senhor: Ô Louro, a vizinha agora tá fitness, só come salada... que que cê acha?";
        check(p.indexOf("0–7s:")<p.indexOf(spoken)&&p.indexOf(spoken)<p.indexOf("7–8s:"),"timed dialogue integrated in correct order");
        check(count(p,spoken)==1,"no duplicated dialogue");
        check(p.contains("Only senhor speaks. louro remains completely silent.")&&p.contains("Mandatory final frame: return to a wide shot showing senhor and louro together")&&p.contains("No music, subtitles"),"silent parrot and mandatory final shot");
        check(!p.contains("PROMPT FOR FLOW")&&!p.contains("Scene tone:")&&!p.contains("Action sequence:")&&!p.contains("Exact dialogue"),"no report headings");
        check(PromptEngine.isVideoPrompt(p),"recognized for copy");
        String pasted="Use the provided image as the exact opening frame. Preserve all characters, clothing, positions, objects and sunset lighting.\n\nsenhor: Elderly man wearing a straw hat and blue plaid shirt, with a deep, slightly raspy voice and a natural Minas Gerais accent.\n\nlouro: Green parrot with yellow and blue feathers on his head.\n\n0–7s: Cut to a close-up of the senhor's face as he asks:\n\n"+spoken+"\n\n7–8s: The senhor closes his mouth and waits for the answer.\n\nOnly the senhor speaks. Louro remains completely silent. No laughter yet, music, subtitles or additional dialogue.";
        PromptEngine.Scene ready=new PromptEngine.Scene();ready.idea=pasted;ready.people="Outro exemplo antigo";
        String preserved=PromptEngine.render(ready,1,en);
        check(preserved.startsWith(pasted)&&!preserved.contains("Outro exemplo antigo")&&count(preserved,spoken)==1&&preserved.contains("senhor and louro together"),"pasted complete prompt preserved and group shot appended");
        ready.idea=preserved;check(PromptEngine.render(ready,1,en).equals(preserved),"pasted prompt idempotent");
        PromptEngine.Scene ambiguous=new PromptEngine.Scene();ambiguous.idea="Conversa";ambiguous.actions="0–3s: pergunta. 3–7s: resposta.";ambiguous.dialogue="velho: Bom dia!\nrapaz: Tudo bem?";
        String cautious=PromptEngine.render(ambiguous,3,en);
        check(cautious.contains(ambiguous.actions)&&cautious.contains(ambiguous.dialogue)&&cautious.indexOf("3–7s:")<cautious.indexOf("velho: Bom dia!"),"no guessed time assignment");
        PromptEngine.Scene multiple=new PromptEngine.Scene();multiple.people="velho: Adult man.\nrapaz: Adult man.";multiple.actions="0–3s: velho asks a question.\n3–7s: rapaz replies.";multiple.dialogue="velho: Bom dia!\nrapaz: Tudo bem?";multiple.camera="Fixed medium shot.";
        String m=PromptEngine.render(multiple,3,en);
        check(m.indexOf("0–3s:")<m.indexOf("velho: Bom dia!")&&m.indexOf("velho: Bom dia!")<m.indexOf("3–7s:")&&m.indexOf("3–7s:")<m.indexOf("rapaz: Tudo bem?"),"multiple dialogue turns align");
        check(m.contains("Fixed medium shot.")&&m.contains("wide shot showing velho and rapaz together"),"manual camera during scene, final group shot always");
        check(!m.contains("Frame velho's face."),"explicit camera respected during scene");
        String cont=PromptEngine.render(multiple,3,new PromptEngine.Options(true,false,1,true,true));
        check(cont.startsWith("Use the approved final frame from the previous clip")&&cont.contains("wide shot showing velho and rapaz together"),"continuity and final group");
        String txt=PromptEngine.render(multiple,3,new PromptEngine.Options(false,true,1,false,false));check(txt.startsWith("Crie a cena descrita abaixo."),"text-only mode");
        PromptEngine.Scene raw=new PromptEngine.Scene();raw.idea="Um objeto azul no jardim";raw.dialogue="Não sei quem disse.\nEu falei: tudo bem.";
        String r=PromptEngine.render(raw,0);check(r.contains(raw.dialogue)&&r.contains("sem identificação confirmada"),"unlabeled speech not assigned");
        PromptEngine.Scene pastedFields=new PromptEngine.Scene();pastedFields.idea="Dois vizinhos conversam.\nPersonagens: rapaz de chapéu\nVozes: rapaz: voz calma\nFalas:\nrapaz: Bom dia!\nvelho: Tudo bem?\nAções: sentados, conversam.";
        PromptEngine.Scene a=PromptEngine.organize(pastedFields);check(a.people.equals("rapaz de chapéu")&&a.voices.equals("rapaz: voz calma")&&a.dialogue.equals("rapaz: Bom dia!\nvelho: Tudo bem?"),"organizer retained");
        for(int i=0;i<PromptLibrary.size();i++){PromptEngine.Scene ex=PromptLibrary.scene(i);String t=PromptEngine.render(ex,PromptLibrary.tone(i),en);check(t.startsWith("Use the provided image")&&t.contains("Mandatory final frame"),"example "+i);for(String line:ex.dialogue.split("\\n"))if(line.contains(":"))check(t.contains(line.substring(line.indexOf(':')+1).trim()),"example words exact");}
        check(PromptEngine.render(PromptLibrary.scene(0),1,en).contains("A doctor makes a joke")&&PromptEngine.render(PromptLibrary.scene(0),1,en).contains("white coat"),"example translated in English");
        String subs="1\n00:00:10,000 --> 00:00:11,500\nvelho: Bom dia!\n\n2\n00:00:12,000 --> 00:00:13,000\nrapaz: Uai!";
        SubtitleEngine.Segment clip=SubtitleEngine.stories(SubtitleEngine.parse(subs),4000).get(0);
        String sub=SubtitleEngine.render(clip,1,1,0,1,"Varanda original",en);
        check(sub.contains("Use the approved final frame")&&sub.contains("3D animation")&&sub.contains("[00:00:00.000 – 00:00:01.500]")&&sub.contains("velho: Bom dia!")&&sub.contains("rapaz: Uai!")&&sub.contains("Mandatory final frame"),"subtitle Flow direct");
        System.out.println("PASS: prompt direto, abertura por imagem, diálogos intercalados sem inventar tempos, falante único, câmera final obrigatória, colagem direta, exemplos em inglês, legendas e continuidade.");
        System.out.println("\nEXEMPLO LOURO (saída real):\n"+p);
    }
}
