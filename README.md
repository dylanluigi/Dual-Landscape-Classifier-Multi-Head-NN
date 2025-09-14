# Dual Landscape Classifier — Multi-Head NN (JavaFX + MVC)

A compact, teaching-oriented Java 23 + JavaFX app that **classifies a photo along two axes at once**:
**(1) Land-cover type** (5 classes) and **(2) Time-of-day** (3 classes). It uses a **multi-head MLP** with a shared backbone, a clean **MVC** architecture, **async processing** with `CompletableFuture`/thread pools, and **model persistence** for reuse.&#x20;

> Built for coursework; the (Catalan) report details the design, feature extraction, training tricks, and event-driven UI.&#x20;

---

## Features

* **Dual-task, multi-head model**
  Shared MLP backbone (**128 → 64**, ReLU, **dropout p=0.5**) that **splits into two softmax heads** (5 land-cover classes, 3 time-of-day classes). Combined loss = sum of both cross-entropies.&#x20;
* **Two feature extractors (choose based on speed vs. detail)**

  * **HSV histogram (256 bins):** 32×4×2 discretization of H/S/V → rich color distribution.
  * **Basic 9-color distribution:** white/black + 7 chromatic buckets → ultra-fast, interpretable.
    Concatenated into a **265-dim input vector**.&#x20;
* **JavaFX GUI (responsive & informative)**
  Load/preview images, kick off **training/inference**, see **HSV breakdown**, progress bars, and status notifications in real time.&#x20;
* **Async & concurrent**
  Non-blocking UI via `CompletableFuture` and a managed `ExecutorService`; `Platform.runLater` marshals updates to the JavaFX thread.&#x20;
* **Training quality of life**
  Data augmentation (rotations, flips, light/contrast tweaks), **L2 weight decay**, **dropout**, **dual-head early stopping**, and **validation split / cross-validation**.&#x20;
* **Model persistence**
  Save/load architecture, weights, training config, and feature-type metadata.&#x20;

---

## Architecture (MVC + events)

```
View (JavaFX)
  └─ ImageView        ← panels, controls, HSV visualizer, progress
        ↑ UI-safe updates via NotificationService
Controller
  └─ ImageController  ← validates inputs, orchestrates tasks, handles errors
        ↑ subscribes to notifications
        ↓ dispatches background work (CompletableFuture + ExecutorService)
Model
  ├─ ImageModel             ← data flow, training/inference, persistence
  ├─ FeatureExtractors      ← HSVHistogram256, Basic9Color
  ├─ NeuralNetworkWrapper   ← configures/trains MultiHeadNetwork
  └─ MultiHeadNetwork       ← backbone 128→64 + two softmax heads (5 & 3)
Infra
  ├─ NotificationService / Impl  ← pub/sub, thread-safe
  └─ Concurrency utils (Platform.runLater, etc.)
```

Thread-safety uses concurrent collections; GUI updates are funneled onto the JavaFX Application Thread.&#x20;

---

## Learning setup

* **Input:** 265-D vector = HSV-256 + Basic-9 (each normalized to sum to 1).&#x20;
* **Backbone:** Dense(128) → ReLU → **Dropout 0.5** → Dense(64) → ReLU.&#x20;
* **Heads:** Dense(5)+Softmax (land-cover), Dense(3)+Softmax (time-of-day); **loss = L₁+L₂**.&#x20;
* **Training tricks:** augmentation, mini-batch SGD (with momentum), LR scheduling, **L2**, **early stopping (dual-head)**, k-fold CV on a **small dataset (\~181 images)**.&#x20;

---

## Concurrency model

* Long operations run off the UI using **`CompletableFuture`** and an **`ExecutorService`**;
* **Publish/subscribe notifications** keep View and Model decoupled;
* **`Platform.runLater`** ensures safe UI updates.&#x20;

---


## Key components (what they do)

| Component                   | Role                                                                                           |
| --------------------------- | ---------------------------------------------------------------------------------------------- |
| `ImageModel`                | Facade for image I/O, preprocessing, feature extraction, training/inference, and persistence.  |
| `ImageView`                 | JavaFX UI: controls, previews, HSV analysis panel, progress bars.                              |
| `ImageController`           | Mediates View↔Model; validates params; launches async tasks; handles errors.                   |
| `FeatureExtractors`         | `HSVHistogram256` and `Basic9Color` implementations (normalized).                              |
| `NeuralNetworkWrapper`      | Config presets, training loop, callbacks; hides backprop details of `MultiHeadNetwork`.        |
| `MultiHeadNetwork`          | Backbone (128→64, ReLU, Dropout 0.5) + two softmax heads (5 & 3).                              |
| `NotificationService(Impl)` | Thread-safe pub/sub with concurrent collections; UI handoff via `Platform.runLater`.           |

---

## Further reading

* Project report (Catalan): multi-task design, feature engineering, concurrency, training policies, and event-driven UI.&#x20;

---

## License

Report text is **CC BY 4.0**. Consider adding an OSS license (e.g., **MIT**) for the **code**, while referencing CC BY for the documentation.&#x20;

---

## Credits

**Dylan Canning Garcia** and collaborators (see report). Thanks to course staff for guidance and review.&#x20;

---

### Citation (if you use this in teaching/research)

> Canning Garcia, D., et al. *Dual Landscape Classifier — Multi-Head NN (JavaFX + MVC).* Project code and report, 2025.&#x20;

