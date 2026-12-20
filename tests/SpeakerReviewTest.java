import br.com.uaiprompt.ia.core.*;
import java.util.*;
public final class SpeakerReviewTest{
    static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    static void reject(Runnable r){try{r.run();throw new AssertionError("Entrada inválida aceita");}catch(IllegalArgumentException expected){}}
    public static void main(String[] args){
        String srt="1\n00:00:10,000 --> 00:00:12,000\nBom dia, Louro!\n\n2\n00:00:13,000 --> 00:00:15,000\nBom dia, senhor!\n\n3\n00:00:22,000 --> 00:00:24,000\nLouro: Uai, sô!";
        SubtitleEngine.Document doc=SubtitleEngine.parse(srt);List<SubtitleEngine.Segment> clips=SubtitleEngine.clips(SubtitleEngine.stories(doc,Long.MAX_VALUE).get(0),10000);
        check(clips.size()==2,"10 s planning");
        Map<SubtitleEngine.Cue,String> names=new IdentityHashMap<>();
        names.put(doc.cues.get(0),SubtitleEngine.validateSpeaker(doc.cues.get(0),"Senhor"));
        names.put(doc.cues.get(1),SubtitleEngine.validateSpeaker(doc.cues.get(1),"Louro"));
        reject(()->SubtitleEngine.validateSpeaker(doc.cues.get(2),"senhor"));reject(()->SubtitleEngine.validateSpeaker(doc.cues.get(0),""));
        reject(()->SubtitleEngine.validateSpeaker(doc.cues.get(0),"senhor\nlouro"));
        PromptEngine.Options opts=new PromptEngine.Options(true,true,1,false,true);
        String out=SubtitleEngine.render(clips.get(0),0,0,0,1,"Varanda",opts,names);
        check(out.contains("[00:00:00.000 – 00:00:02.000] senhor: Bom dia, Louro!")&&out.contains("[00:00:03.000 – 00:00:05.000] louro: Bom dia, senhor!"),"relative timings and confirmed labels");
        check(out.contains("Only senhor speaks this line. All other characters remain silent.")&&out.contains("Only louro speaks this line."),"per-line audio isolation");
        check(doc.cues.get(0).text.equals("Bom dia, Louro!")&&SubtitleEngine.render(clips.get(0),0,0,4,0,"",opts,names).equals(clips.get(0).transcript()),"original source untouched");
        String pack=SubtitleEngine.renderPackage(clips,0,0,1,"Varanda",opts,names);
        check(pack.contains("senhor: Bom dia, Louro!")&&pack.contains("Louro: Uai, sô!")&&pack.contains("Use the approved final frame"),"package retains assignments and continuity");
        names.remove(doc.cues.get(0));check(!SubtitleEngine.render(clips.get(0),0,0,0,1,"",opts,names).contains("senhor: Bom dia, Louro!"),"clear assignment");
        SubtitleEngine.Document alt=SubtitleEngine.parse("1\n00:00:00,000 --> 00:00:02,000\n- Olá\n- Tudo bem?");
        reject(()->SubtitleEngine.validateSpeaker(alt.cues.get(0),"senhor"));
        SubtitleEngine.Document overlap=SubtitleEngine.parse("1\n00:00:00,000 --> 00:00:04,000\nOlá!\n\n2\n00:00:03,000 --> 00:00:05,000\nOi!");
        Map<SubtitleEngine.Cue,String> ov=new IdentityHashMap<>();ov.put(overlap.cues.get(0),"senhor");ov.put(overlap.cues.get(1),"louro");
        String combined=SubtitleEngine.render(SubtitleEngine.stories(overlap,4000).get(0),0,0,0,1,"",opts,ov);
        check(combined.contains("Preserve the overlap explicitly present in the source.")&&!combined.contains("All other characters remain silent."),"overlap not contradicted");
        System.out.println("PASS: confirmação manual por bloco, fala original/tempo preservados, remoção, pacote, sobreposição e planejamento de 10s.");
    }
}
