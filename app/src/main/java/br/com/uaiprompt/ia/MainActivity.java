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
    private TextView status, result, last;
    private StudioUi ui;
    private Button copy, detailToggle;
    private LinearLayout details, detailCard;
    private boolean dirty=false, restoring=false;
    private int renderedTone=0;
    private EditText idea, initial, people, location, actions, dialogue, camera, end;
    private Spinner tone;
    private Button predict, generate, train, export, load, automatic, example, clear;
    private int nextExample=0;
    private boolean busy=true;
    private static final int IMPORT=10, EXPORT=11;
    private static final String PREPARING="Preparando prompt inicial…";
    @Override public void onCreate(Bundle state){
        super.onCreate(state);stored=new AtomicFile(new File(getFilesDir(),"model.uai"));
        ui=new StudioUi(this,"Uai Prompt IA",new String[]{"Início","Criar","Resultado","Modelo"},new String[]{"⌂","＋","▤","⚙"},false);
        status=ui.status();
        LinearLayout home=ui.page(0), editor=ui.page(1), out=ui.page(2), modelPage=ui.page(3);
        ui.section(home,"O que vamos criar hoje?","Prompts de vídeo e conteúdo, direto no celular.");
        LinearLayout hero=ui.card(home);hero.setBackground(ui.gradient(0xff37216d,0xff163e7a,20));
        ui.add(hero,ui.text("✦  Criar prompt",24,StudioUi.TEXT,true),7);
        ui.note(hero,"Transforme sua ideia em um prompt estruturado para Flow.");
        ui.button(hero,"Começar",true,v->ui.show(1));
        ui.tiles(home,new String[]{"Detalhes da cena","Importar legenda","Exemplos","Modelo local"},
                new String[]{"Personagens, falas e cenário","SRT, VTT ou texto","Cenas prontas e editáveis","Treinar e gerenciar pesos"},
                new String[]{"▣","⇧","▤","⚙"},new Runnable[]{
                    ()->{ui.show(1);setDetails(true);ui.scrollTo(detailCard);},()->{if(busy)toast("Aguarde o modelo local.");else startActivity(new Intent(this,SubtitleActivity.class));},
                    ()->{ui.show(1);if(!busy)confirmExample();},()->ui.show(3)});
        ui.add(home,ui.text("Último prompt",19,StudioUi.TEXT,true),8);
        LinearLayout recent=ui.card(home);last=ui.text("Nenhum prompt gerado.",14,StudioUi.MUTED,false);last.setMaxLines(3);ui.add(recent,last,10);
        ui.button(recent,"Abrir resultado",false,v->ui.show(2));

        ui.section(editor,"Criar prompt","Comece com uma ideia. Os demais detalhes são opcionais.");
        LinearLayout quick=ui.card(editor);
        idea=field(quick,"Ideia livre","Ex.: dois vizinhos conversam no corredor");
        automatic=ui.button(quick,"✦  Gerar automaticamente",true,v->automaticPrompt());
        example=ui.button(quick,"Próximo exemplo",false,v->confirmExample());
        clear=ui.button(quick,"Nova ideia",false,v->new AlertDialog.Builder(this).setTitle("Começar nova cena?").setMessage("Os campos e o prompt atuais serão limpos.").setNegativeButton("Cancelar",null).setPositiveButton("Limpar",(d,w)->{fillScene(new PromptEngine.Scene());tone.setSelection(0);setPrompt("Descreva sua nova ideia e gere o prompt.");idea.requestFocus();}).show());
        detailCard=ui.card(editor);
        detailToggle=ui.button(detailCard,"Detalhes da cena  +",false,v->setDetails(details.getVisibility()!=View.VISIBLE));
        details=ui.column();detailCard.addView(details,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout sceneCard=details;
        initial=field(sceneCard,"Estado inicial / continuidade","Como terminou o clipe anterior?");
        people=field(sceneCard,"Personagens","Aparência, roupas e posições");
        location=field(sceneCard,"Cenário e iluminação","Local, objetos, luz");
        actions=field(sceneCard,"Ações em ordem","Informe os segundos apenas se desejar");
        dialogue=field(sceneCard,"Falas exatas","Nome: fala, uma por linha");
        camera=field(sceneCard,"Câmera","Opcional");
        end=field(sceneCard,"Estado final","Posições e expressões no último quadro");
        setDetails(state!=null&&state.getBoolean("detailsOpen",false));
        LinearLayout mood=ui.card(editor);
        ui.add(mood,ui.text("Tom da cena",19,StudioUi.TEXT,true),10);
        tone=new Spinner(this,Spinner.MODE_DROPDOWN);ui.spinnerStyle(tone);ui.adapt(tone,TinyModel.LABELS,0);ui.add(mood,tone,12);
        predict=ui.button(mood,"Sugerir tom com IA",false,v->suggest());
        train=ui.button(mood,"Ensinar tom selecionado",false,v->teach());
        ui.note(mood,"O ensino atualiza os pesos locais.");
        generate=ui.button(editor,"Gerar prompt manualmente",true,v->{try{setPrompt(PromptEngine.render(scene(),tone.getSelectedItemPosition()));ui.show(2);ui.scrollTop();}catch(Exception e){toast(e.getMessage());}});

        ui.section(out,"Seu resultado","Revise o prompt antes de usar no Flow.");
        copy=ui.button(out,"Copiar prompt",true,v->{if(ready()){((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Prompt Flow",result.getText()));toast("Prompt copiado");}else toast("Gere um prompt atualizado primeiro.");});
        ui.button(out,"Voltar à edição",false,v->ui.show(1));
        result=ui.output(out,PREPARING);

        ui.section(modelPage,"Modelo local","Gerencie os pesos da IA sem precisar de internet.");
        LinearLayout info=ui.card(modelPage);
        ui.add(info,ui.text("IA integrada",20,StudioUi.TEXT,true),8);
        ui.add(info,ui.text(String.format(new Locale("pt","BR"),"%,d parâmetros",TinyModel.PARAMETERS),18,StudioUi.ACCENT,true),8);
        ui.note(info,"A rede classifica o tom; um motor estruturado monta o prompt. Não é um chatbot de linguagem livre.");
        LinearLayout filesCard=ui.card(modelPage);
        ui.add(filesCard,ui.text("Backup dos pesos",18,StudioUi.TEXT,true),9);
        export=ui.button(filesCard,"Exportar pesos (.uai)",true,v->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"uai-prompt-model.uai");startActivityForResult(i,EXPORT);});
        load=ui.button(filesCard,"Importar pesos (.uai)",false,v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,IMPORT);});
        ui.note(modelPage,"Uai Prompt IA • 0.1.0-alpha.7");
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
        ui.show(state==null?0:state.getInt("page",0));
        setBusy(true,"Preparando pesos locais…");
        worker.execute(()->{try{String message; if(stored.getBaseFile().exists()||new File(stored.getBaseFile()+".bak").exists()){try(InputStream in=stored.openRead()){model=TinyModel.read(in);}message="Modelo local carregado.";}else{model=new TinyModel(2026);float loss=SeedData.train(model,35);PromptLibrary.train(model,15);save(model);message=String.format(Locale.ROOT,"Modelo inicial treinado • perda base %.3f",loss);}runOnUiThread(()->{if(isDestroyed())return;setBusy(false,message);if(result.getText().toString().equals(PREPARING)){if(scene().classifierText().trim().isEmpty())showExample();else automaticPrompt(false);}});}catch(Exception e){failed("Falha ao iniciar: "+e.getMessage());}});
    }
    private void fillScene(PromptEngine.Scene s){idea.setText(s.idea);initial.setText(s.initial);people.setText(s.people);location.setText(s.location);actions.setText(s.actions);dialogue.setText(s.dialogue);camera.setText(s.camera);end.setText(s.end);}
    private void showExample(){int i=nextExample;nextExample=(i+1)%PromptLibrary.size();PromptEngine.Scene s=PromptLibrary.scene(i);fillScene(s);tone.setSelection(PromptLibrary.tone(i));setPrompt(PromptEngine.render(s,PromptLibrary.tone(i)),PromptLibrary.tone(i));status.setText("Exemplo "+(i+1)+" de "+PromptLibrary.size()+" • editável e offline");}
    private void confirmExample(){if(scene().classifierText().trim().isEmpty()){showExample();return;}new AlertDialog.Builder(this).setTitle("Carregar exemplo?").setMessage("Os campos atuais serão substituídos por uma cena da biblioteca.").setNegativeButton("Cancelar",null).setPositiveButton("Carregar",(d,w)->showExample()).show();}
    private void automaticPrompt(){automaticPrompt(true);}
    private void automaticPrompt(boolean navigate){if(busy||model==null)return;try{PromptEngine.Scene s=scene();int k=PromptLibrary.automaticTone(model,s);String prompt=PromptEngine.render(s,k);tone.setSelection(k);setPrompt(prompt,k);if(navigate){ui.show(2);ui.scrollTop();}status.setText("Prompt automático • tom: "+TinyModel.LABELS[k]+" (editável)");}catch(Exception e){toast(e.getMessage());}}
    private EditText[] fields(){return new EditText[]{idea,initial,people,location,actions,dialogue,camera,end};}
    private void restoreDraft(){SharedPreferences p=getSharedPreferences("draft",MODE_PRIVATE);nextExample=Math.floorMod(p.getInt("nextExample",0),PromptLibrary.size());EditText[] fs=fields();for(int i=0;i<fs.length;i++)fs[i].setText(p.getString("field"+i,""));tone.setSelection(Math.max(0,Math.min(TinyModel.OUTPUT-1,p.getInt("tone",0))));result.setText(p.getString("result",PREPARING));dirty=p.getBoolean("dirty",false);renderedTone=p.getInt("renderedTone",tone.getSelectedItemPosition());}
    @Override protected void onPause(){super.onPause();SharedPreferences.Editor p=getSharedPreferences("draft",MODE_PRIVATE).edit();EditText[] fs=fields();for(int i=0;i<fs.length;i++)p.putString("field"+i,val(fs[i]));p.putInt("nextExample",nextExample).putInt("tone",tone.getSelectedItemPosition()).putString("result",result.getText().toString()).putBoolean("dirty",dirty).putInt("renderedTone",renderedTone).apply();}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("page",ui.selected());b.putBoolean("detailsOpen",details.getVisibility()==View.VISIBLE);}
    @Override public void onBackPressed(){if(ui.selected()!=0)ui.show(0);else super.onBackPressed();}
    private void setDetails(boolean open){details.setVisibility(open?View.VISIBLE:View.GONE);detailToggle.setText(open?"Detalhes da cena  −":"Detalhes da cena  +");}
    private EditText field(LinearLayout r,String name,String hint){EditText e=ui.field(r,name,hint,2,8);e.setSaveEnabled(false);return e;}
    private boolean ready(){return !dirty&&renderedTone==tone.getSelectedItemPosition()&&result.getText().toString().startsWith("PROMPT PARA FLOW");}
    private void markDirty(){if(!restoring&&result!=null&&result.getText().toString().startsWith("PROMPT PARA FLOW")){dirty=true;refreshResult();}}
    private void setPrompt(String value){setPrompt(value,tone.getSelectedItemPosition());}
    private void setPrompt(String value,int k){dirty=false;renderedTone=k;result.setText(value);refreshResult();}
    private void refreshResult(){copy.setEnabled(ready()&&!busy);last.setText(ready()?(idea.getText().toString().trim().isEmpty()?"Prompt para Flow":idea.getText().toString()):dirty?"Cena alterada — gere novamente.":"Nenhum prompt gerado.");copy.setText(dirty?"Gere novamente antes de copiar":"Copiar prompt");}
    private String val(EditText e){return e.getText().toString();}
    private PromptEngine.Scene scene(){PromptEngine.Scene s=new PromptEngine.Scene();s.idea=val(idea);s.initial=val(initial);s.people=val(people);s.location=val(location);s.actions=val(actions);s.dialogue=val(dialogue);s.camera=val(camera);s.end=val(end);return s;}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    private void setBusy(boolean b,String msg){busy=b;status.setText(msg);predict.setEnabled(!b&&model!=null);train.setEnabled(!b&&model!=null);generate.setEnabled(!b);export.setEnabled(!b&&model!=null);load.setEnabled(!b);automatic.setEnabled(!b&&model!=null);example.setEnabled(!b);clear.setEnabled(!b);for(EditText e:fields())e.setEnabled(!b);tone.setEnabled(!b);refreshResult();}
    private void done(String s){runOnUiThread(()->{if(!isDestroyed())setBusy(false,s);});}
    private void failed(String s){done(s);}
    private void save(TinyModel m)throws IOException{FileOutputStream out=stored.startWrite();try{m.write(out);stored.finishWrite(out);}catch(IOException|RuntimeException e){stored.failWrite(out);throw e;}}
    private void suggest(){if(busy||model==null)return;String input=scene().classifierText();if(input.trim().isEmpty()){toast("Descreva sua ideia primeiro.");return;}setBusy(true,"Analisando…");worker.execute(()->{try{float[] p=model.predict(input);int k=TinyModel.best(p);runOnUiThread(()->{if(isDestroyed())return; if(p[k]>=0.55f)tone.setSelection(k);setBusy(false,String.format(Locale.ROOT,"%s: %.0f%% de escore (não calibrado). %s",TinyModel.LABELS[k],p[k]*100,p[k]<0.55f?"Confirme manualmente.":"Sugestão editável."));});}catch(Exception e){failed(e.getMessage());}});}
    private void teach(){if(busy||model==null)return;String input=scene().classifierText();int k=tone.getSelectedItemPosition();if(input.trim().isEmpty()){toast("Descreva uma ideia antes de ensinar.");return;}setBusy(true,"Atualizando pesos…");worker.execute(()->{try{ByteArrayOutputStream buffer=new ByteArrayOutputStream();model.write(buffer);TinyModel next=TinyModel.read(new ByteArrayInputStream(buffer.toByteArray()));float before=next.predict(input)[k];SeedData.train(next,1);for(int i=0;i<12;i++)next.train(input,k,0.10f);float after=next.predict(input)[k];save(next);model=next;done(String.format(Locale.ROOT,"Pesos salvos • escore do tom %.0f%% → %.0f%%",before*100,after*100));}catch(Exception e){failed("Falha ao treinar: "+e.getMessage());}});}
    @Override protected void onActivityResult(int request,int code,Intent data){super.onActivityResult(request,code,data);if(code!=RESULT_OK||data==null||data.getData()==null||busy)return;Uri uri=data.getData();if(request==IMPORT){setBusy(true,"Importando…");worker.execute(()->{try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("Arquivo indisponível");TinyModel next=TinyModel.read(in);save(next);model=next;done("Modelo importado e salvo.");}catch(Exception e){failed("Importação rejeitada: "+e.getMessage());}});}else if(request==EXPORT&&model!=null){setBusy(true,"Exportando…");worker.execute(()->{try(OutputStream out=getContentResolver().openOutputStream(uri,"w")){if(out==null)throw new IOException("Destino indisponível");model.write(out);done("Modelo exportado.");}catch(Exception e){failed("Falha ao exportar: "+e.getMessage());}});}}
    @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}
}
