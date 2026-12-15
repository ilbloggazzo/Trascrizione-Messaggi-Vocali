# Third-party notices / Licenze di terze parti

The MIT license in this repository covers its original application code only. Third-party components retain their own licenses and copyright notices.

- [whisper.cpp v1.7.6](https://github.com/ggml-org/whisper.cpp/tree/v1.7.6) — MIT; includes ggml. [Upstream license](https://github.com/ggml-org/whisper.cpp/blob/v1.7.6/LICENSE).
- [OpenAI Whisper](https://github.com/openai/whisper) — MIT, including model weights. [License](https://github.com/openai/whisper/blob/main/LICENSE).
- [Converted Whisper models](https://huggingface.co/ggerganov/whisper.cpp) — downloaded separately by the user; no weights in the repository or release APK.
- Experimental Vulkan build: [Vulkan-Headers v1.4.313](https://github.com/KhronosGroup/Vulkan-Headers/tree/v1.4.313), upstream licenses apply. Not included in the public CPU APK.
- Android SDK, NDK, Gradle and other build tools are acquired separately and subject to their own terms.

The release preparation script includes the original application license and the upstream whisper.cpp and Whisper license texts in the APK assets. It also checks for ggml's separate license in the pinned source archive if present.
