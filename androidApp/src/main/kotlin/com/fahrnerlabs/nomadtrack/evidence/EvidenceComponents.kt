package com.fahrnerlabs.nomadtrack.evidence

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.fahrnerlabs.nomadtrack.ui.components.ConfirmDangerDialog
import com.fahrnerlabs.nomadtrack.ui.util.formatFullDateTime
import com.fahrnerlabs.nomadtrack.util.openWithViewer
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_delete
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_delete_evidence
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_delete_evidence_body
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_delete_evidence_title
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_pdf_thumbnail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.time.Instant


@Composable
fun EvidenceRow(
    typeLabel: String,
    createdAt: Instant,
    file: File,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        EvidenceThumbnail(file)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = typeLabel,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            val extension = file.extension.uppercase().ifBlank { "FILE" }
            val timestamp = formatFullDateTime(createdAt.toEpochMilliseconds())
            Text(
                text = "$extension · $timestamp",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // Deletion confirms first (review §6.1.1): evidence is the app's core
        // value and used to be the only data deletable with a single mis-tap.
        var confirmDelete by remember { mutableStateOf(false) }
        IconButton(onClick = { confirmDelete = true }) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = stringResource(Res.string.staydetail_delete_evidence),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (confirmDelete) {
            ConfirmDangerDialog(
                title = stringResource(Res.string.staydetail_delete_evidence_title),
                body = stringResource(Res.string.staydetail_delete_evidence_body),
                confirmLabel = stringResource(Res.string.staydetail_delete),
                onConfirm = { confirmDelete = false; onDelete() },
                onDismiss = { confirmDelete = false },
            )
        }
    }
}

@Composable
fun EvidenceThumbnail(file: File, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(8.dp)
    val box = modifier
        .size(56.dp)
        .clip(shape)
        .background(MaterialTheme.colorScheme.surfaceVariant)
    if (file.extension.equals("pdf", ignoreCase = true)) {
        Box(modifier = box, contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.PictureAsPdf,
                contentDescription = stringResource(Res.string.staydetail_pdf_thumbnail),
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
        Image(
            bitmap = current,
            contentDescription = null,
            modifier = box,
            contentScale = ContentScale.Crop,
        )
    }
}

/**
 * Launch the user's default viewer for an attached evidence file. The FileProvider
 * configured at `${packageName}.fileprovider` is required for this to find the file
 * (filesDir is otherwise app-private).
 */
fun openEvidence(context: Context, file: File) = openWithViewer(context, file)
