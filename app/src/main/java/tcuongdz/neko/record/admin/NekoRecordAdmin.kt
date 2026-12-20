package tcuongdz.neko.record.admin

import android.app.admin.DeviceAdminReceiver

/**
 * Needed only for the Device Owner reboot method.
 * Make the app the device owner with:
 * adb shell dpm set-device-owner tcuongdz.neko.record/.admin.NekoRecordAdmin
 */
class NekoRecordAdmin : DeviceAdminReceiver()
