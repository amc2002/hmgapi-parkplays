package dev.amc2002.plexprobe.play;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import dev.amc2002.plexprobe.ProbeState;
import dev.amc2002.plexprobe.net.Http;
import dev.amc2002.plexprobe.steps.SignInSteps;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** Spec test 4 setup: pick one title (a 4K one if the library has any). */
public class TitlePickActivity extends Activity {
    private final List<String> keys = new ArrayList<>();
    private final List<String> labels = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ListView list = new ListView(this);
        list.setBackgroundColor(Color.rgb(16, 16, 16));
        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, labels);
        list.setAdapter(adapter);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> parent, View v, int pos, long id) {
                if (keys.get(pos).isEmpty()) return; // "Loading..." or an error row: never store an empty title
                ProbeState.prefs(TitlePickActivity.this).edit()
                    .putString("ratingKey", keys.get(pos)).putString("title", labels.get(pos)).apply();
                if (ProbeState.log != null) ProbeState.log.line("4a-pick", labels.get(pos));
                finish();
            }
        });
        setContentView(list);
        labels.add("Loading...");
        keys.add("");
        new Thread(this::load).start();
    }

    @Override protected void onPause() { super.onPause(); ProbeState.lifecycle("TitlePickActivity", "pause"); }
    @Override protected void onDestroy() { ProbeState.lifecycle("TitlePickActivity", "destroy"); super.onDestroy(); }

    private void load() {
        final List<String> k = new ArrayList<>();
        final List<String> l = new ArrayList<>();
        try {
            Http.Mode m = SignInSteps.useTls(this);
            String base = PlaySteps.base(this);
            addItems(get(base + "/library/onDeck", m), "On Deck: ", k, l);
            JSONArray dirs = get(base + "/library/sections", m).optJSONArray("Directory");
            for (int i = 0; dirs != null && i < dirs.length(); i++) {
                JSONObject d = dirs.getJSONObject(i);
                if (!"movie".equals(d.optString("type"))) continue;
                addItems(get(base + "/library/sections/" + d.getString("key")
                    + "/all?X-Plex-Container-Start=0&X-Plex-Container-Size=50", m), d.optString("title") + ": ", k, l);
            }
        } catch (Exception e) {
            if (ProbeState.log != null) ProbeState.log.line("4a-pick", "FAIL " + e.getClass().getSimpleName() + ": " + e.getMessage());
            l.add("Could not load titles: " + e.getClass().getSimpleName() + " (see report)");
            k.add("");
        }
        runOnUiThread(() -> {
            labels.clear();
            keys.clear();
            labels.addAll(l);
            keys.addAll(k);
            adapter.notifyDataSetChanged();
        });
    }

    private JSONObject get(String url, Http.Mode m) throws Exception {
        Http.Response r = Http.request("GET", url, PlaySteps.serverHeaders(this), m);
        if (r.code / 100 != 2) throw new IllegalStateException("HTTP " + r.code);
        return new JSONObject(r.body).getJSONObject("MediaContainer");
    }

    private static void addItems(JSONObject mc, String prefix, List<String> k, List<String> l) throws Exception {
        JSONArray md = mc.optJSONArray("Metadata");
        for (int i = 0; md != null && i < md.length(); i++) {
            JSONObject it = md.getJSONObject(i);
            String title = it.has("grandparentTitle") ? it.optString("grandparentTitle") + " - " + it.optString("title") : it.optString("title");
            JSONArray media = it.optJSONArray("Media");
            JSONObject m0 = media != null && media.length() > 0 ? media.getJSONObject(0) : new JSONObject();
            k.add(it.getString("ratingKey"));
            l.add(prefix + title + "   (" + m0.optString("videoResolution", "?") + ", " + m0.optString("videoCodec", "?") + ")");
        }
    }
}
