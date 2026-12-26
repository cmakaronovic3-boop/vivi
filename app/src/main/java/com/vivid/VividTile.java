package com.vivid;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.widget.Toast;

public class VividTile extends TileService {
    @Override public void onStartListening() { show(); }

    @Override public void onClick() {
        Fx.set(getApplicationContext(), !Fx.isOn(this), error -> {
            if (error != null) Toast.makeText(getApplicationContext(), error, Toast.LENGTH_LONG).show();
            show();
        });
    }

    void show() {
        Tile t = getQsTile();
        if (t == null) return;
        t.setState(Fx.isOn(this) ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        t.updateTile();
    }
}
