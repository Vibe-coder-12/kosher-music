package org.koshermusic;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionCommand;
import androidx.media3.session.SessionToken;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The one screen: what is playing, the controls, and the list of stations.
 * Keys (keypad phones): up/down or 2/8 move, 1/3 previous/next group, OK or 5 plays,
 * 0 pause/play, 7 / 9 back / forward 30 s (streams that keep a window), # back to live,
 * 4 / 6 volume (or the phone's volume keys), Back leaves it playing.
 */
public class MusicActivity extends Activity {

    private static final int BG = Color.rgb(0x10, 0x16, 0x2B);
    private static final int CARD = Color.rgb(0x1D, 0x27, 0x47);
    private static final int ACCENT = Color.rgb(0xE8, 0xB9, 0x31);   // gold
    private static final int ON_ACCENT = Color.rgb(0x10, 0x16, 0x2B);
    private static final int TEXT = Color.WHITE;
    private static final int DIM = Color.rgb(0xA8, 0xB4, 0xC8);
    private static final int OFF = Color.rgb(0x55, 0x60, 0x7A);

    private MediaController controller;
    private ListenableFuture<MediaController> controllerFuture;

    private TextView nowName, nowGroup, nowState;
    private Button playPause, back30, fwd30, liveBtn;
    private LinearLayout seekRow;
    private SeekBar seek;
    private TextView seekFrom, seekTo;
    private boolean dragging;
    private ListView list;
    private final List<Object> rows = new ArrayList<>();   // String heading, or Station
    private final ListAdapter adapter = new ListAdapter();
    private AudioManager audio;
    private SharedPreferences prefs;
    private String errorText;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        prefs = getSharedPreferences("music", MODE_PRIVATE);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        int pad = dp(6);
        root.setPadding(pad, pad, pad, 0);

        // The player: what is playing, where you're up to, the buttons
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(round(CARD, dp(12)));
        card.setPadding(dp(12), dp(8), dp(12), dp(6));
        nowName = text(17, TEXT, true);
        nowName.setSingleLine(true);
        nowName.setEllipsize(TextUtils.TruncateAt.END);
        nowGroup = text(12, DIM, false);
        nowGroup.setSingleLine(true);
        nowGroup.setEllipsize(TextUtils.TruncateAt.END);
        nowState = text(12, ACCENT, false);
        nowState.setSingleLine(true);
        nowState.setEllipsize(TextUtils.TruncateAt.END);
        card.addView(nowName);
        card.addView(nowGroup);
        card.addView(nowState);

        seekRow = new LinearLayout(this);
        seekRow.setOrientation(LinearLayout.HORIZONTAL);
        seekRow.setGravity(Gravity.CENTER_VERTICAL);
        seekFrom = text(11, DIM, false);
        seekTo = text(11, DIM, false);
        seek = new SeekBar(this);
        seek.setPadding(dp(10), dp(2), dp(10), dp(2));
        seek.setKeyProgressIncrement(30_000);
        seek.setProgressTintList(ColorStateList.valueOf(ACCENT));
        seek.setThumbTintList(ColorStateList.valueOf(TEXT));
        seek.setProgressBackgroundTintList(ColorStateList.valueOf(OFF));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser) seekFrom.setText("-" + time(bar.getMax() - progress));
                if (fromUser && !dragging && controller != null) controller.seekTo(progress);   // keys
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
                dragging = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                dragging = false;
                if (controller != null) controller.seekTo(bar.getProgress());
            }
        });
        seekRow.addView(seekFrom, new LinearLayout.LayoutParams(-2, -2));
        seekRow.addView(seek, new LinearLayout.LayoutParams(0, dp(28), 1f));
        seekRow.addView(seekTo, new LinearLayout.LayoutParams(-2, -2));
        card.addView(seekRow, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        back30 = iconButton(R.drawable.ic_back, "30 s", v -> { if (controller != null) controller.seekBack(); });
        playPause = new Button(this);
        playPause.setOnClickListener(v -> togglePlay());
        playPause.setBackground(playBackground());
        playPause.setStateListAnimator(null);
        playPause.setPadding(0, 0, 0, 0);
        playPause.setMinWidth(0);
        playPause.setMinimumWidth(0);
        fwd30 = iconButton(R.drawable.ic_fwd, "30 s", v -> { if (controller != null) controller.seekForward(); });
        liveBtn = iconButton(R.drawable.ic_live, "Live", v -> command(MusicService.CMD_LIVE));
        controls.addView(back30, new LinearLayout.LayoutParams(0, dp(50), 1f));
        LinearLayout.LayoutParams big = new LinearLayout.LayoutParams(dp(54), dp(54));
        big.leftMargin = dp(4);
        big.rightMargin = dp(4);
        controls.addView(playPause, big);
        controls.addView(fwd30, new LinearLayout.LayoutParams(0, dp(50), 1f));
        controls.addView(liveBtn, new LinearLayout.LayoutParams(0, dp(50), 1f));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.topMargin = dp(2);
        card.addView(controls, clp);

        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
        cardLp.bottomMargin = dp(2);
        root.addView(card, cardLp);

        // The list
        list = new ListView(this);
        list.setDivider(new ColorDrawable(BG));
        list.setDividerHeight(dp(4));
        list.setSelector(new ColorDrawable(Color.TRANSPARENT));
        list.setItemsCanFocus(false);
        list.setAdapter(adapter);
        list.setOnItemClickListener((p, v, pos, id) -> choose(rows.get(pos)));
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(root);

        // On keypad phones the system navigation bar wastes space: the physical keys do the same thing
        if (getResources().getConfiguration().keyboard == Configuration.KEYBOARD_12KEY) {
            getWindow().getDecorView().setSystemUiVisibility(
                getWindow().getDecorView().getSystemUiVisibility()
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }

        String group = null;
        for (Stations.Station s : Stations.ALL) {
            if (!s.group.equals(group)) {
                group = s.group;
                rows.add(group);
            }
            rows.add(s);
        }
        adapter.notifyDataSetChanged();
        Stations.Station last = Stations.byId(prefs.getString("last", ""));
        list.setSelection(last != null ? rows.indexOf(last) : 1);
        list.requestFocus();
        refresh();

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        SessionToken token = new SessionToken(this, new ComponentName(this, MusicService.class));
        controllerFuture = new MediaController.Builder(this, token).buildAsync();
        controllerFuture.addListener(() -> {
            try {
                controller = controllerFuture.get();
            } catch (Exception e) {
                nowState.setText("The player could not start");
                return;
            }
            controller.addListener(new Player.Listener() {
                @Override
                public void onEvents(@NonNull Player player, @NonNull Player.Events events) {
                    if (controller != null && controller.isPlaying()) errorText = null;
                    refresh();
                }

                @Override
                public void onPlayerError(@NonNull PlaybackException error) {
                    errorText = "Can't reach it, trying again…";
                    refresh();
                }
            });
            refresh();
        }, MoreExecutors.directExecutor());
        handler.post(ticker);
    }

    @Override
    protected void onStop() {
        handler.removeCallbacks(ticker);
        if (controllerFuture != null) MediaController.releaseFuture(controllerFuture);
        controller = null;
        super.onStop();
    }

    /** Once a second: the time line. */
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            refresh();
            handler.postDelayed(this, 1000);
        }
    };

    private void choose(Object r) {
        if (r instanceof Stations.Station) {
            Stations.Station s = (Stations.Station) r;
            prefs.edit().putString("last", s.id).apply();
            play(s.id);
        }
    }

    private void play(String id) {
        errorText = null;
        if (controller == null) return;
        // Only the id matters: the player looks the address up in its own list
        controller.setMediaItem(new MediaItem.Builder().setMediaId(id).build());
        controller.prepare();
        controller.play();
        refresh();
    }

    private void togglePlay() {
        if (controller == null) return;
        if (controller.getMediaItemCount() > 0) {
            if (controller.getPlayWhenReady()) {
                controller.pause();
            } else {
                if (controller.getPlaybackState() == Player.STATE_IDLE) controller.prepare();
                controller.play();
            }
        } else {
            String last = prefs.getString("last", "");
            Object sel = list.getSelectedItem();
            if (Stations.byId(last) == null) {
                last = sel instanceof Stations.Station ? ((Stations.Station) sel).id : Stations.ALL.get(0).id;
            }
            play(last);
        }
        refresh();
    }

    private void command(String action) {
        if (controller == null) return;
        controller.sendCustomCommand(new SessionCommand(action, Bundle.EMPTY), Bundle.EMPTY);
    }

    private void volume(int dir) {
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                dir > 0 ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
    }

    private Stations.Station playing() {
        if (controller == null || controller.getMediaItemCount() == 0) return null;
        MediaItem it = controller.getCurrentMediaItem();
        return it == null ? null : Stations.byId(it.mediaId);
    }

    /** A stream that keeps a window (some HLS streams) can be rewound; a plain stream can only pause. */
    private long window() {
        if (controller == null || playing() == null || !controller.isCurrentMediaItemSeekable()) return 0;
        long len = controller.getDuration();
        return len == C.TIME_UNSET || len < 60_000 ? 0 : len;
    }

    // --- the top of the screen ---

    private void refresh() {
        Stations.Station s = playing();
        if (s == null) {
            Stations.Station ls = Stations.byId(prefs.getString("last", ""));
            nowName.setText(ls != null ? ls.name : getString(R.string.app_name));
            nowGroup.setText(ls != null ? ls.group : "");
            nowState.setText(ls != null ? "Stopped · press ▶ to listen" : "Choose a station below");
            setPlayIcon(false);
        } else {
            nowName.setText(s.name);
            nowGroup.setText(s.group);
            nowState.setText(state());
            setPlayIcon(controller.getPlayWhenReady());
        }
        long win = window();
        boolean rewind = win > 0;
        enable(back30, rewind);
        enable(fwd30, rewind);
        enable(liveBtn, rewind);
        updateSeek(win);
        adapter.notifyDataSetChanged();
    }

    private void updateSeek(long len) {
        if (len <= 0) {
            seekRow.setVisibility(View.GONE);
            return;
        }
        seekRow.setVisibility(View.VISIBLE);
        seek.setMax((int) Math.min(Integer.MAX_VALUE, len));
        if (!dragging) {
            long pos = controller.getCurrentPosition();
            seek.setProgress((int) Math.min(Integer.MAX_VALUE, pos));
            seekFrom.setText("-" + time(len - pos));
        }
        seekTo.setText("Live");
    }

    private String state() {
        long len = window();
        long behind = len > 0 ? len - controller.getCurrentPosition() : 0;
        String where = behind > 60_000 ? time(behind) + " behind live" : "● Live";
        if (controller.isPlaying()) return where;
        if (errorText != null && controller.getPlayerError() != null && controller.getPlaybackState() == Player.STATE_IDLE) {
            return "Couldn't connect. Press Play to try again.";
        }
        if (errorText != null) return errorText;
        if (controller.getPlayWhenReady()) return "Connecting…";
        return "Paused · " + where;
    }

    private static String time(long ms) {
        if (ms == C.TIME_UNSET || ms < 0) return "0:00";
        long sec = ms / 1000, h = sec / 3600, m = sec / 60 % 60, s = sec % 60;
        return h > 0 ? String.format(Locale.UK, "%d:%02d:%02d", h, m, s) : String.format(Locale.UK, "%d:%02d", m, s);
    }

    private void enable(Button b, boolean on) {
        b.setEnabled(on);
        b.setFocusable(on);
    }

    // --- keys ---

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_5: {
                Object sel = list.getSelectedItem();
                if (sel != null) choose(sel);
                return true;
            }
            case KeyEvent.KEYCODE_0:
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
            case KeyEvent.KEYCODE_HEADSETHOOK:
                togglePlay();
                return true;
            case KeyEvent.KEYCODE_4:
                volume(-1);
                return true;
            case KeyEvent.KEYCODE_6:
                volume(+1);
                return true;
            case KeyEvent.KEYCODE_7:
                if (back30.isEnabled() && controller != null) controller.seekBack();
                return true;
            case KeyEvent.KEYCODE_9:
                if (fwd30.isEnabled() && controller != null) controller.seekForward();
                return true;
            case KeyEvent.KEYCODE_POUND:
                if (liveBtn.isEnabled()) command(MusicService.CMD_LIVE);
                return true;
            case KeyEvent.KEYCODE_2:
                return list.onKeyDown(KeyEvent.KEYCODE_DPAD_UP, new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP));
            case KeyEvent.KEYCODE_8:
                return list.onKeyDown(KeyEvent.KEYCODE_DPAD_DOWN, new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN));
            case KeyEvent.KEYCODE_1:
                jumpGroup(-1);
                return true;
            case KeyEvent.KEYCODE_3:
                jumpGroup(+1);
                return true;
            case KeyEvent.KEYCODE_BACK:
                moveTaskToBack(true);       // keeps playing
                return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    /** 1 / 3: the first station of the previous / next group. */
    private void jumpGroup(int dir) {
        int pos = Math.max(0, list.getSelectedItemPosition());
        int start = pos;
        while (start > 0 && !(rows.get(start - 1) instanceof String)) start--;
        if (dir > 0) {
            int i = pos + 1;
            while (i < rows.size() && !(rows.get(i) instanceof String)) i++;
            list.setSelection(i >= rows.size() ? rows.size() - 1 : i + 1);
        } else {
            if (pos != start) {
                list.setSelection(start);
                return;
            }
            int i = start - 2;
            while (i > 0 && !(rows.get(i) instanceof String)) i--;
            list.setSelection(Math.max(1, i + 1));
        }
    }

    // --- the list's rows ---

    private class ListAdapter extends BaseAdapter {
        @Override public int getCount() { return rows.size(); }
        @Override public Object getItem(int i) { return rows.get(i); }
        @Override public long getItemId(int i) { return i; }
        @Override public int getViewTypeCount() { return 2; }
        @Override public int getItemViewType(int i) { return rows.get(i) instanceof String ? 0 : 1; }
        @Override public boolean areAllItemsEnabled() { return false; }
        @Override public boolean isEnabled(int i) { return !(rows.get(i) instanceof String); }

        @Override
        public View getView(int i, View v, ViewGroup parent) {
            Object r = rows.get(i);
            if (r instanceof String) {
                TextView h = v instanceof TextView ? (TextView) v : text(12, DIM, true);
                h.setText(((String) r).toUpperCase(Locale.UK));
                h.setPadding(dp(4), dp(8), dp(4), 0);
                return h;
            }
            TextView t = v instanceof TextView ? (TextView) v : itemRow();
            Stations.Station s = (Stations.Station) r;
            boolean on = s == playing();
            SpannableStringBuilder sb = new SpannableStringBuilder(on ? "▶  " + s.name : s.name);
            if (s.note != null) {
                int from = sb.length();
                sb.append("\n").append(s.note);
                sb.setSpan(new RelativeSizeSpan(0.75f), from, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(new ForegroundColorSpan(DIM), from, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            t.setText(sb);
            t.setTypeface(Typeface.DEFAULT, on ? Typeface.BOLD : Typeface.NORMAL);
            t.setTextColor(on ? ACCENT : TEXT);
            return t;
        }
    }

    private TextView itemRow() {
        TextView t = text(17, TEXT, false);
        t.setMinHeight(dp(44));
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(12), dp(6), dp(12), dp(6));
        StateListDrawable bg = new StateListDrawable();
        GradientDrawable sel = round(CARD, dp(8));
        sel.setStroke(dp(3), ACCENT);
        bg.addState(new int[]{android.R.attr.state_selected}, sel);
        bg.addState(new int[]{android.R.attr.state_pressed}, sel);
        bg.addState(new int[]{}, round(CARD, dp(8)));
        t.setBackground(bg);
        return t;
    }

    // --- small helpers ---

    private TextView text(float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    /** A small button: an icon with a word under it; grey when it can't be used. */
    private Button iconButton(int icon, String label, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        b.setSingleLine(true);
        b.setPadding(0, dp(4), 0, dp(2));
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setCompoundDrawablesWithIntrinsicBounds(0, icon, 0, 0);
        b.setCompoundDrawablePadding(0);
        ColorStateList colors = new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_enabled}, new int[]{}}, new int[]{TEXT, OFF});
        b.setTextColor(colors);
        b.setCompoundDrawableTintList(colors);
        StateListDrawable bg = new StateListDrawable();
        GradientDrawable focus = round(BG, dp(10));
        focus.setStroke(dp(2), ACCENT);
        bg.addState(new int[]{android.R.attr.state_focused}, focus);
        bg.addState(new int[]{android.R.attr.state_pressed}, round(BG, dp(10)));
        bg.addState(new int[]{}, new ColorDrawable(Color.TRANSPARENT));
        b.setBackground(bg);
        b.setStateListAnimator(null);
        b.setOnClickListener(click);
        return b;
    }

    /** The round Play / Pause button. */
    private StateListDrawable playBackground() {
        StateListDrawable bg = new StateListDrawable();
        GradientDrawable focus = new GradientDrawable();
        focus.setShape(GradientDrawable.OVAL);
        focus.setColor(ACCENT);
        focus.setStroke(dp(3), TEXT);
        GradientDrawable plain = new GradientDrawable();
        plain.setShape(GradientDrawable.OVAL);
        plain.setColor(ACCENT);
        bg.addState(new int[]{android.R.attr.state_focused}, focus);
        bg.addState(new int[]{android.R.attr.state_pressed}, focus);
        bg.addState(new int[]{}, plain);
        return bg;
    }

    private void setPlayIcon(boolean playing) {
        android.graphics.drawable.Drawable d = getDrawable(playing ? R.drawable.ic_pause : R.drawable.ic_play);
        if (d == null) return;
        d = d.mutate();
        d.setTint(ON_ACCENT);
        int size = dp(30);
        d.setBounds(0, 0, size, size);
        playPause.setCompoundDrawables(null, d, null, null);
        playPause.setPadding(0, (dp(54) - size) / 2, 0, 0);
        playPause.setContentDescription(playing ? "Pause" : "Play");
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }
}
