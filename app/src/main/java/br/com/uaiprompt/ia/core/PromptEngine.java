package br.com.uaiprompt.ia.core;

import java.util.*;
import java.util.regex.*;

/** Local, deterministic video prompt compiler. Source facts and speech remain literal. */
public final class PromptEngine {
    private PromptEngine(){}
    public static final int ENGINE_VERSION=4;
    public static final String[] LANGUAGES={"Português","Instruções em inglês (texto original)"};
    public static final String[] LENGTHS={"Cinematográfico","Compacto"};
    public static final String[] CAMERAS={"Automático / conforme a cena","Foco em cada fala + plano conjunto final","Plano contínuo (sem cortes)"};
    private static final String[] EN_TONES={"Neutral","Comedy","Drama","Dialogue","Action"};
    public static final class Scene {
        public String idea="", initial="", people="", location="", actions="", dialogue="", camera="", end="", voices="";
        public String classifierText(){return str(idea)+"\n"+str(actions)+"\n"+str(dialogue);}
    }
    public static final class Options {
        public final boolean english,compact,continuation,referenceImage;
        public final int cameraMode;
        public final VideoProfile profile;
        public Options(boolean english,boolean compact,int cameraMode,boolean continuation){this(english,compact,cameraMode,continuation,true);}
        public Options(boolean english,boolean compact,int cameraMode,boolean continuation,boolean referenceImage){this(english,compact,cameraMode,continuation,referenceImage,VideoProfile.FLOW);}
        public Options(boolean english,boolean compact,int cameraMode,boolean continuation,boolean referenceImage,VideoProfile profile){
            if(cameraMode<0||cameraMode>=CAMERAS.length)throw new IllegalArgumentException("Modo de câmera inválido.");
            this.english=english;this.compact=compact;this.cameraMode=cameraMode;this.continuation=continuation;this.referenceImage=referenceImage;this.profile=Objects.requireNonNull(profile);
        }
        public static Options defaults(){return new Options(false,false,0,false);}
        public int key(){return (english?1:0)|(compact?2:0)|(continuation?4:0)|(cameraMode<<3)|(referenceImage?32:0)|(profile.ordinal()<<6);}
    }
    private static String str(String v){return v==null?"":v;}
    private static boolean has(String v){return !str(v).trim().isEmpty();}
    private static String tr(Options o,String pt,String en){return o.english?en:pt;}
    public static boolean isVideoPrompt(String text){return DirectPrompt.recognizes(text);}
    public static String render(Scene s,int tone){return render(s,tone,Options.defaults());}
    public static String render(Scene s,int tone,Options o){
        if(!has(s.idea)&&!has(s.actions)&&!has(s.dialogue))throw new IllegalArgumentException("Descreva a ideia, as ações ou as falas.");
        validateTone(tone);
        return DirectPrompt.render(s,tone,o);
    }
    /** Non-generative checks, kept outside the copied prompt. These are suggestions, not validation of the video. */
    public static List<String> review(Scene s,Options o){
        List<String> notes=new ArrayList<>();
        if(DirectPrompt.pasted(s.idea)){notes.add("Prompt pronto colado: preservado no idioma original; o plano conjunto final foi acrescentado.");if(has(s.actions)||has(s.dialogue)||has(s.people))notes.add("Os campos separados não entram no modo de prompt pronto. Revise o texto colado.");if(o.profile!=VideoProfile.FLOW)notes.add("O perfil não reescreve prompts prontos colados; para adaptar a estrutura, separe as seções nos campos.");return Collections.unmodifiableList(notes);}
        if(o.profile!=VideoProfile.FLOW)notes.add(o.profile.label+": "+o.profile.tip);
        if(o.profile==VideoProfile.RUNWAY&&has(s.dialogue))notes.add("O diálogo literal fica como roteiro; confira áudio e sincronização labial na ferramenta de áudio, não apenas no Gen-4.");
        if((o.profile==VideoProfile.RUNWAY||o.profile==VideoProfile.KLING)&&!o.referenceImage&&!o.continuation)notes.add("Este perfil prioriza imagem para vídeo; para texto puro, confira o modo disponível no gerador.");
        if(!has(s.people))notes.add("Se houver personagens, descreva aparência, roupa e posição.");
        if(has(s.dialogue)&&speakers(s.dialogue).isEmpty())notes.add("Falas sem rótulos claros. Revise os nomes no formato Nome: fala.");
        if(DirectPrompt.ambiguousTimeline(s.actions,s.dialogue))notes.add("Tempos e falas não correspondem de forma inequívoca. Indique o nome do falante em cada intervalo; o motor não inventa a distribuição.");
        if(has(s.dialogue)&&!has(s.voices))notes.add("Defina as vozes se quiser manter timbre e sotaque entre clipes.");
        if(!has(s.dialogue))notes.add("Nenhuma fala explicitamente fornecida. Se houver diálogo, adicione o texto exato.");
        if(o.continuation&&!has(s.initial))notes.add("Continuação ativa: informe também o estado final do clipe anterior.");
        if(has(s.camera)&&o.cameraMode!=0)notes.add("A câmera informada prevalece durante a cena. O plano conjunto no último quadro continua obrigatório se houver vários personagens.");
        if(!has(s.end))notes.add("Descreva o estado final se precisar continuar em outro clipe.");
        return Collections.unmodifiableList(notes);
    }
    /** Subtitle timings and source words are supplied by the subtitle parser, never inferred here. */
    public static String renderTranscript(String transcript,String plainDialogue,String context,String style,int tone,Options o){
        if(!has(transcript))throw new IllegalArgumentException("Transcrição vazia.");
        validateTone(tone);return DirectPrompt.transcript(transcript,plainDialogue,context,style,tone,o);
    }
    private static void validateTone(int tone){if(tone<0||tone>=TinyModel.OUTPUT)throw new IllegalArgumentException("Tom inválido.");}
    // A cautious label grammar: names may contain letters, spaces and a numeric suffix.
    // A time prefix, quoted speech, or an unlabeled continuation is deliberately ambiguous.
    private static final Pattern SPEAKER=Pattern.compile("^([\\p{L}][\\p{L}\\p{M} ._'’-]{0,38}(?:[ ]\\d{1,3})?):[ \\t]*(\\S.*)$");
    private static final Set<String> NON_SPEAKERS=new HashSet<>(Arrays.asList(
        "fala","falas","dialogo","dialogos","voz","narracao","acao","acoes","camera","cena","inicio","fim","risada","musica","som","observacao","tempo"));
    static List<String> speakers(String dialogue){
        List<String> labels=new ArrayList<>();
        for(String line:str(dialogue).split("\\r?\\n",-1)){
            if(line.trim().isEmpty())continue;
            Matcher m=SPEAKER.matcher(line.trim());
            if(!m.matches()||NON_SPEAKERS.contains(normalize(m.group(1)))||normalize(m.group(1)).matches("(eu|ele|ela|eles|elas|voce|voces|nos|a gente) .+"))return Collections.emptyList();
            labels.add(m.group(1).trim());
        }
        return labels;
    }
    private static String normalize(String s){return java.text.Normalizer.normalize(s,java.text.Normalizer.Form.NFD).replaceAll("\\p{M}+","").trim().toLowerCase(Locale.ROOT);}
    // Explicit headings only; no invented names, scenery, speech or translations.
    private static final Pattern HEADING=Pattern.compile("^\\s*([^:]{1,55}):[ \\t]*(.*)$");
    private static int fieldIndex(String title){
        switch(normalize(title)){
            case "ideia":case "ideia original":case "ideia livre":return 0;
            case "estado inicial":case "estado inicial / continuidade":case "continuidade":return 1;
            case "personagens":case "personagens e aparencia":case "elenco":return 2;
            case "cenario":case "cenario e iluminacao":return 3;
            case "acoes":case "acoes em ordem":case "sequencia de acoes":return 4;
            case "falas":case "falas exatas":case "dialogos":case "dialogos exatos":return 5;
            case "camera":case "enquadramento":return 6;
            case "estado final":case "ultimo quadro":return 7;
            case "vozes":case "vozes por personagem":return 8;
            default:return -1;
        }
    }
    /** Parse a pasted, explicitly labeled script into currently empty fields. Conflicting sections stay in the idea. */
    public static Scene organize(Scene original){
        if(DirectPrompt.pasted(original.idea))return original;
        String[] values={str(original.idea),str(original.initial),str(original.people),str(original.location),str(original.actions),str(original.dialogue),str(original.camera),str(original.end),str(original.voices)};
        String[] lines=values[0].split("\\r?\\n",-1);
        StringBuilder remaining=new StringBuilder();boolean extracted=false;
        for(int i=0;i<lines.length;){
            Matcher m=HEADING.matcher(lines[i]);int field=m.matches()?fieldIndex(m.group(1)):-1;
            if(field<=0){appendLine(remaining,lines[i++]);continue;}
            int start=i++;StringBuilder body=new StringBuilder(m.group(2));
            while(i<lines.length){Matcher n=HEADING.matcher(lines[i]);if(n.matches()&&fieldIndex(n.group(1))>=0)break;appendLine(body,lines[i++]);}
            if(!has(values[field])&&has(body.toString())){values[field]=body.toString().trim();extracted=true;}
            else for(int k=start;k<i;k++)appendLine(remaining,lines[k]);
        }
        if(!extracted)return original;
        String left=remaining.toString().trim();
        if(!has(left)&&!has(values[4])&&!has(values[5]))return original; // don't move the only usable idea away
        Scene s=new Scene();s.idea=left;s.initial=values[1];s.people=values[2];s.location=values[3];s.actions=values[4];s.dialogue=values[5];s.camera=values[6];s.end=values[7];s.voices=values[8];return s;
    }
    private static void appendLine(StringBuilder b,String line){if(b.length()>0)b.append('\n');b.append(line);}
}
