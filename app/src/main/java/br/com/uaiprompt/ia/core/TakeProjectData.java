package br.com.uaiprompt.ia.core;

import java.io.*;
import java.util.Properties;

/** Portable local project snapshot. No model weights or images are embedded. */
public final class TakeProjectData {
    public final String title,people,voices,location,script;
    public final int language,length,camera,tone,videoProfile;
    public final boolean reference;
    public TakeProjectData(String title,String people,String voices,String location,String script,int language,int length,int camera,int tone,boolean reference){this(title,people,voices,location,script,language,length,camera,tone,reference,0);}
    public TakeProjectData(String title,String people,String voices,String location,String script,int language,int length,int camera,int tone,boolean reference,int videoProfile){
        VideoProfile.at(videoProfile);this.videoProfile=videoProfile;
        this.title=bounded(title,120,"Nome");this.people=bounded(people,12000,"Personagens");this.voices=bounded(voices,8000,"Vozes");this.location=bounded(location,8000,"Cenário");this.script=bounded(script,TakePlanner.MAX_SCRIPT,"Roteiro");
        if(language<0||language>=PromptEngine.LANGUAGES.length||length<0||length>=PromptEngine.LENGTHS.length||camera<0||camera>=PromptEngine.CAMERAS.length||tone<0||tone>TinyModel.OUTPUT)throw new IllegalArgumentException("Configuração de projeto inválida.");
        this.language=language;this.length=length;this.camera=camera;this.tone=tone;this.reference=reference;
    }
    private static String bounded(String value,int max,String name){String s=value==null?"":value;if(s.length()>max)throw new IllegalArgumentException(name+" acima do limite.");return s;}
    public String encode(){
        Properties p=new Properties();p.setProperty("version","1");p.setProperty("title",title);p.setProperty("people",people);p.setProperty("voices",voices);p.setProperty("location",location);p.setProperty("script",script);
        p.setProperty("language",Integer.toString(language));p.setProperty("length",Integer.toString(length));p.setProperty("camera",Integer.toString(camera));p.setProperty("tone",Integer.toString(tone));p.setProperty("reference",Boolean.toString(reference));p.setProperty("videoProfile",Integer.toString(videoProfile));
        try{StringWriter out=new StringWriter();p.store(out,"Uai Prompt IA project");return out.toString();}catch(IOException impossible){throw new IllegalStateException(impossible);}
    }
    public static TakeProjectData decode(String encoded){
        if(encoded==null||encoded.length()>480000)throw new IllegalArgumentException("Projeto salvo inválido.");
        try{Properties p=new Properties();p.load(new StringReader(encoded));
            if(!"1".equals(p.getProperty("version")))throw new IllegalArgumentException("Versão de projeto não suportada.");
            String reference=p.getProperty("reference");
            if(!"true".equals(reference)&&!"false".equals(reference))throw new IllegalArgumentException("Configuração de imagem inválida.");
            return new TakeProjectData(p.getProperty("title",""),p.getProperty("people",""),p.getProperty("voices",""),p.getProperty("location",""),p.getProperty("script",""),
                Integer.parseInt(p.getProperty("language")),Integer.parseInt(p.getProperty("length")),Integer.parseInt(p.getProperty("camera")),Integer.parseInt(p.getProperty("tone")),Boolean.parseBoolean(reference),Integer.parseInt(p.getProperty("videoProfile","0")));
        }catch(IOException|NumberFormatException e){throw new IllegalArgumentException("Projeto salvo inválido.",e);}
    }
}
