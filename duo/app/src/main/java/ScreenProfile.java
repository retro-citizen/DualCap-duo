package com.screencap.assistant;

import java.util.Locale;

public enum ScreenProfile {
    THOR(1240,1080,4), DUO(1280,960,1);

    public final int width,height,defaultMask;

    ScreenProfile(int width,int height,int mask) {
        this.width=width;
        this.height=height;
        defaultMask=mask;
    }

    public static ScreenProfile nativePanel(int w,int h) {
        for (ScreenProfile profile:values()) {
            if (profile.width==Math.max(w,h) && profile.height==Math.min(w,h)) return profile;
        }
        return null;
    }

    public static ScreenProfile resolve(String model,int w,int h) {
        ScreenProfile physical=nativePanel(w,h);
        if (physical!=null) return physical;
        String name=model.toLowerCase(Locale.ROOT);
        if (name.contains("thor")) return THOR;
        if (name.contains("duo")) return DUO;
        // Scaled capture with no native display information available.
        if (w>0 && h>0) {
            double ratio=(double)Math.max(w,h)/Math.min(w,h);
            if (Math.abs(ratio-1240.0/1080)<0.02) return THOR;
        }
        return DUO;
    }
}