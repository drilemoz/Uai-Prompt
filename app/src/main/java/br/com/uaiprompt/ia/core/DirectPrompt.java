package br.com.uaiprompt.ia.core;

import java.util.*;
import java.util.regex.*;

/** Direct shooting instructions: source facts are retained, turns are merged only when unambiguous. */
final class DirectPrompt {
    private DirectPrompt(){}
    private static final String EN_IMAGE="Use the provided image as the exact opening frame.";
    private static final String PT_IMAGE="Use a imagem fornecida como quadro inicial exato.";
    private static final String EN_PREVIOUS="Use the approved final frame from the previous clip as the exact opening frame.";
    private static final String PT_PREVIOUS="Use o último quadro aprovado do clipe anterior como quadro inicial exato.";
    private static final String EN_TEXT="Create the scene described below.";
    private static final String PT_TEXT="Crie a cena descrita abaixo.";
    static boolean recognizes(String value){
        String s=str(value).trim();
        return s.startsWith(EN_IMAGE)||s.startsWith(PT_IMAGE)||s.startsWith(EN_PREVIOUS)||s.startsWith(PT_PREVIOUS)||s.startsWith(EN_TEXT)||s.startsWith(PT_TEXT)
            ||s.startsWith("PROMPT PARA FLOW\n")||s.startsWith("PROMPT FOR FLOW\n");
    }
    static boolean pasted(String value){
        String s=str(value).trim();
        return s.startsWith(EN_IMAGE)||s.startsWith(PT_IMAGE)||s.startsWith(EN_PREVIOUS)||s.startsWith(PT_PREVIOUS)||s.startsWith(EN_TEXT)||s.startsWith(PT_TEXT);
    }
    private static String str(String v){return v==null?"":v;}
    private static boolean has(String v){return !str(v).trim().isEmpty();}
    private static String tr(PromptEngine.Options o,String pt,String en){return o.english?en:pt;}
    private static void paragraph(StringBuilder b,String s){if(has(s)){if(b.length()>0)b.append("\n\n");b.append(s.trim());}}
    private static String opening(PromptEngine.Options o){
        String first=o.continuation?tr(o,PT_PREVIOUS,EN_PREVIOUS):o.referenceImage?tr(o,PT_IMAGE,EN_IMAGE):tr(o,PT_TEXT,EN_TEXT);
        if(o.profile.motionFirst()&&(o.referenceImage||o.continuation))return first+" "+tr(o,"Mantenha os mesmos personagens, roupas, posições iniciais, expressões, objetos, cenário e iluminação.","Retain the same characters, clothing, opening positions, expressions, objects, setting and lighting.");
        return first+" "+tr(o,"Preserve todos os personagens, roupas, posições, objetos, expressões, cenário e iluminação.","Preserve all characters, clothing, positions, objects, expressions, setting and lighting.");
    }
    private static final Pattern LABEL=Pattern.compile("^([\\p{L}][\\p{L}\\p{M} ._'’-]{0,38}(?:[ ]\\d{1,3})?):[ \\t]*(\\S.*)$");
    private static String lower(String s){return s.toLowerCase(Locale.ROOT);}
    private static final class Named{
        final String name,text;
        Named(String n,String t){name=lower(n.trim());text=t;}
        String line(){return name+": "+text;}
    }
    /** Split only if every piece is an explicit character label; otherwise preserve the source. */
    private static List<Named> named(String text,boolean allowSemicolon){
        String raw=str(text).trim();
        if(raw.isEmpty())return Collections.emptyList();
        String[] lines=raw.split(allowSemicolon?"\\r?\\n|;\\s*(?=[\\p{L}][\\p{L}\\p{M} ._'’-]{0,38}(?:[ ]\\d{1,3})?:)":"\\r?\\n");
        List<Named> out=new ArrayList<>();
        for(String line:lines){if(!has(line))continue;Matcher m=LABEL.matcher(line.trim());if(!m.matches())return Collections.emptyList();out.add(new Named(m.group(1),m.group(2))); }
        return out;
    }
    private static String names(Collection<String> set,String join){
        List<String> a=new ArrayList<>(set);if(a.size()<=1)return String.join("",a);
        return String.join(", ",a.subList(0,a.size()-1))+join+a.get(a.size()-1);
    }
    private static void finalShot(StringBuilder b,PromptEngine.Options o,Collection<String> cast){
        if(o.profile==VideoProfile.RUNWAY){
            String subjects=cast.size()>1?names(cast,o.english?" and ":" e "):tr(o,"todos os personagens originais (quando houver vários)","all original characters (when there are multiple)");
            paragraph(b,tr(o,"Último quadro obrigatório: plano conjunto de "+subjects+", juntos e visíveis, com identidade, posições e ações finais preservadas no intervalo final informado, se houver.","Mandatory final frame: wide shot of "+subjects+", together and visible, with their original identities, final positions and actions preserved within the supplied final interval, if timed."));
            return;
        }
        if(o.compact&&o.profile!=VideoProfile.FLOW){
            String pt=cast.size()>1?names(cast," e "):"todos os personagens originais (se houver vários)";
            String en=cast.size()>1?names(cast," and "):"all original characters (if there are multiple)";
            paragraph(b,tr(o,"Último quadro obrigatório: plano conjunto de "+pt+", juntos e visíveis. Preserve identidade, posições e ações finais, sem substituir ou duplicar; use o intervalo final informado, se houver.",
                "Mandatory final frame: wide shot of "+en+", together and visible. Preserve their identities, final positions and actions, without duplicates or replacements; use the supplied final interval, if timed."));
            return;
        }
        if(cast.size()>1)paragraph(b,tr(o,
            "Último quadro obrigatório: volte ao plano conjunto mostrando "+names(cast," e ")+" juntos, totalmente visíveis no mesmo enquadramento. Use os personagens originais, sem recriar, duplicar ou substituir nenhum. Preserve a ação e as posições finais descritas; amplie o quadro dentro do último intervalo fornecido, se houver tempos.",
            "Mandatory final frame: return to a wide shot showing "+names(cast," and ")+" together, fully visible in the same frame. Use the exact original characters; do not recreate, duplicate or replace anyone. Preserve the specified final actions and positions; widen within the last supplied interval, if timed."));
        else paragraph(b,tr(o,
            "Último quadro obrigatório: se houver mais de um personagem na cena, volte ao plano conjunto com todos os personagens originais visíveis juntos. Não recrie, duplique ou substitua nenhum; preserve a ação e as posições finais descritas.",
            "Mandatory final frame: if the scene contains more than one character, return to a wide shot with all original characters visible together. Do not recreate, duplicate or replace anyone; preserve the specified final actions and positions."));
    }
    private static void constraints(StringBuilder b,PromptEngine.Options o){
        if(o.profile==VideoProfile.RUNWAY){
            paragraph(b,tr(o,"Quadro limpo, anatomia consistente, elenco original e somente as ações descritas. Áudio: somente as falas e sons expressamente solicitados, sem música ou legendas.","Clean frame, consistent anatomy, original cast and only the described actions. Audio: only explicitly requested speech and sounds, no music or subtitles."));
            return;
        }
        paragraph(b,tr(o,
            "Não acrescente música, legendas, diálogos ou risadas não solicitadas. Não invente personagens nem ações; evite duplicações e membros extras.",
            "No music, subtitles, additional dialogue or unrequested laughter. Do not invent characters or actions; avoid duplicates and extra limbs."));
    }
    private static final Pattern TIMING=Pattern.compile("(?<![\\p{L}\\d])(?:\\[)?\\d+(?:[.,]\\d+)?\\s*(?:s|segundos?)?\\s*(?:[-–—]|a|to)\\s*\\d+(?:[.,]\\d+)?\\s*(?:s|segundos?)?\\s*(?:\\])?\\s*:",Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE);
    private static List<String> actionParts(String actions){
        if(!has(actions))return Collections.emptyList();
        List<Integer> cuts=new ArrayList<>();Matcher m=TIMING.matcher(actions);while(m.find())cuts.add(m.start());
        if(cuts.isEmpty())return Collections.singletonList(actions.trim());
        List<String> out=new ArrayList<>();if(cuts.get(0)>0&&has(actions.substring(0,cuts.get(0))))out.add(actions.substring(0,cuts.get(0)).trim());
        for(int i=0;i<cuts.size();i++)out.add(actions.substring(cuts.get(i),i+1<cuts.size()?cuts.get(i+1):actions.length()).trim());
        return out;
    }
    private static final Pattern SPEECH_VERB=Pattern.compile("(?iu)\\b(?:asks?|says?|replies|responds?|speaks?|tells?|answers?|pergunta|responde|fala|diz|questiona)\\b");
    private static boolean mentions(String text,String name){return Pattern.compile("(?iu)(?<![\\p{L}\\p{N}])"+Pattern.quote(name)+"(?![\\p{L}\\p{N}])").matcher(text).find();}
    private static boolean matchingAction(String action,Named next,Set<String> labels){
        if(!TIMING.matcher(action).lookingAt()||!SPEECH_VERB.matcher(action).find()||!mentions(action,next.name))return false;
        for(String other:labels)if(!other.equals(next.name)&&mentions(action,other))return false;
        return true;
    }
    private static void timeline(StringBuilder b,String actions,String dialogue,PromptEngine.Options o,boolean explicitCamera){
        List<Named> turns=PromptEngine.speakers(dialogue).isEmpty()?Collections.emptyList():named(dialogue,false);
        Set<String> speakers=new LinkedHashSet<>();for(Named d:turns)speakers.add(d.name);
        List<String> parts=actionParts(actions);int next=0;
        // Only interleave dialogue when the entire timed sequence has a unique speaker-to-turn match.
        List<Integer> assignment=new ArrayList<>();for(String action:parts){if(next<turns.size()&&matchingAction(action,turns.get(next),speakers)){assignment.add(next++);}else assignment.add(-1);}
        boolean integrated=!turns.isEmpty()&&next==turns.size();
        if(integrated){
            for(int i=0;i<parts.size();i++){String block=parts.get(i);int index=assignment.get(i);if(index>=0){Named d=turns.get(index);
                if(!explicitCamera&&o.cameraMode!=2&&!containsCamera(block))block+=" "+tr(o,"Enquadre o rosto de "+d.name+".","Frame "+d.name+"'s face.");
                paragraph(b,block+(block.contains(d.text)?"":"\n\n"+d.line()));
            }else paragraph(b,block);}
        }else{
            // Never manufacture a time allocation or guess which person speaks in a given action.
            if(has(actions))paragraph(b,actions);
            if(has(dialogue)){
                if(!turns.isEmpty()){
                    StringBuilder lines=new StringBuilder();for(Named d:turns){if(lower(str(actions)).contains(lower(d.line())))continue;if(lines.length()>0)lines.append('\n');lines.append(d.line());}
                    if(lines.length()>0)paragraph(b,(o.profile==VideoProfile.SORA?tr(o,"Diálogo — falas exatas, na ordem original:","Dialogue — exact lines in the original order:"):o.profile==VideoProfile.SEEDANCE?tr(o,"Diálogo sincronizado com as ações, no idioma original:","Dialogue synchronized with the actions, in the original language:"):tr(o,"Respeite as seguintes falas na ordem indicada, sincronizadas com as ações descritas:","Deliver these exact lines in order, synchronized with the described actions:"))+"\n"+lines);
                }else paragraph(b,tr(o,"Preserve este texto e a ordem; não atribua falas sem identificação confirmada:","Preserve this text and its order; do not assign speech without confirmed speaker identities:")+"\n"+dialogue);
            }
        }
    }
    static boolean ambiguousTimeline(String actions,String dialogue){
        if(!TIMING.matcher(str(actions)).find()||!has(dialogue))return false;
        List<Named> turns=PromptEngine.speakers(dialogue).isEmpty()?Collections.emptyList():named(dialogue,false);
        if(turns.isEmpty())return true;
        Set<String> speakers=new LinkedHashSet<>();for(Named turn:turns)speakers.add(turn.name);
        int next=0;for(String part:actionParts(actions))if(next<turns.size()&&matchingAction(part,turns.get(next),speakers))next++;
        return next<turns.size();
    }
    private static boolean containsCamera(String s){return Pattern.compile("(?iu)\\b(?:camera|câmera|close-up|enquadre|plano|shot|framing|frame|zoom)\\b").matcher(s).find();}
    private static void speechRules(StringBuilder b,String dialogue,Collection<String> cast,PromptEngine.Options o,boolean transcript){
        List<String> labels=PromptEngine.speakers(dialogue);
        if(labels.isEmpty()){
            if(has(dialogue))paragraph(b,tr(o,"Não atribua falas a personagens sem identificação inequívoca.","Do not assign lines to characters without confirmed speaker identities."));
            return;
        }
        Set<String> speakers=new LinkedHashSet<>();for(String a:labels)speakers.add(lower(a));
        if(transcript)paragraph(b,tr(o,"Confirme os nomes de falantes da legenda antes de atribuir vozes.","Confirm speakers from the subtitle labels before assigning voices."));
        if(speakers.size()==1){
            String speaker=speakers.iterator().next();List<String> others=new ArrayList<>(cast);others.remove(speaker);
            if(!transcript){String line=tr(o,"Somente "+speaker+" fala. ","Only "+speaker+" speaks. ");
                line+=others.isEmpty()?tr(o,"Todos os demais personagens permanecem completamente em silêncio.","All other characters remain completely silent."):tr(o,names(others," e ")+(others.size()==1?" permanece completamente em silêncio.":" permanecem completamente em silêncio."),names(others," and ")+(others.size()==1?" remains completely silent.":" remain completely silent."));
                paragraph(b,line);
            }
        }else paragraph(b,tr(o,"Apenas o falante indicado pronuncia sua fala; os demais ficam em silêncio e não mexem a boca. Não troque as vozes.","Only the indicated character speaks each line; the others stay silent without lip-sync. Do not swap voices."));
        if(!o.compact)paragraph(b,tr(o,"Mantenha a voz, o sotaque e a sincronização labial de cada falante constantes.","Keep each speaker's voice, accent and lip-sync consistent."));
    }
    static String render(PromptEngine.Scene s,int tone,PromptEngine.Options o){
        StringBuilder b=new StringBuilder();
        if(pasted(s.idea)){
            // A complete pasted shooting prompt is kept intact. The mandatory final-frame rule is appended in its source language.
            String text=s.idea.trim();boolean en=text.startsWith(EN_IMAGE)||text.startsWith(EN_PREVIOUS)||text.startsWith(EN_TEXT);
            PromptEngine.Options language=new PromptEngine.Options(en,o.compact,o.cameraMode,o.continuation,o.referenceImage);
            paragraph(b,text);
            Set<String> labels=new LinkedHashSet<>();Matcher firstTime=TIMING.matcher(text);
            if(firstTime.find()){String pre=text.substring(0,firstTime.start());for(String line:pre.split("\r?\n")){Matcher name=LABEL.matcher(line.trim());if(name.matches()&&!PromptEngine.speakers(line).isEmpty())labels.add(lower(name.group(1)));}}
            if(!text.contains("Mandatory final frame:")&&!text.contains("Último quadro obrigatório:"))finalShot(b,language,labels);
            String lowerText=lower(text);if(!lowerText.contains("music")&&!lowerText.contains("música")&&!lowerText.contains("musica"))constraints(b,language);
            return b.toString();
        }
        paragraph(b,opening(o));
        String idea=localized(s.idea,0,o),initial=localized(s.initial,1,o),people=localized(s.people,2,o),location=localized(s.location,3,o),actions=localized(s.actions,4,o),camera=localized(s.camera,6,o),end=localized(s.end,7,o),voices=localized(s.voices,8,o);
        paragraph(b,idea);paragraph(b,initial);
        boolean earlyMotion=(o.profile==VideoProfile.KLING||o.profile==VideoProfile.RUNWAY)&&!has(s.dialogue)&&has(actions);
        if(earlyMotion)paragraph(b,actions);
        paragraph(b,location);
        List<Named> castLines=named(people,true),voiceLines=named(voices,true);
        Map<String,String> voiceMap=new LinkedHashMap<>();for(Named v:voiceLines)voiceMap.merge(v.name,v.text,(a,c)->a+" "+c);
        Set<String> cast=new LinkedHashSet<>();
        if(!castLines.isEmpty()){
            for(Named person:castLines){cast.add(person.name);String voice=voiceMap.remove(person.name);
                paragraph(b,person.line()+(voice==null?"":tr(o," Voz: "," Voice: ")+voice));}
            if(voiceLines.isEmpty())paragraph(b,voices);else for(Map.Entry<String,String> entry:voiceMap.entrySet())paragraph(b,entry.getKey()+tr(o,": voz ",": voice ")+entry.getValue());
        }else{paragraph(b,people);paragraph(b,voices);}
        if(has(camera)&&!o.profile.motionFirst())paragraph(b,camera);
        else if(!has(camera)&&o.cameraMode==2)paragraph(b,tr(o,"Mantenha um plano contínuo durante as falas e ações, até abrir o enquadramento final.","Use a continuous shot during the dialogue and actions, then widen for the final frame."));
        else if(!has(camera)&&has(s.dialogue)&&!containsCamera(actions))paragraph(b,tr(o,"Mostre o rosto do falante identificado em cada nova fala.","Show the identified speaker's face on each new line."));
        if(o.profile==VideoProfile.SEEDANCE&&has(actions)&&!o.compact)paragraph(b,tr(o,"Ações em sequência:","Action sequence:"));
        if(o.profile==VideoProfile.SORA&&has(actions)&&TIMING.matcher(actions).find())paragraph(b,tr(o,"Tomadas e diálogo sincronizado:","Shots and synchronized dialogue:"));
        if(!earlyMotion)timeline(b,actions,s.dialogue,o,has(camera));
        if(has(camera)&&o.profile.motionFirst())paragraph(b,camera);
        speechRules(b,s.dialogue,cast,o,false);
        if(o.compact&&o.profile==VideoProfile.RUNWAY&&has(actions)){
            // Keep the scene concise; the source already describes the movement.
        }else if(o.compact){
            String[] pt={"","Interpretação naturalmente bem-humorada.","Interpretação emocional natural.","Interpretação natural em cada fala.","Movimento natural e coerente."};
            String[] en={"","Naturally humorous delivery.","Natural emotional performance.","Natural delivery on each line.","Natural and coherent motion."};
            paragraph(b,tr(o,pt[tone],en[tone]));
        }else{
            String[] pt={"","Mantenha o ritmo natural de comédia, sem risadas antes da hora indicada.","Mantenha a interpretação emocional natural.","Use pausas e reações naturais durante o diálogo.","Mantenha os movimentos naturais e coerentes."};
            String[] en={"","Keep natural comedic timing, without laughter before the specified moment.","Use natural emotional performances.","Use natural pauses and reactions during dialogue.","Keep movement natural and coherent."};
            paragraph(b,tr(o,pt[tone],en[tone]));
        }
        paragraph(b,end);
        if((o.profile==VideoProfile.SORA||(o.profile==VideoProfile.SEEDANCE&&!o.compact))&&has(s.dialogue))paragraph(b,tr(o,"Falas audíveis no idioma original, com as palavras fornecidas literalmente.","Audible dialogue in its original language, using the exact supplied words."));
        finalShot(b,o,cast);
        constraints(b,o);
        return b.toString();
    }
    private static String localized(String text,int field,PromptEngine.Options o){return o.english?PromptLibrary.englishField(text,field):str(text);}
    static String transcript(String text,String plain,String context,String style,int tone,PromptEngine.Options o){
        StringBuilder b=new StringBuilder();paragraph(b,opening(o));
        paragraph(b,tr(o,"Estilo visual: ","Visual style: ")+style);paragraph(b,context);
        if(o.profile==VideoProfile.SORA)paragraph(b,tr(o,"Diálogo e tempos da fonte:","Dialogue and source timings:"));
        else if(o.profile==VideoProfile.SEEDANCE)paragraph(b,tr(o,"Sequência de falas e ações da fonte:","Source sequence of dialogue and actions:"));
        paragraph(b,text);
        if(o.cameraMode==2)paragraph(b,tr(o,"Mantenha o plano contínuo durante as falas, até o enquadramento final.","Keep a continuous shot during dialogue until the final framing."));
        else paragraph(b,tr(o,"Mostre o rosto do falante identificado durante cada fala, se a referência permitir.","Show the identified speaker's face during each line, if the reference permits."));
        speechRules(b,plain,Collections.emptyList(),o,true);finalShot(b,o,Collections.emptyList());constraints(b,o);
        return b.toString();
    }
}
