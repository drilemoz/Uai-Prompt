package br.com.uaiprompt.ia.core;

import java.io.*;
import java.text.Normalizer;
import java.util.*;

/** Trainable MLP: hashed text features -> tanh -> softmax. No pretrained weights. */
public final class TinyModel {
    public static final int INPUT=1024, HIDDEN=96, OUTPUT=5;
    public static final int PARAMETERS=INPUT*HIDDEN+HIDDEN+HIDDEN*OUTPUT+OUTPUT;
    public static final String[] LABELS={"Neutro", "Humor", "Drama", "Diálogo", "Ação"};
    private static final int MAGIC=0x55414931;
    private final float[][] w=new float[HIDDEN][INPUT], v=new float[OUTPUT][HIDDEN];
    private final float[] b=new float[HIDDEN], c=new float[OUTPUT];
    public TinyModel(long seed) {
        Random r=new Random(seed);
        for(float[] row:w) for(int j=0;j<row.length;j++) row[j]=(float)(r.nextGaussian()*0.04);
        for(float[] row:v) for(int j=0;j<row.length;j++) row[j]=(float)(r.nextGaussian()*0.10);
    }
    public static int[] features(String text) {
        String s=Normalizer.normalize(text.toLowerCase(Locale.ROOT),Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        String[] words=s.replaceAll("[^a-z0-9]+", " ").trim().split(" +");
        Set<Integer> ids=new LinkedHashSet<>(); String prev="";
        for(String word:words) { if(word.isEmpty()) continue; ids.add(Math.floorMod(word.hashCode(), INPUT));
            if(!prev.isEmpty()) ids.add(Math.floorMod((prev+"_"+word).hashCode(), INPUT)); prev=word; }
        return ids.stream().mapToInt(Integer::intValue).toArray();
    }
    private float[] hidden(int[] x) {
        float[] h=new float[HIDDEN]; float scale=(float)(1/Math.sqrt(Math.max(1,x.length)));
        for(int i=0;i<HIDDEN;i++){float a=b[i]; for(int k:x) a+=w[i][k]*scale; h[i]=(float)Math.tanh(a);} return h;
    }
    private float[] probs(float[] h) {
        float[] p=new float[OUTPUT]; float max=-Float.MAX_VALUE;
        for(int j=0;j<OUTPUT;j++){float a=c[j];for(int i=0;i<HIDDEN;i++) a+=v[j][i]*h[i];p[j]=a;max=Math.max(max,a);}
        float sum=0;for(int j=0;j<OUTPUT;j++){p[j]=(float)Math.exp(p[j]-max);sum+=p[j];}for(int j=0;j<OUTPUT;j++)p[j]/=sum;return p;
    }
    public float[] predict(String text){return probs(hidden(features(text)));}
    public static int best(float[] p){int k=0;for(int j=1;j<p.length;j++)if(p[j]>p[k])k=j;return k;}
    public float train(String text,int target,float lr){
        if(target<0||target>=OUTPUT||!Float.isFinite(lr)||lr<=0||lr>1)throw new IllegalArgumentException("Treinamento inválido");
        int[] x=features(text);float[] h=hidden(x),p=probs(h);float loss=(float)-Math.log(Math.max(1e-9,p[target]));
        p[target]-=1;float[] dh=new float[HIDDEN];
        for(int i=0;i<HIDDEN;i++){float a=0;for(int j=0;j<OUTPUT;j++)a+=p[j]*v[j][i];dh[i]=a*(1-h[i]*h[i]);}
        for(int j=0;j<OUTPUT;j++){for(int i=0;i<HIDDEN;i++)v[j][i]-=lr*p[j]*h[i];c[j]-=lr*p[j];}
        float scale=(float)(1/Math.sqrt(Math.max(1,x.length)));
        for(int i=0;i<HIDDEN;i++){for(int k:x)w[i][k]-=lr*dh[i]*scale;b[i]-=lr*dh[i];}return loss;
    }
    public void write(OutputStream out)throws IOException{
        DataOutputStream d=new DataOutputStream(new BufferedOutputStream(out));d.writeInt(MAGIC);d.writeInt(INPUT);d.writeInt(HIDDEN);d.writeInt(OUTPUT);
        for(float[] row:w)for(float f:row)d.writeFloat(f);for(float f:b)d.writeFloat(f);for(float[] row:v)for(float f:row)d.writeFloat(f);for(float f:c)d.writeFloat(f);d.flush();
    }
    private static float checked(DataInputStream d)throws IOException{float f=d.readFloat();if(!Float.isFinite(f)||Math.abs(f)>1000)throw new IOException("Peso inválido");return f;}
    public static TinyModel read(InputStream in)throws IOException{
        DataInputStream d=new DataInputStream(new BufferedInputStream(in));if(d.readInt()!=MAGIC||d.readInt()!=INPUT||d.readInt()!=HIDDEN||d.readInt()!=OUTPUT)throw new IOException("Formato de modelo incompatível");
        TinyModel m=new TinyModel(0);for(float[] row:m.w)for(int j=0;j<row.length;j++)row[j]=checked(d);for(int i=0;i<HIDDEN;i++)m.b[i]=checked(d);for(float[] row:m.v)for(int j=0;j<row.length;j++)row[j]=checked(d);for(int j=0;j<OUTPUT;j++)m.c[j]=checked(d);if(d.read()!=-1)throw new IOException("Dados excedentes");return m;
    }
}
