package org.ppsspp.ppsspp;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.content.UriPermission;

public class HubActivity extends Activity {
    private static final int REQ_PICK = 1001;
    private static final String PREFS = "t6hub";
    private static final String KEY_URI = "game_uri";
    private static final String KEY_AUTO = "auto_boot";
    private static final int CRIMSON = 0xFFC8102E;

    private SharedPreferences prefs;
    private LinearLayout root;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF0A0A0A);
        scroll.setFillViewport(true);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        int pad = dp(28);
        root.setPadding(pad, dp(48), pad, dp(48));
        scroll.addView(root);
        setContentView(scroll);

        render();

        Uri uri = getSavedUri();
        if (savedInstanceState == null && uri != null && prefs.getBoolean(KEY_AUTO, true)) {
            launchGame(uri);
        }
    }

    private void render() {
        root.removeAllViews();
        final Uri uri = getSavedUri();
        addText("TEKKEN 6", 44, CRIMSON, true);
        addText("ULTIMATE", 16, 0xFFC0C0C0, true);
        addSpace(32);
        if (uri == null) {
            addText("Select your own Tekken 6 game file (ISO, CSO or CHD) to get started.", 15, 0xFFFFFFFF, false);
            addSpace(24);
            addButton("SELECT GAME FILE", CRIMSON, new View.OnClickListener() {
                @Override public void onClick(View v) { pickFile(); }
            });
        } else {
            addText(displayName(uri), 15, 0xFFFFFFFF, false);
            addSpace(24);
            addButton("PLAY", CRIMSON, new View.OnClickListener() {
                @Override public void onClick(View v) { launchGame(uri); }
            });
            addSpace(12);
            addButton("Change game file", 0xFF2A2A2A, new View.OnClickListener() {
                @Override public void onClick(View v) { pickFile(); }
            });
            addSpace(20);
            CheckBox auto = new CheckBox(this);
            auto.setText("Boot automatically on launch");
            auto.setTextColor(0xFFC0C0C0);
            auto.setChecked(prefs.getBoolean(KEY_AUTO, true));
            auto.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
                @Override public void onCheckedChanged(android.widget.CompoundButton b, boolean checked) {
                    prefs.edit().putBoolean(KEY_AUTO, checked).apply();
                }
            });
            root.addView(auto);
        }
    }

    private void pickFile() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i, REQ_PICK);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception e) {
                // Keep going: some providers don't allow persisting.
            }
            prefs.edit().putString(KEY_URI, uri.toString()).apply();
            render();
        }
    }

    private void launchGame(Uri uri) {
        Intent i = new Intent(this, PpssppActivity.class);
        i.setData(uri);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
    }

    private Uri getSavedUri() {
        String s = prefs.getString(KEY_URI, null);
        if (s == null) return null;
        Uri uri = Uri.parse(s);
        for (UriPermission p : getContentResolver().getPersistedUriPermissions()) {
            if (p.getUri().equals(uri) && p.isReadPermission()) return uri;
        }
        return null;
    }

    private String displayName(Uri uri) {
        Cursor c = null;
        try {
            c = getContentResolver().query(uri, null, null, null, null);
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) return c.getString(idx);
            }
        } catch (Exception e) {
            // fall through
        } finally {
            if (c != null) c.close();
        }
        return "Tekken 6";
    }

    private void addText(String text, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(t);
    }

    private void addButton(String text, int color, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(0xFFFFFFFF);
        b.setBackgroundColor(color);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
        root.addView(b, lp);
    }

    private void addSpace(int dp) {
        View v = new View(this);
        root.addView(v, new LinearLayout.LayoutParams(1, dp(dp)));
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
