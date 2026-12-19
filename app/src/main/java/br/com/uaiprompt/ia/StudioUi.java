package br.com.uaiprompt.ia;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import android.text.InputType;

/** Shared native Android design system. No WebView, image assets or external dependencies. */
final class StudioUi {
    static final int BG=0xff0a1022, SURFACE=0xff121d37, FIELD=0xff0e172c,
        BORDER=0xff283d66, TEXT=0xfff7f8ff, MUTED=0xffb4c1dc,
        ACCENT=0xffaa9bff, BLUE=0xff2d64d9, GREEN=0xff8ce2b8;
    private final Activity a;
    private final LinearLayout shell, nav, header;
    private final FrameLayout body;
    private final ScrollView[] pages;
    private final LinearLayout[] navItems;
    private final Glyph[] navIcons;
    private final TextView[] navLabels;
    private final String[] names;
    private final TextView heading;
    private final TextView status;
    private int selected=0;

    StudioUi(Activity a,String brand,String[] names,String[] glyphs,boolean back){
        this.a=a;this.names=names;
        shell=column();shell.setBackgroundColor(BG);
        header=row();header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(16),dp(10),dp(16),dp(10));
        TextView logo=text(back?"‹":"IA",back?30:14,TEXT,true);
        logo.setGravity(Gravity.CENTER);logo.setBackground(round(0xff27365d,0xff5272e2,13));
        header.addView(logo,new LinearLayout.LayoutParams(dp(44),dp(44)));
        if(back){logo.setContentDescription("Voltar");logo.setOnClickListener(v->a.finish());}
        heading=text(brand,20,TEXT,true);heading.setPadding(dp(11),0,dp(6),0);
        header.addView(heading,new LinearLayout.LayoutParams(0,-2,1f));
        TextView offline=text("Offline",12,GREEN,true);offline.setPadding(dp(10),dp(6),dp(10),dp(6));
        offline.setBackground(round(0xff142c33,0xff285044,20));header.addView(offline);
        shell.addView(header,new LinearLayout.LayoutParams(-1,-2));
        status=text("",12,MUTED,false);status.setPadding(dp(17),0,dp(17),dp(9));shell.addView(status,new LinearLayout.LayoutParams(-1,-2));
        body=new FrameLayout(a);shell.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        nav=row();nav.setBackgroundColor(SURFACE);nav.setPadding(dp(3),dp(5),dp(3),dp(5));
        pages=new ScrollView[names.length];navItems=new LinearLayout[names.length];navLabels=new TextView[names.length];navIcons=new Glyph[names.length];
        for(int i=0;i<names.length;i++){
            final int index=i;
            LinearLayout item=column();item.setGravity(Gravity.CENTER);item.setMinimumHeight(dp(58));item.setPadding(dp(2),dp(5),dp(2),dp(5));
            Glyph icon=new Glyph(glyphs[i],MUTED);
            TextView label=text(names[i],11,MUTED,true);label.setGravity(Gravity.CENTER);
            item.addView(icon,new LinearLayout.LayoutParams(dp(24),dp(24)));item.addView(label,new LinearLayout.LayoutParams(-1,-2));
            item.setContentDescription(names[i]);item.setFocusable(true);item.setOnClickListener(v->show(index));
            nav.addView(item,new LinearLayout.LayoutParams(0,-1,1f));
            navItems[i]=item;navLabels[i]=label;navIcons[i]=icon;
        }
        shell.addView(nav,new LinearLayout.LayoutParams(-1,-2));
        a.setContentView(shell);
        shell.setOnApplyWindowInsetsListener((v,in)->{v.setPadding(in.getSystemWindowInsetLeft(),in.getSystemWindowInsetTop(),in.getSystemWindowInsetRight(),in.getSystemWindowInsetBottom());return in;});
        shell.requestApplyInsets();
    }
    int dp(int n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
    LinearLayout column(){LinearLayout v=new LinearLayout(a);v.setOrientation(LinearLayout.VERTICAL);return v;}
    LinearLayout row(){LinearLayout v=new LinearLayout(a);v.setOrientation(LinearLayout.HORIZONTAL);return v;}
    GradientDrawable round(int color,int stroke,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;
    }
    GradientDrawable gradient(int start,int finish,int radius){
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{start,finish});d.setCornerRadius(dp(radius));d.setStroke(dp(1),0xff5365aa);return d;
    }
    TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(a);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    void add(LinearLayout r,View v,int bottom){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(bottom);r.addView(v,p);}
    void section(LinearLayout r,String title,String subtitle){
        add(r,text(title,24,TEXT,true),5);if(!subtitle.isEmpty())add(r,text(subtitle,14,MUTED,false),16);
    }
    LinearLayout page(int index){
        ScrollView sc=new ScrollView(a);sc.setFillViewport(true);sc.setClipToPadding(false);sc.setVerticalScrollBarEnabled(false);
        LinearLayout root=column();root.setPadding(dp(16),dp(16),dp(16),dp(22));
        root.setFocusableInTouchMode(true);sc.addView(root,new ScrollView.LayoutParams(-1,-2));
        pages[index]=sc;sc.setVisibility(View.GONE);body.addView(sc,new FrameLayout.LayoutParams(-1,-1));return root;
    }
    void show(int index){
        if(index<0||index>=pages.length||pages[index]==null)return;
        View focus=a.getCurrentFocus();if(focus instanceof EditText){((android.view.inputmethod.InputMethodManager)a.getSystemService(Activity.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(focus.getWindowToken(),0);focus.clearFocus();}
        selected=index;
        for(int i=0;i<pages.length;i++){
            if(pages[i]!=null)pages[i].setVisibility(i==index?View.VISIBLE:View.GONE);
            int color=i==index?ACCENT:MUTED;
            navIcons[i].setColor(color);navLabels[i].setTextColor(color);
            navItems[i].setBackground(i==index?round(0xff233254,0,12):null);
            navItems[i].setSelected(i==index);
        }
    }
    int selected(){return selected;}
    TextView status(){return status;}
    void scrollTop(){if(pages[selected]!=null){ScrollView page=pages[selected];page.post(()->page.scrollTo(0,0));}}
    void scrollTo(View v){ScrollView page=pages[selected];if(page!=null)page.post(()->page.smoothScrollTo(0,v.getTop()));}
    LinearLayout card(LinearLayout r){
        LinearLayout c=column();c.setPadding(dp(15),dp(14),dp(15),dp(14));c.setBackground(round(SURFACE,BORDER,18));add(r,c,13);return c;
    }
    void label(LinearLayout r,String s){add(r,text(s,14,TEXT,true),7);}
    void note(LinearLayout r,String s){add(r,text(s,13,MUTED,false),10);}
    Button button(LinearLayout r,String s,boolean primary,View.OnClickListener l){
        Button b=new Button(a);b.setText(s);b.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},new int[]{0xff8391ad,TEXT}));b.setTextSize(14);b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setPadding(dp(14),dp(12),dp(14),dp(12));
        b.setStateListAnimator(null);b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44ffffff),primary?gradient(0xff6c43d9,BLUE,14):round(0xff22314f,BORDER,14),null));
        b.setOnClickListener(l);add(r,b,8);return b;
    }
    EditText field(LinearLayout r,String name,String hint,int lines,int maximumLines){
        label(r,name);EditText e=new EditText(a);e.setTextColor(TEXT);e.setHintTextColor(0xff8799b8);e.setTextSize(15);
        e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);e.setGravity(Gravity.TOP|Gravity.START);
        e.setMinLines(lines);e.setMaxLines(maximumLines);e.setPadding(dp(13),dp(13),dp(13),dp(13));e.setBackground(round(FIELD,BORDER,12));e.setHint(hint);
        add(r,e,15);return e;
    }
    void spinnerStyle(Spinner s){s.setBackground(round(FIELD,BORDER,12));s.setPadding(dp(12),dp(6),dp(12),dp(6));s.setMinimumHeight(dp(48));s.setPopupBackgroundDrawable(round(SURFACE,BORDER,12));}
    void adapt(Spinner s,String[] labels,int index){
        ArrayAdapter<String> adapter=new ArrayAdapter<String>(a,android.R.layout.simple_spinner_item,labels){
            @Override public View getView(int position,View v,ViewGroup p){TextView t=(TextView)super.getView(position,v,p);t.setTextColor(TEXT);t.setTextSize(15);t.setText(labels[position]+"  ▾");t.setPadding(0,dp(7),0,dp(7));return t;}
            @Override public View getDropDownView(int position,View v,ViewGroup p){TextView t=(TextView)super.getDropDownView(position,v,p);t.setTextColor(TEXT);t.setBackgroundColor(SURFACE);t.setPadding(dp(14),dp(12),dp(14),dp(12));return t;}
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(adapter);s.setSelection(index);
    }
    TextView output(LinearLayout r,String s){
        TextView t=text(s,15,TEXT,false);t.setTextIsSelectable(true);t.setPadding(dp(15),dp(15),dp(15),dp(15));t.setLineSpacing(dp(4),1);
        t.setBackground(round(FIELD,BORDER,14));add(r,t,12);return t;
    }
    private final class Glyph extends View {
        private final String symbol;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Glyph(String s,int color){super(StudioUi.this.a);symbol=s;p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.8f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
        void setColor(int color){p.setColor(color);invalidate();}
        private void lines(Canvas c,float... pts){Path path=new Path();path.moveTo(pts[0],pts[1]);for(int i=2;i<pts.length;i+=2)path.lineTo(pts[i],pts[i+1]);c.drawPath(path,p);}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float scale=Math.min(getWidth(),getHeight())/24f;c.save();c.translate((getWidth()-24*scale)/2,(getHeight()-24*scale)/2);c.scale(scale,scale);
            switch(symbol){
                case "⌂": lines(c,3,10,12,3,21,10,21,21,15,21,15,15,9,15,9,21,3,21,3,10);break;
                case "＋": c.drawRoundRect(3,3,21,21,4,4,p);lines(c,12,7,12,17);lines(c,7,12,17,12);break;
                case "⇧": lines(c,4,14,4,21,20,21,20,14);lines(c,12,16,12,3);lines(c,6,9,12,3,18,9);break;
                case "▣": c.drawRoundRect(3,5,21,21,3,3,p);lines(c,3,11,21,11);lines(c,6,5,11,11);lines(c,13,5,18,11);lines(c,10,14,15,16.5f,10,19,10,14);break;
                case "⚙": c.drawCircle(12,12,3,p);c.drawCircle(12,12,7,p);for(int i=0;i<8;i++){c.save();c.rotate(i*45,12,12);lines(c,12,2,12,5);c.restore();}break;
                case "✦": lines(c,12,2,14.5f,9.5f,22,12,14.5f,14.5f,12,22,9.5f,14.5f,2,12,9.5f,9.5f,12,2);break;
                case "✓": c.drawCircle(12,12,9,p);lines(c,7,12,10.5f,15.5f,17,8.5f);break;
                default: c.drawRoundRect(4,3,20,21,3,3,p);lines(c,8,8,16,8);lines(c,8,12,16,12);lines(c,8,16,14,16);break;
            }c.restore();
        }
    }
    /** Two equal-width tiles; titles may wrap and each has a 48dp+ tap target. */
    void tiles(LinearLayout root,String[] titles,String[] descriptions,String[] glyphs,Runnable[] actions){
        for(int i=0;i<titles.length;i+=2){
            LinearLayout row=row();
            for(int j=i;j<Math.min(i+2,titles.length);j++){
                final int index=j;LinearLayout tile=column();tile.setPadding(dp(13),dp(13),dp(13),dp(13));
                tile.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),round(SURFACE,BORDER,17),null));tile.setMinimumHeight(dp(132));
                Glyph icon=new Glyph(glyphs[j],ACCENT);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(29),dp(29));ip.bottomMargin=dp(8);tile.addView(icon,ip);add(tile,text(titles[j],16,TEXT,true),5);tile.addView(text(descriptions[j],13,MUTED,false));
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1f);if(j%2==1)p.leftMargin=dp(10);row.addView(tile,p);tile.setFocusable(true);tile.setOnClickListener(v->actions[index].run());
            }
            add(root,row,10);
        }
    }
}
