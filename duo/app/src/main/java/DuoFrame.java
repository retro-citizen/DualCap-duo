package dev.retrocitizen.duo;

import android.content.Context;
import android.graphics.*;

final class DuoFrame {
    private static final String SETTINGS = "capture";
    private static final String KEY = "duo_frame";
    // Clockwise from upper left, in the unscaled 2048px product image.
    private static final float[] TOP = {332,772, 974,452, 1106,870, 482,1207};
    private static final float[] BOTTOM = {642,1297, 1111,1036, 1432,1283, 966,1563};

    static boolean enabled(Context context) {
        return context.getSharedPreferences(SETTINGS,0).getBoolean(KEY,true);
    }

    static void enable(Context context,boolean value) {
        context.getSharedPreferences(SETTINGS,0).edit().putBoolean(KEY,value).apply();
    }

    static Bitmap render(Context context,Bitmap main,Bitmap sub) {
        Bitmap frame=BitmapFactory.decodeResource(context.getResources(),R.drawable.duo_black);
        if (frame==null) throw new IllegalStateException("Frame unavailable");
        try {
            Bitmap output=Bitmap.createBitmap(2560,2560,Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(output);
            Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            canvas.scale(1.6f,1.6f);
            canvas.translate(-112,-260);
            canvas.drawBitmap(frame,null,new Rect(0,0,2048,2048),paint);
            // Cover the stock wallpaper bleed and reflections inside each bezel.
            paint.setColor(Color.BLACK);
            bezel(canvas,paint, 321,767, 982,440, 1118,872, 475,1219);
            bezel(canvas,paint, 629,1297, 1114,1029, 1450,1287, 970,1577);
            screen(canvas,main,TOP,1920,1080,paint);
            screen(canvas,sub,BOTTOM,1280,960,paint);
            return output;
        } finally {
            frame.recycle();
        }
    }

    private static void bezel(Canvas canvas,Paint paint,float... corners) {
        Path path=new Path();
        path.moveTo(corners[0],corners[1]);
        for (int i=2;i<corners.length;i+=2) path.lineTo(corners[i],corners[i+1]);
        path.close();
        canvas.drawPath(path,paint);
    }

    private static void screen(Canvas canvas,Bitmap image,float[] corners,int w,int h,Paint paint) {
        Matrix m=new Matrix();
        if (!m.setPolyToPoly(new float[]{0,0,w,0,w,h,0,h},0,corners,0,4))
            throw new IllegalStateException("Invalid display coordinates");
        canvas.save();
        canvas.concat(m);
        paint.setColor(Color.BLACK);
        canvas.drawRect(0,0,w,h,paint);
        float scale=Math.min((float)w/image.getWidth(),(float)h/image.getHeight());
        float dx=(w-scale*image.getWidth())/2;
        float dy=(h-scale*image.getHeight())/2;
        canvas.drawBitmap(image,null,new RectF(dx,dy,w-dx,h-dy),paint);
        canvas.restore();
    }
}
