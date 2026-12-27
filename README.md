# Homie TV

Talk to your Android TV from your phone, like a phone call. Say "Hey Homie", then keep talking: "open YouTube", "play Doraemon", "the second one", "sound penchu". It understands messy English, Telugu and a mix of both.

The models that understand you run on the phone itself.

<p>
  <img src="pictures/home.png" width="250" alt="Homie's main screen: a remote, the mic button and the Hey Homie switch">
  <img src="pictures/call.png" width="250" alt="In a call: a red button and the words Go on, I'm listening">
  <img src="pictures/type.png" width="250" alt="Typing a command instead of speaking">
</p>

*The main screen, in a call, and typing a command.*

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
| Share > Homie TV, in the YouTube app | Plays that video on the TV |
| "sound penchu", "సౌండ్ తగ్గించు" | Volume up, volume down |
| "bye" | Ends the call |

**Channel numbers** differ per provider. The app comes with a few for JioTV+. Change them in settings, one per line: `zee telugu=1404`. When you open a JioTV+ channel by number, Homie reads its name from the screen and adds it to the list.

## Control it from anywhere with Telegram (optional)

1. In Telegram, open **@BotFather**, send `/newbot` and copy the token it gives you. Use a new bot, not one another app already uses.
2. In Homie open settings, paste the token under **Telegram bot token** and tap Save. Allow Homie to run in the background when Android asks.
3. Homie shows a 6-digit code. Send it to your bot. Now that account is linked.
4. Write commands to the bot: "open jiotv and play 1404". It answers when it is done. Send a YouTube link and that video plays on the TV.

The phone with Homie must stay on, online and connected to the TV. Accounts that are not linked get no control. You can tick **Any Telegram account can control the TV** instead, but then anyone who finds your bot can use your TV.

The token is stored only on your phone. Never put it in code or share it, because it controls your bot.

## What leaves the phone

- **Your voice, while Homie listens to a command,** goes to Android's speech service on the phone, usually Google's.
- **What you ask to play on YouTube** goes to YouTube, to find the video.
- **Homie remembers the last 20 messages with each person,** only on the phone. Say "forget our chat" to clear them.
- **If you set up the Telegram bot,** Telegram sees what you write to it and Homie's answers.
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

## The models

| Job | Model | Size | Runs on |
|---|---|---|---|
| Turns your words into TV steps | **Homie command model**: [Qwen3.5-0.8B](https://huggingface.co/Qwen/Qwen3.5-0.8B), trained for this app, Q8_0 GGUF | 812 MB | Phone |
| Questions, "play something", finding another way when stuck | [Qwen3.5-2B](https://huggingface.co/unsloth/Qwen3.5-2B-GGUF), Q4_0 GGUF, not trained further | 1.2 GB | Phone |
| Hears "Hey Homie" | [sherpa-onnx keyword spotter](https://github.com/k2-fsa/sherpa-onnx), zh-en 3M zipformer | In the app | Phone |
| Speech to text | The phone's speech service, usually Google's | - | Google |
| Speech to text without internet | [Shruti Telugu](https://huggingface.co/udgamlabs/shruti-telugu) | 30 MB | Phone |
| Reads the TV screen | [ML Kit text recognition](https://developers.google.com/ml-kit/vision/text-recognition/v2), Latin letters | In the app | Phone |

**Speed on a Mi 10:** about 1 to 2 seconds to understand a normal command, about 3 seconds for the bigger model once it is loaded. Short replies like "left" or "second one" need no model at all.

**How the command model was trained:** a LoRA on Qwen3.5-0.8B, in several rounds on a free Google Colab GPU. The last round used 15,500 made-up commands in English, Telugu and a mix, with spelling mistakes and speech-to-text errors. The scripts in `train/` make those sentences. It answers in small steps like this:

```
"open jio tv and play 1433"  ->  [{"do":"open","app":"jiotv"}, {"do":"channel","number":1433}]
```

**How good it is**, on our own test sentences:

| Test | Before the last round | Now |
|---|---|---|
| Round 1 commands | 90 of 95 | 88 of 95 |
| Round 2 commands | 37 of 41 | 37 of 41 |
| Very messy commands | 28 of 63 | 60 of 63 |

## Build it yourself

The app is built with GitHub Actions: fork the repo, add the secrets `KEYSTORE_B64` (a PKCS12 key with alias `homie`, in base64) and `KEYSTORE_PASS`, and run **Build app**. `train/` holds the scripts that make the training sentences and train the command model.

## Built with

[llama.cpp](https://github.com/ggml-org/llama.cpp), [Qwen3.5](https://huggingface.co/Qwen), [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx), [Cactus](https://github.com/cactus-compute/cactus), [Shruti Telugu](https://huggingface.co/udgamlabs/shruti-telugu), [ML Kit](https://developers.google.com/ml-kit), [adblib](https://github.com/tananaev/adblib).

Homie TV is not affiliated with Google, YouTube, JioTV or any TV maker.

## Licence

[Apache 2.0](LICENSE). The models and libraries keep their own licences.
