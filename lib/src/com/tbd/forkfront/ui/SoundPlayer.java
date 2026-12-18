package com.tbd.forkfront.ui;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.SoundPool;
import androidx.preference.PreferenceManager;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class SoundPlayer {

  private SoundPool mSoundPool;
  private final Map<String, Integer> mSoundIds = new HashMap<>();
  private final Set<Integer> mLoadedSounds = new HashSet<>();

  public SoundPlayer() {}

  /** Prefix of the sounds of the theme, which are in the assets of the app. */
  public static final String THEME_PREFIX = "theme:";

  /** The setting that turns the sounds of the theme on. */
  public static final String PREF_THEME_SOUNDS = "themeSounds";

  private static final String[] THEME_SOUNDS = {"door", "kill", "levelup", "hurt"};

  /** Load the sounds of the theme, so that the first one plays at once. */
  public void loadTheme(Context context) {
    for (String name : THEME_SOUNDS) {
      String key = THEME_PREFIX + name;
      if (mSoundIds.containsKey(key)) continue;
      ensurePool();
      try (AssetFileDescriptor fd = context.getAssets().openFd("sounds/" + name + ".wav")) {
        mSoundIds.put(key, mSoundPool.load(fd, 1));
      } catch (IOException e) {
        mSoundIds.put(key, 0);
      }
    }
  }

  /** Play a sound of the theme, if they are turned on. */
  public void playTheme(Context context, String key, int volume) {
    if (!PreferenceManager.getDefaultSharedPreferences(context)
        .getBoolean(PREF_THEME_SOUNDS, false)) return;
    loadTheme(context);
    play(key, volume);
  }

  private void ensurePool() {
    if (mSoundPool == null) {
      mSoundPool =
          new SoundPool.Builder()
              .setMaxStreams(10)
              .setAudioAttributes(
                  new AudioAttributes.Builder()
                      .setUsage(AudioAttributes.USAGE_GAME)
                      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                      .build())
              .build();
      mSoundPool.setOnLoadCompleteListener(
          new SoundPool.OnLoadCompleteListener() {
            @Override
            public void onLoadComplete(SoundPool soundPool, int sampleId, int status) {
              if (status == 0) {
                mLoadedSounds.add(sampleId);
              }
            }
          });
    }
  }

  public void load(String filename) {
    if (!mSoundIds.containsKey(filename)) {
      ensurePool();
      int soundId = mSoundPool.load(filename, 1);
      mSoundIds.put(filename, soundId);
    }
  }

  public void play(String filename, int volume) {
    Integer soundId = mSoundIds.get(filename);
    if (soundId == null || soundId == 0 || !mLoadedSounds.contains(soundId)) return;
    float fVolume = Math.max(0.f, Math.min(1.f, volume / 100.f));
    mSoundPool.play(soundId, fVolume, fVolume, 1, 0, 1);
  }

  public void release() {
    if (mSoundPool != null) {
      mSoundPool.release();
      mSoundPool = null;
    }
    mSoundIds.clear();
    mLoadedSounds.clear();
  }
}
