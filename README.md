<p align="center">
  <img src="Assets/logo.png" alt="CryptoChat Logo" />
</p>

<h1 align="center">CryptoChat</h1>

<p align="center">
  A Java Swing desktop chat application featuring a TCP client/server architecture, a custom Feistel-CBC cipher, session-phrase authentication, and Excel (<code>.xlsx</code>) chat history export.
</p>

## Features

- **Host & Join modes** — Start a chat server or connect as a client from a single Swing window.
- **Custom Feistel-CBC cipher** — 16-round DES-inspired Feistel network in CBC mode implemented in `Feistel.java`.
- **Session authentication & replay checks** — Validates a shared session phrase, per-client salt, and message timestamps, with probation and ban handling after failed attempts.
- **LTR / RTL chat alignment** — Toggle message table orientation for left-to-right and right-to-left languages.
- **Excel history export** — Export chat transcripts to `.xlsx` using Apache POI with automatic filename versioning.
- **Test mode** — Launch with `-test` to pre-fill local loopback defaults (`localhost:9229`).

## Requirements

- **Java JDK 8+**
- **Included libraries** in `lib/`: `dom4j-1.6.1`, `poi-3.9`, `poi-ooxml-3.9`, `poi-ooxml-schemas-3.9`, `xmlbeans-2.6.0`

## Build & Run

From the repository root:

```powershell
# Compile
New-Item -ItemType Directory -Force -Path bin | Out-Null
javac --release 8 -cp "lib/*" -d bin src/*.java

# Run
java -cp "bin;lib/*" Main
```

Pass `-test` to launch with pre-filled localhost testing settings:

```powershell
java -cp "bin;lib/*" Main -test
```

### Packaging with the Application Icon

`CryptoChat` loads [`Assets/logo.png`](Assets/logo.png) as its runtime window icon (via classpath resource `/Assets/logo.png` with a fallback to the `Assets/logo.png` file path).

To package a runnable JAR with `Assets/` embedded and `lib/` on its classpath:

```powershell
New-Item -ItemType Directory -Force -Path dist | Out-Null
Copy-Item -Path lib -Destination dist/lib -Recurse -Force
$cp = (Get-ChildItem dist/lib -Filter *.jar | Sort-Object Name | ForEach-Object { "lib/" + $_.Name }) -join " "
"Manifest-Version: 1.0`nMain-Class: Main`nClass-Path: $cp`n" | Set-Content -Path dist/MANIFEST.MF -NoNewline -Encoding ascii
jar --create --file dist/CryptoChat.jar --manifest dist/MANIFEST.MF -C bin . -C . Assets/logo.png
```

On JDK 14+, build a Windows app-image using [`Assets/icon.ico`](Assets/icon.ico):

```powershell
jpackage --type app-image --dest build-app --input dist --main-jar CryptoChat.jar --main-class Main --name CryptoChat --icon Assets/icon.ico
```

## Usage

1. Launch **CryptoChat**.
2. Choose **HOST** to bind a server port with an 8-character key and optional custom session phrase, or **JOIN** to connect to an existing host.
3. Send messages in the bottom input field; use **LTR** / **RTL** to switch text direction.
4. On the host window, click **export history** to save the chat transcript as an `.xlsx` file.

## Releases (CI/CD)

This repository uses GitHub Actions ([`.github/workflows/release.yml`](.github/workflows/release.yml)):

- Triggering **workflow_dispatch** compiles the project, packages `CryptoChat.jar` and the Windows app-image (`CryptoChat-win-x64.zip`), and uploads them as workflow artifacts.
- Pushing an annotated version tag matching `v*` (for example `v1.0.0`) builds the artifacts and publishes a GitHub Release with generated release notes:

```powershell
git tag -a v1.0.0 -m "v1.0.0: Initial release"
git push github v1.0.0
```
