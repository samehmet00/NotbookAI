# NotebookIA product scope

## Product goal

Build a free, tablet-first Android PDF and note-taking app. Keep documents editable, usable offline, portable, and private by default. Landscape, split-screen, active stylus input, and large-screen layouts are primary use cases.

## Product capabilities

### PDF and hybrid workspace

- Open PDFs through Android's system document picker without broad storage access.
- Preserve the source PDF and store editable annotations separately in a versioned `.ntx` project.
- Attach an expandable, effectively unbounded note canvas to each PDF page; support pan and zoom without tying saved coordinates to screen pixels.
- Export a standard PDF with selected visible annotations rendered into it.
- Support page navigation, PDF outline, text search when the PDF has a text layer, and a clear indication when a PDF is scanned and needs OCR.

### Ink and editing

- Use AndroidX Ink wet-ink input and dry-ink rendering. Capture pressure, tilt, orientation, and timestamps when the device supplies them.
- Provide pen, highlighter, whole-stroke and partial vector erasing, lasso selection, shape correction, undo, and redo.
- Treat palm rejection as a device and OS capability that the app must handle and validate on real hardware; do not claim identical behavior on every tablet.
- Store strokes as vector input and brush metadata, never as a flattened screenshot for the editable source.

### Layers, history, and links

- Separate PDF content, user notes, AI-generated diagram content, and review marks into toggleable and lockable layers.
- Record stroke timing and edit events so a later timeline can replay work without replacing the current document state.
- Link a source region on a PDF page to a target note or vector element. Keep stable IDs and reciprocal references so backlinks and a relationship graph can be added.
- Offer a small linked-region preview and a graph view in a later release.

### AI

- Keep separate, replaceable providers for on-device handwriting/shape recognition, on-device summarization, and external AI services.
- Use confirmed handwriting recognition as input to search and summarization; combine it with extracted PDF text only after the user chooses the page or selection.
- Let external providers propose drawings through a versioned JSON vector-command schema. Validate bounds, types, text size, and item count; preview the result; require explicit apply; and provide one-step undo.
- Make external sharing opt-in per request. Never include a developer-owned provider key in the app. A user can configure their own provider key after a secure storage and deletion flow exists.
- Keep local AI inference independent from network access after required model files are available. Show the model download size and let users install/remove optional models.

## Release sequence

1. **Current first slice:** real AndroidX Ink pressure-pen surface with color selection. This proves the rendering/input path only; strokes are currently in memory.
2. **Document foundation:** versioned `.ntx` data model, atomic autosave/recovery, stroke serialization, undo/redo, local library, and PDF source handling.
3. **PDF workspace:** PDF rendering/navigation, page-attached expandable canvas, annotation visibility, and PDF export.
4. **Editing and study tools:** highlighter, vector erasers, lasso, shape correction, layers, history playback, and two-way links, staged behind stable document storage.
5. **AI release slices:** searchable handwriting and shape recognition first; then local summaries; then optional external providers and validated vector tool calls. Formula-to-LaTeX and step-by-step solving require a separate accuracy and licensing review.

## Safety and quality requirements

- Do not mutate the imported source PDF when saving an `.ntx` project.
- Version the project format and reject malformed input safely; use atomic writes and recovery checkpoints.
- Keep private document content and API keys out of logs, analytics, and crash reports.
- Use explicit user action before sending document content outside the device.
- Test stylus pressure, tilt, palm cancellation, split-screen sizing, and memory use on physical target tablets before claiming support.
- Keep licenses and attribution for app dependencies, datasets, and shipped model weights in a release inventory.
