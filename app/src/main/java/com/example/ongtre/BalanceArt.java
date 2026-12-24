package com.example.ongtre;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.widget.LinearLayout;

/** Scalable illustration for the balance panel. */
final class BalanceArt extends LinearLayout {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float density;

    BalanceArt(Context context) {
        super(context);
        density = getResources().getDisplayMetrics().density;
        setOrientation(VERTICAL);
        setWillNotDraw(false);
    }
    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float radius = 23 * density;
        path.reset();
        path.addRoundRect(new RectF(0,0,w,h),radius,radius,Path.Direction.CW);
        c.save();
        c.clipPath(path);
        int theme=((Screen)getContext()).theme;
        p.setShader(new LinearGradient(0,0,w,h,theme==2?0xff8b1530:theme==1?0xff123b4c:0xff005f55,
                theme==2?0xffd54449:theme==1?0xff176259:0xff13ab84, Shader.TileMode.CLAMP));
        c.drawRect(0,0,w,h,p);
        p.setShader(null);
        float scale = Math.min(h/154f,w/342f);
        c.translate(w,h);
        c.scale(scale,scale);
        c.translate(-148,-154);
        p.setColor(0x2ef1ffbd);
        c.drawCircle(95,54,38,p);
        p.setColor(0x2814dfac);
        path.reset();
        path.moveTo(-300,146);
        path.cubicTo(-86,63,-66,202,148,55);
        path.lineTo(148,160);
        path.lineTo(-300,160);
        path.close();
        c.drawPath(path,p);
        p.setColor(0x33004944);
        path.reset();
        path.moveTo(-200,165);
        path.cubicTo(-68,156,56,80,165,110);
        path.lineTo(165,165);
        path.close();
        c.drawPath(path,p);
        bamboo(c,111,19,9,0xff85dd88);
        bamboo(c,135,54,-9,0xff36be86);
        leaf(c,104,59,-24,0xffaceda0);
        leaf(c,104,59,-142,0xff69d387);
        leaf(c,103,61,-176,0xff85e6a1);
        leaf(c,118,88,-47,0xffc7ef97);
        leaf(c,118,88,-12,0xff76d77d);
        leaf(c,117,88,20,0xff58c981);
        for (int j=0;j<4;j++) coin(c,91,135-j*7);
        for (int j=0;j<2;j++) coin(c,58,138-j*7);
        c.save();
        c.translate(119,125);
        c.rotate(20);
        p.setColor(0xffed9129);
        c.drawCircle(2,1,20,p);
        p.setColor(0xffffe987);
        c.drawCircle(0,0,20,p);
        p.setColor(0xffffbd38);
        c.drawCircle(0,0,16,p);
        p.setColor(0xffffef9d);
        p.setTextSize(22);
        p.setFakeBoldText(true);
        c.drawText("₫",-6,7,p);
        p.setFakeBoldText(false);
        c.restore();
        sparkle(c,55,79,6);
        sparkle(c,76,25,4);
        sparkle(c,26,126,3);
        if (theme==2) {
            for(int i=0;i<26;i++) sparkle(c,(i*53)%153,(i*37)%151,2+i%3);
            p.setColor(0xff0a6346);
            for(int i=0;i<3;i++) {
                path.reset();
                path.moveTo(77,29+i*14);
                path.lineTo(58-i*5,57+i*15);
                path.lineTo(96+i*5,57+i*15);
                path.close();
                c.drawPath(path,p);
            }
            sparkle(c,77,29,8);
            p.setColor(0xffffd364);
            c.drawCircle(78,49,3,p); c.drawCircle(67,67,3,p); c.drawCircle(90,77,3,p);
        }
        c.restore();
    }
    private void bamboo(Canvas c,int x,int y,int angle,int color) {
        c.save();
        c.translate(x,y);
        c.rotate(angle);
        for (int i=0;i<4;i++) {
            int top = i*36;
            p.setColor(color);
            c.drawRoundRect(-8,top,8,top+35,3,3,p);
            p.setColor(0x42eaffbf);
            c.drawRoundRect(-6,top+1,-2,top+34,2,2,p);
            p.setColor(0xffc0f498);
            c.drawRoundRect(-9,top,9,top+3,2,2,p);
        }
        c.restore();
    }
    private void leaf(Canvas c,float x,float y,int angle,int color) {
        c.save();
        c.translate(x,y);
        c.rotate(angle);
        path.reset();
        path.moveTo(0,0);
        path.quadTo(10,-13,34,-5);
        path.quadTo(17,5,0,0);
        p.setColor(color);
        c.drawPath(path,p);
        c.restore();
    }
    private void coin(Canvas c,int x,int y) {
        p.setColor(0xffefa235);
        c.drawRoundRect(x-17,y-3,x+17,y+6,4,4,p);
        p.setColor(0xffffdc67);
        c.drawOval(x-17,y-6,x+17,y+2,p);
        p.setColor(0xffffbe3c);
        c.drawOval(x-13,y-4,x+13,y,p);
    }
    private void sparkle(Canvas c,int x,int y,int d) {
        p.setColor(0xfffff6bf);
        path.reset();
        path.moveTo(x-d,y);
        path.lineTo(x-1,y-1);
        path.lineTo(x,y-d-1);
        path.lineTo(x+1,y-1);
        path.lineTo(x+d,y);
        path.lineTo(x+1,y+1);
        path.lineTo(x,y+d+1);
        path.lineTo(x-1,y+1);
        path.close();
        c.drawPath(path,p);
    }
}
