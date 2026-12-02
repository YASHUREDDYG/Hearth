# UI Legacy Inventory

This document details the old screens, layouts, drawables, strings, colors, dashboard pages, website files, icons, and navigation structure from "Homedroid", based on the initial forensic audit of the repository.

## Screens and Navigation Structure
* **Current State**: The repository currently only contains a single `MainActivity.kt` with a basic Jetpack Compose `Greeting` screen. No legacy screens or navigation structure for "Homedroid" were found in the codebase.

## Layouts
* None found. The project uses purely Jetpack Compose with no legacy XML layouts.

## Drawables and Icons
* `res/drawable/ic_launcher_background.xml`
* `res/drawable/ic_launcher_foreground.xml`
* `res/drawable/placeholder.png`
* `res/mipmap-*/ic_launcher.webp` and `ic_launcher_round.webp`
* `res/mipmap-anydpi/ic_launcher.xml` and `ic_launcher_round.xml`

## Strings
Found in `res/values/strings.xml`:
* `app_name` ("Hearth")

## Colors
Found in `res/values/colors.xml`:
* `purple_200`, `purple_500`, `purple_700`
* `teal_200`, `teal_700`
* `black`, `white`

Found in Compose (`Color.kt`):
* Standard Compose default colors (Purple80, PurpleGrey80, Pink80, Purple40, PurpleGrey40, Pink40)

## Dashboard Pages & Website Files
* None found in the current repository.
