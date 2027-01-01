package com.val.carlauncher.media;

import android.content.ComponentName;
import android.content.Context;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.util.Log;
import android.view.KeyEvent;

import java.util.ArrayList;
import java.util.List;

/** Visible activity subscribes once; also track paused sessions becoming active. */
public final class MediaFeed {
    private MediaMetadata meta;

    public MediaMetadata metadata() {
        return meta;
    }

    private PlaybackState state;

    public PlaybackState playback() {
        return state;
    }

    private String pkg = "";

    public String player() {
        return pkg;
    }

    private final MediaSessionManager manager;
    private final AudioManager audio;
    private final ComponentName component;
    private final Handler handler;
    private final Runnable changed;
    private boolean active;
    private MediaController selected;

    // Prefer the controller that supplied the visible metadata.
    private boolean control(int key) {
        if (!active || selected == null || state == null) return false;
        try {
            MediaController.TransportControls controls = selected.getTransportControls();
            long actions = state.getActions();
            switch (key) {
                case android.view.KeyEvent.KEYCODE_MEDIA_NEXT:
                    if ((actions & PlaybackState.ACTION_SKIP_TO_NEXT) == 0) return false;
                    controls.skipToNext();
                    break;
                case android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS:
                    if ((actions & PlaybackState.ACTION_SKIP_TO_PREVIOUS) == 0) return false;
                    controls.skipToPrevious();
                    break;
                case android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
                    long required =
                            playing() ? PlaybackState.ACTION_PAUSE : PlaybackState.ACTION_PLAY;
                    if ((actions & (required | PlaybackState.ACTION_PLAY_PAUSE)) == 0) return false;
                    if (playing()) controls.pause();
                    else controls.play();
                    break;
                default:
                    return false;
            }
            return true;
        } catch (RuntimeException e) {
            Log.w("Media", "Controller unavailable", e);
            return false;
        }
    }

    private final List<MediaController> sessions = new ArrayList<>();

    public MediaFeed(Context c, Handler h, Runnable changed, Class<?> listenerClass) {
        manager = c.getSystemService(MediaSessionManager.class);
        audio = c.getSystemService(AudioManager.class);
        component = new ComponentName(c, listenerClass);
        handler = h;
        this.changed = changed;
    }

    public boolean playing() {
        return state != null && state.getState() == PlaybackState.STATE_PLAYING;
    }

    private final MediaController.Callback callback =
            new MediaController.Callback() {
                public void onPlaybackStateChanged(PlaybackState s) {
                    read();
                }

                public void onMetadataChanged(MediaMetadata m) {
                    read();
                }

                public void onSessionDestroyed() {
                    refresh();
                }
            };
    private final MediaSessionManager.OnActiveSessionsChangedListener listener = this::update;

    public void start() {
        if (active || manager == null) return;
        try {
            manager.addOnActiveSessionsChangedListener(listener, component, handler);
            active = true;
            refresh();
        } catch (RuntimeException e) {
            Log.w("Media", "connect", e);
        }
    }

    private void refresh() {
        if (!active) return;
        try {
            update(manager.getActiveSessions(component));
        } catch (RuntimeException e) {
            Log.w("Media", "refresh", e);
            stop();
            changed.run();
        }
    }

    private void clear() {
        for (MediaController c : sessions)
            try {
                c.unregisterCallback(callback);
            } catch (RuntimeException e) {
                Log.w("Media", "unsubscribe", e);
            }
        sessions.clear();
    }

    public void stop() {
        if (active)
            try {
                manager.removeOnActiveSessionsChangedListener(listener);
            } catch (RuntimeException e) {
                Log.w("Media", "disconnect", e);
            }
        active = false;
        clear();
        meta = null;
        selected = null;
        state = null;
        pkg = "";
    }

    private void update(List<MediaController> list) {
        if (!active) return;
        clear();
        if (list != null)
            for (MediaController c : list) {
                try {
                    c.registerCallback(callback, handler);
                    sessions.add(c);
                } catch (RuntimeException e) {
                    Log.w("Media", "subscribe", e);
                }
            }
        read();
    }

    private void read() {
        if (!active) return;
        selected = null;
        state = null;
        meta = null;
        pkg = "";
        try {
            MediaController chosen = null;
            for (MediaController c : sessions) {
                PlaybackState s = c.getPlaybackState();
                boolean playing = s != null && s.getState() == PlaybackState.STATE_PLAYING;
                if (chosen == null || playing) {
                    chosen = c;
                    state = s;
                }
                if (playing) break;
            }
            if (chosen != null) {
                selected = chosen;
                pkg = chosen.getPackageName();
                meta = chosen.getMetadata();
            }
        } catch (RuntimeException e) {
            Log.w("Media", "read", e);
        }
        changed.run();
    }

    public void sendMediaKey(int keyCode) {
        if (control(keyCode)) return;
        try {
            if (audio != null) {
                audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
                audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
            }
        } catch (Exception ex) {
            android.util.Log.d("Launcher", "Optional operation unavailable", ex);
        }
        handler.postDelayed(changed, 350);
    }
}
