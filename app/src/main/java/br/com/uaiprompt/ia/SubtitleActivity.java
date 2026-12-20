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
    private static final long[] TARGETS={4000,6000,8000,10000,12000,16000};
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private EditText source,context,speakerName;
    private StudioUi ui;
    private Spinner gap,target,storiesSpinner,clipsSpinner,style,format,tone,language,length,cameraMode,speakerCue,videoProfile;
    private CheckBox referenceImage;
    private TextView status,selection,preview,cueReview,profileTip;
    private Button open,analyze,generate,bundle,copy,share,save,assignSpeaker,clearSpeaker,prevClip,nextClip;
    private SubtitleEngine.Document doc;
    private List<SubtitleEngine.Segment> stories=Collections.emptyList(),clips=Collections.emptyList();
    private String output="",pendingExport="";
    private boolean busy=false,updating=false;
    private final Map<Spinner,Integer> selectionIndex=new IdentityHashMap<>();
    private final Map<SubtitleEngine.Cue,String> speakers=new IdentityHashMap<>();
    @Override public void onCreate(Bundle state){
        StudioUi.applyTheme(this);super.onCreate(state);
        ui=new StudioUi(this,"Central de legendas",new String[]{"Importar","Planejar","Criar","Resultado"},new String[]{"⇧","▤","✦","✓"},true);
        status=ui.status();status.setText("Selecione ou cole uma legenda.");
        LinearLayout inputPage=ui.page(0), planning=ui.page(1), creation=ui.page(2), resultPage=ui.page(3);
        ui.section(inputPage,"Importar legenda","SRT, VTT, TXT ou texto colado.");
        LinearLayout sourceCard=ui.card(inputPage);
        open=ui.button(sourceCard,"Importar arquivo",true,v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,OPEN);});
        source=field(sourceCard,"Legenda ou texto colado","Cole a transcrição aqui",4,SubtitleEngine.MAX_BYTES);
        gap=spinner(sourceCard,"Separar possíveis histórias por pausa",new String[]{"2 segundos","4 segundos","8 segundos","15 segundos","Uma história só"},1);
        analyze=ui.button(sourceCard,"Analisar e separar histórias",true,v->analyze());
        ui.note(inputPage,"As pausas sugerem divisões, mas não confirmam histórias diferentes.");

        ui.section(planning,"Planejar clipes","Escolha uma história, a duração-alvo e o trecho.");
        LinearLayout planner=ui.card(planning);
        storiesSpinner=spinner(planner,"História sugerida",new String[]{"Nenhuma"},0);
        target=spinner(planner,"Planejamento por clipe",new String[]{"4 segundos","6 segundos","8 segundos","10 segundos","12 segundos","16 segundos"},2);
        clipsSpinner=spinner(planner,"Clipe",new String[]{"Nenhum"},0);
        selection=ui.output(planner,"");
        LinearLayout reviewCard=ui.card(planning);
        ui.add(reviewCard,ui.text("Confirmar falante",18,ui.colors.text,true),8);
        ui.note(reviewCard,"Opcional. Escolha um bloco sem nome e confirme quem pronuncia toda a fala. Não altera a legenda original; vale para prompts de vídeo.");
        speakerCue=spinner(reviewCard,"Bloco do clipe",new String[]{"Nenhum"},0);
        cueReview=ui.output(reviewCard,"Selecione um bloco.");
        speakerName=field(reviewCard,"Nome do falante","Ex.: senhor ou louro",1,45);speakerName.setSingleLine(true);speakerName.setMinHeight(ui.dp(48));
        StudioUi.ActionGrid speakersRow=ui.actions(reviewCard,2);
        assignSpeaker=ui.action(speakersRow,"Confirmar",true,v->assign());
        clearSpeaker=ui.action(speakersRow,"Remover",false,v->clearAssignment());
        assignSpeaker.setContentDescription("Confirmar falante do bloco");clearSpeaker.setContentDescription("Remover confirmação do falante");
        StudioUi.ActionGrid step=ui.actions(planning,2);
        ui.action(step,"‹ Voltar",false,v->ui.show(0));
        ui.action(step,"Continuar ›",true,v->{if(clips.isEmpty())toast("Importe e analise uma legenda primeiro.");else{ui.show(2);ui.scrollTop();}});

        ui.section(creation,"Criar conteúdo","Configure a referência visual e o formato de saída.");
        LinearLayout config=ui.card(creation);
        context=field(config,"Referência visual (opcional)","Personagens, roupas, cenário, ação, último quadro aprovado",3,4096);
        style=spinner(config,"Estilo",SubtitleEngine.STYLES,0);
        format=spinner(config,"Saída",SubtitleEngine.FORMATS,0);
        String[] tones=new String[TinyModel.OUTPUT+1];tones[0]="Automático (IA local)";System.arraycopy(TinyModel.LABELS,0,tones,1,TinyModel.OUTPUT);
        tone=spinner(config,"Tom",tones,0);
        videoProfile=spinner(config,"IA de vídeo",VideoProfile.labels(),VideoProfile.safeIndex(getSharedPreferences("subtitle_settings",MODE_PRIVATE).getInt("videoProfile",0)));
        profileTip=ui.text(VideoProfile.FLOW.tip,13,ui.colors.muted,false);ui.add(config,profileTip,10);
        language=spinner(config,"Idioma das instruções",PromptEngine.LANGUAGES,1);
        length=spinner(config,"Nível de detalhe",PromptEngine.LENGTHS,1);
        cameraMode=spinner(config,"Câmera automática",PromptEngine.CAMERAS,1);
        referenceImage=new CheckBox(this);referenceImage.setTextColor(ui.colors.text);referenceImage.setText("Usar imagem como quadro inicial exato");referenceImage.setChecked(true);ui.add(config,referenceImage,7);
        ui.note(config,"Configurações de vídeo: o texto original é preservado; a referência visual informada prevalece. O quadro final reúne os personagens.");
        StudioUi.ActionGrid generation=ui.actions(creation,2);
        generate=ui.action(generation,"Gerar clipe",true,v->generate(false));
        bundle=ui.action(generation,"Gerar pacote",false,v->generate(true));
        ui.note(creation,"Revise as falas e informe manualmente os detalhes visuais.");

        ui.section(resultPage,"Resultado","Copie, compartilhe ou salve o conteúdo.");
        StudioUi.ActionGrid clipNavigation=ui.actions(resultPage,2);
        prevClip=ui.action(clipNavigation,"‹ Anterior",false,v->jumpClip(-1));
        nextClip=ui.action(clipNavigation,"Próximo ›",false,v->jumpClip(1));
        StudioUi.ActionGrid resultActions=ui.actions(resultPage,3);
        copy=ui.action(resultActions,"Copiar",true,v->{if(output.isEmpty())return;((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Uai Prompt",output));toast("Copiado.");});
        share=ui.action(resultActions,"Compartilhar",false,v->{if(output.isEmpty())return;startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,output),"Compartilhar conteúdo"));});
        save=ui.action(resultActions,"Salvar TXT",false,v->{if(output.isEmpty())return;pendingExport=output;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/plain").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"uai-prompt.txt");startActivityForResult(i,SAVE);});
        preview=ui.output(resultPage,"O resultado aparecerá aqui.");
        ui.note(resultPage,"Salve o resultado antes de sair da central de legendas.");
        ui.show(0);
        source.addTextChangedListener(watcher(()->{doc=null;speakers.clear();stories=Collections.emptyList();clips=Collections.emptyList();setAdapter(storiesSpinner,new String[]{"Analise novamente"},0);setAdapter(clipsSpinner,new String[]{"Nenhum"},0);selection.setText("");setAdapter(speakerCue,new String[]{"Nenhum"},0);cueReview.setText("Selecione um bloco.");speakerName.setText("");status.setText("Texto alterado. Analise novamente.");invalidateOutput();refresh();}));
        context.addTextChangedListener(watcher(this::invalidateOutput));
        listen(gap,()->{if(doc!=null)rebuildStories();});
        listen(target,()->rebuildClips());
        listen(storiesSpinner,()->rebuildClips());
        listen(clipsSpinner,()->{invalidateOutput();updateSelection();});listen(speakerCue,this::updateCueReview);
        listen(style,this::invalidateOutput);listen(format,this::invalidateOutput);listen(tone,this::invalidateOutput);listen(videoProfile,this::invalidateOutput);listen(language,this::invalidateOutput);listen(length,this::invalidateOutput);listen(cameraMode,this::invalidateOutput);referenceImage.setOnCheckedChangeListener((v,b)->invalidateOutput());
        refresh();
    }
    @Override protected void onPause(){super.onPause();getSharedPreferences("subtitle_settings",MODE_PRIVATE).edit().putInt("videoProfile",VideoProfile.safeIndex(videoProfile.getSelectedItemPosition())).apply();}
    private EditText field(LinearLayout r,String label,String hint,int lines,int max){EditText e=ui.field(r,label,hint,2,lines);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});return e;}
    private Spinner spinner(LinearLayout r,String label,String[] labels,int index){ui.label(r,label);Spinner s=new Spinner(this,Spinner.MODE_DROPDOWN);ui.spinnerStyle(s);setAdapter(s,labels,index);ui.add(r,s,15);return s;}
    private void setAdapter(Spinner s,String[] labels,int index){boolean old=updating;updating=true;ui.adapt(s,labels,index);selectionIndex.put(s,index);updating=old;}
    private TextWatcher watcher(Runnable r){return new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){}public void afterTextChanged(Editable e){if(!updating)r.run();}};}
    private void listen(Spinner s,Runnable r){s.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,View v,int n,long id){Integer previous=selectionIndex.put(s,n);if(!updating&&!busy&&(previous==null||previous!=n))r.run();}});}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private void invalidateOutput(){output="";preview.setText("Gere novamente para atualizar o resultado.");refresh();}
    private void refresh(){profileTip.setText(VideoProfile.at(VideoProfile.safeIndex(videoProfile.getSelectedItemPosition())).tip);open.setEnabled(!busy);analyze.setEnabled(!busy);source.setEnabled(!busy);context.setEnabled(!busy);gap.setEnabled(!busy);target.setEnabled(!busy);storiesSpinner.setEnabled(!busy&&!stories.isEmpty());clipsSpinner.setEnabled(!busy&&!clips.isEmpty());boolean cue=!busy&&currentCue()!=null;speakerCue.setEnabled(cue);speakerName.setEnabled(cue);assignSpeaker.setEnabled(cue);clearSpeaker.setEnabled(cue&&speakers.containsKey(currentCue()));style.setEnabled(!busy);format.setEnabled(!busy);tone.setEnabled(!busy);boolean flow=!busy&&format.getSelectedItemPosition()==0;videoProfile.setEnabled(flow);language.setEnabled(flow);length.setEnabled(flow);cameraMode.setEnabled(flow);referenceImage.setEnabled(flow);generate.setEnabled(!busy&&!clips.isEmpty());bundle.setEnabled(!busy&&!clips.isEmpty());boolean ready=!busy&&!output.isEmpty();copy.setEnabled(ready);share.setEnabled(ready);save.setEnabled(ready);int i=clipsSpinner.getSelectedItemPosition();prevClip.setEnabled(ready&&i>0);nextClip.setEnabled(ready&&i>=0&&i+1<clips.size());}
    private void setBusy(boolean b,String s){busy=b;status.setText(s);refresh();}
    private void analyze(){
        if(busy)return;String value=source.getText().toString();setBusy(true,"Analisando blocos…");
        worker.execute(()->{try{SubtitleEngine.Document parsed=SubtitleEngine.parse(value);runOnUiThread(()->{if(isDestroyed())return;doc=parsed;speakers.clear();busy=false;rebuildStories();ui.show(1);ui.scrollTop();});}catch(Exception e){fail(e.getMessage());}});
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
        int i=clipsSpinner.getSelectedItemPosition();if(i<0||i>=clips.size()){selection.setText("");setAdapter(speakerCue,new String[]{"Nenhum"},0);updateCueReview();return;}
        SubtitleEngine.Segment c=clips.get(i);String warning=!c.timed()?"Sem tempos; duração deve ser definida manualmente.":c.duration()>TARGETS[target.getSelectedItemPosition()]?"Trecho acima do tempo desejado; revise sem cortar falas.":"";
        String transcript=c.transcript();if(transcript.length()>1500)transcript=transcript.substring(0,1500)+"…";
        selection.setText(c.cues.size()+" bloco(s) • "+SubtitleEngine.label(c)+"\n"+(warning.isEmpty()?"":warning+"\n")+transcript);
        String[] labels=new String[c.cues.size()];
        for(int j=0;j<labels.length;j++){SubtitleEngine.Cue item=c.cues.get(j);labels[j]="Bloco "+(j+1)+(item.timed()?" • "+SubtitleEngine.stamp(item.start):"")+(speakers.containsKey(item)?" • "+speakers.get(item):"");}
        setAdapter(speakerCue,labels,0);updateCueReview();

    }
    private SubtitleEngine.Cue currentCue(){
        int clip=clipsSpinner.getSelectedItemPosition(),cue=speakerCue.getSelectedItemPosition();
        if(clip<0||clip>=clips.size()||cue<0||cue>=clips.get(clip).cues.size())return null;
        return clips.get(clip).cues.get(cue);
    }
    private void updateCueReview(){
        SubtitleEngine.Cue cue=currentCue();
        if(cue==null){cueReview.setText("Selecione um bloco.");speakerName.setText("");}
        else {String name=speakers.get(cue);cueReview.setText(cue.text+(name==null?"":"\n\nFalante confirmado: "+name));speakerName.setText(name==null?"":name);}
        refresh();
    }
    private void updateCueLabels(){
        int ci=clipsSpinner.getSelectedItemPosition(),index=speakerCue.getSelectedItemPosition();
        if(ci<0||ci>=clips.size())return;List<SubtitleEngine.Cue> cues=clips.get(ci).cues;String[] labels=new String[cues.size()];
        for(int j=0;j<labels.length;j++){SubtitleEngine.Cue item=cues.get(j);labels[j]="Bloco "+(j+1)+(item.timed()?" • "+SubtitleEngine.stamp(item.start):"")+(speakers.containsKey(item)?" • "+speakers.get(item):"");}
        setAdapter(speakerCue,labels,Math.max(0,Math.min(labels.length-1,index)));updateCueReview();
    }
    private void assign(){SubtitleEngine.Cue cue=currentCue();if(busy||cue==null)return;try{String name=SubtitleEngine.validateSpeaker(cue,speakerName.getText().toString());speakers.put(cue,name);invalidateOutput();updateCueLabels();toast("Falante confirmado: "+name);}catch(Exception ex){toast(ex.getMessage());}}
    private void clearAssignment(){SubtitleEngine.Cue cue=currentCue();if(busy||cue==null)return;speakers.remove(cue);invalidateOutput();updateCueLabels();}
    private void jumpClip(int delta){
        if(busy)return;int index=clipsSpinner.getSelectedItemPosition()+delta;if(index<0||index>=clips.size())return;
        selectionIndex.put(clipsSpinner,index);clipsSpinner.setSelection(index);invalidateOutput();updateSelection();generateFor(index,false);
    }
    private void generate(boolean entire){generateFor(clipsSpinner.getSelectedItemPosition(),entire);}
    private void generateFor(int index,boolean entire){
        if(busy||index<0||index>=clips.size())return;
        SubtitleEngine.Segment clip=clips.get(index);int st=style.getSelectedItemPosition(),f=format.getSelectedItemPosition(),t=tone.getSelectedItemPosition();String ref=context.getText().toString();List<SubtitleEngine.Segment> selected=new ArrayList<>(clips);String classificationText=entire?stories.get(storiesSpinner.getSelectedItemPosition()).transcript():clip.transcript();if(entire&&f>2){toast("Selecione vídeo, imagem ou quadrinhos para o pacote.");return;}
        PromptEngine.Options opts=new PromptEngine.Options(language.getSelectedItemPosition()==1,length.getSelectedItemPosition()==1,Math.max(0,cameraMode.getSelectedItemPosition()),false,referenceImage.isChecked(),VideoProfile.at(VideoProfile.safeIndex(videoProfile.getSelectedItemPosition())));
        Map<SubtitleEngine.Cue,String> confirmed=new IdentityHashMap<>(speakers);
        setBusy(true,"Gerando conteúdo local…");worker.execute(()->{try{
            int chosen=Math.max(0,t-1);String note="";
            if(t==0){try(InputStream in=new android.util.AtomicFile(new File(getFilesDir(),"model.uai")).openRead()){TinyModel m=TinyModel.read(in);PromptEngine.Scene scene=new PromptEngine.Scene();scene.dialogue=classificationText;chosen=PromptLibrary.automaticTone(m,scene);}catch(IOException e){note=" • modelo indisponível, tom neutro";}}
            String value=entire?SubtitleEngine.renderPackage(selected,st,f,chosen,ref,opts,confirmed):SubtitleEngine.render(clip,index,st,f,chosen,ref,opts,confirmed);String msg=(entire?"Pacote de "+selected.size()+" clipes":"Clipe "+(index+1)+" de "+selected.size())+" • "+TinyModel.LABELS[chosen]+note;
            runOnUiThread(()->{if(isDestroyed())return;output=value;preview.setText(value.length()>12000?value.substring(0,12000)+"\n… (prévia limitada; copie ou salve o texto completo)":value);setBusy(false,msg);ui.show(3);ui.scrollTop();});
        }catch(Exception e){fail(e.getMessage());}});
    }
    private void fail(String message){runOnUiThread(()->{if(!isDestroyed()){setBusy(false,"Erro: "+message);toast(message);}});}
    @Override protected void onActivityResult(int request,int code,Intent data){
        super.onActivityResult(request,code,data);if(code!=RESULT_OK||data==null||data.getData()==null||busy)return;Uri uri=data.getData();
        if(request==OPEN){setBusy(true,"Lendo legenda…");worker.execute(()->{try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("Arquivo indisponível.");String value=SubtitleEngine.readText(in);if(value.length()>SubtitleEngine.MAX_BYTES)throw new IOException("Texto acima do limite.");runOnUiThread(()->{if(isDestroyed())return;busy=false;source.setText(value);analyze();});}catch(Exception e){fail(e.getMessage());}});}
        else if(request==SAVE){String value=pendingExport;pendingExport="";if(value.isEmpty())return;setBusy(true,"Salvando TXT…");worker.execute(()->{try(OutputStream out=getContentResolver().openOutputStream(uri,"w")){if(out==null)throw new IOException("Destino indisponível.");out.write(value.getBytes(StandardCharsets.UTF_8));runOnUiThread(()->{if(!isDestroyed()){setBusy(false,"TXT gravado.");toast("TXT salvo.");}});}catch(Exception e){fail(e.getMessage());}});}
    }
    @Override public void onBackPressed(){if(ui.selected()>0)ui.show(ui.selected()-1);else super.onBackPressed();}
    @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
}
