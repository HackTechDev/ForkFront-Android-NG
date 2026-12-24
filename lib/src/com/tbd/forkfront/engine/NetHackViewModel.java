package com.tbd.forkfront.engine;

import android.annotation.SuppressLint;
import android.app.Application;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModel;
import com.tbd.forkfront.NH_State;
import com.tbd.forkfront.settings.AutoPickup;
import com.tbd.forkfront.settings.GameLanguage;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

/**
 * ViewModel for managing NetHack engine lifecycle and state.
 *
 * <p>Survives configuration changes (like screen rotation) and manages the NetHack engine thread,
 * game state, and JNI callbacks using Application context to avoid Activity leaks.
 */
public class NetHackViewModel extends ViewModel {
  private static final String TAG = "NetHackViewModel";

  // The engine keeps its state in C globals, so there is only one for the whole process. Android
  // may destroy the activity and this ViewModel but keep the process: the next ViewModel must find
  // the running game, not start a second engine over it.
  private static final Object LOCK = new Object();

  @SuppressLint("StaticFieldLeak") // Only uses an Activity while it is attached
  private static NH_State sNHState;

  private static boolean sEngineStarted;

  // Pending UI operations that require an Activity context
  private static final Queue<Runnable> sPendingUIOperations = new LinkedList<>();

  @SuppressLint("StaticFieldLeak") // Cleared when the activity is paused
  private static AppCompatActivity sCurrentActivity;

  public NetHackViewModel() {
    super();
    android.util.Log.d(TAG, "NetHackViewModel created");
  }

  /**
   * Initialize the ViewModel with Application context and decoder. Creates NetHackIO and NH_State
   * internally using Application context. This only happens once in the process: a later ViewModel
   * takes over the game that is already running.
   *
   * @param app Application context (survives Activity destruction)
   * @param decoder ByteDecoder for NetHack protocol
   */
  public void initialize(Application app, ByteDecoder decoder) {
    if (sNHState == null) {
      android.util.Log.d(TAG, "Initializing NetHackViewModel with Application context");

      // Create NetHackIO with null handler initially
      GameLanguage.applyToEngine(app);
      AutoPickup.applyToEngine(app);
      TryLevel.applyToEngine(app);
      NetHackIO io = new NetHackIO(app, null, decoder);

      // Create NH_State which creates the handler
      sNHState = new NH_State(app, decoder, io);

      // Inject handler using proper API (not reflection)
      io.setHandler(sNHState.getNhHandler());
    } else {
      android.util.Log.d(TAG, "NetHackViewModel already initialized, skipping");
    }
    // For deferred UI operations
    sNHState.setViewModel(this);
  }

  /**
   * Attach an Activity to the ViewModel. Called when Activity is created or recreated (e.g., after
   * rotation). Processes any pending UI operations that were queued while no Activity was
   * available.
   *
   * @param activity Current Activity instance
   */
  public void attachActivity(AppCompatActivity activity) {
    android.util.Log.d(TAG, "Attaching Activity: " + activity.getClass().getSimpleName());

    // Process pending operations without holding lock (prevents deadlock)
    List<Runnable> pending = new ArrayList<>();
    synchronized (LOCK) {
      sCurrentActivity = activity;

      if (sNHState != null) {
        sNHState.setContext(activity);
      }
      pending.addAll(sPendingUIOperations);
      sPendingUIOperations.clear();
    }

    int queueDepth = pending.size();
    if (queueDepth > 0) {
      android.util.Log.d(TAG, "Processing " + queueDepth + " pending UI operations");
    }

    // Execute on UI thread without holding any locks
    for (Runnable op : pending) {
      activity.runOnUiThread(op);
    }
  }

  /**
   * Detach the current Activity from the ViewModel. Called when Activity is paused (e.g., going to
   * background). UI operations will be queued until a new Activity is attached.
   */
  public void detachActivity() {
    synchronized (LOCK) {
      if (sCurrentActivity != null) {
        android.util.Log.d(
            TAG, "Detaching Activity: " + sCurrentActivity.getClass().getSimpleName());
        sCurrentActivity = null;
      }
    }
  }

  /**
   * Run an operation that requires an Activity context. Always posts to UI thread for thread
   * safety. If an Activity is currently attached and not finishing, posts immediately. Otherwise,
   * queues the operation until an Activity becomes available.
   *
   * @param operation Runnable to execute on Activity (will run on UI thread)
   */
  public void runOnActivity(Runnable operation) {
    synchronized (LOCK) {
      if (sCurrentActivity != null && !sCurrentActivity.isFinishing()) {
        sCurrentActivity.runOnUiThread(operation);
        android.util.Log.d(TAG, "Posted UI operation to current Activity");
        return;
      }
      sPendingUIOperations.add(operation);
      android.util.Log.d(
          TAG, "Queued UI operation (queue depth: " + sPendingUIOperations.size() + ")");
    }
  }

  /**
   * Start the NetHack engine thread. Only starts once - subsequent calls are ignored.
   *
   * @param dataPath Path to NetHack data directory
   */
  public void startEngine(String dataPath) {
    if (!sEngineStarted && sNHState != null) {
      android.util.Log.d(TAG, "Starting NetHack engine with data path: " + dataPath);
      sNHState.startNetHack(dataPath);
      sEngineStarted = true;
    } else if (sEngineStarted) {
      android.util.Log.d(TAG, "Engine already started, ignoring startEngine() call");
    }
  }

  /** Whether the engine runs, and uses its files. */
  public boolean isEngineStarted() {
    return sEngineStarted;
  }

  /**
   * Get the current NetHack state.
   *
   * @return NH_State instance, or null if not yet initialized
   */
  public NH_State getState() {
    return sNHState;
  }

  /**
   * Called when the ViewModel is being cleared (Activity is truly finished, not just rotated).
   *
   * <p>Android may end the process at any time from here, so this only writes a checkpoint: a full
   * save deletes the level files as it goes, and would lose the game if interrupted.
   */
  @Override
  protected void onCleared() {
    android.util.Log.d(TAG, "NetHackViewModel cleared - saving the state");
    if (sNHState != null) {
      sNHState.getCommands().saveState();
    }
    super.onCleared();
  }
}
