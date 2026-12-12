package uz.tarix.app;

import android.content.Context;
import android.content.res.AssetManager;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import uz.tarix.core.Content;
import uz.tarix.core.Json;

/** assets/content dan kontentni bir marta yuklaydi. */
final class Repo {
    private static Content cached;

    private Repo() {
    }

    static synchronized Content get(Context ctx) {
        if (cached == null) cached = load(ctx.getApplicationContext());
        return cached;
    }

    private static Content load(Context ctx) {
        Content out = new Content();
        AssetManager am = ctx.getAssets();
        try {
            String idx = read(am.open("content/index.json"));
            for (Object o : Json.arr(Json.obj(Json.parse(idx)).get("topics"))) {
                String id = Json.str(o, "");
                try {
                    out.add(Content.parseTopic(read(am.open("content/topics/" + id + ".json"))));
                } catch (Exception e) {
                    // buzuq mavzu o'tkazib yuboriladi
                }
            }
        } catch (Exception e) {
            // kontent topilmadi: bo'sh holat
        }
        out.sort();
        return out;
    }

    private static String read(InputStream in) throws IOException {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream(32 * 1024);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return new String(out.toByteArray(), "UTF-8");
        } finally {
            in.close();
        }
    }
}
