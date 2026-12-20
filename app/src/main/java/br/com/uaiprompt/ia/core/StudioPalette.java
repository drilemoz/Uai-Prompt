package br.com.uaiprompt.ia.core;

/** Immutable semantic colors shared by every native screen. */
public final class StudioPalette {
    public final int bg,surface,field,border,text,muted,accent,blue,green,button,disabled,hint,selected,
        logo,logoBorder,offlineBg,offlineBorder,heroStart,heroEnd,ripple;
    private StudioPalette(int bg,int surface,int field,int border,int text,int muted,int accent,int blue,int green,int button,
                          int disabled,int hint,int selected,int logo,int logoBorder,int offlineBg,int offlineBorder,int heroStart,int heroEnd,int ripple){
        this.bg=bg;this.surface=surface;this.field=field;this.border=border;this.text=text;this.muted=muted;this.accent=accent;
        this.blue=blue;this.green=green;this.button=button;this.disabled=disabled;this.hint=hint;this.selected=selected;this.logo=logo;
        this.logoBorder=logoBorder;this.offlineBg=offlineBg;this.offlineBorder=offlineBorder;this.heroStart=heroStart;this.heroEnd=heroEnd;this.ripple=ripple;
    }
    public static final StudioPalette DARK=new StudioPalette(
        0xff0a1022,0xff121d37,0xff0e172c,0xff283d66,0xfff7f8ff,0xffb4c1dc,0xffaa9bff,0xff2d64d9,0xff8ce2b8,
        0xff22314f,0xff8391ad,0xff8799b8,0xff233254,0xff27365d,0xff5272e2,0xff142c33,0xff285044,
        0xff37216d,0xff163e7a,0x33ffffff);
    public static final StudioPalette LIGHT=new StudioPalette(
        0xfff3f5fb,0xffffffff,0xfff7f8fc,0xffcbd3e6,0xff17213b,0xff465570,0xff5639bf,0xff2458cc,0xff166844,
        0xffe7ebf6,0xff6b7589,0xff64718a,0xffe7e2ff,0xffe9edff,0xff586bd4,0xffe2f5e9,0xff9cceb0,
        0xffeee9ff,0xffe2ecff,0x220e245a);
    public static StudioPalette select(boolean light){return light?LIGHT:DARK;}
}
