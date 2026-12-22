package org.koshermusic;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.session.MediaSession;
import androidx.media3.session.MediaSessionService;
import androidx.media3.session.SessionCommand;
import androidx.media3.session.SessionCommands;
import androidx.media3.session.SessionResult;

import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;

import java.util.ArrayList;
import java.util.List;

/**
 * Plays in the background (with the screen off), with the usual media notification.
 * Only the stations in {@link Stations} can be played: a request carries just an id, and the
 * address is looked up here, so nothing else can ever be opened.
 *
 * <p>If an address fails, the next one is tried; after all of them it waits and tries again
 * a few times (a live stream that drops usually comes back).
 */
public class MusicService extends MediaSessionService {

    static final String CMD_LIVE = "org.koshermusic.LIVE";      // back to live

    private static final int MAX_ROUNDS = 4;
    private static final long RETRY_DELAY_MS = 5000;
    private static final long SEEK_MS = 30_000;

    private ExoPlayer player;
    private MediaSession session;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private Stations.Station station;
    private int addressIndex;
    private int round;

    @Override
    public void onCreate() {
        super.onCreate();
        player = new ExoPlayer.Builder(this)
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build(), /* handleAudioFocus= */ true)
                .setHandleAudioBecomingNoisy(true)          // pause when headphones are pulled out
                .setWakeMode(C.WAKE_MODE_NETWORK)           // keep Wi-Fi and the CPU on with the screen off
                .setSeekBackIncrementMs(SEEK_MS)
                .setSeekForwardIncrementMs(SEEK_MS)
                .build();
        player.addListener(new Player.Listener() {
            @Override
            public void onPlayerError(@NonNull PlaybackException error) {
                tryNextAddress();
            }

            @Override
            public void onMediaItemTransition(@Nullable MediaItem item, int reason) {
                Stations.Station s = Stations.byId(item == null ? null : item.mediaId);
                if (s != station) {          // not a retry of the same station
                    station = s;
                    addressIndex = 0;
                    round = 0;
                }
            }

            @Override
            public void onIsPlayingChanged(boolean isPlaying) {
                if (isPlaying) round = 0;
            }
        });

        Intent open = new Intent(this, MusicActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        session = new MediaSession.Builder(this, player)
                .setSessionActivity(pi)
                .setCallback(new Callback())
                .build();
    }

    private class Callback implements MediaSession.Callback {
        @NonNull
        @Override
        public MediaSession.ConnectionResult onConnect(@NonNull MediaSession s, @NonNull MediaSession.ControllerInfo c) {
            MediaSession.ConnectionResult r = MediaSession.Callback.super.onConnect(s, c);
            SessionCommands cmds = r.availableSessionCommands.buildUpon()
                    .add(new SessionCommand(CMD_LIVE, Bundle.EMPTY))
                    .build();
            return MediaSession.ConnectionResult.accept(cmds, r.availablePlayerCommands);
        }

        @NonNull
        @Override
        public ListenableFuture<SessionResult> onCustomCommand(@NonNull MediaSession s, @NonNull MediaSession.ControllerInfo c,
                                                               @NonNull SessionCommand command, @NonNull Bundle args) {
            if (CMD_LIVE.equals(command.customAction) && station != null) {
                player.seekToDefaultPosition();
                player.play();
            }
            return Futures.immediateFuture(new SessionResult(SessionResult.RESULT_SUCCESS));
        }

        @NonNull
        @Override
        public ListenableFuture<List<MediaItem>> onAddMediaItems(@NonNull MediaSession s, @NonNull MediaSession.ControllerInfo c,
                                                                 @NonNull List<MediaItem> items) {
            return Futures.immediateFuture(resolve(items));
        }

        @NonNull
        @Override
        public ListenableFuture<MediaSession.MediaItemsWithStartPosition> onSetMediaItems(
                @NonNull MediaSession s, @NonNull MediaSession.ControllerInfo c, @NonNull List<MediaItem> items,
                int startIndex, long startPositionMs) {
            return Futures.immediateFuture(new MediaSession.MediaItemsWithStartPosition(resolve(items), 0, C.TIME_UNSET));
        }
    }

    /** Only known stations; whatever address a request carries is ignored. */
    private static List<MediaItem> resolve(List<MediaItem> items) {
        List<MediaItem> out = new ArrayList<>();
        for (MediaItem it : items) {
            Stations.Station st = Stations.byId(it.mediaId);
            if (st != null) out.add(item(st, 0));
        }
        return out;
    }

    private static MediaItem item(Stations.Station s, int address) {
        return new MediaItem.Builder()
                .setMediaId(s.id)
                .setUri(s.addresses[address])
                .setLiveConfiguration(new MediaItem.LiveConfiguration.Builder().build())
                .setMediaMetadata(new MediaMetadata.Builder()
                        .setTitle(s.name)
                        .setArtist(s.group)
                        .setIsBrowsable(false)
                        .setIsPlayable(true)
                        .build())
                .build();
    }

    private void tryNextAddress() {
        final Stations.Station s = station;
        if (s == null) return;
        addressIndex++;
        long delay = 0;
        if (addressIndex >= s.addresses.length) {
            addressIndex = 0;
            round++;
            if (round >= MAX_ROUNDS) {
                round = 0;
                return;                      // give up; the error stays on the screen
            }
            delay = RETRY_DELAY_MS;
        }
        final int a = addressIndex;
        handler.postDelayed(() -> {
            if (player == null || s != station) return;
            player.setMediaItem(item(s, a));
            player.prepare();
            player.play();
        }, delay);
    }

    @Nullable
    @Override
    public MediaSession onGetSession(@NonNull MediaSession.ControllerInfo controllerInfo) {
        return session;
    }

    @Override
    public void onTaskRemoved(@Nullable Intent rootIntent) {
        // Swiping the app away while nothing plays closes everything
        if (player == null || !player.getPlayWhenReady() || player.getMediaItemCount() == 0) {
            stopSelf();
        }
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (session != null) {
            session.getPlayer().release();
            session.release();
            session = null;
        }
        player = null;
        super.onDestroy();
    }
}
