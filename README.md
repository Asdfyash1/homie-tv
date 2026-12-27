# Homie TV

Talk to your Android TV from your phone, like a phone call. Say "Hey Homie", then keep talking: "open YouTube", "play Doraemon", "the second one", "sound penchu". It understands messy English, Telugu and a mix of both.

The models that understand you run on the phone itself.

## What you need

- **A phone** with Android 9 or newer, a 64-bit ARM chip, and about 2.5 GB of free space. 6 GB of memory or more is a good idea. It was built and tested on a Xiaomi Mi 10.
- **A TV that runs Android TV or Google TV** with Developer options.
- Both on **the same Wi-Fi**, or the TV on the phone's own hotspot.

### Will it work with my TV?

| TV | Works? |
|---|---|
| Android TV / Google TV with "USB debugging", "ADB debugging" or "Network debugging" | Should work. Homie finds it by itself. |
| Android TV / Google TV with only "Wireless debugging" and a pairing code | Needs one extra step on a computer, see below. |
| Fire TV | It has ADB debugging, so it may partly work. Not tested. |
| Samsung (Tizen), LG (webOS), Roku, Apple TV | No. They are not Android. |

Homie has only been tested on one Android TV so far. If you try another, please open an issue and say how it went.

## Set it up

### 1. Turn on Wi-Fi debugging on the TV

Homie controls the TV through Android's own debugging link (ADB). It is off by default.

1. On the TV open **Settings > System > About** (on some TVs: Settings > Device Preferences > About).
2. Go down to **Build** (or "Android TV OS build") and press OK **7 times**, until it says you are a developer.
3. Go back and open **Developer options**.
4. Turn on **USB debugging**. Your TV may call it "ADB debugging" or "Network debugging". On many TVs this also opens it over Wi-Fi.

**If Homie can't find the TV, or the TV only has "Wireless debugging"**, use a computer on the same Wi-Fi once. Install [Android platform tools](https://developer.android.com/tools/releases/platform-tools), then:

```
adb pair TV_ADDRESS:PAIRING_PORT       # only for "Wireless debugging": choose "Pair device with pairing code" on the TV
adb connect TV_ADDRESS:PORT            # the address and port shown on the TV
adb tcpip 5555                         # open the port Homie uses
```

Some TVs forget this after a restart; then run it again.

> **Keep it safe:** debugging gives full control of the TV. Use it only on your own Wi-Fi, press Allow only for phones you know, and turn it off when you no longer use Homie.

### 2. Install the app

Download `homie-tv.apk` from [Releases](../../releases) on your phone, open it, and allow installing from that source.

### 3. Download the models

Open Homie and tap **Download** (about 2 GB, once, over Wi-Fi). Keep the app open. If it stops, it carries on next time.

### 4. Connect

1. Homie looks for the TV on your Wi-Fi. The dot at the top turns green when it is connected.
2. The first time, the TV asks **"Allow debugging?"** Choose **Always allow from this device**, then **Allow**.
3. Not found? Open the settings button at the top right and type the TV's address, for example `192.168.1.20`. You find it on the TV under Settings > Network.
4. If you have more than one Android TV, type the address of the one you want.

### 5. Talk

Tap the mic, or say **"Hey Homie"**. Allow the microphone when asked.

| Say | What happens |
|---|---|
| "open JioTV and play 1404" | Opens the app and enters the channel |
| "play Doraemon in YouTube" | Finds the video and opens it |
| "search cooking videos", then "the second one" | Shows results, asks you, then plays |
| "move some left", "down", "this one", "go back" | Moves around |
| "another one" | Plays the next match |
| "sound penchu", "సౌండ్ తగ్గించు" | Volume up, volume down |
| "bye" | Ends the call |

**Channel numbers** differ per provider. The app comes with a few for JioTV+. Change them in settings, one per line: `zee telugu=1404`.

## What leaves the phone

- **Your voice, while Homie listens to a command,** goes to Android's speech service on the phone, usually Google's.
- **What you ask to play on YouTube** goes to YouTube, to find the video.
- The command models, the wake word and reading the TV's screen all run on the phone. Homie has no server and no account.

## Known limits

- It misunderstands sometimes, and the smart model gets facts wrong.
- "Hey Homie" is weak from across a room.
- Reading the screen works for Latin letters, not Telugu script yet.
- The YouTube lookup uses an unofficial address that YouTube could change.
- Without internet a small offline speech model takes over. It hears less well than Google's.

## How it works

```
"Hey Homie" -> speech to text -> command model -> steps -> TV over ADB
 sherpa-onnx    Google speech     Qwen3.5-0.8B              presses keys, opens apps,
                                  (trained for TV)          reads the screen
                                       |
                             questions, vague wishes
                                       v
                                 Qwen3.5-2B
```

On our own 199 test sentences the command model gets 185 right, and 60 of the 63 messiest ones.

## Build it yourself

The app is built with GitHub Actions: fork the repo, add the secrets `KEYSTORE_B64` (a PKCS12 key with alias `homie`, in base64) and `KEYSTORE_PASS`, and run **Build app**. `train/` holds the scripts that make the training sentences and train the command model.

## Built with

[llama.cpp](https://github.com/ggml-org/llama.cpp), [Qwen3.5](https://huggingface.co/Qwen), [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx), [Cactus](https://github.com/cactus-compute/cactus), [Shruti Telugu](https://huggingface.co/udgamlabs/shruti-telugu), [ML Kit](https://developers.google.com/ml-kit), [adblib](https://github.com/tananaev/adblib).

Homie TV is not affiliated with Google, YouTube, JioTV or any TV maker.
