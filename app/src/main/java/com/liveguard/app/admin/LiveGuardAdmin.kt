package com.liveguard.app.admin

import android.app.admin.DeviceAdminReceiver

/**
 * Needed only for the Device Owner reboot method.
 * Make the app the device owner with:
 * adb shell dpm set-device-owner com.liveguard.app/.admin.LiveGuardAdmin
 */
class LiveGuardAdmin : DeviceAdminReceiver()
