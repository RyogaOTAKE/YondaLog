package com.yondalog.ui.screen.book

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.yondalog.data.model.BookStatus
import com.yondalog.data.model.label
import com.yondalog.ui.screen.common.BarcodeScannerView

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun BookFormScreen(
    title: String,
    uiState: BookFormState,
    onBack: () -> Unit,
    onTitleChange: (String) -> Unit,
    onAuthorChange: (String) -> Unit,
    onPublishedYearChange: (String) -> Unit,
    onSourceUrlChange: (String) -> Unit,
    onIsbnChange: (String) -> Unit,
    onAsinChange: (String) -> Unit,
    onStatusChange: (BookStatus) -> Unit,
    onSave: () -> Unit,
    onFetchMetadata: () -> Unit,
    initialSourceUrl: String? = null
) {
    val context = LocalContext.current
    val showScanner = remember { mutableStateOf(false) }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showScanner.value = true
        }
    }

    LaunchedEffect(initialSourceUrl) {
        if (!initialSourceUrl.isNullOrBlank() && uiState.sourceUrl.isBlank()) {
            onSourceUrlChange(initialSourceUrl)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onSave, enabled = !uiState.isSaving) {
                        Icon(Icons.Default.Check, contentDescription = "保存")
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.error != null) {
                Text(uiState.error, color = MaterialTheme.colorScheme.error)
            }

            OutlinedTextField(
                value = uiState.title,
                onValueChange = onTitleChange,
                label = { Text("タイトル") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = uiState.author,
                onValueChange = onAuthorChange,
                label = { Text("著者") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = uiState.publishedYear,
                onValueChange = onPublishedYearChange,
                label = { Text("発行年") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = uiState.sourceUrl,
                onValueChange = onSourceUrlChange,
                label = { Text("共有URL") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = uiState.isbn,
                onValueChange = onIsbnChange,
                label = { Text("ISBN") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = uiState.asin,
                onValueChange = onAsinChange,
                label = { Text("ASIN") },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        showScanner.value = true
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                }
            ) {
                Text("ISBNをスキャン")
            }

            Button(
                onClick = onFetchMetadata,
                enabled = !uiState.isFetchingMetadata
            ) {
                Text(if (uiState.isFetchingMetadata) "取得中..." else "ISBN/ASIN/URLから取得")
            }

            StatusDropdown(selected = uiState.status, onSelected = onStatusChange)

            if (!uiState.metadataMessage.isNullOrBlank()) {
                Text(uiState.metadataMessage, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }

    if (showScanner.value) {
        AlertDialog(
            onDismissRequest = { showScanner.value = false },
            confirmButton = {
                TextButton(onClick = { showScanner.value = false }) {
                    Text("閉じる")
                }
            },
            title = { Text("ISBNスキャン") },
            text = {
                BarcodeScannerView(
                    onBarcodeScanned = { value ->
                        onIsbnChange(value)
                        onFetchMetadata()
                        showScanner.value = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatusDropdown(selected: BookStatus, onSelected: (BookStatus) -> Unit) {
    val expanded = remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded.value,
        onExpandedChange = { expanded.value = it }
    ) {
        OutlinedTextField(
            value = selected.label(),
            onValueChange = {},
            readOnly = true,
            label = { Text("ステータス") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded.value) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )
        ExposedDropdownMenu(
            expanded = expanded.value,
            onDismissRequest = { expanded.value = false }
        ) {
            BookStatus.values().forEach { status ->
                DropdownMenuItem(
                    text = { Text(status.label()) },
                    onClick = {
                        onSelected(status)
                        expanded.value = false
                    }
                )
            }
        }
    }
}
