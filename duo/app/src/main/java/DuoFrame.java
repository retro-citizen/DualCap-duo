package dev.retrocitizen.duo;

import android.content.Context;
import android.graphics.*;
import com.screencap.assistant.DisplayUtil;
import com.screencap.assistant.ScreenProfile;

final class DuoFrame {
    private static final String SETTINGS="capture";
    private static final String KEY="duo_frame";
    private static final String MASK="mask_choice";
    static final String[] MASK_NAMES={"自动匹配设备","RPDLShot · RP Duo","DualCap 自绘 · 黑色","DualCap 自绘 · 灰色","AYN Thor · 白色","AYN Thor · 紫色","AYN Thor · 黑色"};
    static int choice(Context ctx) {
        android.content.SharedPreferences prefs=ctx.getSharedPreferences(SETTINGS,0);
        int value=prefs.getInt(MASK,0);
        if (!prefs.contains(MASK) && DisplayUtil.profile(ctx)==ScreenProfile.DUO && !prefs.getBoolean("rpdl_frame",true))
            return prefs.getBoolean("gray_shell",false) ? 3 : 2;
        return value>=0 && value<MASK_NAMES.length ? value : 0;
    }
    static void setChoice(Context ctx,int value) {
        ctx.getSharedPreferences(SETTINGS,0).edit().putInt(MASK,value).apply();
    }
    static int resolvedChoice(Context ctx) {
        int value=choice(ctx);
        return value==0 ? DisplayUtil.profile(ctx).defaultMask : value;
    }
    static boolean enabled(Context context) {
        return context.getSharedPreferences(SETTINGS,0).getBoolean(KEY,true);
    }
    static void enable(Context context,boolean value) {
        context.getSharedPreferences(SETTINGS,0).edit().putBoolean(KEY,value).apply();
    }
    private ScreenProfile previewProfile;
    private final Canvas c;
    private final boolean gray;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final Shader.TileMode CLAMP=Shader.TileMode.CLAMP;

    static Bitmap render(Context ctx,Bitmap main,Bitmap sub) {
        int selected=resolvedChoice(ctx);
        boolean preview=main==null;
        int divisor=preview ? 8 : 1;
        boolean isThor=selected>=4;
        int width=isThor ? 2400 : selected==1 ? 2768 : 2880;
        int height=isThor ? 2900 : selected==1 ? 3408 : 3072;
        Bitmap out=Bitmap.createBitmap(width/divisor,height/divisor,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(out);
        canvas.scale((float)out.getWidth()/width,(float)out.getHeight()/height);
        DuoFrame frame=new DuoFrame(canvas,selected==3);
        if (preview) frame.previewProfile=DisplayUtil.profile(ctx);
        if (selected==2 || selected==3) {
            canvas.scale(3,3);
            frame.body();
            frame.screen(main,160,80,640,360);
            frame.screen(sub,240,584,480,360);
            return out;
        }
        int id=selected==4 ? R.drawable.thor_white : selected==5 ? R.drawable.thor_purple :
            selected==6 ? R.drawable.thor_black : R.drawable.rpdl_frame;
        BitmapFactory.Options options=new BitmapFactory.Options();
        options.inSampleSize=preview ? 4 : 1;
        Bitmap shell=BitmapFactory.decodeResource(ctx.getResources(),id,options);
        if (shell==null) throw new IllegalStateException("Missing frame");
        try {
            Rect bounds=new Rect(0,0,width,height);
            if (isThor) {
                // Draw behind the transparent windows so their rounded edges stay intact.
                frame.screen(main,240,180,1920,1080);
                frame.screen(sub,655,1538,1090,950);
                canvas.drawBitmap(shell,null,bounds,frame.p);
            } else {
                canvas.drawBitmap(shell,null,bounds,frame.p);
                frame.screen(main,424,398,1920,1080);
                frame.screen(sub,724,1981,1320,990);
            }
        } finally { shell.recycle(); }
        return out;
    }
    private DuoFrame(Canvas canvas,boolean light) { c=canvas; gray=light; }

    private void solid(int color) {
        p.setShader(null);
        p.setColor(color);
    }
    private void grad(float y,float h,int... colors) {
        p.setAlpha(255);
        p.setShader(new LinearGradient(0,y,0,y+h,colors,null,CLAMP));
    }
    private void box(float x,float y,float w,float h,float r) {
        c.drawRoundRect(x,y,x+w,y+h,r,r,p);
    }
    private void panel(float x,float y,float w,float h,float top,float bottom) {
        Path path=new Path();
        path.addRoundRect(new RectF(x,y,x+w,y+h),
            new float[]{top,top,top,top,bottom,bottom,bottom,bottom},Path.Direction.CW);
        c.drawPath(path,p);
    }
    private void body() {
        grad(0,1024,0xff93939f,0xffd3d3dc,0xffefeff4);
        c.drawPaint(p);
        solid(0x60000000);
        p.setShadowLayer(23,0,15,0x880e1020);
        box(65,51,830,926,74);
        p.clearShadowLayer();
        int rim=gray ? 0xff79777a : 0xff060608;
        int glint=gray ? 0xfffffaff : 0xff85868e;
        int face=gray ? 0xffcbc7c5 : 0xff232327;
        int dark=gray ? 0xffa29e9f : 0xff101014;

        solid(rim);
        panel(56,40,848,445,78,18);
        grad(41,440,glint,dark,face,rim);
        panel(58,42,844,440,76,17);
        grad(47,430,rim,dark,face,dark,glint);
        panel(63,47,834,430,71,12);
        grad(52,421,dark,face,face,dark);
        panel(68,53,824,420,65,9);
        solid(rim);
        box(125,66,710,388,10);
        solid(gray ? 0xffa9a5a4 : 0xff141417);
        box(127,68,706,384,9);

        solid(rim);
        panel(56,508,848,476,18,79);
        grad(508,473,glint,face,dark,rim);
        panel(58,508,844,473,16,77);
        grad(521,455,dark,gray ? 0xffdbd7d5 : 0xff303034,face,face,dark);
        panel(63,521,834,455,13,71);
        solid(0x60000000);
        p.setShadowLayer(6,0,5,0x89000000);
        box(220,565,520,402,14);
        p.clearShadowLayer();
        grad(565,402,glint,dark,rim);
        box(220,565,520,402,14);
        solid(gray ? 0xffb7b2af : 0xff151519);
        box(224,569,512,393,11);

        solid(rim);
        box(55,483,850,64,29);
        grad(485,59,dark,glint,face,dark,rim);
        box(57,485,846,59,27);
        solid(rim);
        for(int x:new int[]{160,800}) c.drawRect(x,485,x+2,545,p);
        for(int x:new int[]{150,810}) {
            stick(x,806);
            key(x==150 ? 193:767,581,14,face,null);
            key(x==150 ? 193:767,911,14,face,null);
            solid(0x40ffffff);
            box(x-28,909,56,11,5);
            solid(rim);
            box(x-28,907,56,10,5);
            box(x==150 ? 67:881,155,12,45,5);
        }
        solid(rim);
        c.drawCircle(114,588,3,p);
        dpad();
        key(813,619,22,gray ? 0xff254bce : face,"X");
        key(769,663,22,gray ? 0xff119339 : face,"Y");
        key(857,663,22,gray ? 0xffd9222d : face,"A");
        key(813,707,22,gray ? 0xffeab71a : face,"B");
    }

    private void key(int x,int y,int r,int color,String name) {
        solid(0xaa000000);
        p.setShadowLayer(4,1,3,0x90000000);
        c.drawCircle(x,y,r+1,p);
        p.clearShadowLayer();
        grad(y-r,2*r,Color.rgb(85+Color.red(color)*2/3,85+Color.green(color)*2/3,85+Color.blue(color)*2/3),
            color,color,Color.rgb(Color.red(color)/2,Color.green(color)/2,Color.blue(color)/2));
        c.drawCircle(x,y-1,r-1,p);
        if(name!=null) {
            solid(0xffeeeeef);
            p.setTextSize(23);
            p.setTextAlign(Paint.Align.CENTER);
            c.drawText(name,x,y+7,p);
        }
    }

    private void stick(int x,int y) {
        solid(0x55ffffff);
        c.drawCircle(x,y+2,68,p);
        grad(y-68,136,0xff030305,gray ? 0xff807c80:0xff101012);
        c.drawCircle(x,y,68,p);
        grad(y-53,106,0xff63636a,0xff111114,0xff050507);
        c.drawCircle(x,y,55,p);
        grad(y-49,98,gray ? 0xff90909a:0xff47474d,0xff141419);
        c.drawCircle(x,y-2,49,p);
        p.setStrokeWidth(1);
        for(int i=0;i<108;i++) {
            double a=i*Math.PI/54;
            float dx=(float)Math.cos(a),dy=(float)Math.sin(a);
            solid(0x66000000);
            c.drawLine(x+41*dx,y-2+41*dy,x+48*dx,y-2+48*dy,p);
        }
        grad(y-42,80,0xff101014,0xff66666c);
        c.drawCircle(x,y-2,41,p);
        p.setShader(new RadialGradient(x-14,y-24,64,gray ? 0xff72727d:0xff46464d,0xff09090c,CLAMP));
        c.drawCircle(x,y-2,37,p);
    }

    private void dpad() {
        c.save();
        c.translate(146,663);
        Path cross=new Path();
        cross.addRoundRect(new RectF(-21,-53,21,53),6,6,Path.Direction.CW);
        cross.addRoundRect(new RectF(-53,-21,53,21),6,6,Path.Direction.CW);
        solid(0xff060608);
        p.setShadowLayer(4,1,3,0x90000000);
        c.drawPath(cross,p);
        p.clearShadowLayer();
        c.scale(.92f,.92f);
        grad(-53,106,gray ? 0xff89858b:0xff47474e,gray ? 0xff535159:0xff242428,0xff17171b);
        c.drawPath(cross,p);
        for(int i=0;i<4;i++) {
            solid(0x60000000);
            c.drawLine(0,0,21,21,p);
            solid(0x40ffffff);
            c.drawLine(0,1,20,21,p);
            c.rotate(90);
        }
        c.restore();
    }

    private void screen(Bitmap image,int x,int y,int width,int height) {
        solid(Color.BLACK);
        c.drawRect(x,y,x+width,y+height,p);
        if (image==null) {
            ScreenProfile profile=previewProfile;
            int w=y<500 ? 1920 : profile.width;
            int h=y<500 ? 1080 : profile.height;
            float fit=Math.min((float)width/w,(float)height/h);
            float left=x+(width-w*fit)/2,top=y+(height-h*fit)/2;
            solid(y<500 ? 0xff26577c : 0xff287365);
            c.drawRect(left,top,left+w*fit,top+h*fit,p);
            solid(Color.WHITE);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(Math.min(width/8f,height/5f));
            c.drawText(w+" × "+h,x+width/2f,y+height/2f+p.getTextSize()/3,p);
            return;
        }
        float scale=Math.min((float)width/image.getWidth(),(float)height/image.getHeight());
        float dx=(width-image.getWidth()*scale)/2,dy=(height-image.getHeight()*scale)/2;
        c.drawBitmap(image,null,new RectF(x+dx,y+dy,x+width-dx,y+height-dy),p);
    }
}
