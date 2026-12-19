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
    private TextView status, result;
    private EditText idea, initial, people, location, actions, dialogue, camera, end;
    private Spinner tone;
    private Button predict, generate, train, export, load, automatic, example, clear, subtitles;
    private int nextExample=0;
    private boolean busy=true;
    private static final int IMPORT=10, EXPORT=11;
    private static final int FG=0xff16312c, MUTED=0xff53645f;
    @Override public void onCreate(Bundle state){super.onCreate(state);stored=new AtomicFile(new File(getFilesDir(),"model.uai"));
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(0xfff5f7f6);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(16),dp(18),dp(24));scroll.addView(root);
        scroll.setOnApplyWindowInsetsListener((v,in)->{v.setPadding(in.getSystemWindowInsetLeft(),in.getSystemWindowInsetTop(),in.getSystemWindowInsetRight(),in.getSystemWindowInsetBottom());return in;});setContentView(scroll);scroll.requestApplyInsets();
        TextView title=text("Uai Prompt IA",27,FG);title.setTypeface(null,1);root.addView(title);
        root.addView(text("0.1.0-alpha.6 • Offline • "+TinyModel.PARAMETERS+" parâmetros",13,MUTED));
        status=text("Inicializando modelo…",14,MUTED);root.addView(status);
        subtitles=button(root,"Central de legendas e conteúdo",v->startActivity(new Intent(this,SubtitleActivity.class)));
        header(root,"01  •  Geração rápida");
        idea=field(root,"Ideia livre","Ex.: dois vizinhos conversam no corredor");
        automatic=button(root,"Gerar prompt automaticamente",v->automaticPrompt());
        example=button(root,"Próximo prompt de exemplo",v->confirmExample());
        clear=button(root,"Nova ideia (limpar cena)",v->new AlertDialog.Builder(this).setTitle("Começar nova cena?").setMessage("Os campos e o prompt atuais serão limpos.").setNegativeButton("Cancelar",null).setPositiveButton("Limpar",(d,w)->{fillScene(new PromptEngine.Scene());tone.setSelection(0);result.setText("Descreva sua nova ideia e gere o prompt.");idea.requestFocus();}).show());
        root.addView(text("Para criar uma ideia sem usar os detalhes do exemplo, toque em Nova ideia. Após editar, gere novamente antes de copiar.",13,MUTED));
        result=text("Preparando prompt inicial…",15,FG);result.setTextIsSelectable(true);result.setPadding(dp(12),dp(12),dp(12),dp(12));result.setBackgroundColor(Color.WHITE);root.addView(result);
        button(root,"Copiar prompt",v->{if(result.getText().toString().startsWith("PROMPT PARA FLOW")){((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Prompt Flow",result.getText()));toast("Prompt copiado");}else toast("Gere um prompt primeiro.");});
        header(root,"02  •  Detalhes editáveis da cena");
        initial=field(root,"Estado inicial / continuidade","Como terminou o clipe anterior?");
        people=field(root,"Personagens","Aparência, roupas e posições");
        location=field(root,"Cenário e iluminação","Local, objetos, luz");
        actions=field(root,"Ações em ordem","Informe os segundos apenas se desejar");
        dialogue=field(root,"Falas exatas","Nome: fala, uma por linha");
        camera=field(root,"Câmera","Opcional");
        end=field(root,"Estado final","Posições e expressões no último quadro");
        header(root,"03  •  Tom da cena");
        tone=new Spinner(this);tone.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,TinyModel.LABELS));root.addView(tone);
        predict=button(root,"Sugerir tom com IA",v->suggest());
        train=button(root,"Ensinar tom selecionado",v->teach());
        root.addView(text("Escolha ou corrija o tom antes de ensinar. Isso atualiza os pesos reais do modelo local.",13,MUTED));
        header(root,"04  •  Geração manual");
        generate=button(root,"Gerar prompt",v->{try{result.setText(PromptEngine.render(scene(),tone.getSelectedItemPosition()));scroll.post(()->scroll.smoothScrollTo(0,automatic.getTop()));}catch(Exception e){toast(e.getMessage());}});
        header(root,"05  •  Modelo local");
        export=button(root,"Exportar pesos (.uai)",v->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"uai-prompt-model.uai");startActivityForResult(i,EXPORT);});
        load=button(root,"Importar pesos (.uai)",v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,IMPORT);});
        root.addView(text("A rede classifica o tom; um motor estruturado monta o prompt. Não é um chatbot de linguagem livre. Nenhuma conexão é necessária.",13,MUTED));
        restoreDraft();
        setBusy(true,"Preparando pesos locais…");
        worker.execute(()->{try{String message; if(stored.getBaseFile().exists()||new File(stored.getBaseFile()+".bak").exists()){try(InputStream in=stored.openRead()){model=TinyModel.read(in);}message="Modelo local carregado.";}else{model=new TinyModel(2026);float loss=SeedData.train(model,35);PromptLibrary.train(model,15);save(model);message=String.format(Locale.ROOT,"Modelo inicial treinado • perda base %.3f",loss);}runOnUiThread(()->{if(isDestroyed())return;setBusy(false,message);if(result.getText().toString().equals("Preparando prompt inicial…")){if(scene().classifierText().trim().isEmpty())showExample();else automaticPrompt();}});}catch(Exception e){failed("Falha ao iniciar: "+e.getMessage());}});
    }
    private void fillScene(PromptEngine.Scene s){idea.setText(s.idea);initial.setText(s.initial);people.setText(s.people);location.setText(s.location);actions.setText(s.actions);dialogue.setText(s.dialogue);camera.setText(s.camera);end.setText(s.end);}
    private void showExample(){int i=nextExample;nextExample=(i+1)%PromptLibrary.size();PromptEngine.Scene s=PromptLibrary.scene(i);fillScene(s);tone.setSelection(PromptLibrary.tone(i));result.setText(PromptEngine.render(s,PromptLibrary.tone(i)));status.setText("Exemplo "+(i+1)+" de "+PromptLibrary.size()+" • editável e offline");}
    private void confirmExample(){if(scene().classifierText().trim().isEmpty()){showExample();return;}new AlertDialog.Builder(this).setTitle("Carregar exemplo?").setMessage("Os campos atuais serão substituídos por uma cena da biblioteca.").setNegativeButton("Cancelar",null).setPositiveButton("Carregar",(d,w)->showExample()).show();}
    private void automaticPrompt(){if(busy||model==null)return;try{PromptEngine.Scene s=scene();int k=PromptLibrary.automaticTone(model,s);String prompt=PromptEngine.render(s,k);tone.setSelection(k);result.setText(prompt);status.setText("Prompt automático • tom: "+TinyModel.LABELS[k]+" (editável)");}catch(Exception e){toast(e.getMessage());}}
    private EditText[] fields(){return new EditText[]{idea,initial,people,location,actions,dialogue,camera,end};}
    private void restoreDraft(){SharedPreferences p=getSharedPreferences("draft",MODE_PRIVATE);nextExample=Math.floorMod(p.getInt("nextExample",0),PromptLibrary.size());EditText[] fs=fields();for(int i=0;i<fs.length;i++)fs[i].setText(p.getString("field"+i,""));tone.setSelection(Math.max(0,Math.min(TinyModel.OUTPUT-1,p.getInt("tone",0))));result.setText(p.getString("result","Preparando prompt inicial…"));}
    @Override protected void onPause(){super.onPause();SharedPreferences.Editor p=getSharedPreferences("draft",MODE_PRIVATE).edit();EditText[] fs=fields();for(int i=0;i<fs.length;i++)p.putString("field"+i,val(fs[i]));p.putInt("nextExample",nextExample).putInt("tone",tone.getSelectedItemPosition()).putString("result",result.getText().toString()).apply();}
    private int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private TextView text(String t,int size,int color){TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setPadding(0,dp(5),0,dp(5));return v;}
    private void header(LinearLayout r,String t){TextView v=text(t,18,FG);v.setTypeface(null,1);v.setPadding(0,dp(20),0,dp(5));r.addView(v);}
    private EditText field(LinearLayout r,String name,String hint){r.addView(text(name,14,FG));EditText e=new EditText(this);e.setHint(hint);e.setTextSize(15);e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);e.setMinLines(2);e.setGravity(Gravity.TOP);e.setSaveEnabled(false);r.addView(e,new LinearLayout.LayoutParams(-1,-2));return e;}
    private Button button(LinearLayout r,String t,View.OnClickListener l){Button b=new Button(this);b.setText(t);b.setAllCaps(false);b.setOnClickListener(l);r.addView(b,new LinearLayout.LayoutParams(-1,-2));return b;}
    private String val(EditText e){return e.getText().toString();}
    private PromptEngine.Scene scene(){PromptEngine.Scene s=new PromptEngine.Scene();s.idea=val(idea);s.initial=val(initial);s.people=val(people);s.location=val(location);s.actions=val(actions);s.dialogue=val(dialogue);s.camera=val(camera);s.end=val(end);return s;}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    private void setBusy(boolean b,String msg){busy=b;status.setText(msg);predict.setEnabled(!b&&model!=null);train.setEnabled(!b&&model!=null);generate.setEnabled(!b);export.setEnabled(!b&&model!=null);load.setEnabled(!b);automatic.setEnabled(!b&&model!=null);example.setEnabled(!b);clear.setEnabled(!b);subtitles.setEnabled(!b);}
    private void done(String s){runOnUiThread(()->{if(!isDestroyed())setBusy(false,s);});}
    private void failed(String s){done(s);}
    private void save(TinyModel m)throws IOException{FileOutputStream out=stored.startWrite();try{m.write(out);stored.finishWrite(out);}catch(IOException|RuntimeException e){stored.failWrite(out);throw e;}}
    private void suggest(){if(busy||model==null)return;String input=scene().classifierText();if(input.trim().isEmpty()){toast("Descreva sua ideia primeiro.");return;}setBusy(true,"Analisando…");worker.execute(()->{try{float[] p=model.predict(input);int k=TinyModel.best(p);runOnUiThread(()->{if(isDestroyed())return; if(p[k]>=0.55f)tone.setSelection(k);setBusy(false,String.format(Locale.ROOT,"%s: %.0f%% de escore (não calibrado). %s",TinyModel.LABELS[k],p[k]*100,p[k]<0.55f?"Confirme manualmente.":"Sugestão editável."));});}catch(Exception e){failed(e.getMessage());}});}
    private void teach(){if(busy||model==null)return;String input=scene().classifierText();int k=tone.getSelectedItemPosition();if(input.trim().isEmpty()){toast("Descreva uma ideia antes de ensinar.");return;}setBusy(true,"Atualizando pesos…");worker.execute(()->{try{ByteArrayOutputStream buffer=new ByteArrayOutputStream();model.write(buffer);TinyModel next=TinyModel.read(new ByteArrayInputStream(buffer.toByteArray()));float before=next.predict(input)[k];SeedData.train(next,1);for(int i=0;i<12;i++)next.train(input,k,0.10f);float after=next.predict(input)[k];save(next);model=next;done(String.format(Locale.ROOT,"Pesos salvos • escore do tom %.0f%% → %.0f%%",before*100,after*100));}catch(Exception e){failed("Falha ao treinar: "+e.getMessage());}});}
    @Override protected void onActivityResult(int request,int code,Intent data){super.onActivityResult(request,code,data);if(code!=RESULT_OK||data==null||data.getData()==null||busy)return;Uri uri=data.getData();if(request==IMPORT){setBusy(true,"Importando…");worker.execute(()->{try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("Arquivo indisponível");TinyModel next=TinyModel.read(in);save(next);model=next;done("Modelo importado e salvo.");}catch(Exception e){failed("Importação rejeitada: "+e.getMessage());}});}else if(request==EXPORT&&model!=null){setBusy(true,"Exportando…");worker.execute(()->{try(OutputStream out=getContentResolver().openOutputStream(uri,"w")){if(out==null)throw new IOException("Destino indisponível");model.write(out);done("Modelo exportado.");}catch(Exception e){failed("Falha ao exportar: "+e.getMessage());}});}}
    @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}
}
