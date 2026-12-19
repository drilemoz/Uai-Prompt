package br.com.uaiprompt.ia;

import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import br.com.uaiprompt.ia.core.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

/** Separate screen; the subtitle engine is pure Java, reusable in AL Studio. */
public final class SubtitleActivity extends Activity {
    private static final int OPEN=31, SAVE=32;
    private static final long[] GAPS={2000,4000,8000,15000,Long.MAX_VALUE};
    private static final long[] TARGETS={4000,8000,16000};
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private EditText source,context;
    private Spinner gap,target,storiesSpinner,clipsSpinner,style,format,tone;
    private TextView status,selection,preview;
    private Button open,analyze,generate,bundle,copy,share,save;
    private SubtitleEngine.Document doc;
    private List<SubtitleEngine.Segment> stories=Collections.emptyList(),clips=Collections.emptyList();
    private String output="",pendingExport="";
    private boolean busy=false,updating=false;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(0xfff5f7f6);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(12),dp(18),dp(24));scroll.addView(root);
        scroll.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
        setContentView(scroll);scroll.requestApplyInsets();
        button(root,"‹ Voltar ao Uai Prompt",v->finish());
        title(root,"Central de legendas");
        root.addView(text("SRT, VTT ou texto • Processamento offline",14));
        open=button(root,"Importar arquivo de legenda",v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,OPEN);});
        source=field(root,"Legenda ou texto colado","Cole a transcrição aqui",4,SubtitleEngine.MAX_BYTES);
        gap=spinner(root,"Separar possíveis histórias por pausa",new String[]{"2 segundos","4 segundos","8 segundos","15 segundos","Uma história só"},1);
        analyze=button(root,"Analisar e separar histórias",v->analyze());
        status=text("Selecione ou cole uma legenda.",14);root.addView(status);
        storiesSpinner=spinner(root,"História sugerida",new String[]{"Nenhuma"},0);
        target=spinner(root,"Planejamento por clipe",new String[]{"4 segundos","8 segundos","16 segundos"},1);
        clipsSpinner=spinner(root,"Clipe",new String[]{"Nenhum"},0);
        selection=text("",14);root.addView(selection);
        title(root,"Criação de conteúdo");
        context=field(root,"Referência visual (opcional)","Personagens, roupas, cenário, ação, último quadro aprovado",3,4096);
        style=spinner(root,"Estilo",SubtitleEngine.STYLES,0);
        format=spinner(root,"Saída",SubtitleEngine.FORMATS,0);
        String[] tones=new String[TinyModel.OUTPUT+1];tones[0]="Automático (IA local)";System.arraycopy(TinyModel.LABELS,0,tones,1,TinyModel.OUTPUT);
        tone=spinner(root,"Tom",tones,0);
        generate=button(root,"Gerar conteúdo do clipe",v->generate(false));
        bundle=button(root,"Gerar pacote completo da história",v->generate(true));
        preview=text("O resultado aparecerá aqui.",15);preview.setTextIsSelectable(true);preview.setPadding(dp(12),dp(12),dp(12),dp(12));preview.setBackgroundColor(Color.WHITE);root.addView(preview);
        copy=button(root,"Copiar resultado",v->{if(output.isEmpty())return;((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Uai Prompt",output));toast("Copiado.");});
        share=button(root,"Compartilhar texto com outro app",v->{if(output.isEmpty())return;startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,output),"Compartilhar conteúdo"));});
        save=button(root,"Salvar resultado em TXT",v->{if(output.isEmpty())return;pendingExport=output;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/plain").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"uai-prompt.txt");startActivityForResult(i,SAVE);});
        root.addView(text("As pausas sugerem divisões, mas não confirmam histórias diferentes. Revise as falas e informe manualmente os detalhes visuais. O projeto de legenda fica nesta tela; salve o resultado antes de sair.",13));
        source.addTextChangedListener(watcher(()->{doc=null;stories=Collections.emptyList();clips=Collections.emptyList();setAdapter(storiesSpinner,new String[]{"Analise novamente"},0);setAdapter(clipsSpinner,new String[]{"Nenhum"},0);selection.setText("");status.setText("Texto alterado. Analise novamente.");invalidateOutput();refresh();}));
        context.addTextChangedListener(watcher(this::invalidateOutput));
        listen(gap,()->{if(doc!=null)rebuildStories();});
        listen(target,()->rebuildClips());
        listen(storiesSpinner,()->rebuildClips());
        listen(clipsSpinner,()->{invalidateOutput();updateSelection();});
        listen(style,this::invalidateOutput);listen(format,this::invalidateOutput);listen(tone,this::invalidateOutput);
        refresh();
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(String s,int n){TextView t=new TextView(this);t.setText(s);t.setTextSize(n);t.setTextColor(0xff16312c);t.setPadding(0,dp(5),0,dp(5));return t;}
    private void title(LinearLayout r,String s){TextView t=text(s,22);t.setTypeface(null,1);r.addView(t);}
    private Button button(LinearLayout r,String s,View.OnClickListener l){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setOnClickListener(l);r.addView(b,new LinearLayout.LayoutParams(-1,-2));return b;}
    private EditText field(LinearLayout r,String label,String hint,int lines,int max){r.addView(text(label,14));EditText e=new EditText(this);e.setHint(hint);e.setGravity(Gravity.TOP);e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);e.setMinLines(2);e.setMaxLines(lines);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});e.setTextSize(15);r.addView(e);return e;}
    private Spinner spinner(LinearLayout r,String label,String[] labels,int index){r.addView(text(label,14));Spinner s=new Spinner(this);setAdapter(s,labels,index);r.addView(s);return s;}
    private void setAdapter(Spinner s,String[] labels,int index){boolean old=updating;updating=true;ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,labels);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);s.setSelection(index);updating=old;}
    private TextWatcher watcher(Runnable r){return new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){}public void afterTextChanged(Editable e){if(!updating)r.run();}};}
    private void listen(Spinner s,Runnable r){s.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,View v,int n,long id){if(!updating&&!busy)r.run();}});}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private void invalidateOutput(){output="";preview.setText("Gere novamente para atualizar o resultado.");refresh();}
    private void refresh(){open.setEnabled(!busy);analyze.setEnabled(!busy);source.setEnabled(!busy);context.setEnabled(!busy);gap.setEnabled(!busy);target.setEnabled(!busy);storiesSpinner.setEnabled(!busy&&!stories.isEmpty());clipsSpinner.setEnabled(!busy&&!clips.isEmpty());style.setEnabled(!busy);format.setEnabled(!busy);tone.setEnabled(!busy);generate.setEnabled(!busy&&!clips.isEmpty());bundle.setEnabled(!busy&&!clips.isEmpty());boolean ready=!busy&&!output.isEmpty();copy.setEnabled(ready);share.setEnabled(ready);save.setEnabled(ready);}
    private void setBusy(boolean b,String s){busy=b;status.setText(s);refresh();}
    private void analyze(){
        if(busy)return;String value=source.getText().toString();setBusy(true,"Analisando blocos…");
        worker.execute(()->{try{SubtitleEngine.Document parsed=SubtitleEngine.parse(value);runOnUiThread(()->{if(isDestroyed())return;doc=parsed;busy=false;rebuildStories();});}catch(Exception e){fail(e.getMessage());}});
    }
    private void rebuildStories(){
        if(doc==null)return;
        stories=SubtitleEngine.stories(doc,GAPS[gap.getSelectedItemPosition()]);String[] labels=new String[stories.size()];
        for(int i=0;i<labels.length;i++)labels[i]="História "+(i+1)+" • "+SubtitleEngine.label(stories.get(i));
        setAdapter(storiesSpinner,labels,0);
        status.setText(doc.cues.size()+" blocos • "+stories.size()+" possível(is) história(s)"+(doc.skipped>0?" • "+doc.skipped+" bloco(s) inválido(s) ignorado(s)":"")+(doc.timed?"":" • texto sem tempos"));
        rebuildClips();
    }
    private void rebuildClips(){
        if(stories.isEmpty())return;int i=storiesSpinner.getSelectedItemPosition();if(i<0||i>=stories.size())return;
        clips=SubtitleEngine.clips(stories.get(i),TARGETS[target.getSelectedItemPosition()]);String[] labels=new String[clips.size()];
        for(int j=0;j<labels.length;j++)labels[j]="Clipe "+(j+1)+" • "+SubtitleEngine.label(clips.get(j));
        setAdapter(clipsSpinner,labels,0);invalidateOutput();updateSelection();
    }
    private void updateSelection(){
        int i=clipsSpinner.getSelectedItemPosition();if(i<0||i>=clips.size()){selection.setText("");return;}
        SubtitleEngine.Segment c=clips.get(i);String warning=!c.timed()?"Sem tempos; duração deve ser definida manualmente.":c.duration()>TARGETS[target.getSelectedItemPosition()]?"Trecho acima do tempo desejado; revise sem cortar falas.":"";
        String transcript=c.transcript();if(transcript.length()>1500)transcript=transcript.substring(0,1500)+"…";
        selection.setText(c.cues.size()+" bloco(s) • "+SubtitleEngine.label(c)+"\n"+(warning.isEmpty()?"":warning+"\n")+transcript);
    }
    private void generate(boolean entire){
        int index=clipsSpinner.getSelectedItemPosition();if(busy||index<0||index>=clips.size())return;
        SubtitleEngine.Segment clip=clips.get(index);int st=style.getSelectedItemPosition(),f=format.getSelectedItemPosition(),t=tone.getSelectedItemPosition();String ref=context.getText().toString();List<SubtitleEngine.Segment> selected=new ArrayList<>(clips);String classificationText=entire?stories.get(storiesSpinner.getSelectedItemPosition()).transcript():clip.transcript();if(entire&&f>2){toast("Selecione Flow, imagem ou quadrinhos para o pacote.");return;}
        setBusy(true,"Gerando conteúdo local…");worker.execute(()->{try{
            int chosen=Math.max(0,t-1);String note="";
            if(t==0){try(InputStream in=new android.util.AtomicFile(new File(getFilesDir(),"model.uai")).openRead()){TinyModel m=TinyModel.read(in);PromptEngine.Scene scene=new PromptEngine.Scene();scene.dialogue=classificationText;chosen=PromptLibrary.automaticTone(m,scene);}catch(IOException e){note=" • modelo indisponível, tom neutro";}}
            String value=entire?SubtitleEngine.renderPackage(selected,st,f,chosen,ref):SubtitleEngine.render(clip,index,st,f,chosen,ref);String msg="Resultado pronto • "+TinyModel.LABELS[chosen]+note;
            runOnUiThread(()->{if(isDestroyed())return;output=value;preview.setText(value.length()>12000?value.substring(0,12000)+"\n… (prévia limitada; copie ou salve o texto completo)":value);setBusy(false,msg);});
        }catch(Exception e){fail(e.getMessage());}});
    }
    private void fail(String message){runOnUiThread(()->{if(!isDestroyed()){setBusy(false,"Erro: "+message);toast(message);}});}
    @Override protected void onActivityResult(int request,int code,Intent data){
        super.onActivityResult(request,code,data);if(code!=RESULT_OK||data==null||data.getData()==null||busy)return;Uri uri=data.getData();
        if(request==OPEN){setBusy(true,"Lendo legenda…");worker.execute(()->{try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("Arquivo indisponível.");String value=SubtitleEngine.readText(in);if(value.length()>SubtitleEngine.MAX_BYTES)throw new IOException("Texto acima do limite.");runOnUiThread(()->{if(isDestroyed())return;busy=false;source.setText(value);analyze();});}catch(Exception e){fail(e.getMessage());}});}
        else if(request==SAVE){String value=pendingExport;pendingExport="";if(value.isEmpty())return;setBusy(true,"Salvando TXT…");worker.execute(()->{try(OutputStream out=getContentResolver().openOutputStream(uri,"w")){if(out==null)throw new IOException("Destino indisponível.");out.write(value.getBytes(StandardCharsets.UTF_8));runOnUiThread(()->{if(!isDestroyed()){setBusy(false,"TXT gravado.");toast("TXT salvo.");}});}catch(Exception e){fail(e.getMessage());}});}
    }
    @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
}
