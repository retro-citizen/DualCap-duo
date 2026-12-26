package dev.retrocitizen.duo;

import android.accessibilityservice.AccessibilityService;
import android.content.*;
import android.graphics.*;
import android.hardware.HardwareBuffer;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.util.Log;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;
import com.screencap.assistant.DisplayUtil;
import java.io.*;
import java.util.function.Consumer;

public class Capture extends AccessibilityService implements DisplayManager.DisplayListener {
    static Capture active;
    private final ShotSound sound=new ShotSound();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager windows;
    private View handle;
    private boolean busy;
    private android.widget.ImageView icon;
    private int preview = -1;
    private long nextShot;
    private int screen = -1;

    @Override protected void onServiceConnected() {
        active = this;
        getSystemService(DisplayManager.class).registerDisplayListener(this,handler);
        refresh();
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}
    @Override public void onDisplayChanged(int id) { refresh(); }
    @Override public void onDisplayAdded(int id) { refresh(); }
    @Override public void onDisplayRemoved(int id) { refresh(); }
    @Override public void onDestroy() {
        active = null;
        sound.release();
        handler.removeCallbacksAndMessages(null);
        getSystemService(DisplayManager.class).unregisterDisplayListener(this);
        detach();
        super.onDestroy();
    }
    private void detach() {
        clearIcon();
        if (handle != null) windows.removeViewImmediate(handle);
        handle = null;
        screen = -1;
    }
    private void refresh() {
        Display d = DisplayUtil.getSecondaryDisplay(this);
        if (d == null) { detach(); return; }
        if (d.getDisplayId()==screen) return;
        detach();
        int type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY;
        Context ctx = createDisplayContext(d).createWindowContext(type,null);
        windows = ctx.getSystemService(WindowManager.class);
        float density = ctx.getResources().getDisplayMetrics().density;
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,Math.round(24*density),type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.BOTTOM;
        params.setFitInsetsTypes(0);
        View strip = new View(ctx) {
            float x,y;
            boolean tracking, vertical, armed;
            int zone;
            @Override public boolean onTouchEvent(MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        if (busy) return false;
                        clearIcon();
                        x=e.getRawX();
                        y=e.getRawY();
                        zone=Math.min(2,Math.max(0,(int)(3*e.getX()/getWidth())));
                        vertical=false;
                        armed=false;
                        tracking=true;
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                    case MotionEvent.ACTION_POINTER_DOWN:
                        tracking=false;
                        dismiss(false);
                        return true;
                }
                if (!tracking) return true;
                float dx=e.getRawX()-x, dy=y-e.getRawY();
                // Once an upward swipe is recognized, never reinterpret its release
                // as a horizontal shortcut. Returning to the edge only cancels it.
                if (dy>=40*density) {
                    vertical=true;
                    armed=true;
                } else if (dy<=24*density) {
                    armed=false;
                }
                int mode=-1;
                if (vertical) {
                    if (armed) mode=zone;
                } else if (Math.abs(dx)>=32*density && Math.abs(dy)<16*density) {
                    mode=dx<0 ? 0 : 2;
                }
                if (mode!=preview) {
                    if (mode<0) dismiss(false);
                    else showIcon(mode);
                }
                if (e.getActionMasked()==MotionEvent.ACTION_UP) {
                    tracking=false;
                    if (mode>=0) {
                        dismiss(true);
                        start(mode,360);
                    }
                }
                return true;
            }
        };
        try {
            windows.addView(strip,params);
            handle=strip;
            screen=d.getDisplayId();
            Log.i("Duo","Gesture display "+screen);
        } catch (RuntimeException e) { Log.e("Duo","Overlay unavailable",e); }
    }

    private void clearIcon() {
        preview=-1;
        if (icon==null) return;
        icon.animate().cancel();
        windows.removeViewImmediate(icon);
        icon=null;
    }

    private void showIcon(int mode) {
        clearIcon();
        Context ctx=handle.getContext();
        float dp=ctx.getResources().getDisplayMetrics().density;
        int size=Math.round(80*dp);
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(size,size,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        p.setFitInsetsTypes(0);
        p.x=(mode-1)*handle.getWidth()/3;
        p.y=Math.round(4*dp);
        android.widget.ImageView view=new android.widget.ImageView(ctx);
        int pad=Math.round(16*dp);
        view.setPadding(pad,pad,pad,pad);
        view.setImageResource(mode==0 ? R.drawable.ic_feature_main :
            mode==1 ? R.drawable.ic_feature_both : R.drawable.ic_feature_sub);
        view.setAlpha(0f);
        view.setTranslationY(30*dp);
        try {
            windows.addView(view,p);
        } catch (RuntimeException e) {
            Log.w("Duo","Gesture preview unavailable",e);
            return;
        }
        icon=view;
        preview=mode;
        view.animate().alpha(1).translationY(0).setDuration(250).start();
    }

    private void dismiss(boolean commit) {
        preview=-1;
        android.widget.ImageView view=icon;
        if (view==null) return;
        view.animate().cancel();
        Runnable remove=() -> { if (icon==view) clearIcon(); };
        if (!commit) {
            view.animate().alpha(0).translationY(30*view.getResources().getDisplayMetrics().density)
                .setDuration(200).withEndAction(remove).start();
            return;
        }
        view.animate().alpha(1).translationY(0).scaleX(1.2f).scaleY(1.2f)
            .setDuration(100).withEndAction(() -> {
                if (icon==view) view.animate().alpha(0).scaleX(1).scaleY(1)
                    .setDuration(200).withEndAction(remove).start();
            }).start();
    }

    boolean gesturesReady() { return handle != null; }

    boolean start(int mode,int delay) {
        if (busy) {
            if (handle!=null) handle.performHapticFeedback(HapticFeedbackConstants.REJECT);
            return false;
        }
        busy=true;
        // Remove the preview before capture even with slow system animations.
        handler.postDelayed(this::clearIcon,Math.max(0,delay-60));
        handler.postDelayed(() -> {
            int second = DisplayUtil.getSecondaryDisplayId(this);
            if (mode!=0 && second<0) { finish("请先打开副屏"); return; }
            if (mode==2) shot(second,b -> save(null,b));
            else shot(Display.DEFAULT_DISPLAY,top -> {
                if (mode==0) save(top,null);
                else shot(second,b -> save(top,b));
            });
        },delay);
        return true;
    }

    private void shot(int id,Consumer<Bitmap> success) {
        if (active!=this) return;
        long now = SystemClock.uptimeMillis();
        if (now < nextShot) {
            handler.postAtTime(() -> shot(id,success),nextShot);
            return;
        }
        // Android limits successive requests across both displays.
        nextShot = now + 360;
        try {
            takeScreenshot(id,getMainExecutor(),new TakeScreenshotCallback() {
                @Override public void onSuccess(ScreenshotResult result) {
                    try (HardwareBuffer buffer=result.getHardwareBuffer()) {
                        if (active!=Capture.this) return;
                        Bitmap raw=Bitmap.wrapHardwareBuffer(buffer,result.getColorSpace());
                        if (raw==null) throw new IllegalStateException();
                        Bitmap copy=raw.copy(Bitmap.Config.ARGB_8888,false);
                        raw.recycle();
                        success.accept(copy);
                    } catch (RuntimeException e) { finish("无法读取屏幕图像"); }
                }
                @Override public void onFailure(int code) { finish("屏幕 "+id+" 截图失败，错误码 "+code); }
            });
        } catch (RuntimeException e) { finish("请检查截图服务权限"); }
    }

    private void save(Bitmap top,Bitmap bottom) {
        new Thread(() -> {
            ContentResolver resolver=getContentResolver();
            Uri uri=null;
            try {
                Bitmap out=top!=null ? top : bottom;
                if (top!=null && bottom!=null && DuoFrame.enabled(this)) {
                    out=DuoFrame.render(this,top,bottom);
                } else if (top!=null && bottom!=null) {
                    int w=Math.max(top.getWidth(),bottom.getWidth());
                    out=Bitmap.createBitmap(w,top.getHeight()+bottom.getHeight(),Bitmap.Config.ARGB_8888);
                    Canvas c=new Canvas(out);
                    c.drawColor(Color.BLACK);
                    c.drawBitmap(top,(w-top.getWidth())/2,0,null);
                    c.drawBitmap(bottom,(w-bottom.getWidth())/2,top.getHeight(),null);
                }
                ContentValues values=new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME,"ScreenShot_"+System.currentTimeMillis()+".png");
                values.put(MediaStore.Images.Media.MIME_TYPE,"image/png");
                values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/DualCap");
                values.put(MediaStore.Images.Media.IS_PENDING,1);
                uri=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
                if (uri==null) throw new IOException();
                try (OutputStream stream=resolver.openOutputStream(uri)) {
                    if (!out.compress(Bitmap.CompressFormat.PNG,100,stream)) throw new IOException();
                }
                values.clear();
                values.put(MediaStore.Images.Media.IS_PENDING,0);
                if (resolver.update(uri,values,null,null)!=1) throw new IOException();
                String message="已保存 "+out.getWidth()+" × "+out.getHeight();
                handler.post(() -> finish(message,true));
            } catch (Exception e) {
                Log.e("Duo","Save failed",e);
                handler.post(() -> finish("图片保存失败"));
                if (uri!=null) {
                    try { resolver.delete(uri,null,null); }
                    catch (RuntimeException cleanup) { Log.w("Duo","Pending image cleanup failed",cleanup); }
                }
            }
        }).start();
    }
    private void finish(String message) { finish(message,false); }

    private void finish(String message,boolean saved) {
        busy=false;
        Log.i("Duo",message);
        if (saved && active==this) sound.play(this);
        if (!saved) Toast.makeText(this,message,Toast.LENGTH_SHORT).show();
    }
}
