package com.example.ongtre;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

final class Donut extends View {
    private final Summary data;
    private final boolean income;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    Donut(Context context, Summary data, boolean income) {
        super(context);
        this.data = data;
        this.income = income;
    }

    @Override protected void onDraw(Canvas canvas) {
        float d = Math.min(getWidth(),getHeight());
        float cx = getWidth()/2f, cy = getHeight()/2f, r = d*.415f;
        paint.setStrokeWidth(d*.14f);
        paint.setStyle(Paint.Style.STROKE);
        Screen screen=(Screen)getContext();
        paint.setColor(screen.LINE);
        canvas.drawCircle(cx,cy,r,paint);
        long total = income ? data.income : data.spending;
        RectF oval = new RectF(cx-r,cy-r,cx+r,cy+r);
        float angle = -90;
        int count = 0;
        for (Category category : data.totals.keySet()) {
            if (category.income() != income) continue;
            count++;
            paint.setColor(category.color);
            float sweep = 360f * data.totals.get(category)/total;
            canvas.drawArc(oval,angle,sweep > 4 && sweep < 360 ? sweep-2 : sweep,false,paint);
            angle += sweep;
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(d*.205f);
        paint.setColor(screen.INK);
        paint.setFakeBoldText(true);
        canvas.drawText(String.valueOf(count),cx,cy+.025f*d,paint);
        paint.setFakeBoldText(false);
        paint.setTextSize(d*.092f);
        paint.setColor(screen.MUTED);
        canvas.drawText("hạng mục",cx,cy+.16f*d,paint);
    }
}
