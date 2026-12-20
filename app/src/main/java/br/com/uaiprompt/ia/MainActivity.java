package br.com.uaiprompt.ia;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.util.AtomicFile;
import android.view.*;
import android.widget.*;
import android.text.InputType;
import br.com.uaiprompt.ia.core.*;
import java.io.*;
import java.util.Locale;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private TinyModel model;
    private AtomicFile stored;
    private TextView status, result, last, checks, profileTip;
    private StudioUi ui;
    private Button copy, detailToggle,themeDark,themeLight;
    private LinearLayout details, detailCard;
    private boolean dirty=false, restoring=false;
    private int renderedTone=0,renderedOptions=0;
    private EditText idea, initial, people, location, actions, dialogue, camera, end, voices;
    private Spinner tone,language,length,cameraMode,videoProfile;
    private CheckBox continuation,referenceImage;
    private Button predict, generate, train, export, load, automatic, example, clear, organize;
    private int nextExample=0;
    private boolean busy=true;
    private static final int IMPORT=10, EXPORT=11;
    private static final String PREPARING="Preparando prompt inicial…";
    @Override public void onCreate(Bundle state){
        StudioUi.applyTheme(this);super.onCreate(state);stored=new AtomicFile(new File(getFilesDir(),"model.uai"));
        ui=new StudioUi(this,"Uai Prompt IA",new String[]{"Início","Criar","Resultado","Modelo"},new String[]{"⌂","＋","▤","⚙"},false);
        status=ui.status();
        LinearLayout home=ui.page(0), editor=ui.page(1), out=ui.page(2), modelPage=ui.page(3);
        ui.section(home,"O que vamos criar hoje?","Prompts de vídeo e conteúdo, direto no celular.");
        LinearLayout hero=ui.card(home);hero.setBackground(ui.gradient(ui.colors.heroStart,ui.colors.heroEnd,20));
        ui.add(hero,ui.text("✦  Criar prompt",24,ui.colors.text,true),7);
        ui.note(hero,"Transforme sua ideia em um prompt adaptado ao gerador de vídeo.");
        ui.button(hero,"Começar",true,v->ui.show(1));
        ui.tiles(home,new String[]{"Detalhes da cena","Importar legenda","Exemplos","Modelo local"},
                new String[]{"Personagens, falas e cenário","SRT, VTT ou texto","Cenas prontas e editáveis","Aparência e pesos da IA"},
                new String[]{"▣","⇧","▤","⚙"},new Runnable[]{
                    ()->{ui.show(1);setDetails(true);ui.scrollTo(detailCard);},()->{if(busy)toast("Aguarde o modelo local.");else startActivity(new Intent(this,SubtitleActivity.class));},
                    ()->{ui.show(1);if(!busy)confirmExample();},()->ui.show(3)});
        LinearLayout multi=ui.card(home);
        ui.add(multi,ui.text("Estúdio de takes",19,ui.colors.text,true),6);
        ui.note(multi,"Crie vários clipes com o mesmo elenco, vozes e cenário.");
        ui.button(multi,"Abrir projeto em takes",true,v->{if(busy)toast("Aguarde o modelo local.");else startActivity(new Intent(this,TakeActivity.class));});
        ui.add(home,ui.text("Último prompt",19,ui.colors.text,true),8);
        LinearLayout recent=ui.card(home);last=ui.text("Nenhum prompt gerado.",14,ui.colors.muted,false);last.setMaxLines(3);ui.add(recent,last,10);
        ui.button(recent,"Abrir resultado",false,v->ui.show(2));

        ui.section(editor,"Criar prompt","Comece com uma ideia. Os demais detalhes são opcionais.");
        LinearLayout quick=ui.card(editor);
        idea=field(quick,"Ideia livre","Ex.: dois vizinhos conversam no corredor; ou cole um prompt pronto");
        StudioUi.ActionGrid ideaTools=ui.actions(quick,2);
        organize=ui.action(ideaTools,"Organizar roteiro",false,v->{PromptEngine.Scene old=scene(),organized=PromptEngine.organize(old);if(old==organized){toast("Nenhuma seção explícita nova. Use Personagens:, Falas:, Ações: etc.");return;}fillScene(organized);setDetails(true);toast("Seções organizadas. Revise antes de gerar.");});
        clear=ui.action(ideaTools,"Nova ideia",false,v->new AlertDialog.Builder(this).setTitle("Começar nova cena?").setMessage("Os campos e o prompt atuais serão limpos.").setNegativeButton("Cancelar",null).setPositiveButton("Limpar",(d,w)->{fillScene(new PromptEngine.Scene());continuation.setChecked(false);tone.setSelection(0);setPrompt("Descreva sua nova ideia e gere o prompt.");idea.requestFocus();}).show());
        videoProfile=option(quick,"IA de vídeo",VideoProfile.labels());
        profileTip=ui.text(VideoProfile.FLOW.tip,13,ui.colors.muted,false);ui.add(quick,profileTip,10);
        automatic=ui.button(quick,"✦  Gerar automaticamente",true,v->automaticPrompt());
        StudioUi.ActionGrid examples=ui.actions(quick,2);
        example=ui.action(examples,"Próximo exemplo",false,v->confirmExample());
        ui.action(examples,"Senhor e Louro",false,v->{if(busy){toast("Aguarde o modelo local.");return;}new AlertDialog.Builder(this).setTitle("Carregar exemplo do Louro?").setMessage("Substitui a cena atual pelo exemplo de 0–8 segundos.").setNegativeButton("Cancelar",null).setPositiveButton("Carregar",(d,w)->{PromptEngine.Scene sample=PromptLibrary.louro();fillScene(sample);language.setSelection(1);length.setSelection(1);cameraMode.setSelection(1);referenceImage.setChecked(true);continuation.setChecked(false);tone.setSelection(1);setPrompt(PromptEngine.render(sample,1,options()),1);ui.show(2);ui.scrollTop();}).show();});
        detailCard=ui.card(editor);
        detailToggle=ui.button(detailCard,"Detalhes da cena  +",false,v->setDetails(details.getVisibility()!=View.VISIBLE));
        details=ui.column();detailCard.addView(details,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout sceneCard=details;
        initial=field(sceneCard,"Estado inicial / continuidade","Como terminou o clipe anterior?");
        people=field(sceneCard,"Personagens","Nome, idade, aparência, roupas e posições");
        voices=field(sceneCard,"Vozes dos personagens","Nome: timbre, sotaque, ritmo e expressão");
        location=field(sceneCard,"Cenário e iluminação","Local, objetos, luz");
        actions=field(sceneCard,"Ações em ordem","Informe os segundos apenas se desejar");
        dialogue=field(sceneCard,"Falas exatas","Nome: fala, uma por linha");
        camera=field(sceneCard,"Câmera","Opcional");
        end=field(sceneCard,"Estado final","Posições e expressões no último quadro");
        setDetails(state!=null&&state.getBoolean("detailsOpen",false));
        LinearLayout outputSettings=ui.card(editor);
        ui.add(outputSettings,ui.text("Configuração do prompt",19,ui.colors.text,true),12);
        language=option(outputSettings,"Idioma das instruções",PromptEngine.LANGUAGES);
        length=option(outputSettings,"Nível de detalhe",PromptEngine.LENGTHS);
        cameraMode=option(outputSettings,"Câmera automática",PromptEngine.CAMERAS);
        ui.note(outputSettings,"Os prompts são diretos; as falas permanecem no idioma original. Os exemplos internos têm descrições em inglês. Textos livres não são traduzidos automaticamente.");
        referenceImage=new CheckBox(this);referenceImage.setText("Usar imagem fornecida como quadro inicial exato");referenceImage.setTextColor(ui.colors.text);referenceImage.setChecked(true);ui.add(outputSettings,referenceImage,7);
        ui.note(outputSettings,"O último quadro mostra todos os personagens originais juntos quando há mais de um.");
        continuation=new CheckBox(this);continuation.setText("Continuar do último quadro aprovado");continuation.setTextColor(ui.colors.text);continuation.setPadding(0,ui.dp(8),0,ui.dp(8));ui.add(outputSettings,continuation,8);
        LinearLayout mood=ui.card(editor);
        ui.add(mood,ui.text("Tom da cena",19,ui.colors.text,true),10);
        tone=new Spinner(this,Spinner.MODE_DROPDOWN);ui.spinnerStyle(tone);ui.adapt(tone,TinyModel.LABELS,0);ui.add(mood,tone,12);
        StudioUi.ActionGrid toneActions=ui.actions(mood,2);
        predict=ui.action(toneActions,"Sugerir tom",false,v->suggest());
        train=ui.action(toneActions,"Ensinar tom",false,v->teach());
        ui.note(mood,"O ensino atualiza os pesos locais.");
        generate=ui.button(editor,"Gerar prompt manualmente",true,v->{try{setPrompt(PromptEngine.render(scene(),tone.getSelectedItemPosition(),options()));ui.show(2);ui.scrollTop();}catch(Exception e){toast(e.getMessage());}});

        ui.section(out,"Seu resultado","Revise o prompt antes de usar na IA de vídeo.");
        StudioUi.ActionGrid outputActions=ui.actions(out,2);
        copy=ui.action(outputActions,"Copiar prompt",true,v->{if(ready()){((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Prompt "+options().profile.label,result.getText()));toast("Prompt copiado");}else toast("Gere um prompt atualizado primeiro.");});
        ui.action(outputActions,"Voltar à edição",false,v->ui.show(1));
        LinearLayout reviewCard=ui.card(out);
        ui.add(reviewCard,ui.text("Verificação da cena",17,ui.colors.text,true),8);
        checks=ui.text("Gere um prompt para verificar os detalhes.",13,ui.colors.muted,false);ui.add(reviewCard,checks,4);
        result=ui.output(out,PREPARING);

        ui.section(modelPage,"Modelo e ajustes","Gerencie a aparência e a IA local.");
        LinearLayout appearance=ui.card(modelPage);
        ui.add(appearance,ui.text("Aparência",19,ui.colors.text,true),8);
        StudioUi.ActionGrid themes=ui.actions(appearance,2);
        themeDark=ui.action(themes,ui.light?"Escuro":"✓ Escuro",!ui.light,v->changeTheme(false));
        themeLight=ui.action(themes,ui.light?"✓ Claro":"Claro",ui.light,v->changeTheme(true));
        themeDark.setSelected(!ui.light);themeLight.setSelected(ui.light);
        themeDark.setContentDescription(ui.light?"Tema escuro":"Tema escuro selecionado");
        themeLight.setContentDescription(ui.light?"Tema claro selecionado":"Tema claro");
        LinearLayout info=ui.card(modelPage);
        ui.add(info,ui.text("IA integrada",20,ui.colors.text,true),8);
        ui.add(info,ui.text(String.format(new Locale("pt","BR"),"%,d parâmetros",TinyModel.PARAMETERS),18,ui.colors.accent,true),8);
        ui.note(info,"A rede classifica o tom. O novo motor monta instruções cinematográficas e preserva dados e falas. Não é um chatbot nem um tradutor de linguagem livre.");
        LinearLayout filesCard=ui.card(modelPage);
        ui.add(filesCard,ui.text("Backup dos pesos",18,ui.colors.text,true),9);
        StudioUi.ActionGrid backups=ui.actions(filesCard,2);
        export=ui.action(backups,"Exportar .uai",true,v->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"uai-prompt-model.uai");startActivityForResult(i,EXPORT);});
        load=ui.action(backups,"Importar .uai",false,v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,IMPORT);});
        LinearLayout guides=ui.card(modelPage);
        ui.add(guides,ui.text("Técnicas de vídeo",19,ui.colors.text,true),8);
        ui.note(guides,"Toque em um modelo para ver as técnicas e abrir o guia oficial.");
        StudioUi.ActionGrid modelGuides=ui.actions(guides,2);
        for(VideoProfile profile:VideoProfile.values()){
            ui.action(modelGuides,profile.label,false,v->new AlertDialog.Builder(this).setTitle(profile.label)
                .setMessage(profile.tip+"\n\nAs técnicas são locais. Abrir o guia exige internet.")
                .setNegativeButton("Fechar",null).setPositiveButton("Abrir guia oficial",(d,w)->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(profile.source)));}catch(Exception e){toast("Nenhum navegador disponível.");}}).show());
        }
        ui.note(modelPage,"Uai Prompt IA • 0.1.0-alpha.13");
        restoring=true;restoreDraft();restoring=false;refreshResult();
        for(EditText e:fields())e.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int c,int f){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(android.text.Editable e){markDirty();}
        });
        tone.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(android.widget.AdapterView<?> p){}
            public void onItemSelected(android.widget.AdapterView<?> p,View v,int n,long id){if(!restoring&&n!=renderedTone)markDirty();else refreshResult();}
        });
        for(Spinner control:new Spinner[]{language,length,cameraMode,videoProfile})control.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> p){}
            public void onItemSelected(AdapterView<?> p,View v,int n,long id){if(!restoring&&options().key()!=renderedOptions)markDirty();else refreshResult();}
        });
        referenceImage.setOnCheckedChangeListener((v,checked)->{if(!restoring&&options().key()!=renderedOptions)markDirty();else refreshResult();});
        continuation.setOnCheckedChangeListener((v,checked)->{if(!restoring&&options().key()!=renderedOptions)markDirty();else refreshResult();});
        ui.show(state==null?0:state.getInt("page",0));
        setBusy(true,"Preparando pesos locais…");
        worker.execute(()->{try{String message; if(stored.getBaseFile().exists()||new File(stored.getBaseFile()+".bak").exists()){try(InputStream in=stored.openRead()){model=TinyModel.read(in);}message="Modelo local carregado.";}else{model=new TinyModel(2026);float loss=SeedData.train(model,35);PromptLibrary.train(model,15);save(model);message=String.format(Locale.ROOT,"Modelo inicial treinado • perda base %.3f",loss);}runOnUiThread(()->{if(isDestroyed())return;setBusy(false,message);if(result.getText().toString().equals(PREPARING)){if(scene().classifierText().trim().isEmpty())showExample();else {try{setPrompt(PromptEngine.render(scene(),tone.getSelectedItemPosition(),options()));}catch(IllegalArgumentException ignored){automaticPrompt(false);}}}});}catch(Exception e){failed("Falha ao iniciar: "+e.getMessage());}});
    }
    private void fillScene(PromptEngine.Scene s){idea.setText(s.idea);initial.setText(s.initial);people.setText(s.people);location.setText(s.location);actions.setText(s.actions);dialogue.setText(s.dialogue);camera.setText(s.camera);end.setText(s.end);voices.setText(s.voices);}
    private void showExample(){int i=nextExample;nextExample=(i+1)%PromptLibrary.size();PromptEngine.Scene s=PromptLibrary.scene(i);fillScene(s);continuation.setChecked(false);tone.setSelection(PromptLibrary.tone(i));setPrompt(PromptEngine.render(s,PromptLibrary.tone(i),options()),PromptLibrary.tone(i));status.setText("Exemplo "+(i+1)+" de "+PromptLibrary.size()+" • editável e offline");}
    private void confirmExample(){if(scene().classifierText().trim().isEmpty()){showExample();return;}new AlertDialog.Builder(this).setTitle("Carregar exemplo?").setMessage("Os campos atuais serão substituídos por uma cena da biblioteca.").setNegativeButton("Cancelar",null).setPositiveButton("Carregar",(d,w)->showExample()).show();}
    private void automaticPrompt(){automaticPrompt(true);}
    private void automaticPrompt(boolean navigate){if(busy||model==null)return;try{PromptEngine.Scene raw=scene(),s=PromptEngine.organize(raw);if(raw!=s)fillScene(s);int k=PromptLibrary.automaticTone(model,s);String prompt=PromptEngine.render(s,k,options());tone.setSelection(k);setPrompt(prompt,k);if(navigate){ui.show(2);ui.scrollTop();}status.setText("Prompt automático • tom: "+TinyModel.LABELS[k]+" (editável)");}catch(Exception e){toast(e.getMessage());}}
    private EditText[] fields(){return new EditText[]{idea,initial,people,location,actions,dialogue,camera,end,voices};}
    private void restoreDraft(){
        SharedPreferences p=getSharedPreferences("draft",MODE_PRIVATE);
        nextExample=Math.floorMod(p.getInt("nextExample",0),PromptLibrary.size());
        EditText[] fs=fields();for(int i=0;i<fs.length;i++)fs[i].setText(p.getString("field"+i,""));
        tone.setSelection(Math.max(0,Math.min(TinyModel.OUTPUT-1,p.getInt("tone",0))));
        boolean migration=p.getInt("engineVersion",0)<3;
        videoProfile.setSelection(VideoProfile.safeIndex(p.getInt("videoProfile",0)));
        language.setSelection(migration?1:Math.max(0,Math.min(PromptEngine.LANGUAGES.length-1,p.getInt("language",1))));
        length.setSelection(migration?1:Math.max(0,Math.min(PromptEngine.LENGTHS.length-1,p.getInt("length",1))));
        cameraMode.setSelection(migration?1:Math.max(0,Math.min(PromptEngine.CAMERAS.length-1,p.getInt("cameraMode",1))));
        referenceImage.setChecked(p.getBoolean("referenceImage",true));
        continuation.setChecked(p.getBoolean("continuation",false));
        String prior=p.getString("result",PREPARING);dirty=p.getBoolean("dirty",false);
        renderedTone=p.getInt("renderedTone",tone.getSelectedItemPosition());renderedOptions=p.getInt("renderedOptions",options().key());
        // Force a new render on upgrade for a previously valid prompt, rather than silently copying the obsolete engine output.
        if(p.getInt("engineVersion",0)!=PromptEngine.ENGINE_VERSION&&PromptEngine.isVideoPrompt(prior)){
            if(!dirty){prior=PREPARING;}else{dirty=true;}
        }
        result.setText(prior);
    }
    private void changeTheme(boolean light){
        if(busy||ui.light==light)return;
        // Persist before recreating, including unsaved edits and the validity of the generated prompt.
        persistDraft();
        StudioUi.setLight(this,light);
        themeDark.setEnabled(false);themeLight.setEnabled(false);
        recreate();
    }
    @Override protected void onPause(){super.onPause();persistDraft();}
    private void persistDraft(){
        SharedPreferences.Editor p=getSharedPreferences("draft",MODE_PRIVATE).edit();EditText[] fs=fields();
        for(int i=0;i<fs.length;i++)p.putString("field"+i,val(fs[i]));
        p.putInt("nextExample",nextExample).putInt("tone",tone.getSelectedItemPosition()).putString("result",result.getText().toString())
         .putBoolean("dirty",dirty).putInt("renderedTone",renderedTone).putInt("renderedOptions",renderedOptions)
         .putInt("videoProfile",videoProfile.getSelectedItemPosition()).putInt("language",language.getSelectedItemPosition()).putInt("length",length.getSelectedItemPosition()).putInt("cameraMode",cameraMode.getSelectedItemPosition())
         .putBoolean("continuation",continuation.isChecked()).putBoolean("referenceImage",referenceImage.isChecked()).putInt("engineVersion",PromptEngine.ENGINE_VERSION).apply();
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("page",ui.selected());b.putBoolean("detailsOpen",details.getVisibility()==View.VISIBLE);}
    @Override public void onBackPressed(){if(ui.selected()!=0)ui.show(0);else super.onBackPressed();}
    private void setDetails(boolean open){details.setVisibility(open?View.VISIBLE:View.GONE);detailToggle.setText(open?"Detalhes da cena  −":"Detalhes da cena  +");}
    private EditText field(LinearLayout r,String name,String hint){EditText e=ui.field(r,name,hint,2,8);e.setSaveEnabled(false);return e;}
    private Spinner option(LinearLayout root,String label,String[] choices){ui.label(root,label);Spinner s=new Spinner(this,Spinner.MODE_DROPDOWN);ui.spinnerStyle(s);ui.adapt(s,choices,0);ui.add(root,s,12);return s;}
    private PromptEngine.Options options(){return new PromptEngine.Options(language.getSelectedItemPosition()==1,length.getSelectedItemPosition()==1,Math.max(0,cameraMode.getSelectedItemPosition()),continuation.isChecked(),referenceImage.isChecked(),VideoProfile.at(VideoProfile.safeIndex(videoProfile.getSelectedItemPosition())));}
    private boolean ready(){return !dirty&&renderedTone==tone.getSelectedItemPosition()&&renderedOptions==options().key()&&PromptEngine.isVideoPrompt(result.getText().toString());}
    private void markDirty(){if(!restoring&&result!=null&&PromptEngine.isVideoPrompt(result.getText().toString())){dirty=true;refreshResult();}}
    private void setPrompt(String value){setPrompt(value,tone.getSelectedItemPosition());}
    private void setPrompt(String value,int k){dirty=false;renderedTone=k;renderedOptions=options().key();result.setText(value);refreshResult();}
    private void refreshResult(){profileTip.setText(options().profile.tip);copy.setEnabled(ready()&&!busy);last.setText(ready()?(idea.getText().toString().trim().isEmpty()?"Prompt para "+options().profile.label:idea.getText().toString()):dirty?"Cena alterada — gere novamente.":"Nenhum prompt gerado.");copy.setContentDescription(dirty?"Gere novamente antes de copiar":"Copiar prompt");
        if(ready()){java.util.List<String> notes=PromptEngine.review(scene(),options());checks.setText(notes.isEmpty()?"Campos principais preenchidos. Revise o vídeo após gerar.":"• "+String.join("\n• ",notes));}
        else checks.setText(dirty?"A cena ou suas configurações mudaram. Gere novamente.":"Gere um prompt para verificar os detalhes.");}
    private String val(EditText e){return e.getText().toString();}
    private PromptEngine.Scene scene(){PromptEngine.Scene s=new PromptEngine.Scene();s.idea=val(idea);s.initial=val(initial);s.people=val(people);s.location=val(location);s.actions=val(actions);s.dialogue=val(dialogue);s.camera=val(camera);s.end=val(end);s.voices=val(voices);return s;}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    private void setBusy(boolean b,String msg){busy=b;status.setText(msg);themeDark.setEnabled(!b);themeLight.setEnabled(!b);predict.setEnabled(!b&&model!=null);train.setEnabled(!b&&model!=null);generate.setEnabled(!b);export.setEnabled(!b&&model!=null);load.setEnabled(!b);automatic.setEnabled(!b&&model!=null);example.setEnabled(!b);clear.setEnabled(!b);organize.setEnabled(!b);videoProfile.setEnabled(!b);language.setEnabled(!b);length.setEnabled(!b);cameraMode.setEnabled(!b);continuation.setEnabled(!b);referenceImage.setEnabled(!b);for(EditText e:fields())e.setEnabled(!b);tone.setEnabled(!b);refreshResult();}
    private void done(String s){runOnUiThread(()->{if(!isDestroyed())setBusy(false,s);});}
    private void failed(String s){done(s);}
    private void save(TinyModel m)throws IOException{FileOutputStream out=stored.startWrite();try{m.write(out);stored.finishWrite(out);}catch(IOException|RuntimeException e){stored.failWrite(out);throw e;}}
    private void suggest(){if(busy||model==null)return;String input=scene().classifierText();if(input.trim().isEmpty()){toast("Descreva sua ideia primeiro.");return;}setBusy(true,"Analisando…");worker.execute(()->{try{float[] p=model.predict(input);int k=TinyModel.best(p);runOnUiThread(()->{if(isDestroyed())return; if(p[k]>=0.55f)tone.setSelection(k);setBusy(false,String.format(Locale.ROOT,"%s: %.0f%% de escore (não calibrado). %s",TinyModel.LABELS[k],p[k]*100,p[k]<0.55f?"Confirme manualmente.":"Sugestão editável."));});}catch(Exception e){failed(e.getMessage());}});}
    private void teach(){if(busy||model==null)return;String input=scene().classifierText();int k=tone.getSelectedItemPosition();if(input.trim().isEmpty()){toast("Descreva uma ideia antes de ensinar.");return;}setBusy(true,"Atualizando pesos…");worker.execute(()->{try{ByteArrayOutputStream buffer=new ByteArrayOutputStream();model.write(buffer);TinyModel next=TinyModel.read(new ByteArrayInputStream(buffer.toByteArray()));float before=next.predict(input)[k];SeedData.train(next,1);for(int i=0;i<12;i++)next.train(input,k,0.10f);float after=next.predict(input)[k];save(next);model=next;done(String.format(Locale.ROOT,"Pesos salvos • escore do tom %.0f%% → %.0f%%",before*100,after*100));}catch(Exception e){failed("Falha ao treinar: "+e.getMessage());}});}
    @Override protected void onActivityResult(int request,int code,Intent data){super.onActivityResult(request,code,data);if(code!=RESULT_OK||data==null||data.getData()==null||busy)return;Uri uri=data.getData();if(request==IMPORT){setBusy(true,"Importando…");worker.execute(()->{try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("Arquivo indisponível");TinyModel next=TinyModel.read(in);save(next);model=next;done("Modelo importado e salvo.");}catch(Exception e){failed("Importação rejeitada: "+e.getMessage());}});}else if(request==EXPORT&&model!=null){setBusy(true,"Exportando…");worker.execute(()->{try(OutputStream out=getContentResolver().openOutputStream(uri,"w")){if(out==null)throw new IOException("Destino indisponível");model.write(out);done("Modelo exportado.");}catch(Exception e){failed("Falha ao exportar: "+e.getMessage());}});}}
    @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}
}
