package oni.android.gamepad;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

final class RadialView extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval=new RectF();
    private final Radial menu;
    private final int group;
    private final boolean ru;
    private final float scale, opacity;
    private int selected=-1;

    RadialView(Context context,Radial menu,int group,boolean ru,float scale,float opacity){
        super(context);this.menu=menu;this.group=group;this.ru=ru;this.scale=scale;this.opacity=opacity;
        setAlpha(opacity);setFocusable(false);setClickable(false);setLongClickable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void select(int n){if(selected!=n){selected=n;invalidate();}}
    private void text(Canvas c,String s,float x,float y,float size,float maxWidth,int color,boolean bold){
        p.setColor(color);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        p.setTextSize(size);float width=p.measureText(s);
        if(width>maxWidth&&width>0)p.setTextSize(size*maxWidth/width);
        c.drawText(s,x,y-(p.ascent()+p.descent())/2,p);
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        float cx=getWidth()/2f,cy=getHeight()/2f,r=Math.min(getWidth(),getHeight())*.40f*scale;
        if(r<=0)return;
        c.drawColor(0x55000000);
        oval.set(cx-r,cy-r,cx+r,cy+r);
        p.setStyle(Paint.Style.FILL);
        for(int i=0;i<8;i++){
            p.setColor(i==selected?0xff287f70:0xed243247);
            c.drawArc(oval,-112.5f+i*45,45,true,p);
            double a=Math.PI*i/4;
            float x=cx+(float)Math.sin(a)*r*.70f,y=cy-(float)Math.cos(a)*r*.70f;
            text(c,menu.label(group,i,ru),x,y-r*.05f,r*.107f,r*.56f,Color.WHITE,true);
            text(c,menu.keys[group][i],x,y+r*.075f,r*.083f,r*.45f,0xffd0dbe7,false);
        }
        p.setColor(0xff142031);c.drawCircle(cx,cy,r*.34f,p);
        p.setColor(0xff7c91a6);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1,r*.009f));
        c.drawCircle(cx,cy,r*.34f,p);p.setStyle(Paint.Style.FILL);
        String name=group==0?(ru?"Инструменты":"Tools"):group==1?(ru?"Слои":"Overlays"):(ru?"Строительство":"Build");
        text(c,selected<0?name:menu.label(group,selected,ru),cx,cy-r*.07f,r*.11f,r*.60f,Color.WHITE,true);
        text(c,selected<0?(ru?"Выбери стиком":"Aim with stick"):(ru?"Отпусти кнопку":"Release button"),cx,cy+r*.075f,r*.079f,r*.60f,0xffd0dbe7,false);
        text(c,ru?"Стик в центр — отмена":"Center stick to cancel",cx,cy+r*1.10f,r*.09f,r*1.65f,Color.WHITE,false);
    }
}
