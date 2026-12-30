# Parakeetype SV+EN

Offline Swedish and English voice typing for Android. Use **Pianissimo** for Swedish and **Parakeet Ultra** for English, or let the keyboard choose once per recording. You can keep your usual typing keyboard and switch to this one when you want to dictate.

**Experimental community fork** of [theScrabi/Parakeetype](https://github.com/theScrabi/Parakeetype), based on [71465d7](https://github.com/theScrabi/Parakeetype/tree/71465d7f7150308b9deb5de5392485c415f08b5e). This repository provides source and build instructions. Model weights stay with their publishers. The [local build](BUILDING.md) downloads and verifies them on your computer, then embeds them in your own APK.

## Choosing a language

| Keyboard setting | What happens |
| --- | --- |
| Swedish | Loads Klang AI's Swedish fine-tune directly. Useful for short Swedish messages. |
| English | Loads Moondream's multilingual Parakeet Ultra directly. |
| Auto | Transcribes the opening audio with Ultra and checks the words, Swedish letters and available Android language hints. If Swedish is selected, Pianissimo processes the recording from the beginning. |
| Follow keyboard or app | Uses an available Swedish or English language hint. Falls back to Auto when neither is available. |

Auto makes one choice per recording. A short name, a loanword or a sentence that switches languages can confuse it. Select a language manually when the first words are ambiguous.

## Using the keyboard

1. [Build and install](BUILDING.md) on an ARM64 Android 12 or newer device. Open **Parakeetype SV+EN** and let it prepare the models. Allow microphone access and enable the keyboard in Android settings.
2. Open a text field and use Android's keyboard picker to select Parakeetype SV+EN. Choose a language while the microphone is idle.
3. Hold the talk button, dictate and release it to finish. The first preview needs about four seconds of audio plus processing time. Short recordings may show only the final text.

An optional Android speech recognition service is included for apps that support it. This fork uses the application ID `org.schabi.parakeetype.sven` so it can coexist with upstream.

By default, the app uses two CPU threads and releases the models after dictation. Enable **Keep Model Loaded** in speech settings to retain the last model. To reduce switching delays further, also enable **Keep both models ready** in **Swedish and English**. This uses more memory. The same screen lets you choose one to four CPU threads.

## Model sources and attribution

| Component | Files used by the build | License |
| --- | --- | --- |
| [Klang AI Pianissimo Swedish](https://huggingface.co/KlangAI/pianissimo-sv) | [Pinned ONNX INT8 export](https://huggingface.co/KlangAI/pianissimo-sv-onnx/tree/63730c6021234f26b9bbae9a07a04fec39e7a52e) with fused decoder and joiner | [CC BY 4.0](devtools/licenses/pianissimo-NOTICE.txt) |
| [Moondream Parakeet Ultra](https://huggingface.co/moondream/parakeet-ultra) | [mldecode INT8 conversion](https://huggingface.co/mldecode/parakeet-ultra-onnx-int8) packaged by [Parakeetype v0.6.0](https://github.com/theScrabi/Parakeetype/releases/tag/v0.6.0) | [CC BY 4.0](devtools/licenses/parakeet-ultra-NOTICE.txt) |
| [Silero VAD](https://github.com/snakers4/silero-vad) | Voice activity detector in the same upstream archive | [MIT](devtools/licenses/silero-vad-LICENSE.txt) |

Both speech models derive from [NVIDIA Parakeet TDT 0.6B v3](https://huggingface.co/nvidia/parakeet-tdt-0.6b-v3). See the [ten file checksums](model-checksums.txt) and [full notices](devtools/licenses). The source code is licensed under the [GNU GPL v3](LICENSE). The models have separate terms. Keep the corresponding source, licenses and attribution available if you redistribute a build.

## Privacy and limitations

Speech inference uses ONNX Runtime on the device. The app requests microphone access and omits the Android internet and network state permissions. The build computer contacts the model hosts. The keyboard inserts dictated text into the active app, which may store or transmit it. Local crash reports can contain dictated words. Review them before sharing.

Two synthetic clips were tested on a desktop JVM using manual selection, Auto and supplied language hints. All six sessions selected the expected model and produced previews and final text. In the Swedish sample, “Hej, jag heter Anna” became “Jag heter Hanna”. These tests do not establish accuracy on natural speech, battery use, typing latency or compatibility with a physical Pixel or GrapheneOS. See [testing](BUILDING.md#testing).

## Disclaimer

This independent, AI-assisted fork is experimental. It is unaffiliated with the upstream maintainers, the model authors, Google and GrapheneOS. None of them endorses or supports this fork. Please direct fork-specific feedback here and avoid including private transcripts. Review important dictation before sending or acting on it. The software is provided without warranty as described in the GPL.
