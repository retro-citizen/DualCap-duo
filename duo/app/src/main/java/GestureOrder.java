package dev.retrocitizen.duo;

import android.content.Context;

final class GestureOrder {
    // Capture modes: 0 upper, 1 combined, 2 lower. Each row maps left to right.
    private static final int[][] ORDERS={
        {0,2,1},{0,1,2},{2,0,1},{2,1,0},{1,0,2},{1,2,0}
    };
    private static final String KEY="swipe_order";
    private static final String[] NAMES={"上屏","双屏","下屏"};

    static int selected(Context ctx) {
        int id=ctx.getSharedPreferences("capture",0).getInt(KEY,0);
        return id>=0 && id<ORDERS.length ? id : 0;
    }

    static void select(Context ctx,int id) {
        ctx.getSharedPreferences("capture",0).edit().putInt(KEY,id).apply();
    }

    static int mode(Context ctx,int zone) {
        return ORDERS[selected(ctx)][zone];
    }

    static String[] labels() {
        String[] items=new String[ORDERS.length];
        for (int i=0;i<items.length;i++) {
            int[] order=ORDERS[i];
            items[i]=NAMES[order[0]]+"   →   "+NAMES[order[1]]+"   →   "+NAMES[order[2]]
                +(i==0 ? "  (默认)" : "");
        }
        return items;
    }
}