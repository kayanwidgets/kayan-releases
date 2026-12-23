package shot;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Does the shipped city dataset load, and does Arabic search find what he types. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class CitiesDiag {

    private static String norm(String s) {
        String t = s == null ? "" : s.trim().toLowerCase();
        t = t.replaceAll("[\\u064B-\\u065F\\u0670\\u0640]", "");
        return t.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ى', 'ي').replace('ة', 'ه');
    }

    @Test
    public void dataset() throws Exception {
        android.content.Context app = org.robolectric.RuntimeEnvironment.getApplication();
        InputStream in = app.getAssets().open("cities.json");
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) buf.write(b, 0, n);
        JSONObject root = new JSONObject(new String(buf.toByteArray(), "UTF-8"));
        JSONArray arr = root.getJSONArray("places");
        System.out.println("DIAG places=" + arr.length() + " source=" + root.optString("url"));
        for (String q : new String[]{"دمياط", "كفر سعد", "العباسية", "راس البر", "القاهره", "اسوان", "سهل حشيش", "سانت كاترين"}) {
            List<String> hits = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                if (norm(o.getString("n")).contains(norm(q))) {
                    hits.add(o.getString("n") + " (" + o.getString("g") + ") " + o.optDouble("a") + "," + o.optDouble("b"));
                }
            }
            System.out.println("DIAG q=" + q + " hits=" + hits.size()
                    + (hits.isEmpty() ? "" : " first=" + hits.get(0) + " | " + (hits.size() > 1 ? hits.get(1) : "")));
        }
    }
}
