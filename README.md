# Inputs

**A home screen for Android TV that shows only what's plugged in.** Press Home and your devices
appear big and centred: PlayStation, Apple TV, the cable box. Pick one and the TV switches to it.
No rows of apps, no ads, nothing to get lost in.

![Inputs home screen](docs/play-store/screenshot-1-home.png)

> **AI assistant setting this up on someone's TV?** Follow [docs/AI_SETUP.md](docs/AI_SETUP.md).

## What it does

- **Recognises your devices.** Names sent over HDMI (“PlayStation 5”, “Apple TV”…) are matched to
  nearly 70 devices, so each input gets the right name and icon on its own.
- **Easy to change.** Pick what's connected from a list, or set the name, icon and colour yourself.
  Reorder the inputs, hide the ones you don't use.
- **Switches by itself if you like.** A short countdown can switch to your usual input every time
  the home screen comes up. Any button stops it.
- **The TV's own apps too, if you want.** The TV's home screen can sit next to your devices as one
  more input, and even be the one it switches to by itself. Off by default; turn it on under
  **Settings → TV home screen**.
- **Nice backgrounds.** A soft glow in the colour of the selected input, a photo of the day (Bing,
  Wikimedia, Google Earth View, NASA, or a random one of these), or a plain colour.
- **Home and Source buttons.** The remote's Home button (and Source, where the TV allows it) opens
  Inputs. A long press on Home still opens the TV's own home screen.
- **Small and private.** No account, no tracking. The internet is only used for photo backgrounds
  and to check for a newer version.
- English and Hungarian.

## Install

Get it on [Google Play](https://play.google.com/store/apps/details?id=me.marosi.inputs): search
for **Inputs** in the Play Store on the TV. You can also install the APK from
[Releases](https://github.com/marosige/inputs-tv/releases). It appears in the app list as **Inputs**.

## Make the Home button open it

Most TVs, Google TV especially, don't let an app replace the home screen. Inputs gets around this
with a small accessibility service that listens to the Home and Source buttons. Turning it on
needs a computer once:

- **With an AI assistant:** in Inputs, open **Settings → Remote buttons → Set up with an AI
  assistant**. It walks you through turning on debugging on the TV, then gives you one sentence to
  tell an assistant such as Claude Code. The assistant does the rest.
- **From a terminal:** **Set up from a terminal** on the same screen shows the commands to run
  yourself.

Some TVs turn accessibility services off after a firmware update; then just do it again.

## Good to know

- **Switching depends on the TV.** Inputs uses the standard Android TV way to switch. A few TVs
  open their own input screen instead of going straight to the device.
- **Recognition needs HDMI-CEC.** Without it (or if a device doesn't send a name), the input shows
  as “HDMI 2” and you can name it yourself.
- **“On” and “standby” are approximate.** Many TVs don't report them reliably.

## More

- [For developers](docs/DEVELOPERS.md): building, demo mode, how it works.
- [For AI assistants](docs/AI_SETUP.md): the adb steps to set up the Home and Source buttons.
- [Privacy policy](docs/PRIVACY.md).

MIT licensed. Product names are only used to describe devices; all icons are original artwork.
