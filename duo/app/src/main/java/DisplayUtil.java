package com.screencap.assistant;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.view.Display;

public class DisplayUtil {
    public static Display getSecondaryDisplay(Context context) {
        DisplayManager displayManager = (DisplayManager) context.getSystemService(Context.DISPLAY_SERVICE);
        Display[] displays = displayManager.getDisplays();

        if (displays == null || displays.length <= 1) {
            return null;
        }

        Display candidate=null;
        ScreenProfile preferred=ScreenProfile.resolve(android.os.Build.MODEL,0,0);
        for (Display display : displays) {
            if (!usable(display)) continue;
            Display.Mode mode=display.getMode();
            ScreenProfile panel=ScreenProfile.nativePanel(mode.getPhysicalWidth(),mode.getPhysicalHeight());
            if (panel==preferred) return display;
            if (panel!=null) candidate=display;
        }
        return candidate;
    }

    public static ScreenProfile profile(Context context) {
        Display display=getSecondaryDisplay(context);
        Display.Mode mode=display==null ? null : display.getMode();
        return ScreenProfile.resolve(android.os.Build.MODEL,mode==null ? 0 : mode.getPhysicalWidth(),
                mode==null ? 0 : mode.getPhysicalHeight());
    }
    private static boolean usable(Display display) {
        return display.isValid() && display.getDisplayId() != Display.DEFAULT_DISPLAY
                && display.getState() == Display.STATE_ON
                && (display.getFlags() & Display.FLAG_PRIVATE) == 0;
    }

    public static int getSecondaryDisplayId(Context context) {
        Display d = getSecondaryDisplay(context);
        return d == null ? -1 : d.getDisplayId();
    }
}