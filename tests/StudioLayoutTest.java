import br.com.uaiprompt.ia.core.ActionLayout;
import br.com.uaiprompt.ia.core.StudioPalette;
public final class StudioLayoutTest {
    static void ok(boolean value,String name){if(!value)throw new AssertionError(name);}
    static double channel(int c){double s=c/255.0;return s<=0.04045?s/12.92:Math.pow((s+0.055)/1.055,2.4);}
    static double luma(int c){return .2126*channel((c>>16)&255)+.7152*channel((c>>8)&255)+.0722*channel(c&255);}
    static double contrast(int a,int b){double x=luma(a),y=luma(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);}
    static void readable(int a,int b,String label){ok(contrast(a,b)>=4.5,label+" contrast "+contrast(a,b));}
    public static void main(String[] args){
        ok(ActionLayout.columns(328,8,96,3,3)==3,"three across where space fits");
        ok(ActionLayout.columns(280,8,96,3,3)==2,"two on narrow card");
        ok(ActionLayout.columns(180,8,110,3,3)==1,"large font / narrow screen");
        ok(ActionLayout.columns(720,8,96,2,3)==2,"respect max columns");
        ok(ActionLayout.columns(328,8,96,3,1)==1,"single button fills row");
        for(int width=120;width<=1200;width++){
            for(int n=1;n<=3;n++){
                int sum=(n-1)*8;
                for(int i=0;i<n;i++)sum+=ActionLayout.cellWidth(width,8,n,i);
                ok(sum==width,"no row overflow for width "+width);
            }
        }
        for(boolean light:new boolean[]{false,true}){
            StudioPalette p=StudioPalette.select(light);
            readable(p.text,p.bg,"page");readable(p.text,p.surface,"card");readable(p.text,p.field,"input");
            readable(p.text,p.button,"secondary button");
            readable(p.muted,p.surface,"card notes");readable(p.muted,p.bg,"page notes");
            readable(p.hint,p.field,"hint");readable(p.accent,p.selected,"active nav");
            readable(p.green,p.offlineBg,"Offline badge");
            readable(p.text,p.heroStart,"hero start title");readable(p.text,p.heroEnd,"hero end title");
            readable(p.muted,p.heroStart,"hero start note");readable(p.muted,p.heroEnd,"hero end note");
            readable(0xffffffff,p.blue,"primary gradient blue end");readable(0xffffffff,0xff6c43d9,"primary gradient purple end");
        }
        System.out.println("PASS: grade responsiva de 1–3 colunas, sem estouro de largura, e contraste de texto dos temas claro/escuro.");
    }
}
