package br.com.uaiprompt.ia.core;

/** The classifier suggests a tone; scene facts are copied verbatim, never generated. */
public final class PromptEngine {
    public static final class Scene {
        public String idea="", initial="", people="", location="", actions="", dialogue="", camera="", end="";
        public String classifierText(){return idea+"\n"+actions+"\n"+dialogue;}
    }
    public static String render(Scene s,int tone){
        if(s.idea.trim().isEmpty()&&s.actions.trim().isEmpty()&&s.dialogue.trim().isEmpty())throw new IllegalArgumentException("Descreva a ideia, as ações ou as falas.");
        if(tone<0||tone>=TinyModel.OUTPUT)throw new IllegalArgumentException("Tom inválido");
        StringBuilder b=new StringBuilder("PROMPT PARA FLOW\n\n");
        if(tone!=0) field(b,"Tom aprovado",TinyModel.LABELS[tone]);
        field(b,"Ideia original (seguir fielmente)",s.idea);field(b,"Estado inicial",s.initial);field(b,"Personagens e aparência",s.people);field(b,"Cenário e iluminação",s.location);field(b,"Ações na ordem informada",s.actions);field(b,"Diálogos exatos em português brasileiro",s.dialogue);field(b,"Câmera",s.camera);field(b,"Estado final",s.end);
        b.append("Diretrizes: preserve a continuidade do quadro anterior quando fornecido. Mantenha personagens, roupas, posições, expressões, objetos, iluminação e cenário conforme descritos; altere apenas o que foi solicitado. Não invente falas, ações, personagens ou detalhes. Não acrescente música. Siga somente os tempos de ações explicitamente informados. Não especifique orientação ou duração total.");
        return b.toString();
    }
    private static void field(StringBuilder b,String label,String value){if(value!=null&&!value.trim().isEmpty())b.append(label).append(":\n").append(value).append("\n\n");}
}
