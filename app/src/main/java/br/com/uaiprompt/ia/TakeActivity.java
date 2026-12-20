package br.com.uaiprompt.ia;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.os.Bundle;
import android.net.Uri;
import android.text.*;
import android.view.View;
import android.widget.*;
import br.com.uaiprompt.ia.core.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

public final class TakeActivity extends Activity {
    private static final int EXPORT=41,MAX_SAVED=12;
    private static final String PROJECT_PREFIX="project:";
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private StudioUi ui;
    private EditText title,people,voices,location,script;
    private Spinner language,length,camera,tone,takes,videoProfile;
    private CheckBox reference;
    private TextView status,takePreview,takeCounter,prompt,review,profileTip;
    private Button planButton,generate,previous,next,copy,copyAll,save;
    private List<TakePlanner.Take> parsed=Collections.emptyList();
    private List<TakePlanner.Planned> results=Collections.emptyList();
    private boolean busy=false,restoring=false,settingTake=false;
    private int outputIndex=0;
    private String pendingExport="";
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        ui=new StudioUi(this,"Estúdio de takes",new String[]{"Projeto","Takes","Resultado"},new String[]{"▤","▣","✓"},true);
        status=ui.status();status.setText("Roteiro em vários clipes, com continuidade.");
        LinearLayout project=ui.page(0),planning=ui.page(1),out=ui.page(2);
        ui.section(project,"Projeto de vídeo","Defina o elenco uma vez e reaproveite nos próximos takes.");
        LinearLayout profile=ui.card(project);
        title=field(profile,"Nome do projeto","Ex.: Louro na varanda",1,120);title.setSingleLine(true);
        LinearLayout controls=ui.row();profile.addView(controls);
        LinearLayout saveSlot=ui.column(),openSlot=ui.column();controls.addView(saveSlot,new LinearLayout.LayoutParams(0,-2,1f));LinearLayout.LayoutParams slot=new LinearLayout.LayoutParams(0,-2,1f);slot.leftMargin=ui.dp(8);controls.addView(openSlot,slot);
        ui.button(saveSlot,"Salvar projeto",false,v->saveNamed());ui.button(openSlot,"Abrir projetos",false,v->openNamed());
        ui.button(profile,"Novo projeto",false,v->newProject());
        people=field(profile,"Personagens compartilhados","senhor: roupa, aparência e posição",4,12000);
        voices=field(profile,"Vozes compartilhadas","senhor: voz, timbre e sotaque",3,8000);
        location=field(profile,"Cenário compartilhado","Local, objetos, iluminação",3,8000);
        LinearLayout scriptCard=ui.card(project);
        script=field(scriptCard,"Roteiro completo","TAKE 1:\nAções: ...\nFalas: ...\nEstado final: ...\n\nTAKE 2:\nAções: ...",12,TakePlanner.MAX_SCRIPT);
        ui.note(scriptCard,"Separe por TAKE 1:, TAKE 2: ou uma linha --- . Não são inventados tempos nem cortes no meio de falas.");
        ui.button(scriptCard,"Carregar exemplo de dois takes",false,v->confirmExample());
        LinearLayout settings=ui.card(project);
        videoProfile=spinner(settings,"IA de vídeo",VideoProfile.labels(),0);
        profileTip=ui.text(VideoProfile.FLOW.tip,13,StudioUi.MUTED,false);ui.add(settings,profileTip,10);
        language=spinner(settings,"Idioma das instruções",PromptEngine.LANGUAGES,1);
        length=spinner(settings,"Nível de detalhe",PromptEngine.LENGTHS,1);
        camera=spinner(settings,"Câmera",PromptEngine.CAMERAS,1);
        String[] tones=new String[TinyModel.OUTPUT+1];tones[0]="Automático (IA local)";System.arraycopy(TinyModel.LABELS,0,tones,1,TinyModel.OUTPUT);
        tone=spinner(settings,"Tom",tones,0);
        reference=new CheckBox(this);reference.setTextColor(StudioUi.TEXT);reference.setText("Primeiro take usa uma imagem inicial");reference.setChecked(true);ui.add(settings,reference,8);
        ui.note(settings,"Takes seguintes usam o último quadro aprovado do anterior. O quadro final reúne o elenco.");
        planButton=ui.button(project,"Planejar takes",true,v->prepare());

        ui.section(planning,"Conferir takes","Selecione um trecho para revisar o roteiro original.");
        LinearLayout planCard=ui.card(planning);
        takes=spinner(planCard,"Take selecionado",new String[]{"Nenhum"},0);
        takePreview=ui.output(planCard,"Planeje o roteiro no Projeto.");
        ui.button(planning,"Voltar ao projeto",false,v->ui.show(0));
        generate=ui.button(planning,"Gerar prompts de todos os takes",true,v->generateAll());

        ui.section(out,"Prompts por take","Copie apenas o take que está produzindo.");
        LinearLayout navigation=ui.card(out);
        takeCounter=ui.text("Nenhum prompt gerado",17,StudioUi.TEXT,true);ui.add(navigation,takeCounter,12);
        LinearLayout row=ui.row();navigation.addView(row);
        LinearLayout left=ui.column(),right=ui.column();row.addView(left,new LinearLayout.LayoutParams(0,-2,1f));LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(0,-2,1f);rp.leftMargin=ui.dp(8);row.addView(right,rp);
        previous=ui.button(left,"‹ Anterior",false,v->move(-1));next=ui.button(right,"Próximo ›",false,v->move(1));
        copy=ui.button(out,"Copiar este take",true,v->{if(!results.isEmpty())copyText(results.get(outputIndex).prompt);});
        copyAll=ui.button(out,"Copiar pacote completo",false,v->{try{copyText(TakePlanner.packageText(results));}catch(Exception e){toast(e.getMessage());}});
        save=ui.button(out,"Salvar pacote em TXT",false,v->exportAll());
        review=ui.text("",13,StudioUi.MUTED,false);ui.add(out,review,10);
        prompt=ui.output(out,"Gere os takes primeiro.");
        restore();
        for(EditText e:new EditText[]{title,people,voices,location,script})e.addTextChangedListener(watcher(this::invalidate));
        for(Spinner s:new Spinner[]{language,length,camera,tone,videoProfile})s.setOnItemSelectedListener(listener(()->{if(!restoring)invalidateResults();}));
        takes.setOnItemSelectedListener(listener(this::showSelected));
        reference.setOnCheckedChangeListener((v,b)->{if(!restoring)invalidateResults();});
        ui.show(0);refresh();
    }
    private EditText field(LinearLayout r,String name,String hint,int lines,int max){EditText e=ui.field(r,name,hint,Math.min(2,lines),Math.max(2,lines));e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});return e;}
    private Spinner spinner(LinearLayout r,String name,String[] values,int index){ui.label(r,name);Spinner s=new Spinner(this,Spinner.MODE_DROPDOWN);ui.spinnerStyle(s);ui.adapt(s,values,index);ui.add(r,s,10);return s;}
    private AdapterView.OnItemSelectedListener listener(Runnable r){return new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,View v,int n,long id){if(!restoring)r.run();}};}
    private TextWatcher watcher(Runnable r){return new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){}public void afterTextChanged(Editable e){if(!restoring)r.run();}};}
    private void toast(String s){Toast.makeText(this,s==null?"Erro":s,Toast.LENGTH_LONG).show();}
    private void copyText(String s){((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Uai Prompt",s));toast("Copiado.");}
    private String val(EditText e){return e.getText().toString();}
    private void restore(){
        restoring=true;SharedPreferences p=getSharedPreferences("take_project",MODE_PRIVATE);
        title.setText(p.getString("title",""));people.setText(p.getString("people",""));voices.setText(p.getString("voices",""));location.setText(p.getString("location",""));script.setText(p.getString("script",""));
        videoProfile.setSelection(VideoProfile.safeIndex(p.getInt("videoProfile",0)));
        language.setSelection(Math.max(0,Math.min(PromptEngine.LANGUAGES.length-1,p.getInt("language",1))));
        length.setSelection(Math.max(0,Math.min(PromptEngine.LENGTHS.length-1,p.getInt("length",1))));
        camera.setSelection(Math.max(0,Math.min(PromptEngine.CAMERAS.length-1,p.getInt("camera",1))));
        tone.setSelection(Math.max(0,Math.min(TinyModel.OUTPUT,p.getInt("tone",0))));reference.setChecked(p.getBoolean("reference",true));restoring=false;
    }
    private TakeProjectData snapshot(){
        return new TakeProjectData(val(title).trim(),val(people),val(voices),val(location),val(script),Math.max(0,language.getSelectedItemPosition()),Math.max(0,length.getSelectedItemPosition()),Math.max(0,camera.getSelectedItemPosition()),Math.max(0,tone.getSelectedItemPosition()),reference.isChecked(),VideoProfile.safeIndex(videoProfile.getSelectedItemPosition()));
    }
    private SharedPreferences saved(){return getSharedPreferences("take_saved_projects",MODE_PRIVATE);}
    private List<String> savedNames(){
        List<String> names=new ArrayList<>();
        for(String key:saved().getAll().keySet())if(key.startsWith(PROJECT_PREFIX))names.add(key.substring(PROJECT_PREFIX.length()));
        names.sort(String.CASE_INSENSITIVE_ORDER);return names;
    }
    private void saveNamed(){
        if(busy)return;
        try{TakeProjectData project=snapshot();if(project.title.isEmpty()){toast("Dê um nome ao projeto.");title.requestFocus();return;}
            String key=PROJECT_PREFIX+project.title;
            if(saved().contains(key)){new AlertDialog.Builder(this).setTitle("Atualizar projeto salvo?").setMessage(project.title).setNegativeButton("Cancelar",null).setPositiveButton("Salvar",(d,w)->storeNamed(project)).show();}
            else if(savedNames().size()>=MAX_SAVED)toast("Limite de 12 projetos. Exclua um em Abrir projetos.");
            else storeNamed(project);
        }catch(Exception ex){toast(ex.getMessage());}
    }
    private void storeNamed(TakeProjectData project){
        saved().edit().putString(PROJECT_PREFIX+project.title,project.encode()).apply();toast("Projeto salvo: "+project.title);
    }
    private void openNamed(){
        if(busy)return;List<String> names=savedNames();if(names.isEmpty()){toast("Nenhum projeto salvo.");return;}
        new AlertDialog.Builder(this).setTitle("Projetos salvos").setItems(names.toArray(new String[0]),(d,i)->{
            String name=names.get(i);
            new AlertDialog.Builder(this).setTitle(name).setMessage("Abrir substitui o rascunho atual. A exclusão afeta apenas o projeto salvo.")
                .setNegativeButton("Cancelar",null)
                .setNeutralButton("Excluir",(x,w)->new AlertDialog.Builder(this).setTitle("Excluir projeto salvo?").setMessage(name).setNegativeButton("Cancelar",null).setPositiveButton("Excluir",(dd,ww)->{saved().edit().remove(PROJECT_PREFIX+name).apply();toast("Projeto excluído.");}).show())
                .setPositiveButton("Abrir",(x,w)->{try{applyProject(TakeProjectData.decode(saved().getString(PROJECT_PREFIX+name,null)));status.setText("Projeto carregado: "+name);}catch(Exception ex){toast(ex.getMessage());}}).show();
        }).show();
    }
    private void newProject(){
        if(busy)return;
        new AlertDialog.Builder(this).setTitle("Novo projeto?").setMessage("Limpa o rascunho atual, sem apagar os projetos salvos.").setNegativeButton("Cancelar",null).setPositiveButton("Novo",(d,w)->{applyProject(new TakeProjectData("","","","","",1,1,1,0,true));status.setText("Novo projeto.");}).show();
    }
    private void applyProject(TakeProjectData p){
        restoring=true;title.setText(p.title);people.setText(p.people);voices.setText(p.voices);location.setText(p.location);script.setText(p.script);
        videoProfile.setSelection(p.videoProfile);language.setSelection(p.language);length.setSelection(p.length);camera.setSelection(p.camera);tone.setSelection(p.tone);reference.setChecked(p.reference);restoring=false;invalidate();
    }
    @Override protected void onPause(){super.onPause();getSharedPreferences("take_project",MODE_PRIVATE).edit().putString("title",val(title)).putString("people",val(people)).putString("voices",val(voices)).putString("location",val(location)).putString("script",val(script)).putInt("videoProfile",videoProfile.getSelectedItemPosition()).putInt("language",language.getSelectedItemPosition()).putInt("length",length.getSelectedItemPosition()).putInt("camera",camera.getSelectedItemPosition()).putInt("tone",tone.getSelectedItemPosition()).putBoolean("reference",reference.isChecked()).apply();}
    private void invalidate(){
        parsed=Collections.emptyList();settingTake=true;ui.adapt(takes,new String[]{"Nenhum"},0);settingTake=false;
        takePreview.setText("Roteiro alterado. Planeje novamente.");invalidateResults();status.setText("Roteiro alterado.");
    }
    private void invalidateResults(){results=Collections.emptyList();outputIndex=0;showResult();refresh();}
    private void refresh(){
        profileTip.setText(VideoProfile.at(VideoProfile.safeIndex(videoProfile.getSelectedItemPosition())).tip);
        for(View v:new View[]{title,people,voices,location,script,language,length,camera,tone,reference,videoProfile,planButton})v.setEnabled(!busy);
        takes.setEnabled(!busy&&!parsed.isEmpty());generate.setEnabled(!busy&&!parsed.isEmpty());boolean ready=!busy&&!results.isEmpty();
        copy.setEnabled(ready);copyAll.setEnabled(ready);save.setEnabled(ready);previous.setEnabled(ready&&outputIndex>0);next.setEnabled(ready&&outputIndex+1<results.size());
    }
    private void prepare(){
        if(busy)return;try{
            parsed=TakePlanner.parse(val(script));invalidateResults();String[] options=new String[parsed.size()];
            for(int i=0;i<options.length;i++)options[i]=parsed.get(i).title;settingTake=true;ui.adapt(takes,options,0);settingTake=false;showSelected();
            status.setText(parsed.size()+" take(s) planejado(s)");refresh();ui.show(1);ui.scrollTop();
        }catch(Exception ex){toast(ex.getMessage());}
    }
    private void showSelected(){if(settingTake||parsed.isEmpty())return;int i=takes.getSelectedItemPosition();if(i>=0&&i<parsed.size())takePreview.setText(parsed.get(i).text);}
    private void generateAll(){
        if(busy||parsed.isEmpty())return;List<TakePlanner.Take> input=new ArrayList<>(parsed);TakePlanner.Profile profile=new TakePlanner.Profile(val(people),val(voices),val(location));
        PromptEngine.Options opts=new PromptEngine.Options(language.getSelectedItemPosition()==1,length.getSelectedItemPosition()==1,Math.max(0,camera.getSelectedItemPosition()),false,reference.isChecked(),VideoProfile.at(VideoProfile.safeIndex(videoProfile.getSelectedItemPosition())));
        int selectedTone=tone.getSelectedItemPosition()-1;int start=Math.max(0,takes.getSelectedItemPosition());results=Collections.emptyList();outputIndex=0;showResult();busy=true;refresh();status.setText("Compondo todos os takes…");
        worker.execute(()->{try{TinyModel model=null;if(selectedTone<0){try(InputStream in=new android.util.AtomicFile(new File(getFilesDir(),"model.uai")).openRead()){model=TinyModel.read(in);}catch(IOException ignored){}}
            List<TakePlanner.Planned> built=TakePlanner.compile(input,profile,opts,selectedTone,model);
            runOnUiThread(()->{if(isDestroyed())return;results=built;outputIndex=Math.min(start,results.size()-1);busy=false;status.setText(results.size()+" prompt(s) gerado(s)");showResult();refresh();ui.show(2);ui.scrollTop();});
        }catch(Exception ex){runOnUiThread(()->{if(isDestroyed())return;busy=false;refresh();status.setText("Não foi possível gerar.");toast(ex.getMessage());});}});
    }
    private void move(int direction){if(busy||results.isEmpty())return;int i=outputIndex+direction;if(i<0||i>=results.size())return;outputIndex=i;showResult();refresh();ui.scrollTop();}
    private void showResult(){
        if(results.isEmpty()){takeCounter.setText("Nenhum prompt gerado");prompt.setText("Gere os takes primeiro.");review.setText("");return;}
        TakePlanner.Planned p=results.get(outputIndex);takeCounter.setText((outputIndex+1)+" de "+results.size()+" • "+p.take.title);
        prompt.setText(p.prompt);review.setText(p.notes.isEmpty()?"Revise o resultado no gerador de vídeo.":"• "+String.join("\n• ",p.notes));
    }
    private void exportAll(){
        if(busy||results.isEmpty())return;try{pendingExport=TakePlanner.packageText(results);Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/plain").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"uai-takes.txt");startActivityForResult(i,EXPORT);}catch(Exception ex){toast(ex.getMessage());}
    }
    @Override protected void onActivityResult(int req,int code,Intent data){super.onActivityResult(req,code,data);if(req!=EXPORT||code!=RESULT_OK||data==null||data.getData()==null||pendingExport.isEmpty())return;
        String value=pendingExport;pendingExport="";Uri uri=data.getData();busy=true;refresh();worker.execute(()->{try(OutputStream out=getContentResolver().openOutputStream(uri,"w")){if(out==null)throw new IOException("Destino indisponível.");out.write(value.getBytes(StandardCharsets.UTF_8));runOnUiThread(()->{if(!isDestroyed()){busy=false;refresh();toast("Pacote salvo.");}});}catch(Exception ex){runOnUiThread(()->{if(!isDestroyed()){busy=false;refresh();toast(ex.getMessage());}});}});
    }
    private void confirmExample(){
        if(busy)return;new AlertDialog.Builder(this).setTitle("Carregar exemplo?").setMessage("Substitui seu projeto atual.").setNegativeButton("Cancelar",null).setPositiveButton("Carregar",(d,w)->{
            title.setText("Conversa na varanda");people.setText("senhor: Elderly man wearing a straw hat and blue plaid shirt.\nlouro: Green parrot with yellow and blue feathers on his head.");
            voices.setText("senhor: Deep slightly raspy voice, natural Minas Gerais accent.\nlouro: Playful parrot voice, natural Minas Gerais accent.");
            location.setText("Rural porch with warm sunset lighting. Louro remains on his original perch.");
            script.setText("TAKE 1: Pergunta\nAções: 0–7s: senhor asks while the camera shows his face.\n7–8s: senhor closes his mouth and waits.\nFalas: senhor: Ô Louro, a vizinha agora tá fitness, só come salada... que que cê acha?\nEstado final: Both remain in their original positions, silent. No laughter yet.\n\nTAKE 2: Resposta\nAções: louro replies; senhor listens silently. After the reply, both laugh.\nFalas: louro: Uai sô, salada não enche papo nem de papagaio!\nEstado final: Both laugh together while remaining in their original positions.");
            status.setText("Exemplo carregado. Planeje os takes.");
        }).show();
    }
    @Override public void onBackPressed(){if(ui.selected()>0)ui.show(ui.selected()-1);else super.onBackPressed();}
    @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
}
