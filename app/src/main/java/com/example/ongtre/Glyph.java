package com.example.ongtre;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import androidx.core.graphics.PathParser;

/** Small line icons sharing a 24-unit grid. */
final class Glyph extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path;
    private final int size;
    private int accent;
    void setAccent(int color) { accent=color; invalidate(); }
    Glyph(Context context, String name, int color, int dp) {
        super(context);
        path = PathParser.createPathFromPathData(shape(name));
        size = Math.round(dp * getResources().getDisplayMetrics().density);
        paint.setColor(color);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.85f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override protected void onDraw(Canvas canvas) {
        canvas.translate((getWidth()-size)/2f, (getHeight()-size)/2f);
        canvas.scale(size/24f, size/24f);
        canvas.drawPath(path,paint);
        if(accent!=0) {
            int original=paint.getColor();
            canvas.clipRect(0,0,13,8);
            paint.setColor(accent);
            canvas.drawPath(path,paint);
            paint.setColor(original);
        }
    }

    private static String shape(String icon) {
        switch (icon) {
            case "grid": return "M3 3H10V10H3ZM14 3H21V10H14ZM3 14H10V21H3ZM14 14H21V21H14Z";
            case "mic": return "M9 5A3 3 0 0 1 15 5V12A3 3 0 0 1 9 12ZM5 10V12A7 7 0 0 0 19 12V10M12 19V22M8 22H16";
            case "time": return "M3 11A9 9 0 1 1 5 18M2 6L3 11L8 9M12 7V12L15 14";
            case "template": return "M8 5H5V22H19V5H16M9 2H15V7H9ZM9 12H15M9 16H15";
            case "pig": return "M3 11L6 8V4L11 6Q20 4 20 13Q20 16 18 17V21H15L14 19H9L8 21H5V17L2 15V11ZM8 11H8.3M12 9H15M20 12Q24 10 22 8";
            case "coins": return "M3 6A9 3 0 1 1 21 6A9 3 0 1 1 3 6M3 6V18C3 22 21 22 21 18V6M3 12C3 16 21 16 21 12";
            case "group": return "M11 8A4 4 0 1 1 3 8A4 4 0 1 1 11 8M1 21V19Q1 14 7 14Q13 14 13 19V21M15 4A4 4 0 1 1 15 12M16 15Q22 15 22 21";
            case "travel": return "M6 6H18Q20 6 20 8V18Q20 20 18 20H6Q4 20 4 18V8Q4 6 6 6ZM9 6V2H15V6M4 11H20M8 20V22M16 20V22";
            case "list": return "M3 3H7V7H3ZM11 5H21M3 10H7V14H3ZM11 12H21M3 17H7V21H3ZM11 19H21";
            case "theme": return "M12 3A9 9 0 0 0 12 21Q15 21 13 17Q12 14 17 14Q23 14 21 9Q19 3 12 3ZM7 11H7.6M10 7H10.6M15 7H15.6M18 10H18.6";
            case "home": return "M3 10L12 2.8 21 10V19Q21 21 19 21H15V14H9V21H5Q3 21 3 19Z";
            case "book": return "M6 3H20V21H6Q3 21 3 18V6Q3 3 6 3ZM4 17Q5 16 7 16H20M8 7H15M8 11H13";
            case "chart": return "M10 3A9 9 0 1 0 21 14H10ZM14 2.5V10H21.5A9 9 0 0 0 14 2.5Z";
            case "wallet": return "M3 7V6Q3 4 6 4L17 2V7M4 7H19Q21 7 21 9V19Q21 21 19 21H5Q3 21 3 19V7ZM21 12H16A2 2 0 0 0 16 16H21";
            case "bank": return "M2 9L12 3 22 9ZM5 12V18M10 12V18M14 12V18M19 12V18M2 21H22";
            case "phone": return "M7 2H17Q19 2 19 4V20Q19 22 17 22H7Q5 22 5 20V4Q5 2 7 2ZM11 18H13";
            case "plus": return "M4 12H20M12 4V20";
            case "down": return "M6 9L12 15L18 9";
            case "next": return "M9 6L15 12L9 18";
            case "prev": return "M15 6L9 12L15 18";
            case "back": return "M20 12H4M11 5L4 12L11 19";
            case "in": return "M18 6L6 18M6 7V18H17";
            case "out": return "M6 18L18 6M7 6H18V17";
            case "edit": return "M4 20L5 15L17 3Q18 2 19 3L21 5Q22 6 21 7L9 19ZM14 6L18 10";
            case "send": return "M3 3L22 12L3 21L6 12ZM6 12H15";
            case "check": return "M4 12L10 18L20 6";
            case "trash": return "M3 6H21M9 6V3H15V6M5 6L6 21H18L19 6M10 10V17M14 10V17";
            case "calendar": return "M5 5H19Q21 5 21 7V19Q21 21 19 21H5Q3 21 3 19V7Q3 5 5 5ZM7 3V7M17 3V7M3 10H21M8 14H10M14 14H16M8 17H10";
            case "eye": return "M2 12Q12 -3 22 12Q12 27 2 12ZM15 12A3 3 0 1 1 9 12A3 3 0 1 1 15 12";
            case "hide": return "M3 3L21 21M4 8Q2 10 2 12Q8 21 15 18M9 6Q16 4 22 12L20 15M10 10A3 3 0 0 0 14 14";
            case "chat": return "M8 3H16Q22 3 22 9V13Q22 19 16 19H10L4 22V17Q2 16 2 13V9Q2 3 8 3ZM7 9H17M7 13H14";
            case "scan": return "M3 8V5Q3 3 5 3H8M16 3H19Q21 3 21 5V8M21 16V19Q21 21 19 21H16M8 21H5Q3 21 3 19V16M2 12H22M7 8H17M7 16H14";
            case "camera": return "M4 7H7L9 4H15L17 7H20Q22 7 22 9V18Q22 20 20 20H4Q2 20 2 18V9Q2 7 4 7ZM16 13A4 4 0 1 1 8 13A4 4 0 1 1 16 13";
            case "photo": return "M5 3H19Q21 3 21 5V19Q21 21 19 21H5Q3 21 3 19V5Q3 3 5 3ZM3 17L9 11L15 17L18 14L21 17M15 8A1 1 0 1 0 17 8A1 1 0 1 0 15 8";
            case "receipt": return "M5 2L8 4L12 2L16 4L19 2V22L16 20L12 22L8 20L5 22ZM9 9H15M9 13H15M9 16H12";
            case "gift": return "M3 8H21V12H3ZM5 12V21H19V12M12 8V21M12 8C0 9 6 -4 12 8C24 9 18 -4 12 8";
            case "food": return "M3 3V9Q3 12 7 12Q11 12 11 9V3M7 3V21M20 21V3Q15 4 15 14H20";
            case "car": return "M4 10L6 5H18L20 10M4 10H20Q22 10 22 13V18H2V13Q2 10 4 10ZM5 18V21M19 18V21M6 14H8M16 14H18";
            case "bag": return "M5 7H19L21 21H3ZM9 10V6A3 3 0 0 1 15 6V10";
            case "game": return "M8 6H16Q20 6 21 12L22 17Q22 22 16 16H8Q2 22 2 17L3 12Q4 6 8 6ZM6 11H10M8 9V13M16 12H16.3M18 10H18.3";
            case "heart": return "M12 21L4 13C-3 5 7 0 12 7C17 0 27 5 20 13Z";
            case "brief": return "M3 7H21V20H3ZM9 7V3H15V7M3 12Q12 16 21 12M12 12V15";
            case "target": return "M20.5 9A9 9 0 1 1 15 3.5M16 12A4 4 0 1 1 12 8M12 12L21 3M17 3V7H21";
            case "leaf": return "M3 21L14 10M6 17Q-2 5 21 3Q20 24 6 17Z";
            case "search": return "M17 10A7 7 0 1 1 3 10A7 7 0 1 1 17 10M15 15L21 21";
            case "person": return "M16 7A4 4 0 1 1 8 7A4 4 0 1 1 16 7M4 21V19Q4 14 12 14Q20 14 20 19V21Z";
            default: return "M5 12H5.5M12 12H12.5M19 12H19.5";
        }
    }
}
