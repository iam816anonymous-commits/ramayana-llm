package com.example.domain.catalog

import com.example.domain.model.AdrRecord
import com.example.domain.model.RoadmapMilestone
import com.example.domain.model.TinyModelConfig
import com.example.domain.model.TrainingConfigSpec

object ArchitectureCatalog {

    val tinyBaseline = TinyModelConfig()

    val trainingSpecs = listOf(
        TrainingConfigSpec(
            id = "pretrain_smoke",
            name = "ramayana_pretrain_smoke",
            stage = "causal_pretraining",
            seed = 1234,
            maxSteps = 100,
            batchSizeSequences = 2,
            learningRate = "3e-4 (placeholder)",
            optimizer = "AdamW (weight_decay=0.01, grad_clip=1.0)",
            notes = "Smoke-test placeholder from configs/training/pretrain-smoke.yaml. Uses Kanda/Sarga split manifests."
        ),
        TrainingConfigSpec(
            id = "task_training",
            name = "ramayana_task_training",
            stage = "supervised_task_training",
            seed = 1234,
            maxSteps = 100,
            batchSizeSequences = 2,
            learningRate = "5e-5 (placeholder)",
            optimizer = "AdamW (evidence-conditioned)",
            notes = "Evidence packet required in input; evaluates abstention, citation format, and claim support."
        )
    )

    val milestones = listOf(
        RoadmapMilestone("M0", "Foundation", "Governance, schemas, source registry & setup", "Active"),
        RoadmapMilestone("M1", "Data", "Reproducible NFC corpus builder & Sarga splits", "Implemented"),
        RoadmapMilestone("M2", "Tokenizer", "Reversible, Devanagari/IAST-aware tokenizer", "Planned"),
        RoadmapMilestone("M3", "Model", "Tested random-init decoder-only Transformer", "Config Ready"),
        RoadmapMilestone("M4", "Pretraining", "Measured causal LM baseline without leakage", "Planned"),
        RoadmapMilestone("M5", "Knowledge", "Exact lookup & lexical retrieval engine", "Implemented"),
        RoadmapMilestone("M6", "Task Behavior", "Evidence-conditioned grounded QA training set", "Planned"),
        RoadmapMilestone("M7", "Answer Engine", "Citation validation & strict abstention", "Implemented"),
        RoadmapMilestone("M8", "API", "Stable /v1 contract & health/search/answer", "Contract Ready"),
        RoadmapMilestone("M9", "App Integration", "Android workbench & graceful offline mode", "Active"),
        RoadmapMilestone("M10", "Offline Model", "Measured mobile quantized deployment", "Future")
    )

    val adrs = listOf(
        AdrRecord("ADR-001", "Train from random initialization", "Build a small decoder-only Transformer with randomly initialized weights; no pretrained foundation weights.", "Own the architecture and learned parameters for this narrow domain."),
        AdrRecord("ADR-002", "Separate model from knowledge engine", "Keep Transformer, corpus store, retrieval, evidence assembly, and API distinct.", "Exact scripture retrieval must work independently of model memory."),
        AdrRecord("ADR-003", "Source editions retain independent identities", "Every record is edition-qualified; cross-edition links are explicit.", "Recensions have different verse counts and readings."),
        AdrRecord("ADR-004", "Portable local-first developer workflow", "Avoid heavy external runtime dependencies in early phases.", "Keep core inspection and retrieval runnable locally."),
        AdrRecord("ADR-005", "Retrieval before answer generation", "Retrieve evidence first; model sees a bounded packet and cannot invent citations.", "Grounding and traceability take priority over fluency."),
        AdrRecord("ADR-006", "Small baseline before scale", "Start tiny (~10M exploratory range) and measure before scaling.", "Scale cannot fix uncurated or rights-unclear data."),
        AdrRecord("ADR-007", "Borrow methods, not weights", "Use OLMo-core, Pythia, SmolLM, TinyStories methodology without importing weights.", "Single-process transparency and reproducible checkpoints."),
        AdrRecord("ADR-008", "Benchmark before scale", "Profile approved corpus and hardware before locking hyperparameters.", "Initial YAML values are smoke-test placeholders."),
        AdrRecord("ADR-009", "Separate pretraining from task training", "Run causal pretraining first, then reviewed evidence-conditioned task training.", "Continuation and grounded QA are distinct objectives."),
        AdrRecord("ADR-010", "Gated continual updates only", "New sources enter via rights review, replay, and regression checks—never online chat updates.", "Prevents catastrophic forgetting and ungrounded drift.")
    )
}
