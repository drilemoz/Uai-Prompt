package br.com.uaiprompt.ia.core;

/** Offline editorial techniques adapted from published model guides; no SDK or API calls. */
public enum VideoProfile {
    FLOW("Flow / Veo", "Descreva o quadro inicial, sujeito, ações, câmera e som. Configure duração e proporção no Flow; use apenas os tempos do roteiro.",
        "https://deepmind.google/models/veo/prompt-guide/"),
    SEEDANCE("Seedance 2.x", "Priorize ações concretas em ordem cronológica, quadro de referência, câmera e som. Prefira Compacto. Use tempos ou tomadas apenas quando informados.",
        "https://docs.byteplus.com/en/docs/modelark/seedance-2-0-prompt-guide"),
    KLING("Kling", "Com imagem inicial, destaque o movimento de cada sujeito e da câmera. Use o quadro inicial/final ou vincule elementos quando a versão permitir.",
        "https://kling.ai/quickstart/image-to-video-guide"),
    RUNWAY("Runway Gen-4", "Priorize movimento e instruções afirmativas, uma cena simples por clipe. Gen-4 é o perfil visual: prepare as falas como roteiro; confira a ferramenta de áudio e sincronização separadamente.",
        "https://help.runwayml.com/hc/en-us/articles/39789879462419-Gen-4-Video-Prompting-Guide"),
    SORA("Sora 2", "Descreva enquadramento, ação e luz, e separe o diálogo em turnos identificados. Falas breves e ações simples facilitam a sincronização.",
        "https://developers.openai.com/cookbook/examples/sora/sora2_prompting_guide");

    public final String label,tip,source;
    VideoProfile(String label,String tip,String source){this.label=label;this.tip=tip;this.source=source;}
    public static String[] labels(){VideoProfile[] v=values();String[] result=new String[v.length];for(int i=0;i<v.length;i++)result[i]=v[i].label;return result;}
    public static VideoProfile at(int i){if(i<0||i>=values().length)throw new IllegalArgumentException("Perfil de vídeo inválido.");return values()[i];}
    public static int safeIndex(int i){return i>=0&&i<values().length?i:0;}
    public boolean motionFirst(){return this==KLING||this==RUNWAY||this==SEEDANCE;}
}
