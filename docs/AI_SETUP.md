# Setting up Inputs on a TV (for AI assistants)

Someone asked you to set up the Inputs remote buttons on their TV. The app showed them a message
like “Set up the Inputs remote buttons on my TV at 192.168.1.20 / github.com/marosige/inputs-tv”.
Inputs is already installed on the TV; your job is to turn on its accessibility service so the
remote's Home and Source buttons open it.

They have already turned on Developer options and debugging on the TV, and your computer must be
on the same network. You need `adb` (Android SDK Platform-Tools).

## Steps

1. **Connect.** `adb connect <tv-ip>`. If it's refused, the TV probably uses Wireless debugging:
   ask for the pairing port and code shown under Developer options → Wireless debugging, then run
   `adb pair <tv-ip>:<pairing-port>` and `adb connect <tv-ip>:<port>`. If the TV asks “Allow USB
   debugging?”, ask the person to choose **Allow**.
2. **Check the app is there.** `adb shell pm list packages me.marosi.inputs` should list it.
3. **Turn on the service without dropping others.** Read the current list:

   ```sh
   adb shell settings get secure enabled_accessibility_services
   ```

   If it's `null` or empty, set it to the service alone; otherwise append it with `:`:

   ```sh
   adb shell settings put secure enabled_accessibility_services \
     me.marosi.inputs/me.marosi.inputs.service.HomeButtonService
   adb shell settings put secure accessibility_enabled 1
   ```

4. **Also try making it the home app.** This only has an effect on some TVs (not Google TV), and is
   harmless elsewhere:

   ```sh
   adb shell cmd package set-home-activity me.marosi.inputs/.MainActivity
   ```

5. **Check it's running.** `adb shell dumpsys accessibility` should list “Inputs remote buttons”
   under *Bound services* within a few seconds.
6. **Ask the person to press Home on the remote.** Inputs should open. Keys sent with
   `adb shell input keyevent` don't reach accessibility services, so only the real remote can
   confirm it.

## Don'ts

- Don't `am force-stop` the app: Android then turns its accessibility service off again.
- Don't overwrite other enabled accessibility services; append instead.
- To update the app, use `adb install -r`, which keeps the service on.

## What the person can change afterwards

In Inputs, **Settings → Remote buttons**:

- **Open on Home press:** short press opens Inputs, long press the TV's own home screen.
- **Open on Source button:** the Source button opens Inputs; pressed again while Inputs is in front,
  it goes through to the TV's own input list. Not every TV lets apps see this button.
- **Open when the TV turns on**, and **Replace the TV home screen** (shows Inputs whenever the TV's
  own home appears).
