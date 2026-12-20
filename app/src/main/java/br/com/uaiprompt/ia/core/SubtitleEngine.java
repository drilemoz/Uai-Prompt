package br.com.uaiprompt.ia.core;

import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.util.*;
import java.util.regex.*;

/** Lightweight, platform-independent subtitle planning. No external services. */
public final class SubtitleEngine {
    private SubtitleEngine(){}
    public static final int MAX_BYTES=256*1024, MAX_CUES=3000, MAX_CUE_CHARS=4096;
    public static final String[] STYLES={"Ultra-realista","Animação 3D","Cartoon","Quadrinhos"};
    public static final String[] FORMATS={"Prompt de vídeo","Imagem de referência","Quadrinhos","Descrição + hashtags (100 caracteres)","Transcrição"};
    private static final Pattern TIME=Pattern.compile("^\\s*((?:\\d{1,4}:)?\\d{2}:\\d{2}[,.]\\d{3})\\s*-->\\s*((?:\\d{1,4}:)?\\d{2}:\\d{2}[,.]\\d{3})(?:\\s+.*)?$");
    public static final class Cue {
        public final long start,end;
        public final String text;
        Cue(long start,long end,String text){this.start=start;this.end=end;this.text=text;}
        public boolean timed(){return start>=0;}
    }
    public static final class Document {
        public final List<Cue> cues;
        public final boolean timed;
        public final int skipped;
        Document(List<Cue> cues,boolean timed,int skipped){this.cues=Collections.unmodifiableList(cues);this.timed=timed;this.skipped=skipped;}
    }
    public static final class Segment {
        public final List<Cue> cues;
        public final long start,end;
        Segment(List<Cue> cues){this.cues=Collections.unmodifiableList(new ArrayList<>(cues));start=cues.get(0).start;long max=-1;for(Cue c:cues)max=Math.max(max,c.end);end=max;}
        public boolean timed(){return start>=0;}
        public long duration(){return timed()?end-start:0;}
        public String transcript(){StringBuilder b=new StringBuilder();for(Cue c:cues){if(b.length()>0)b.append('\n');b.append(c.text);}return b.toString();}
    }
    public static String readText(InputStream in)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;
        while((n=in.read(buf))!=-1){if(out.size()+n>MAX_BYTES)throw new IOException("Arquivo maior que 256 KB. Divida a legenda em arquivos menores.");out.write(buf,0,n);}
        byte[] data=out.toByteArray();
        Charset cs=StandardCharsets.UTF_8;int offset=0;
        if(data.length>=2 && data[0]==(byte)0xff && data[1]==(byte)0xfe){cs=StandardCharsets.UTF_16LE;offset=2;}
        else if(data.length>=2 && data[0]==(byte)0xfe && data[1]==(byte)0xff){cs=StandardCharsets.UTF_16BE;offset=2;}
        try{return cs.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(data,offset,data.length-offset)).toString();}
        catch(CharacterCodingException ex){throw new IOException("Codificação não reconhecida. Salve a legenda em UTF-8 ou UTF-16 com BOM.",ex);}
    }
    public static Document parse(String source){
        if(source==null||source.length()>MAX_BYTES)throw new IllegalArgumentException("Texto maior que o limite de 256 mil caracteres.");
        source=source.replace("\uFEFF","").replace("\r\n","\n").replace('\r','\n').trim();
        if(source.isEmpty())throw new IllegalArgumentException("Legenda vazia.");
        boolean vtt=source.startsWith("WEBVTT")&&(source.length()==6||Character.isWhitespace(source.charAt(6)));
        boolean timed=vtt||source.contains("-->");
        List<Cue> list=new ArrayList<>();int skipped=0;
        String[] blocks=source.split("\\n[ \\t]*\\n+");
        for(String block:blocks){
            if(block.trim().isEmpty())continue;
            if(!timed){add(list,new Cue(-1,-1,block.trim()));continue;}
            String[] lines=block.split("\\n",-1);
            String first=lines[0].trim();
            if((vtt && (first.startsWith("WEBVTT")||first.equals("STYLE")||first.equals("REGION")||first.equals("NOTE")||first.startsWith("NOTE "))))continue;
            int i=(lines.length>1&&!lines[0].contains("-->"))?1:0;
            Matcher m=TIME.matcher(lines[i]);if(!m.matches()){skipped++;continue;}
            long start=millis(m.group(1)),end=millis(m.group(2));
            if(start<0||end<=start){skipped++;continue;}
            StringBuilder body=new StringBuilder();
            for(int j=i+1;j<lines.length;j++){if(body.length()>0)body.append('\n');body.append(lines[j]);}
            String value=body.toString().trim();
            // Keep the transcribed words and explicit speaker labels; do not infer speakers.
            if(value.isEmpty()||value.contains("-->")){skipped++;continue;}
            add(list,new Cue(start,end,value));
        }
        if(list.isEmpty())throw new IllegalArgumentException("Nenhum bloco válido encontrado. Verifique o formato e os tempos.");
        if(timed)list.sort(Comparator.comparingLong(c->c.start));
        return new Document(list,timed,skipped);
    }
    private static void add(List<Cue> list,Cue c){
        if(list.size()>=MAX_CUES)throw new IllegalArgumentException("Mais de 3.000 blocos. Divida a legenda.");
        if(c.text.length()>MAX_CUE_CHARS)throw new IllegalArgumentException("Um bloco excede 4.096 caracteres. Divida o trecho.");
        list.add(c);
    }
    private static long millis(String value){
        String[] p=value.replace(',','.').split("[:.]");
        int i=0;long h=p.length==4?Long.parseLong(p[i++]):0;
        long m=Long.parseLong(p[i++]),s=Long.parseLong(p[i++]),ms=Long.parseLong(p[i]);
        return m>=60||s>=60?-1:((h*60+m)*60+s)*1000+ms;
    }
    /** Pauses are only candidate boundaries, not proof of separate stories. */
    public static List<Segment> stories(Document doc,long gap){
        if(gap<1000||gap>60000&&gap!=Long.MAX_VALUE)throw new IllegalArgumentException("Pausa inválida.");
        List<Segment> out=new ArrayList<>();List<Cue> group=new ArrayList<>();long max=-1;
        for(Cue c:doc.cues){
            if(!group.isEmpty()&&(gap!=Long.MAX_VALUE&&(!doc.timed||c.start-max>=gap))){out.add(new Segment(group));group.clear();max=-1;}
            group.add(c);max=Math.max(max,c.end);
        }
        if(!group.isEmpty())out.add(new Segment(group));return out;
    }
    /** Never cut or duplicate a cue; overlap/long cues can overrun the target. */
    public static List<Segment> clips(Segment story,long target){
        if(target<1000||target>60000)throw new IllegalArgumentException("Duração planejada inválida.");
        List<Segment> out=new ArrayList<>();List<Cue> group=new ArrayList<>();long max=-1;
        for(Cue c:story.cues){
            if(!group.isEmpty()&&c.timed()&&c.start>=max&&c.end-group.get(0).start>target){out.add(new Segment(group));group.clear();max=-1;}
            group.add(c);max=Math.max(max,c.end);
        }
        if(!group.isEmpty())out.add(new Segment(group));return out;
    }
    public static String stamp(long ms){
        return String.format(Locale.ROOT,"%02d:%02d:%02d.%03d",ms/3600000,(ms/60000)%60,(ms/1000)%60,ms%1000);
    }
    public static String label(Segment s){return s.timed()?stamp(s.start)+" – "+stamp(s.end):"Texto sem tempos";}
    /** A manual label applies to a whole unlabeled cue; source text remains unchanged. */
    public static String validateSpeaker(Cue cue,String name){
        String n=name==null?"":name.trim().toLowerCase(Locale.ROOT);
        if(n.isEmpty())throw new IllegalArgumentException("Informe o nome do falante.");
        List<String> label=PromptEngine.speakers(n+": fala");
        if(label.size()!=1||!label.get(0).equals(n))throw new IllegalArgumentException("Nome inválido. Use apenas um nome ou rótulo simples.");
        int dashed=0;
        for(String line:cue.text.split("\r?\n")){
            if(!PromptEngine.speakers(line).isEmpty())throw new IllegalArgumentException("Este bloco já tem falante identificado. Corrija a identificação no texto original.");
            if(line.trim().matches("^[-–—]\s+.*"))dashed++;
        }
        if(dashed>1)throw new IllegalArgumentException("O bloco parece conter falas alternadas. Divida no SRT antes de escolher um falante.");
        return n;
    }
    public static String cueText(Cue c,Map<Cue,String> assignments){
        String name=assignments==null?null:assignments.get(c);
        return name==null||name.trim().isEmpty()?c.text:validateSpeaker(c,name)+": "+c.text;
    }
    public static String render(Segment clip,int index,int style,int format,int tone,String context){
        return render(clip,index,style,format,tone,context,PromptEngine.Options.defaults());
    }
    public static String render(Segment clip,int index,int style,int format,int tone,String context,PromptEngine.Options opts){
        return render(clip,index,style,format,tone,context,opts,Collections.emptyMap());
    }
    public static String render(Segment clip,int index,int style,int format,int tone,String context,PromptEngine.Options opts,Map<Cue,String> assignments){
        if(style<0||style>=STYLES.length||format<0||format>=FORMATS.length||tone<0||tone>=TinyModel.OUTPUT)
            throw new IllegalArgumentException("Configuração inválida.");
        if(format==4)return clip.transcript();
        if(format==3)return caption(clip.transcript(),tone);
        if(format==0){
            StringBuilder transcript=new StringBuilder(),plain=new StringBuilder();
            long priorEnd=-1;
            for(int i=0;i<clip.cues.size();i++){
                Cue c=clip.cues.get(i);
                boolean overlap=c.timed()&&(priorEnd>c.start||(i+1<clip.cues.size()&&clip.cues.get(i+1).start<c.end));
                priorEnd=Math.max(priorEnd,c.end);
                if(transcript.length()>0)transcript.append('\n');
                if(plain.length()>0)plain.append('\n');
                if(c.timed())transcript.append('[').append(stamp(c.start-clip.start)).append(" – ").append(stamp(c.end-clip.start)).append("] ");
                String text=cueText(c,assignments);transcript.append(text);plain.append(text);
                String confirmed=assignments==null?null:assignments.get(c);
                if(confirmed!=null&&!confirmed.trim().isEmpty()){
                    String name=validateSpeaker(c,confirmed);
                    transcript.append("\n").append(overlap?
                        (opts.english?name+" delivers this cue only. Preserve the overlap explicitly present in the source.":name+" pronuncia somente este bloco. Preserve a sobreposição explícita da fonte."):
                        (opts.english?"Only "+name+" speaks this line. All other characters remain silent.":"Somente "+name+" fala esta linha. Os demais personagens ficam em silêncio."));
                }
            }
            String[] enStyles={"Photorealistic","3D animation","Cartoon","Comic book"};
            PromptEngine.Options actual=new PromptEngine.Options(opts.english,opts.compact,opts.cameraMode,opts.continuation||index>0,opts.referenceImage,opts.profile);
            return PromptEngine.renderTranscript(transcript.toString(),plain.toString(),context,opts.english?enStyles[style]:STYLES[style],tone,actual);
        }
        StringBuilder b=new StringBuilder(format==1?"PROMPT PARA IMAGEM DE REFERÊNCIA 9:16\n":"PROMPT PARA QUADRINHOS 9:16\n");
        b.append("\nEstilo visual: ").append(STYLES[style]).append('\n');
        if(tone!=0)b.append("Tom sugerido: ").append(TinyModel.LABELS[tone]).append('\n');
        if(context!=null&&!context.trim().isEmpty())b.append("Referência visual fornecida: ").append(context.trim()).append('\n');
        if(index>0)b.append("Continuidade: começar exatamente do último quadro aprovado; preservar personagens, roupas, posições, expressões, iluminação, objetos e cenário.\n");
        b.append("\n").append(format==1?"Use este trecho como referência narrativa para uma imagem, sem atribuir características ausentes:":"Organize os acontecimentos em quadros cronológicos, sem inventar falas:").append('\n');
        for(Cue c:clip.cues){
            b.append(c.text).append('\n');
        }
        b.append("\nManter coerência visual e usar somente detalhes confirmados; não inventar aparência, cenário ou falas.");
        return b.toString();
    }
    public static String renderPackage(List<Segment> clips,int style,int format,int tone,String context){return renderPackage(clips,style,format,tone,context,PromptEngine.Options.defaults());}
    public static String renderPackage(List<Segment> clips,int style,int format,int tone,String context,PromptEngine.Options opts){
        return renderPackage(clips,style,format,tone,context,opts,Collections.emptyMap());
    }
    public static String renderPackage(List<Segment> clips,int style,int format,int tone,String context,PromptEngine.Options opts,Map<Cue,String> assignments){
        if(clips.isEmpty()||clips.size()>50)throw new IllegalArgumentException("Selecione uma história com até 50 clipes.");
        if(format<0||format>2)throw new IllegalArgumentException("O pacote aceita vídeo, imagens ou quadrinhos.");
        StringBuilder b=new StringBuilder();
        for(int i=0;i<clips.size();i++){
            b.append(opts.english&&format==0?"=== CLIP ":"=== CLIPE ").append(i+1).append(" ===\n").append(render(clips.get(i),i,style,format,tone,context,opts,assignments)).append("\n\n");
            if(b.length()>100000)throw new IllegalArgumentException("Pacote muito longo. Gere clipes separados.");
        }
        return b.toString();
    }
    private static String caption(String transcript,int tone){
        String tags=tone==1?" #Humor #UaiNaoPareceReal":" #UaiNaoPareceReal";
        String text=transcript.replaceAll("\\s+"," ").trim();
        // Count UTF-16 units conservatively and avoid breaking a surrogate pair.
        int limit=100-tags.length();
        if(text.length()>limit){int cut=limit-1;if(cut>0&&Character.isHighSurrogate(text.charAt(cut-1)))cut--;text=text.substring(0,cut).trim()+"…";}
        return text+tags;
    }
}
