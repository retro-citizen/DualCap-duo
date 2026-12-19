package dev.retrocitizen.duo;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.util.Log;
import java.io.File;
import java.io.IOException;

final class ShotSound {
    static final String ENABLED="shot_sound";
    static final String VOLUME="shot_volume";
    private MediaPlayer current;

    void release() {
        MediaPlayer player=current;
        current=null;
        if (player!=null) player.release();
    }

    private String shutter(Context context) {
        android.content.res.Resources res=context.getResources();
        int id=res.getIdentifier("config_cameraShutterSound","string","android");
        if (id!=0) {
            String path=res.getString(id);
            if (new File(path).canRead()) return path;
        }
        for (String root:new String[]{"/product","/system","/system_ext","/vendor"}) {
            String path=root+"/media/audio/ui/camera_click.ogg";
            if (new File(path).canRead()) return path;
        }
        return "/system/media/audio/ui/camera_click.ogg";
    }

    void play(Context context) {
        SharedPreferences prefs=context.getSharedPreferences("capture",Context.MODE_PRIVATE);
        int percent=prefs.getInt(VOLUME,50);
        if (!prefs.getBoolean(ENABLED,true) || percent<=0) return;
        try {
            release();
            MediaPlayer player=new MediaPlayer();
            current=player;
            player.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            String path=shutter(context);
            player.setDataSource(path);
            player.setOnErrorListener((mp,what,extra)->{
                if (mp==current) release();
                Log.w("Duo","Shutter error "+what+"/"+extra);
                return true;
            });
            player.setOnCompletionListener(mp->{
                if (mp==current) {
                    Log.i("Duo","Shutter completed "+percent+"% "+path);
                    release();
                }
            });
            player.setOnPreparedListener(mp->{
                if (mp!=current) return;
                try {
                    float gain=percent/100f;
                    mp.setVolume(gain,gain);
                    mp.start();
                } catch (RuntimeException e) {
                    release();
                    Log.w("Duo","Could not start shutter",e);
                }
            });
            player.prepareAsync();
        } catch (IOException | RuntimeException e) {
            release();
            Log.w("Duo","Shutter unavailable",e);
        }
    }
}