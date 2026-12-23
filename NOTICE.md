# What YapScroll is built with

- **Speech files for English, German, French, Spanish, Italian, Portuguese, Dutch, Swedish, Turkish and Hebrew**: the community models of [Kroko ASR](https://huggingface.co/Banafo/Kroko-ASR) by Banafo, licensed under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/), in the form converted for sherpa-onnx by `csukuangfj` and `kouhxp` on Hugging Face.
- **Korean**: [the Korean streaming zipformer of k2-fsa](https://huggingface.co/k2-fsa/sherpa-onnx-streaming-zipformer-korean-2024-06-16), Apache License 2.0.
- **Chinese**: [the multi-zh-hans streaming zipformer of k2-fsa](https://huggingface.co/k2-fsa/sherpa-onnx-streaming-zipformer-multi-zh-hans-2023-12-12), Apache License 2.0.
- **Russian**: [Vosk](https://alphacephei.com/vosk/models) small Russian by Alpha Cephei, Apache License 2.0, converted for sherpa-onnx.
- **Arabic, Indonesian, Japanese, Thai and Vietnamese**: [PengChengStarling](https://huggingface.co/stdo/PengChengStarling), Apache License 2.0, converted for sherpa-onnx.

The files the app fetches are in this repository's release `models-1`, each under the license of its source named above. `tools/models.py` shows how each was made and how well it hears its language.

- **sherpa-onnx** by Xiaomi Corporation and contributors, [Apache License 2.0](https://github.com/k2-fsa/sherpa-onnx/blob/master/LICENSE), with ONNX Runtime by Microsoft (MIT).
- **AndroidX, Jetpack Compose, CameraX and Kotlin** (Apache License 2.0), and Google Play's billing and review libraries (Android Software Development Kit License).
- The recording in `reading.wav` (tests only) is a [LibriVox](https://archive.org/details/gettysburg_address4_librivox) reading of the Gettysburg Address, in the public domain.
- The recordings in `dutch.wav` (tests only) are six sentences of [FLEURS](https://huggingface.co/datasets/google/fleurs) by Google, licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), put one after another and made louder.
