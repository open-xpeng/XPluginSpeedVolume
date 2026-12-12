```shell
kill $(pidof com.android.car)
kill $(pidof com.xiaopeng.car.settings)

adb shell settings put global xplugin_sdvc_level 3
adb shell settings put global debug_xplugin_sdvc_speed_kmh 0
adb shell settings put global debug_xplugin_sdvc_speed_kmh 40
adb shell settings put global debug_xplugin_sdvc_speed_kmh 90
adb shell settings delete global xplugin_sdvc_level

```