package br.com.uaiprompt.ia.core;

/** Pure geometry for rows of action buttons; the final partial row fills available space. */
public final class ActionLayout {
    private ActionLayout(){}
    public static int columns(int width,int gap,int minCell,int maxColumns,int count){
        if(count<=0)return 1;
        return Math.max(1,Math.min(Math.min(count,maxColumns),(width+gap)/Math.max(1,minCell+gap)));
    }
    public static int cellWidth(int width,int gap,int items,int index){
        int space=Math.max(0,width-Math.max(0,items-1)*gap);
        return space/items+(index<space%items?1:0);
    }
}
