package com.screenlock.app

import android.content.ComponentName
import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import androidx.core.content.ContextCompat

class ScreenLockTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()

        val isActive = TouchBlockService.isLockActive(this)
        if (isActive) {
            startService(
                Intent(this, TouchBlockService::class.java)
                    .setAction(TouchBlockService.ACTION_STOP)
            )
            qsTile?.state = Tile.STATE_INACTIVE
            qsTile?.updateTile()
            return
        }

        if (!android.provider.Settings.canDrawOverlays(this)) {
            Toast.makeText(
                this,
                "Grant Screen Lock overlay permission first",
                Toast.LENGTH_LONG
            ).show()
            val intent = Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivityAndCollapse(intent)
            return
        }

        val intent = Intent(this, TouchBlockService::class.java)
            .setAction(TouchBlockService.ACTION_START)
        ContextCompat.startForegroundService(this, intent)
        qsTile?.state = Tile.STATE_ACTIVE
        qsTile?.updateTile()
    }

    private fun updateTileState() {
        qsTile?.state = if (TouchBlockService.isLockActive(this)) {
            Tile.STATE_ACTIVE
        } else {
            Tile.STATE_INACTIVE
        }
        qsTile?.label = "Screen Lock"
        qsTile?.updateTile()
    }

    companion object {
        fun requestRefresh(context: android.content.Context) {
            requestListeningState(
                context,
                ComponentName(context, ScreenLockTileService::class.java)
            )
        }
    }
}
