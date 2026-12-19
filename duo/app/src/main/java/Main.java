package dev.retrocitizen.duo;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;

import android.widget.*;
import com.screencap.assistant.DisplayUtil;

public class Main extends Activity {
    private TextView status;
    private Button permission;
    private final String[] modes = {"主屏", "双屏拼接", "副屏"};

    private TextView label(String text, int size, int color) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setPadding(0,12,0,12);
        return view;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xff101720);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        int pad = getResources().getDisplayMetrics().widthPixels / 12;
        panel.setPadding(pad,36,pad,36);
        scroll.addView(panel);
        panel.addView(label("RETROID  /  POCKET DUO",14,0xff6ce3be));
        panel.addView(label("DualCap Duo",32,0xffffffff));
        panel.addView(status = label("",16,0xff6ce3be));
        panel.addView(label("从副屏底边上滑，左区截主屏，中区截双屏，右区截副屏。出现图标后松手，滑回底边取消。",17,0xffdde6ee));
        panel.addView(label("点下方按钮后，应用会退到后台，约 1 秒后截图。",15,0xffb6c4d2));
        LinearLayout row = new LinearLayout(this);
        for (int i=0; i<3; i++) {
            final int mode = i;
            Button button = new Button(this);
            button.setText(modes[i]);
            button.setOnClickListener(v -> {
                Capture service = Capture.active;
                if (service == null) { permission.performClick(); return; }
                if (service.start(mode,1000)) moveTaskToBack(true);
            });
            row.addView(button,new LinearLayout.LayoutParams(0,-2,1));
        }
        panel.addView(row);
        Switch frame=new Switch(this);
        frame.setText("双屏截图套壳  ·  RP Duo 正面");
        frame.setTextSize(16);
        frame.setTextColor(0xffdde6ee);
        frame.setMinimumHeight((int)(48*getResources().getDisplayMetrics().density));
        frame.setChecked(DuoFrame.enabled(this));
        RadioGroup styles=choices("遮罩样式","RPDLShot","DualCap 自绘");
        int rpdlId=styles.getChildAt(1).getId();
        styles.check(DuoFrame.useRpdl(this) ? rpdlId : styles.getChildAt(2).getId());
        RadioGroup colors=choices("机身颜色","黑色","灰色");
        int grayId=colors.getChildAt(2).getId();
        colors.check(DuoFrame.gray(this) ? grayId : colors.getChildAt(1).getId());
        colors.setOnCheckedChangeListener((group,id)-> DuoFrame.setGray(this,id==grayId));
        Runnable refreshStyle=()->{
            styles.setVisibility(frame.isChecked() ? android.view.View.VISIBLE : android.view.View.GONE);
            colors.setVisibility(frame.isChecked() && styles.getCheckedRadioButtonId()!=rpdlId
                ? android.view.View.VISIBLE : android.view.View.GONE);
        };
        styles.setOnCheckedChangeListener((group,id)->{
            DuoFrame.setRpdl(this,id==rpdlId);
            refreshStyle.run();
        });
        refreshStyle.run();
        frame.setOnCheckedChangeListener((button,checked) -> {
            refreshStyle.run();
            DuoFrame.enable(this,checked);
            ((Button)row.getChildAt(1)).setText(checked ? "双屏套壳" : "双屏拼接");
        });
        ((Button)row.getChildAt(1)).setText(frame.isChecked() ? "双屏套壳" : "双屏拼接");
        panel.addView(frame);
        panel.addView(styles);
        panel.addView(colors);
        android.content.SharedPreferences prefs=getSharedPreferences("capture",MODE_PRIVATE);
        Switch sound=new Switch(this);
        sound.setText("截图成功提示音");
        sound.setTextSize(16);
        sound.setTextColor(0xffdde6ee);
        sound.setMinimumHeight((int)(48*getResources().getDisplayMetrics().density));
        sound.setChecked(prefs.getBoolean(ShotSound.ENABLED,true));
        panel.addView(sound);
        LinearLayout volume=new LinearLayout(this);
        volume.setGravity(android.view.Gravity.CENTER_VERTICAL);
        TextView level=label("",16,0xffdde6ee);
        level.setMinEms(7);
        volume.addView(level);
        SeekBar bar=new SeekBar(this);
        bar.setMax(100);
        bar.setContentDescription("截图提示音音量");
        bar.setProgress(prefs.getInt(ShotSound.VOLUME,50));
        level.setText("音量  "+bar.getProgress()+"%");
        bar.setEnabled(sound.isChecked());
        volume.addView(bar,new LinearLayout.LayoutParams(0,-2,1));
        panel.addView(volume);
        sound.setOnCheckedChangeListener((button,on)->{
            prefs.edit().putBoolean(ShotSound.ENABLED,on).apply();
            bar.setEnabled(on);
        });
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seek,int value,boolean user) {
                level.setText("音量  "+value+"%");
                if (user) prefs.edit().putInt(ShotSound.VOLUME,value).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar seek) {}
            @Override public void onStopTrackingTouch(SeekBar seek) {}
        });
        permission = new Button(this);
        permission.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        panel.addView(permission);
        panel.addView(label("截图服务只响应手动操作。PNG 保存在 Pictures/DualCap。",14,0xffb6c4d2));
        setContentView(scroll);
    }

    @Override protected void onResume() {
        super.onResume();
        status.post(updateStatus);
    }

    @Override protected void onPause() {
        status.removeCallbacks(updateStatus);
        super.onPause();
    }

    private final Runnable updateStatus = this::refreshStatus;
    private void refreshStatus() {
        boolean ready = Capture.active != null;
        boolean dual = DisplayUtil.getSecondaryDisplay(this)!=null;
        String details = !dual ? "未检测到副屏" : !ready ? "已连接双屏" :
            Capture.active.gesturesReady() ? "副屏手势已就绪" : "手势不可用，请用下方按钮";
        status.setText((ready ? "服务已开启" : "请开启无障碍服务") + "   ·   " + details);
        permission.setText(ready ? "管理无障碍服务" : "打开无障碍设置，选择 DualCap Duo");
        status.postDelayed(updateStatus,1500);
    }

    private RadioGroup choices(String title,String... names) {
        RadioGroup group=new RadioGroup(this);
        group.setOrientation(RadioGroup.HORIZONTAL);
        group.setGravity(android.view.Gravity.CENTER_VERTICAL);
        group.addView(label(title+"     ",16,0xffb6c4d2));
        for (String name:names) {
            RadioButton option=new RadioButton(this);
            option.setId(android.view.View.generateViewId());
            option.setText(name);
            option.setTextSize(16);
            option.setTextColor(0xffeeeeee);
            group.addView(option,new RadioGroup.LayoutParams(0,-2,1));
        }
        return group;
    }
}
