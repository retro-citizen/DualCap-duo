package dev.retrocitizen.duo;

import android.content.*;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import java.io.*;

final class ShotFolder {
    static final String DEFAULT=Environment.DIRECTORY_PICTURES+"/"+Environment.DIRECTORY_SCREENSHOTS;
    private static final String KEY="shot_tree";
    private static final int ACCESS=Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences("capture",Context.MODE_PRIVATE);
    }

    static Uri current(Context ctx) {
        String value=prefs(ctx).getString(KEY,null);
        return value==null ? null : Uri.parse(value);
    }

    static String label(Context ctx) {
        Uri tree=current(ctx);
        if (tree==null) return "系统截图目录  ·  "+DEFAULT;
        String id=DocumentsContract.getTreeDocumentId(tree);
        return "自定义目录  ·  "+(id.startsWith("primary:") ? id.substring(8) : id);
    }

    static Intent picker(Context ctx) {
        Uri initial=current(ctx);
        if (initial==null) initial=DocumentsContract.buildDocumentUri(
            "com.android.externalstorage.documents","primary:Pictures");
        return new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
            .putExtra(DocumentsContract.EXTRA_INITIAL_URI,initial)
            .addFlags(ACCESS | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION |
                      Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
    }

    static synchronized void select(Context ctx,Uri next) {
        ContentResolver resolver=ctx.getContentResolver();
        Uri old=current(ctx);
        if (next!=null) resolver.takePersistableUriPermission(next,ACCESS);
        prefs(ctx).edit().putString(KEY,next==null ? null : next.toString()).apply();
        if (old!=null && !old.equals(next)) {
            try { resolver.releasePersistableUriPermission(old,ACCESS); }
            catch (SecurityException ignored) { /* User already revoked access. */ }
        }
    }

    static synchronized void save(Context ctx,Bitmap image) throws IOException {
        ContentResolver resolver=ctx.getContentResolver();
        Uri tree=current(ctx);
        String name="ScreenShot_"+System.currentTimeMillis()+".png";
        Uri file;
        if (tree==null) {
            ContentValues values=new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME,name);
            values.put(MediaStore.Images.Media.MIME_TYPE,"image/png");
            values.put(MediaStore.Images.Media.RELATIVE_PATH,DEFAULT);
            values.put(MediaStore.Images.Media.IS_PENDING,1);
            file=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
        } else {
            Uri parent=DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));
            file=DocumentsContract.createDocument(resolver,parent,"image/png",name);
        }
        if (file==null) throw new IOException();
        boolean saved=false;
        try {
            try (OutputStream stream=resolver.openOutputStream(file)) {
                if (stream==null || !image.compress(Bitmap.CompressFormat.PNG,100,stream)) throw new IOException();
            }
            if (tree==null) {
                ContentValues values=new ContentValues();
                values.put(MediaStore.Images.Media.IS_PENDING,0);
                if (resolver.update(file,values,null,null)!=1) throw new IOException();
            }
            saved=true;
        } finally {
            if (!saved) {
                try {
                    if (tree==null) resolver.delete(file,null,null);
                    else DocumentsContract.deleteDocument(resolver,file);
                } catch (IOException | RuntimeException ignored) { /* Preserve original error. */ }
            }
        }
    }
}