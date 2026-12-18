<p align="center"><img src="docs/hearth-logo.svg" width="96" alt="Hearth"></p>

<h1 align="center">Hearth</h1>
<p align="center"><strong>Give your old phone a new home.</strong><br>
Run a local server, a project database and an AI assistant on Android 12 or newer.</p>
<p align="center"><a href="https://github.com/YASHUREDDYG/Hearth/releases/download/v6/Hearth-v6-debug.apk"><strong>Download Hearth v6</strong></a> · <a href="https://github.com/YASHUREDDYG/Hearth/releases/tag/v6">Release notes</a> · <a href="https://yashureddyg.github.io/Hearth/">Website</a></p>

## Get connected

1. Install the v6 debug APK on the Android phone that will host your server.
2. Connect the phone and your laptop to the same trusted Wi-Fi. Open **Home** and start the server if it’s stopped.
3. Enter the **Dashboard address** shown on the phone in your laptop browser. Reveal the **Session PIN** on the phone and use it to sign in.
4. Open **Hearth DB** to start a project or **AI Assistant** to choose a model.

The dashboard uses HTTP. Keep it on a trusted local network and keep the server port off the public internet.

## What can I do with it?

| Goal | Start here |
| --- | --- |
| Test an app against a local database | Create a Hearth DB project and download its `hearth-config.json`. Your app can read and write that project’s collections while it can reach the phone. Keep the project key private. |
| Check the server from a browser | View the server state, battery, memory and storage. Available readings depend on the phone. |
| Run a model on the phone | In **AI Assistant**, choose and download a supported model. Files live in `HEARTH/AI` on the server phone. Network AI is optional. |
| Use the three Termux shortcuts | Open **Spaces** for Alpine, SSH/SFTP or a site tunnel. These actions require Termux, its command permission and the relevant packages. |

## What changed in v6

**Code suggestions and review.** Qwen2.5 Coder 1.5B can draft a change. Submit a unified diff to `POST /api/ai/engineering/review` with an authenticated dashboard session. Hearth checks for patterns such as exposed credentials and returns findings with a SHA-256 fingerprint of the submitted text. Changing even one character changes that fingerprint.

The separately downloaded Qwen2.5 Coder 3B model can review a patch after the initial checks pass. Review is read-only. A developer still has to inspect the results, apply the patch, build and test the app, and approve a release.

**Model downloads.** Hearth checks the expected file size and SHA-256 digest, reports download errors and can resume interrupted transfers when the host supports byte ranges. The coding and review downloads need about 1.04 GiB and 3.20 GiB respectively, plus space for the runtime. Inference depends on available memory and GPU support.

## Repository and license

The public branch contains the website and an encrypted application snapshot in `Hearth.astro`. Opening the snapshot requires a separately held key. For installation, use the APK under [Releases](https://github.com/YASHUREDDYG/Hearth/releases).

[Hearth Private Source License](LICENSE) · [Security](SECURITY.md)
