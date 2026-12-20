package br.com.uaiprompt.ia.core;

import java.util.*;
import java.util.regex.*;

/** Offline take planning: explicit divisions only. Never fabricates dialogue or timing. */
public final class TakePlanner {
    private TakePlanner(){}
    public static final int MAX_SCRIPT=64*1024,MAX_TAKES=30,MAX_PACKAGE=180000;
    private static final Pattern MARKER=Pattern.compile("(?iu)^\\s*(?:take|clipe|parte)\\s+(\\d{1,3})\\s*(?:(?:[:.\\-–—])\\s*(.*))?\\s*$");
    private static final Pattern SEPARATOR=Pattern.compile("^\\s*-{3,}\\s*$");
    public static final class Take {
        public final String title,text;
        Take(String title,String text){this.title=title;this.text=text;}
    }
    public static final class Planned {
        public final Take take;
        public final String prompt;
        public final List<String> notes;
        Planned(Take take,String prompt,List<String> notes){this.take=take;this.prompt=prompt;this.notes=Collections.unmodifiableList(new ArrayList<>(notes));}
    }
    public static final class Profile {
        public final String people,voices,location;
        public Profile(String people,String voices,String location){this.people=str(people);this.voices=str(voices);this.location=str(location);}
    }
    private static String str(String s){return s==null?"":s;}
    private static boolean has(String s){return !str(s).trim().isEmpty();}
    private static void add(List<Take> out,String title,StringBuilder body){
        String value=body.toString().trim();
        if(!has(value))throw new IllegalArgumentException("Há um take vazio. Escreva o conteúdo ou remova a divisão.");
        if(out.size()>=MAX_TAKES)throw new IllegalArgumentException("Limite de 30 takes por projeto. Divida o roteiro.");
        out.add(new Take(has(title)?title:"Take "+(out.size()+1),value));
    }
    /** Explicit headers (TAKE 1:, CLIPE 2:, PARTE 3:) or a line --- divide takes. */
    public static List<Take> parse(String source){
        if(!has(source))throw new IllegalArgumentException("Cole ou escreva um roteiro.");
        if(source.length()>MAX_SCRIPT)throw new IllegalArgumentException("Roteiro acima de 64 mil caracteres.");
        String[] lines=source.replace("\r\n","\n").replace('\r','\n').split("\\n",-1);
        List<Take> out=new ArrayList<>();StringBuilder body=new StringBuilder();String title="";boolean started=false;
        for(String line:lines){
            Matcher m=MARKER.matcher(line);
            boolean marker=m.matches(),separator=SEPARATOR.matcher(line).matches();
            if(marker||separator){
                if(has(body.toString())){if(!started&&marker)throw new IllegalArgumentException("Há texto antes do primeiro TAKE. Mova informações compartilhadas ao perfil ou marque esse trecho como take.");add(out,title,body);body.setLength(0);}
                else if(started)throw new IllegalArgumentException("Há uma divisão de take sem conteúdo.");
                title=marker?"Take "+m.group(1)+(has(m.group(2))?" — "+m.group(2).trim():""):"";
                started=true;continue;
            }
            if(body.length()>0)body.append('\n');body.append(line);
        }
        if(has(body.toString()))add(out,title,body);else if(started)throw new IllegalArgumentException("O último take está vazio.");
        if(out.isEmpty())throw new IllegalArgumentException("Nenhum take encontrado.");
        return Collections.unmodifiableList(out);
    }
    public static PromptEngine.Scene scene(Take take){
        if(DirectPrompt.pasted(take.text))throw new IllegalArgumentException(take.title+": use um roteiro em campos, não um prompt pronto; a continuidade precisa dos mesmos personagens.");
        PromptEngine.Scene s=new PromptEngine.Scene();s.idea=take.text;
        return PromptEngine.organize(s);
    }
    /** Shared descriptions reappear in every take unless a take explicitly supplies its own field. */
    public static List<Planned> compile(List<Take> takes,Profile profile,PromptEngine.Options opts,int fixedTone,TinyModel model){
        if(takes==null||takes.isEmpty()||takes.size()>MAX_TAKES)throw new IllegalArgumentException("Planeje entre 1 e 30 takes.");
        if(fixedTone< -1||fixedTone>=TinyModel.OUTPUT)throw new IllegalArgumentException("Tom inválido.");
        List<Planned> out=new ArrayList<>();String previousEnd="";
        for(int i=0;i<takes.size();i++){
            Take take=takes.get(i);PromptEngine.Scene s=scene(take);List<String> notes=new ArrayList<>();
            if(!has(s.people))s.people=profile.people;else if(has(profile.people)&&!s.people.equals(profile.people))notes.add("Este take possui elenco próprio; confira a continuidade com o perfil compartilhado.");
            if(!has(s.voices))s.voices=profile.voices;else if(has(profile.voices)&&!s.voices.equals(profile.voices))notes.add("Este take possui vozes próprias; confira se mantêm a identidade dos personagens.");
            if(!has(s.location))s.location=profile.location;else if(has(profile.location)&&!s.location.equals(profile.location))notes.add("Cenário específico deste take; confira a transição.");
            boolean continuing=opts.continuation||i>0;
            if(i>0&&!has(s.initial)&&has(previousEnd))s.initial=(opts.english?"At the opening frame only (previous take’s final state): ":"Somente no quadro inicial (estado final do take anterior): ")+previousEnd;
            if(i>0&&!has(previousEnd)&&!has(s.initial))notes.add("Use o último quadro aprovado do take anterior; nenhum estado final foi inventado.");
            PromptEngine.Options current=new PromptEngine.Options(opts.english,opts.compact,opts.cameraMode,continuing,opts.referenceImage,opts.profile);
            int tone=fixedTone>=0?fixedTone:model==null?0:PromptLibrary.automaticTone(model,s);
            String prompt=PromptEngine.render(s,tone,current);
            notes.addAll(PromptEngine.review(s,current));
            out.add(new Planned(take,prompt,notes));previousEnd=str(s.end);
        }
        return Collections.unmodifiableList(out);
    }
    public static String packageText(List<Planned> plan){
        if(plan==null||plan.isEmpty())throw new IllegalArgumentException("Gere o projeto primeiro.");
        StringBuilder b=new StringBuilder();
        for(int i=0;i<plan.size();i++){
            b.append("=== ").append(plan.get(i).take.title).append(" ===\n").append(plan.get(i).prompt).append("\n\n");
            if(b.length()>MAX_PACKAGE)throw new IllegalArgumentException("Pacote acima do limite. Copie os takes individualmente.");
        }
        return b.toString().trim();
    }
}
