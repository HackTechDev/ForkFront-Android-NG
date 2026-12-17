package com.tbd.forkfront.mapeditor;

import android.app.Dialog;
import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;
import com.tbd.forkfront.R;
import com.tbd.forkfront.window.map.TileView;
import com.tbd.forkfront.window.map.Tileset;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Lists everything that can be put on the map. */
final class BrushPicker {
  private static final int[] TABS = {
    R.string.map_terrain, R.string.map_traps, R.string.map_monsters, R.string.map_objects
  };

  private final Catalog mCatalog;
  private final Tileset mTileset;
  private final Consumer<Brush> mOnPicked;
  private final Adapter mAdapter = new Adapter();
  private int mTab;
  private Dialog mDialog;

  BrushPicker(Catalog catalog, Tileset tileset, Consumer<Brush> onPicked) {
    mCatalog = catalog;
    mTileset = tileset;
    mOnPicked = onPicked;
  }

  void show(Context context) {
    View view = LayoutInflater.from(context).inflate(R.layout.map_brush_picker, null);
    RecyclerView list = view.findViewById(R.id.map_brush_list);
    list.setLayoutManager(new LinearLayoutManager(context));
    list.setAdapter(mAdapter);
    EditText search = view.findViewById(R.id.map_brush_search);
    search.addTextChangedListener(
        new TextWatcher() {
          @Override
          public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

          @Override
          public void onTextChanged(CharSequence s, int start, int before, int count) {}

          @Override
          public void afterTextChanged(Editable s) {
            mAdapter.filter(s.toString());
            list.scrollToPosition(0);
          }
        });
    TabLayout tabs = view.findViewById(R.id.map_brush_tabs);
    for (int i = 0; i < TABS.length; i++) {
      tabs.addTab(tabs.newTab().setText(TABS[i]), i == mTab);
    }
    tabs.addOnTabSelectedListener(
        new TabLayout.OnTabSelectedListener() {
          @Override
          public void onTabSelected(TabLayout.Tab tab) {
            mTab = tab.getPosition();
            mAdapter.filter(search.getText().toString());
            list.scrollToPosition(0);
          }

          @Override
          public void onTabUnselected(TabLayout.Tab tab) {}

          @Override
          public void onTabReselected(TabLayout.Tab tab) {}
        });
    mAdapter.filter("");
    mDialog = new MaterialAlertDialogBuilder(context).setView(view).show();
    list.requestFocus(); // Not the search field, which would open the keyboard
  }

  /** Without accents, so that the search finds words typed without them. */
  private static String simplify(String s) {
    return Normalizer.normalize(s, Normalizer.Form.NFD)
        .replaceAll("\\p{M}", "")
        .toLowerCase(Locale.ROOT);
  }

  private class Adapter extends RecyclerView.Adapter<Holder> {
    private final List<Brush> mBrushes = new ArrayList<>();

    void filter(String text) {
      String wanted = simplify(text.trim());
      mBrushes.clear();
      for (Brush brush : mCatalog.getBrushes(mTab)) {
        if (simplify(brush.label).contains(wanted)
            || brush.detail != null && simplify(brush.detail).contains(wanted)) {
          mBrushes.add(brush);
        }
      }
      notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
      return new Holder(
          LayoutInflater.from(parent.getContext()).inflate(R.layout.map_brush_item, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
      Brush brush = mBrushes.get(position);
      holder.tile.show(mTileset, brush.tile, brush.letter);
      holder.label.setText(brush.label);
      holder.detail.setText(brush.detail);
      holder.detail.setVisibility(brush.detail == null ? View.GONE : View.VISIBLE);
      holder.itemView.setOnClickListener(
          v -> {
            mDialog.dismiss();
            mOnPicked.accept(brush);
          });
    }

    @Override
    public int getItemCount() {
      return mBrushes.size();
    }
  }

  private static class Holder extends RecyclerView.ViewHolder {
    final TileView tile;
    final TextView label;
    final TextView detail;

    Holder(View view) {
      super(view);
      tile = view.findViewById(R.id.map_brush_tile);
      label = view.findViewById(R.id.map_brush_label);
      detail = view.findViewById(R.id.map_brush_detail);
    }
  }
}
