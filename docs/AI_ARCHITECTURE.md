# NotebookIA AI architecture

This document records the AI boundaries for the Android app and its separate model-training workflow.

## Runtime boundaries

- Keep on-device inference behind interfaces so shape recognition, handwriting recognition, and summarization can be replaced without coupling them to the drawing UI.
- Keep external AI providers behind a separate adapter. A request must be user initiated and show which page or selection will leave the device.
- Treat model output as untrusted input. Canvas commands must match a versioned allow-listed schema, stay within document bounds and size limits, appear in a preview, and require user confirmation. Each applied command must be undoable.
- Never place a developer-owned API key in the APK, source tree, logs, or `.ntx` documents. BYOK keys are user secrets; their storage and deletion flow must be designed before provider calls are implemented.

## Model pipeline

1. Keep original ink strokes as the source of truth.
2. Run handwriting or formula recognition on copied stroke data, then let the user correct uncertain text.
3. Build a summary input from selectable PDF text plus confirmed recognized handwriting. A language model cannot reliably summarize raw vector strokes without an upstream recognition step.
4. Keep shape recognition separate from language summarization. Shape recognition returns validated vector primitives; a language model may propose a diagram through the same validated canvas-command schema.

## Training data and licensing

- [Quick, Draw! data](https://github.com/googlecreativelab/quickdraw-dataset/blob/master/LICENSE) is published under CC BY 4.0. Keep attribution and a dataset manifest with every training run.
- Google's [MathWriting ink data](https://github.com/google-research/google-research/tree/master/mathwriting) is published under CC BY-NC-SA 4.0. Do not use it in a model intended for Play Store distribution until the project's intended use and model-distribution rights have been reviewed.
- Record the source, license, consent status, label format, and train/validation/test split for every added dataset. Keep contributors separated across splits to avoid testing on handwriting seen during training.
- Do not download datasets or commit weights/checkpoints until the chosen licenses and model packaging route are recorded.

## Training workstation

The reported workstation is a MacBook Pro with M2 Pro. [Apple MLX supports Apple silicon](https://github.com/ml-explore/mlx/blob/main/docs/src/install.rst), and [MLX-LM documents LoRA/QLoRA fine-tuning](https://github.com/ml-explore/mlx-lm/blob/main/mlx_lm/LORA.md) for several model families. This gives us a practical local experimentation path without NVIDIA/CUDA. The model size and training settings still depend on the Mac's unified-memory capacity; collect that value before installing training packages.

For a compact drawing classifier, we can start with a small PyTorch or TensorFlow model and evaluate a LiteRT export. For an on-device language model, first benchmark a supported pre-converted model on the actual tablet, then decide whether fine-tuning and conversion are worth the added model size and maintenance. Do not promise NPU acceleration or a fixed latency until measured on the target device.

## Information needed before the first AI setup

1. Exact Galaxy Tab S6 Lite variant/year, Android version, and available memory.
2. MacBook Pro unified memory and macOS version.
3. Confirmation that we should begin with license-cleared Quick, Draw! categories and newly collected/synthetic diagrams, while leaving MathWriting out until its license is reviewed.

Until these are known, no AI package installation or large dataset download is required.
