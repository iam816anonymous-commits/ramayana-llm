package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.catalog.ArchitectureCatalog
import com.example.ui.MainUiState
import com.example.ui.components.StatusPill
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModelLabScreen(
    state: MainUiState,
    onUpdateModelConfig: (dModel: Int, nLayers: Int, nHeads: Int, vocabSize: Int, tieEmbeddings: Boolean) -> Unit,
    onResetModelConfig: () -> Unit,
    onApiHostChange: (String) -> Unit,
    onApiPortChange: (String) -> Unit,
    onProbeRemoteHealth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cfg = state.modelConfig
    val breakdown = state.parameterBreakdown
    val numFmt = NumberFormat.getIntegerInstance(Locale.US)

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            ) {
                Text(
                    text = "Model Lab & Architecture",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Interactive specifications from configs/model/tiny-baseline.yaml, training smoke configs, /v1 API contract, and ADRs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Tiny Baseline Parameter Estimator
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth().testTag("model_calculator_card")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text(cfg.name, style = MaterialTheme.typography.titleMedium)
                            }
                            StatusPill(
                                label = "pretrained: null",
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Text(
                                    text = "${numFmt.format(breakdown.totalParams)} parameters",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "FP32 weights: %.2f MiB · BF16 weights: %.2f MiB · ctx=%d · d_ff=%d",
                                        breakdown.fp32MemoryMb,
                                        breakdown.bf16MemoryMb,
                                        cfg.contextLength,
                                        cfg.dFf
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text("d_model", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(128, 256, 384, 512).forEach { dim ->
                                FilterChip(
                                    selected = cfg.dModel == dim,
                                    onClick = {
                                        onUpdateModelConfig(dim, cfg.nLayers, cfg.nHeads, cfg.vocabSize, cfg.tieEmbeddings)
                                    },
                                    label = { Text(dim.toString()) },
                                    modifier = Modifier.testTag("dmodel_chip_$dim")
                                )
                            }
                        }

                        Text("n_layers", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 4, 6, 8).forEach { layers ->
                                FilterChip(
                                    selected = cfg.nLayers == layers,
                                    onClick = {
                                        onUpdateModelConfig(cfg.dModel, layers, cfg.nHeads, cfg.vocabSize, cfg.tieEmbeddings)
                                    },
                                    label = { Text("$layers layers") },
                                    modifier = Modifier.testTag("nlayers_chip_$layers")
                                )
                            }
                        }

                        Text("vocab_size", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2048, 4096, 8192).forEach { vocab ->
                                FilterChip(
                                    selected = cfg.vocabSize == vocab,
                                    onClick = {
                                        onUpdateModelConfig(cfg.dModel, cfg.nLayers, cfg.nHeads, vocab, cfg.tieEmbeddings)
                                    },
                                    label = { Text(vocab.toString()) },
                                    modifier = Modifier.testTag("vocab_chip_$vocab")
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Tie token embeddings & LM head", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = cfg.tieEmbeddings,
                                onCheckedChange = { tied ->
                                    onUpdateModelConfig(cfg.dModel, cfg.nLayers, cfg.nHeads, cfg.vocabSize, tied)
                                },
                                modifier = Modifier.testTag("tie_embeddings_switch")
                            )
                        }

                        OutlinedButton(
                            onClick = onResetModelConfig,
                            modifier = Modifier.testTag("reset_model_config_button")
                        ) {
                            Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reset to tiny-baseline.yaml")
                        }
                    }
                }

                // Training Smoke Configs
                ArchitectureCatalog.trainingSpecs.forEach { spec ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(spec.name, style = MaterialTheme.typography.titleMedium)
                                StatusPill(
                                    label = spec.stage,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Text(
                                text = "steps=${spec.maxSteps} · batch=${spec.batchSizeSequences} · lr=${spec.learningRate} · seed=${spec.seed}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(spec.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // API Contract & Optional Remote /v1/health Probe
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("API Contract v1 & Optional Server Probe", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "Configure optional RAMAYANA_API_HOST / PORT to test a running FastAPI /v1/health endpoint. The app remains fully usable offline.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = state.apiHost,
                                onValueChange = onApiHostChange,
                                label = { Text("API Host") },
                                placeholder = { Text("10.0.2.2") },
                                singleLine = true,
                                modifier = Modifier.weight(2f).testTag("api_host_input")
                            )
                            OutlinedTextField(
                                value = state.apiPort,
                                onValueChange = onApiPortChange,
                                label = { Text("Port") },
                                placeholder = { Text("8000") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("api_port_input")
                            )
                        }
                        Button(
                            onClick = onProbeRemoteHealth,
                            enabled = !state.isCheckingRemoteHealth,
                            modifier = Modifier.fillMaxWidth().testTag("probe_health_button")
                        ) {
                            Text(if (state.isCheckingRemoteHealth) "Probing /v1/health…" else "Probe GET /v1/health")
                        }
                        state.remoteHealthStatus?.let { health ->
                            Text(
                                text = "Connected: status=${health.status}, api=v${health.apiVersion}, modelLoaded=${health.model.loaded}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        state.remoteHealthError?.let { err ->
                            Text(
                                text = "Remote probe: $err",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Text("Milestone Roadmap (M0–M10)", style = MaterialTheme.typography.titleLarge)
            }
        }

        items(ArchitectureCatalog.milestones, key = { it.code }) { m ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${m.code} · ${m.title}", style = MaterialTheme.typography.titleMedium)
                        Text(m.gate, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    StatusPill(
                        label = m.status,
                        containerColor = if (m.status == "Implemented" || m.status == "Active") {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = if (m.status == "Implemented" || m.status == "Active") {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.padding(top = 8.dp))
                Text("Architecture Decision Records", style = MaterialTheme.typography.titleLarge)
            }
        }

        items(ArchitectureCatalog.adrs, key = { it.id }) { adr ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Text("${adr.id} · ${adr.title}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text(adr.decision, style = MaterialTheme.typography.bodyMedium)
                    Text("Reason: ${adr.reason}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
