import br.com.uaiprompt.ia.core.*;
import java.io.*;
import java.util.*;
public class CoreTest {
    static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
    public static void main(String[] args)throws Exception{
        TinyModel m=new TinyModel(2026);check(TinyModel.PARAMETERS==98885,"parameter count");float initial=SeedData.train(m,1),last=SeedData.train(m,34);check(last<initial,"loss must decrease");
        int correct=0,total=0;for(int i=0;i<SeedData.EXAMPLES.length;i++)for(String s:SeedData.EXAMPLES[i]){if(TinyModel.best(m.predict(s))==i)correct++;total++;}
        String[] test={"Mostre a rotina de uma pessoa na praça", "Uma piada engraçada termina em risadas", "Uma despedida com muita tristeza", "Dois amigos conversam e um responde", "O ciclista corre e faz movimentos rápidos"};int validation=0;for(int i=0;i<test.length;i++){int k=TinyModel.best(m.predict(test[i]));if(k==i)validation++;System.out.println("Teste novo: "+test[i]+" => "+TinyModel.LABELS[k]);}
        String custom="O mascote fala a senha do café";float before=m.predict(custom)[1];for(int i=0;i<20;i++)m.train(custom,1,.1f);float after=m.predict(custom)[1];check(after>before,"personal training");
        ByteArrayOutputStream out=new ByteArrayOutputStream();m.write(out);byte[] bytes=out.toByteArray();check(bytes.length==16+4*TinyModel.PARAMETERS,"model bytes");TinyModel restored=TinyModel.read(new ByteArrayInputStream(bytes));check(Arrays.equals(m.predict(custom),restored.predict(custom)),"roundtrip");
        for(byte[] bad:new byte[][]{new byte[10],Arrays.copyOf(bytes,bytes.length-1),Arrays.copyOf(bytes,bytes.length+1)}){boolean rejected=false;try{TinyModel.read(new ByteArrayInputStream(bad));}catch(IOException e){rejected=true;}check(rejected,"bad model rejected");}
        PromptEngine.Scene scene=new PromptEngine.Scene();scene.idea="O médico chega no corredor.";scene.people="Mulher: camisa verde; médico: jaleco branco.";scene.actions="0–2 s: ele chega. 2–4 s: ela vira e sai.";scene.dialogue="Médico: Pode ir embora então, você já tá curada.";scene.end="Ela sai pela porta de entrada.";String prompt=PromptEngine.render(scene,1);for(String v:new String[]{scene.idea,scene.people,scene.actions,scene.dialogue,scene.end})check(prompt.contains(v),"verbatim scene");check(prompt.contains("Não acrescente música"),"music rule");check(!prompt.contains("Câmera:\n"),"empty optional field");boolean empty=false;try{PromptEngine.render(new PromptEngine.Scene(),0);}catch(IllegalArgumentException e){empty=true;}check(empty,"empty scene rejected");
        System.out.printf(Locale.ROOT,"Parâmetros: %d | pesos: %d bytes%nPerda inicial %.4f -> final %.4f%nTreino: %d/%d | exemplos novos manuais: %d/%d (não representa validação ampla)%nAprendizado personalizado: %.4f -> %.4f%nPASS: contagem, treino, serialização, rejeição, continuidade e campos vazios.%n",TinyModel.PARAMETERS,bytes.length,initial,last,correct,total,validation,test.length,before,after);
    }
}
