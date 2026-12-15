package com.riya.assistant.service

import com.riya.assistant.core.AppName
import android.content.Intent
import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Quick Settings tile: tap to turn Meghana off for a payment, tap again to turn it back on. */
class MeghanaPauseTileService : TileService() {
    override fun onStartListening() = refresh()

    override fun onClick() {
        val action = if (PaymentPause.isActive(this)) RiyaVoiceForegroundService.ACTION_RESUME_PAYMENT
        else RiyaVoiceForegroundService.ACTION_PAUSE_PAYMENT
        runCatching { startService(Intent(this, RiyaVoiceForegroundService::class.java).setAction(action)) }
        qsTile?.let {
            it.state = if (action == RiyaVoiceForegroundService.ACTION_PAUSE_PAYMENT) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            it.updateTile()
        }
    }

    private fun refresh() {
        val t = qsTile ?: return
        val active = PaymentPause.isActive(this)
        t.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        t.label = "${AppName.current} pause"
        t.icon = Icon.createWithResource(this, android.R.drawable.ic_media_pause)
        t.updateTile()
    }
}
