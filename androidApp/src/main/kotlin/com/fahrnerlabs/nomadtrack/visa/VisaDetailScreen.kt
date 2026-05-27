package com.fahrnerlabs.nomadtrack.visa

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidence
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.ui.util.displayLabel
import com.fahrnerlabs.nomadtrack.viewmodel.VisaDetailViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val visaDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)
private val evidenceTimeFormat = SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.US)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisaDetailScreen(
    visaId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val viewModel: VisaDetailViewModel = koinViewModel(parameters = { parametersOf(visaId) })
    val visa by viewModel.visa.collectAsState()
    val evidence by viewModel.evidence.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val deleted by viewModel.deleted.collectAsState()

    var showDeleteConfirm by remember { mutableStateOf(false) }

    val context = LocalContext.current

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let(viewModel::addEvidence) }

    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(viewModel::addEvidence) }

    LaunchedEffect(deleted) { if (deleted) onBack() }

    Scaffold(
        modifier = modifier.padding(contentPadding),
        topBar = {
            TopAppBar(
                title = { Text("Visa") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onEdit(visaId) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit")
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete")
                    }
                },
            )
        },
    ) { innerPadding ->
        val current = visa
        if (current == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { Text("Loading…") }
            return@Scaffold
        }
        VisaBody(
            visa = current,
            evidence = evidence,
            busy = busy,
            fileStore = viewModel.fileStore(),
            onAddPhotoClick = {
                photoLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onAddDocumentClick = {
                documentLauncher.launch(arrayOf("application/pdf"))
            },
            onOpenEvidence = { file -> openEvidence(context, file) },
            onDeleteEvidence = viewModel::removeEvidence,
            padding = innerPadding,
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete visa?") },
            text = { Text("This visa record and any attached evidence will be removed. Continue?") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.delete()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun VisaBody(
    visa: Visa,
    evidence: List<VisaEvidence>,
    busy: Boolean,
    fileStore: EvidenceFileStore,
    onAddPhotoClick: () -> Unit,
    onAddDocumentClick: () -> Unit,
    onOpenEvidence: (File) -> Unit,
    onDeleteEvidence: (VisaEvidence) -> Unit,
    padding: PaddingValues,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        HeaderCard(visa)
        Spacer(Modifier.height(12.dp))
        DetailRow("Type", visa.type.displayLabel())
        visa.documentNumber?.let { DetailRow("Document #", it) }
        visa.issuedAt?.let { DetailRow("Issued", visaDateFormat.format(Date(it.toEpochMilliseconds()))) }
        DetailRow("Valid from", visaDateFormat.format(Date(visa.validFrom.toEpochMilliseconds())))
        DetailRow("Valid until", visaDateFormat.format(Date(visa.validUntil.toEpochMilliseconds())))
        visa.maxStayDays?.let { DetailRow("Max stay", "$it days per entry") }
        DetailRow("Entries", if (visa.multiEntry) "Multi-entry" else "Single-entry")
        visa.notes?.let {
            Spacer(Modifier.height(12.dp))
            Text("Notes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = "Evidence (${evidence.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(enabled = !busy, onClick = onAddPhotoClick, modifier = Modifier.weight(1f)) {
                Text(if (busy) "Adding…" else "Add photo")
            }
            Button(enabled = !busy, onClick = onAddDocumentClick, modifier = Modifier.weight(1f)) {
                Text("Add document")
            }
        }
        Spacer(Modifier.height(8.dp))
        if (evidence.isEmpty()) {
            Text(
                text = "No evidence yet. Attach a photo of the visa page or a PDF (e-visa, permit).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            evidence.forEach { item ->
                val file = fileStore.fileFor(item.filePath)
                EvidenceRow(
                    evidence = item,
                    file = file,
                    onClick = { onOpenEvidence(file) },
                    onDelete = { onDeleteEvidence(item) },
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun EvidenceRow(
    evidence: VisaEvidence,
    file: File,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Thumbnail(file)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${evidence.type.name.replace('_', ' ')} · ${file.extension.uppercase().ifBlank { "FILE" }}",
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = evidenceTimeFormat.format(Date(evidence.createdAt.toEpochMilliseconds())),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = FontFamily.Monospace,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = "Delete evidence")
        }
    }
}

@Composable
private fun Thumbnail(file: File) {
    val shape = RoundedCornerShape(8.dp)
    val box = Modifier
        .size(56.dp)
        .clip(shape)
        .background(MaterialTheme.colorScheme.surfaceVariant)
    if (file.extension.equals("pdf", ignoreCase = true)) {
        Box(modifier = box, contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.PictureAsPdf,
                contentDescription = "PDF document",
                modifier = Modifier.size(28.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    var bitmap by remember(file.absolutePath) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(file.absolutePath) {
        bitmap = withContext(Dispatchers.IO) {
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() else null
        }
    }
    val current = bitmap
    if (current == null) {
        Box(modifier = box)
    } else {
        androidx.compose.foundation.Image(
            bitmap = current,
            contentDescription = null,
            modifier = box,
            contentScale = ContentScale.Crop,
        )
    }
}

private fun openEvidence(context: Context, file: File) {
    if (!file.exists()) return
    val authority = "${context.packageName}.fileprovider"
    val uri = FileProvider.getUriForFile(context, authority, file)
    val mime = context.contentResolver.getType(uri) ?: "*/*"
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { context.startActivity(intent) }
}

@Composable
private fun HeaderCard(visa: Visa) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = countryCodeToFlag(visa.countryCode),
                style = MaterialTheme.typography.displayLarge,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${visa.countryCode} · ${CountryCatalog.nameFor(visa.countryCode)}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}
