# Maestro UI flows

End-to-end smoke tests for the **debug** build (`com.thesunnahrevival.sunnahassistant.debug`).
They were written to verify R8 keep rules, and double as a pre-release check.

```sh
./gradlew :app:installProductionDebug
maestro test .maestro/                          # all flows, in file order
maestro test .maestro/ --exclude-tags network   # offline-safe subset
```

`01_first_launch.yaml` clears app data, so run the folder in order.
Flows tagged `network` need internet access.

`08_prayer_adhan_column.yaml` needs `02_prayer_times` first. To check the adhan
column's countdown by hand, set custom times, then pin the emulator clock:

```sh
adb -s emulator-5554 shell settings put global auto_time 0
adb -s emulator-5554 shell cmd alarm set-time $(date -d "today 19:26" +%s)000
# ...check, then restore:
adb -s emulator-5554 shell settings put global auto_time 1
```

Not covered (do manually): reminder notifications firing / snooze / share,
backup & restore (system file picker), home-screen widgets.
