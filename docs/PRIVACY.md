# Inputs – Privacy policy

_Last updated: 1 December 2026_

Inputs is a home screen for Android TV that shows the TV's HDMI inputs. It has no account, no ads,
no analytics and no tracking. This page explains exactly what the app touches.

## What stays on the TV

- **Your settings** (input names, icons, colours, order, background and the other options) are
  stored only in the app's own storage on the TV. They are never sent anywhere, and uninstalling
  the app deletes them.
- **The list of inputs** is read from the TV (Android's TV input framework) to show and switch
  inputs. It is not stored outside the app or sent anywhere.
- **The TV's IP address** is read only to show it on screen in the setup walkthroughs, so you can
  type it on a computer. It is not sent anywhere.

## The remote buttons service (Accessibility API)

Inputs includes an optional accessibility service, "Inputs remote buttons", that lets the remote's
Home and Source buttons open Inputs. It is off until you turn it on, and the app explains what it
does and asks for your agreement before you are sent to turn it on.

- **What it receives:** presses of the Home and Source buttons, and the name (package) of the app
  that is in front, so it can tell when the TV's own home screen appears or when Inputs is already
  open.
- **What it does not do:** it does not read screen content, what you watch, or anything you type,
  and it does not perform actions on your behalf other than opening Inputs or the TV's home screen.
- **What happens to the data:** nothing. It is used on the spot and is not stored, sent or shared.

You can turn the service off at any time under the TV's Settings → Accessibility.

## Internet use

The app works without internet. It connects only for these optional features:

- **Photo backgrounds**, if you choose one: once a day the app downloads the picture of the day
  from Bing, Wikimedia Commons (Wikipedia), Google Earth View (gstatic.com) or NASA
  (science.nasa.gov). The photos are kept on the TV.
- **Update check:** when Settings is open, the app asks GitHub for the latest release number.

These requests contain no personal information, only what any web request contains (such as the
TV's public IP address and a user agent naming the app). Those services handle such requests under
their own privacy policies.

## Children

The app does not collect any personal information from anyone, including children.

## Changes and contact

If this policy changes, the new version will be published on this page. Questions can be asked
through the project's GitHub issues: https://github.com/marosige/inputs-tv/issues
