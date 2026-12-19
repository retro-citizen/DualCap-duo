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
    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager windows;
    private View handle;
    private boolean busy;
    private long flashUntil;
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
        handler.removeCallbacksAndMessages(null);
        getSystemService(DisplayManager.class).unregisterDisplayListener(this);
        detach();
        super.onDestroy();
    }
    private void detach() {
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
            (int)(108*density),(int)(22*density),type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        params.y = (int)(6*density);
        View strip = new View(ctx) {
            float x,y;
            final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c) {
                paint.setColor(SystemClock.uptimeMillis() < flashUntil ? 0xffffffff : 0xbb65eac4);
                float mid = getHeight()/2f;
                c.drawRoundRect(0,mid-2*density,getWidth(),mid+2*density,8,8,paint);
            }
            @Override public boolean onTouchEvent(MotionEvent e) {
                if (e.getAction()==MotionEvent.ACTION_DOWN) { x=e.getRawX(); y=e.getRawY(); }
                if (e.getAction()==MotionEvent.ACTION_UP) {
                    float dx=e.getRawX()-x, dy=y-e.getRawY();
                    if (Math.abs(dx)>Math.abs(dy) && Math.abs(dx)>32*density)
                        start(dx<0 ? 0 : 2,120);
                    else if (dy>32*density) start(1,120);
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

    boolean gesturesReady() { return handle != null; }

    boolean start(int mode,int delay) {
        if (busy) {
            if (handle!=null) handle.performHapticFeedback(HapticFeedbackConstants.REJECT);
            return false;
        }
        busy=true;
        if (handle!=null) handle.setVisibility(View.INVISIBLE);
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
        if (handle!=null) {
            handle.setAlpha(0.45f);
            handle.setVisibility(View.VISIBLE);
        }
        new Thread(() -> {
            ContentResolver resolver=getContentResolver();
            Uri uri=null;
            try {
                Bitmap out=top!=null ? top : bottom;
                if (top!=null && bottom!=null) {
                    int w=Math.max(top.getWidth(),bottom.getWidth());
                    out=Bitmap.createBitmap(w,top.getHeight()+bottom.getHeight(),Bitmap.Config.ARGB_8888);
                    Canvas c=new Canvas(out);
                    c.drawColor(Color.BLACK);
                    c.drawBitmap(top,(w-top.getWidth())/2,0,null);
                    c.drawBitmap(bottom,(w-bottom.getWidth())/2,top.getHeight(),null);
                }
                ContentValues values=new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME,"Duo_"+System.currentTimeMillis()+".png");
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
        if (handle!=null) {
            handle.setAlpha(1f);
            handle.setVisibility(View.VISIBLE);
        }
        Log.i("Duo",message);
        if (saved && handle!=null) {
            flashUntil=SystemClock.uptimeMillis()+450;
            handle.invalidate();
            handle.postInvalidateDelayed(460);
        } else {
            Toast.makeText(this,message,Toast.LENGTH_SHORT).show();
        }
    }
}
