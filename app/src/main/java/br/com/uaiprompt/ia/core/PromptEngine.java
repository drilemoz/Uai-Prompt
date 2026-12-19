package br.com.uaiprompt.ia.core;

import java.util.*;
import java.util.regex.*;

/** Local, deterministic video prompt compiler. Source facts and speech remain literal. */
public final class PromptEngine {
    private PromptEngine(){}
    public static final int ENGINE_VERSION=2;
    public static final String[] LANGUAGES={"Português","Instruções em inglês (texto original)"};
    public static final String[] LENGTHS={"Cinematográfico","Compacto"};
    public static final String[] CAMERAS={"Automático / conforme a cena","Foco em cada fala + plano conjunto final","Plano contínuo (sem cortes)"};
    private static final String[] EN_TONES={"Neutral","Comedy","Drama","Dialogue","Action"};
    public static final class Scene {
        public String idea="", initial="", people="", location="", actions="", dialogue="", camera="", end="", voices="";
        public String classifierText(){return str(idea)+"\n"+str(actions)+"\n"+str(dialogue);}
    }
    public static final class Options {
        public final boolean english,compact,continuation;
        public final int cameraMode;
        public Options(boolean english,boolean compact,int cameraMode,boolean continuation){
            if(cameraMode<0||cameraMode>=CAMERAS.length)throw new IllegalArgumentException("Modo de câmera inválido.");
            this.english=english;this.compact=compact;this.cameraMode=cameraMode;this.continuation=continuation;
        }
        public static Options defaults(){return new Options(false,false,0,false);}
        public int key(){return (english?1:0)|(compact?2:0)|(continuation?4:0)|(cameraMode<<3);}
    }
    private static String str(String v){return v==null?"":v;}
    private static boolean has(String v){return !str(v).trim().isEmpty();}
    private static String tr(Options o,String pt,String en){return o.english?en:pt;}
    public static boolean isVideoPrompt(String text){return str(text).startsWith("PROMPT PARA FLOW\n")||str(text).startsWith("PROMPT FOR FLOW\n");}
    public static String render(Scene s,int tone){return render(s,tone,Options.defaults());}
    public static String render(Scene s,int tone,Options o){
        if(!has(s.idea)&&!has(s.actions)&&!has(s.dialogue))throw new IllegalArgumentException("Descreva a ideia, as ações ou as falas.");
        validateTone(tone);
        StringBuilder b=header(tone,o);
        field(b,tr(o,"Cena / intenção","Scene / intent"),s.idea);
        if(o.continuation)paragraph(b,tr(o,
            "CONTINUIDADE: use o último quadro aprovado como quadro inicial exato. Não reinicie a cena. Preserve roupas, posições, expressões, objetos, enquadramento, iluminação e cenário; modifique apenas o que foi solicitado.",
            "CONTINUITY: use the approved final frame as the exact opening frame. Do not restart the scene. Preserve wardrobe, positions, expressions, objects, framing, lighting and setting; change only what was requested."));
        else if(!o.compact)paragraph(b,tr(o,"Se houver um quadro anterior fornecido, preserve sua composição e altere somente o que a cena pedir.","If a previous frame is supplied, preserve its composition and change only what the scene requests."));
        field(b,tr(o,"Estado inicial","Opening state"),s.initial);
        if(!has(s.initial)&&!o.compact&&!o.continuation)paragraph(b,tr(o,"Abertura sugerida: estabeleça os sujeitos e o ambiente já descritos antes de iniciar a ação, sem acrescentar novos elementos.","Suggested opening: establish the described subjects and environment before the action, without introducing new elements."));
        field(b,tr(o,"Elenco e identidade visual","Cast and visual identity"),s.people);
        field(b,tr(o,"Vozes por personagem","Character voices"),s.voices);
        field(b,tr(o,"Cenário e iluminação","Setting and lighting"),s.location);
        field(b,tr(o,"Sequência de ações (sincronize com as falas)","Action sequence (synchronize with dialogue)"),s.actions);
        if(!has(s.actions)&&!o.compact)paragraph(b,tr(o,"Desenvolvimento sugerido: execute apenas o acontecimento indicado na ideia ou nas falas, em ordem natural; não acrescente ações independentes.","Suggested development: perform only the event specified by the idea or dialogue, in a natural order; do not add independent actions."));
        if(has(s.dialogue)){
            field(b,tr(o,"Diálogos exatos em português brasileiro (ou idioma original)","Exact dialogue (Brazilian Portuguese or original language)"),s.dialogue);
            speechRules(b,o,s.dialogue,false);
        }
        cameraRules(b,o,s.camera,has(s.dialogue));
        field(b,tr(o,"Estado final / último quadro","Final state / last frame"),s.end);
        if(!has(s.end)&&!o.compact)paragraph(b,tr(o,
            "Finalize a última ação descrita e mantenha o estado resultante, sem inventar uma nova reação ou um novo acontecimento.",
            "End on the last described action and retain its resulting state, without inventing another reaction or event."));
        finish(b,o);
        return b.toString().trim();
    }
    /** Non-generative checks, kept outside the copied prompt. These are suggestions, not validation of the video. */
    public static List<String> review(Scene s,Options o){
        List<String> notes=new ArrayList<>();
        if(!has(s.people))notes.add("Se houver personagens, descreva aparência, roupa e posição.");
        if(has(s.dialogue)&&speakers(s.dialogue).isEmpty())notes.add("Falas sem rótulos claros. Revise os nomes no formato Nome: fala.");
        if(has(s.dialogue)&&!has(s.voices))notes.add("Defina as vozes se quiser manter timbre e sotaque entre clipes.");
        if(!has(s.dialogue))notes.add("Nenhuma fala explicitamente fornecida. Se houver diálogo, adicione o texto exato.");
        if(o.continuation&&!has(s.initial))notes.add("Continuação ativa: informe também o estado final do clipe anterior.");
        if(has(s.camera)&&o.cameraMode!=0)notes.add("A câmera informada na cena prevalece sobre a câmera automática.");
        if(!has(s.end))notes.add("Descreva o estado final se precisar continuar em outro clipe.");
        return Collections.unmodifiableList(notes);
    }
    /** Subtitle timings and source words are supplied by the subtitle parser, never inferred here. */
    public static String renderTranscript(String transcript,String plainDialogue,String context,String style,int tone,Options o){
        if(!has(transcript))throw new IllegalArgumentException("Transcrição vazia.");
        validateTone(tone);StringBuilder b=header(tone,o);
        field(b,tr(o,"Estilo visual","Visual style"),style);
        if(o.continuation)paragraph(b,tr(o,
            "CONTINUIDADE: iniciar no último quadro aprovado, mantendo personagens, roupas, posições, expressões, iluminação, objetos e cenário.",
            "CONTINUITY: start on the approved last frame, preserving cast, wardrobe, positions, expressions, lighting, objects and setting."));
        field(b,tr(o,"Referência visual fornecida","Provided visual reference"),context);
        field(b,tr(o,"Transcrição de referência em ordem (tempos relativos quando fornecidos)","Reference transcript in order (relative timings when supplied)"),transcript);
        speechRules(b,o,plainDialogue,true);
        // Context can contain camera directions, so all automatic suggestions remain subordinate to it.
        cameraRules(b,o,"",true);
        paragraph(b,tr(o,"Estado inicial, ações visíveis e estado final: seguir a referência visual confirmada e a transcrição. Não inferir ações ausentes a partir da legenda.","Opening state, visible actions and final state: follow the confirmed visual reference and transcript. Do not infer missing actions from subtitles."));
        finish(b,o);return b.toString().trim();
    }
    private static void validateTone(int tone){if(tone<0||tone>=TinyModel.OUTPUT)throw new IllegalArgumentException("Tom inválido.");}
    private static StringBuilder header(int tone,Options o){
        StringBuilder b=new StringBuilder(tr(o,"PROMPT PARA FLOW\n\n","PROMPT FOR FLOW\n\n"));
        if(tone!=0)field(b,tr(o,"Tom da cena","Scene tone"),o.english?EN_TONES[tone]:TinyModel.LABELS[tone]);
        if(!o.compact){
            String[] pt={"Priorize movimentos naturais e coerentes.","Use ritmo de comédia, com pausas e reações naturais; risadas somente se solicitadas.","Use expressões sutis e coerentes com o sentimento descrito.","Priorize a interpretação natural, as pausas e as reações entre interlocutores.","Mantenha a movimentação fluida, legível e coerente com a sequência descrita."};
            String[] en={"Prioritize natural, coherent motion.","Use comedic pacing, natural pauses and reactions; laughter only when requested.","Use subtle expressions consistent with the described emotion.","Prioritize natural acting, pauses and listener reactions.","Keep motion fluid, readable and consistent with the described sequence."};
            paragraph(b,tr(o,pt[tone],en[tone]));
        }
        return b;
    }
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
    private static void speechRules(StringBuilder b,Options o,String dialogue,boolean transcript){
        List<String> labels=speakers(dialogue);
        if(!labels.isEmpty()){
            // Do not copy the speech text again: repeating the script can cause duplicate delivery.
            StringBuilder order=new StringBuilder();
            for(String label:labels){if(order.length()>0)order.append(" → ");order.append(label);}
            field(b,transcript?tr(o,"Rótulos aparentes (confirme os falantes; não pronunciar)","Apparent labels (confirm speakers; do not pronounce)"):tr(o,"Ordem de fala (rótulos; não pronunciar)","Speaking order (labels; do not pronounce)"),order.toString());
            if(transcript)paragraph(b,tr(o,"Use os rótulos apenas quando forem nomes de falantes confirmados pela referência. Não deduza identidade ou atribuição a partir de texto ambíguo.","Use labels only when confirmed as speaker names by the reference. Do not deduce identity or attribution from ambiguous text."));
            if(o.compact)paragraph(b,tr(o,"Só o falante identificado pronuncia sua linha; demais não falam. Não troque vozes nem repita falas.","Only the identified speaker delivers their line; others stay silent. Do not swap voices or repeat lines."));
            else paragraph(b,tr(o,"Apenas o personagem identificado em cada fala deve pronunciá-la. Os demais não falam nem mexem a boca; podem reagir de modo natural se isso respeitar a cena. Não troque vozes, nomes ou falas; não repita linhas.","Only the character identified on each dialogue line delivers it. Others stay silent and do not lip-sync; they may react naturally when consistent with the scene. Never swap voices, names or lines; never repeat lines."));
        }else {
            paragraph(b,tr(o,"Há falas sem identificação inequívoca. Preserve o texto e a ordem exatos; não atribua vozes ou personagens sem confirmação.","Some speech lacks unambiguous speaker identification. Preserve exact text and order; do not assign voices or characters without confirmation."));
        }
        if(!o.compact)paragraph(b,tr(o,"Sincronize boca e voz do falante, com timbre, sotaque, ritmo e volume consistentes. Não sobreponha falas, salvo quando a fonte explicitamente indicar sobreposição.","Synchronize the speaker's mouth and voice with consistent timbre, accent, pace and volume. Do not overlap lines unless the source explicitly calls for overlap."));
    }
    private static void cameraRules(StringBuilder b,Options o,String explicit,boolean hasSpeech){
        if(has(explicit)){field(b,tr(o,"Câmera","Camera"),explicit);if(!o.compact)paragraph(b,tr(o,"Respeite o enquadramento descrito e não introduza cortes incompatíveis.","Respect the specified framing and do not introduce incompatible cuts."));return;}
        String instruction;
        if(o.cameraMode==2)instruction=tr(o,"Plano contínuo, sem cortes. Mantenha o sujeito principal legível no enquadramento.","Continuous shot without cuts. Keep the main subject readable in frame.");
        else if(o.cameraMode==1&&hasSpeech)instruction=tr(o,"Quando o falante estiver identificado e visível na cena, enquadre seu rosto em cada nova fala, sem alterar a ordem. Na última reação ou ação, volte ao plano conjunto dos personagens presentes, se houver mais de um. Não acrescente risadas ou falas.","When a speaker is identified and visible in the scene, frame their face on each new line without changing the order. On the last reaction or action, return to a group shot of the existing cast if more than one is present. Do not add laughter or dialogue.");
        else if(hasSpeech)instruction=tr(o,"Enquadramento claro de quem fala e de quem ouve; prefira mostrar o falante identificado durante sua fala. Não imponha cortes quando a referência exigir um plano fixo.","Clearly frame speaker and listener; favor the identified speaker during their line. Do not impose cuts when the reference requires a fixed shot.");
        else instruction=tr(o,"Enquadramento estável que mostre a ação e o sujeito descritos; sem movimentos ou cortes desnecessários.","Stable framing that shows the described action and subject; avoid unnecessary moves or cuts.");
        paragraph(b,tr(o,"Câmera sugerida (somente na ausência de instruções na referência): ","Suggested camera (only if the reference gives no camera instructions): ")+instruction);
    }
    private static void finish(StringBuilder b,Options o){
        if(o.compact){
            paragraph(b,tr(o,"Mantenha elenco, roupas, objetos, posições, luz e cenário. Sem duplicações, membros extras ou mudanças involuntárias. Não invente ações, personagens ou falas. Não acrescente música. Use só tempos fornecidos; sem orientação ou duração total.","Preserve cast, clothes, props, positions, lighting and setting. No duplicates, extra limbs or unintended changes. No invented actions, cast or dialogue. Do not add music. Use only supplied timings; omit orientation and total duration."));
            return;
        }
        paragraph(b,tr(o,
            "Preserve os personagens, roupas, objetos, posições, iluminação e cenário. Não duplique personagens ou objetos. Evite membros extras, deformações e mudanças involuntárias de aparência. Não invente falas, ações ou personagens. Não acrescente música. Mantenha apenas os tempos de ações explicitamente informados; não especifique orientação ou duração total.",
            "Preserve cast, clothing, objects, positions, lighting and setting. Do not duplicate characters or objects. Avoid extra limbs, distortions and unintended appearance changes. Do not invent dialogue, actions or characters. Do not add music. Use only explicitly supplied action timings; do not specify orientation or total duration."));
    }
    private static void field(StringBuilder b,String label,String value){if(has(value))b.append(label).append(":\n").append(value).append("\n\n");}
    private static void paragraph(StringBuilder b,String value){b.append(value).append("\n\n");}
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
