import br.com.uaiprompt.ia.core.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
public final class SubtitleTest {
    static void check(boolean valid,String message){if(!valid)throw new AssertionError(message);}
    static void reject(Runnable r){try{r.run();throw new AssertionError("Entrada deveria falhar");}catch(IllegalArgumentException expected){}}
    public static void main(String[] args)throws Exception{
        String sample="\uFEFF1\r\n00:00:00,000 --> 00:00:03,500\r\nJoão: Bom dia!\r\n\r\n2\r\n00:00:04,000 --> 00:00:07,900\r\nMaria: Café?\r\n\r\n3\r\n00:00:08,000 --> 00:00:10,000\r\nJoão: Claro.\r\n\r\n4\r\n00:00:20,000 --> 00:00:22,000\r\nUma nova conversa.";
        SubtitleEngine.Document doc=SubtitleEngine.parse(sample);
        check(doc.timed&&doc.cues.size()==4&&doc.skipped==0,"SRT CRLF BOM");
        List<SubtitleEngine.Segment> stories=SubtitleEngine.stories(doc,4000);
        check(stories.size()==2&&stories.get(0).cues.size()==3,"separação por pausa");
        List<SubtitleEngine.Segment> clips=SubtitleEngine.clips(stories.get(0),8000);
        check(clips.size()==2&&clips.get(0).cues.size()==2&&clips.get(1).cues.size()==1,"clipe sem corte");
        List<SubtitleEngine.Cue> all=new ArrayList<>();for(SubtitleEngine.Segment clip:clips)all.addAll(clip.cues);
        check(all.equals(stories.get(0).cues),"nenhuma fala perdida ou duplicada");
        check(SubtitleEngine.stories(doc,Long.MAX_VALUE).size()==1,"unir toda a legenda");
        String pack=SubtitleEngine.renderPackage(clips,0,0,0,"");check(pack.contains("CLIPE 2")&&pack.contains("último quadro")&&pack.contains("João: Bom dia!")&&pack.contains("João: Claro."),"pacote completo");
        reject(()->SubtitleEngine.renderPackage(clips,0,3,0,""));
        String flow=SubtitleEngine.render(clips.get(1),1,0,0,3,"Camisa azul");
        check(flow.contains("João: Claro.")&&flow.contains("[00:00:00.000 – 00:00:02.000]")&&flow.contains("Camisa azul")&&flow.contains("último quadro")&&!flow.contains("9:16"),"Flow continuidade e tempos relativos");
        check(SubtitleEngine.render(clips.get(0),0,1,1,0,"").contains("IMAGEM DE REFERÊNCIA 9:16"),"imagem");
        check(SubtitleEngine.render(clips.get(0),0,3,2,0,"").contains("QUADRINHOS 9:16"),"quadrinhos");
        check(SubtitleEngine.render(clips.get(0),0,0,4,0,"").equals(clips.get(0).transcript()),"transcrição literal");
        String vtt="WEBVTT\n\nNOTE ignore\nextra\n\nabc\n00:00.000 --> 00:10.000 align:start\nOlá\n\n00:09.000 --> 00:12.000\nTudo bem";
        SubtitleEngine.Document v=SubtitleEngine.parse(vtt);check(v.cues.size()==2&&v.skipped==0,"VTT");
        List<SubtitleEngine.Segment> overlap=SubtitleEngine.clips(SubtitleEngine.stories(v,4000).get(0),8000);
        check(overlap.size()==1&&overlap.get(0).duration()==12000,"fala longa e sobreposição preservadas");
        SubtitleEngine.Document plain=SubtitleEngine.parse("Cena um\nFala\n\nCena dois");
        check(!plain.timed&&SubtitleEngine.stories(plain,4000).size()==2,"TXT sem tempos inventados");
        String image=SubtitleEngine.render(SubtitleEngine.stories(plain,4000).get(0),0,0,0,0,"");
        check(!image.contains("[00:"),"TXT sem cronômetro falso");
        String longText=String.join("",Collections.nCopies(100,"Olá 🌻 "));
        SubtitleEngine.Segment longSegment=SubtitleEngine.stories(SubtitleEngine.parse(longText),4000).get(0);
        String caption=SubtitleEngine.render(longSegment,0,0,3,1,"");
        check(caption.length()<=100&&caption.endsWith("#UaiNaoPareceReal"),"limite descrição");
        for(int i=0;i<caption.length();i++)if(Character.isHighSurrogate(caption.charAt(i)))check(i+1<caption.length()&&Character.isLowSurrogate(caption.charAt(++i)),"Unicode íntegro");
        check(SubtitleEngine.readText(new ByteArrayInputStream("Olá".getBytes(StandardCharsets.UTF_8))).equals("Olá"),"UTF8");
        byte[] utf16="\uFEFFOlá".getBytes(StandardCharsets.UTF_16LE);check(SubtitleEngine.readText(new ByteArrayInputStream(utf16)).equals("Olá"),"UTF16 BOM");
        try{SubtitleEngine.readText(new ByteArrayInputStream(new byte[SubtitleEngine.MAX_BYTES+1]));throw new AssertionError("limite de bytes");}catch(IOException expected){}
        try{SubtitleEngine.readText(new ByteArrayInputStream(new byte[]{(byte)0xc3,0x28}));throw new AssertionError("UTF inválido");}catch(IOException expected){}
        reject(()->SubtitleEngine.parse(""));reject(()->SubtitleEngine.parse("1\n00:00:05,000 --> 00:00:02,000\ninválido"));
        reject(()->SubtitleEngine.parse(String.join("",Collections.nCopies(SubtitleEngine.MAX_CUE_CHARS+1,"x"))));
        SubtitleEngine.Document invalid=SubtitleEngine.parse(sample+"\n\n5\n00:99:00,000 --> 00:99:02,000\nInválido");
        check(invalid.skipped==1&&invalid.cues.size()==4,"bloco inválido sinalizado");
        System.out.println("PASS: SRT/VTT/TXT, codificação, limites, pausas, clipes, continuidade, saídas, Unicode e integridade das falas.");
    }
}
