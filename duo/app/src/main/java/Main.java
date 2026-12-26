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
    private final String[] modes = {"上屏", "双屏拼接", "下屏"};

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
        panel.addView(label(DisplayUtil.profile(this)==com.screencap.assistant.ScreenProfile.THOR ? "AYN  /  THOR" : "RETROID  /  POCKET DUO",14,0xff6ce3be));
        panel.addView(label("DualCap Duo",32,0xffffffff));
        panel.addView(status = label("",16,0xff6ce3be));
        panel.addView(label("从下屏底边上滑，分区顺序与下方按钮一致。出现图标后松手，滑回底边取消。",17,0xffdde6ee));
        panel.addView(label("点下方按钮后，应用会退到后台，约 1 秒后截图。",15,0xffb6c4d2));
        LinearLayout row = new LinearLayout(this);
        for (int i=0; i<3; i++) {
            final int zone = i;
            Button button = new Button(this);

            button.setOnClickListener(v -> {
                Capture service = Capture.active;
                if (service == null) { permission.performClick(); return; }
                if (service.start(GestureOrder.mode(this,zone),1000)) moveTaskToBack(true);
            });
            row.addView(button,new LinearLayout.LayoutParams(0,-2,1));
        }
        panel.addView(row);
        Button order=new Button(this);
        order.setText("调整上滑顺序（左 → 中 → 右）");
        panel.addView(order);
        Runnable refreshOrder=()->{
            modes[1]=DuoFrame.enabled(this) ? "双屏套壳" : "双屏拼接";
            for (int zone=0;zone<3;zone++)
                ((Button)row.getChildAt(zone)).setText(modes[GestureOrder.mode(this,zone)]);
        };
        order.setOnClickListener(v->new android.app.AlertDialog.Builder(this)
            .setTitle("下屏上滑顺序（左 → 中 → 右）")
            .setSingleChoiceItems(GestureOrder.labels(),GestureOrder.selected(this),(dialog,id)->{
                GestureOrder.select(this,id);
                refreshOrder.run();
                dialog.dismiss();
            }).setNegativeButton("取消",null).show());
        Switch frame=new Switch(this);
        frame.setText("双屏截图套壳");
        frame.setTextSize(16);
        frame.setTextColor(0xffdde6ee);
        frame.setMinimumHeight((int)(48*getResources().getDisplayMetrics().density));
        frame.setChecked(DuoFrame.enabled(this));
        LinearLayout maskPicker=new LinearLayout(this);
        maskPicker.setOrientation(LinearLayout.VERTICAL);
        TextView maskLabel=label("遮罩选择与预览",16,0xffb6c4d2);
        Spinner masks=new Spinner(this);
        masks.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,DuoFrame.MASK_NAMES));
        masks.setSelection(DuoFrame.choice(this));
        ImageView maskPreview=new ImageView(this);
        maskPreview.setAdjustViewBounds(true);
        maskPreview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        maskPreview.setMaxHeight((int)(300*getResources().getDisplayMetrics().density));
        maskPreview.setBackgroundColor(0xff202833);
        maskPreview.setPadding(8,8,8,8);
        Runnable updateMaskPreview=()->{
            maskLabel.setText("遮罩预览  ·  "+DuoFrame.MASK_NAMES[DuoFrame.resolvedChoice(this)]);
            maskPreview.setImageBitmap(DuoFrame.render(this,null,null));
        };
        masks.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent,android.view.View view,int position,long id) {
                DuoFrame.setChoice(Main.this,position);
                updateMaskPreview.run();
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
        maskPicker.addView(maskLabel);
        maskPicker.addView(masks);
        maskPicker.addView(maskPreview,new LinearLayout.LayoutParams(-1,(int)(300*getResources().getDisplayMetrics().density)));
        maskPicker.setVisibility(frame.isChecked()?android.view.View.VISIBLE:android.view.View.GONE);
        frame.setOnCheckedChangeListener((button,checked) -> {
            maskPicker.setVisibility(checked?android.view.View.VISIBLE:android.view.View.GONE);
            DuoFrame.enable(this,checked);
            refreshOrder.run();
        });
        refreshOrder.run();
        folder=label(ShotFolder.label(this),16,0xffdde6ee);
        panel.addView(folder);
        LinearLayout storage=new LinearLayout(this);
        Button choose=new Button(this);
        choose.setText("选择截图文件夹");
        choose.setOnClickListener(v->{
            try { startActivityForResult(ShotFolder.picker(this),PICK_FOLDER); }
            catch (android.content.ActivityNotFoundException e) {
                Toast.makeText(this,"系统文件选择器不可用",Toast.LENGTH_SHORT).show();
            }
        });
        storage.addView(choose,new LinearLayout.LayoutParams(0,-2,1));
        Button reset=new Button(this);
        reset.setText("恢复系统截图目录");
        reset.setOnClickListener(v->{
            ShotFolder.select(this,null);
            folder.setText(ShotFolder.label(this));
        });
        storage.addView(reset,new LinearLayout.LayoutParams(0,-2,1));
        panel.addView(storage);
        panel.addView(frame);
        panel.addView(maskPicker);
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
        panel.addView(label("截图服务只响应手动操作。更改目录只影响新截图。",14,0xffb6c4d2));
        setContentView(scroll);
    }

    private static final int PICK_FOLDER=41;
    private TextView folder;

    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if (request!=PICK_FOLDER || result!=RESULT_OK || data==null || data.getData()==null) return;
        try {
            ShotFolder.select(this,data.getData());
            folder.setText(ShotFolder.label(this));
        } catch (SecurityException | IllegalArgumentException e) {
            Toast.makeText(this,"无法获得文件夹写入权限，请重新选择",Toast.LENGTH_SHORT).show();
        }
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

}
