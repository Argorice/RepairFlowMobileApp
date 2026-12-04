@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)

package com.argorice.repairflow.feature.create

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.argorice.repairflow.LocalAppContainer
import com.argorice.repairflow.R
import com.argorice.repairflow.data.files.PickedFile
import com.argorice.repairflow.ui.components.DeviceTypes
import com.argorice.repairflow.ui.components.RfButton
import com.argorice.repairflow.ui.components.RfCard
import com.argorice.repairflow.ui.components.RfTextField
import com.argorice.repairflow.ui.components.SectionTitle
import com.argorice.repairflow.ui.components.readable
import com.argorice.repairflow.ui.shell.LocalScreenInsets
import com.argorice.repairflow.ui.theme.Rf

@Composable
fun CreateOrderScreen(onBack: () -> Unit, onCreated: (String) -> Unit) {
    val container = LocalAppContainer.current
    val vm: CreateOrderViewModel = viewModel { CreateOrderViewModel(container) }
    val state by vm.state.collectAsStateWithLifecycle()
    val c = Rf.colors

    Scaffold(
        containerColor = c.canvas,
        contentWindowInsets = LocalScreenInsets.current,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.create_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = c.canvas, titleContentColor = c.ink, navigationIconContentColor = c.ink),
            )
        },
        bottomBar = {
            Column(
                Modifier
                    .background(c.surface)
                    .windowInsetsPadding(LocalScreenInsets.current.only(WindowInsetsSides.Bottom).union(WindowInsets.ime)),
            ) {
                HorizontalDivider(color = c.line)
                RfButton(
                    text = stringResource(if (state.uploadingPhotos) R.string.create_uploading else R.string.create_submit),
                    onClick = { vm.submit(onCreated) },
                    loading = state.submitting,
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                )
            }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.readable(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(stringResource(R.string.create_subtitle), style = MaterialTheme.typography.bodyMedium, color = c.ink2)

                RfCard(Modifier.fillMaxWidth()) {
                    SectionTitle(stringResource(R.string.create_device_section))
                    Spacer(Modifier.height(12.dp))
                    DeviceGrid(selected = state.deviceType, onSelect = { code -> vm.update { it.copy(deviceType = code) } })
                    state.deviceError?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = c.danger.ink)
                    }
                    if (state.deviceType == OTHER_DEVICE) {
                        Spacer(Modifier.height(12.dp))
                        RfTextField(
                            value = state.otherType,
                            onValueChange = { v -> vm.update { it.copy(otherType = v) } },
                            label = stringResource(R.string.create_device_other),
                            placeholder = stringResource(R.string.create_device_other_placeholder),
                            error = state.otherError?.let { stringResource(it) },
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RfTextField(
                            value = state.brand,
                            onValueChange = { v -> vm.update { it.copy(brand = v) } },
                            label = stringResource(R.string.create_brand),
                            error = state.brandError?.let { stringResource(it) },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                            modifier = Modifier.weight(1f),
                        )
                        RfTextField(
                            value = state.model,
                            onValueChange = { v -> vm.update { it.copy(model = v) } },
                            label = stringResource(R.string.create_model),
                            error = state.modelError?.let { stringResource(it) },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    RfTextField(
                        value = state.serial,
                        onValueChange = { v -> vm.update { it.copy(serial = v) } },
                        label = stringResource(R.string.create_serial),
                        supporting = stringResource(R.string.optional),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Next),
                    )
                }

                RfCard(Modifier.fillMaxWidth()) {
                    SectionTitle(stringResource(R.string.create_problem_section))
                    Spacer(Modifier.height(12.dp))
                    RfTextField(
                        value = state.problem,
                        onValueChange = { v -> vm.update { it.copy(problem = v) } },
                        label = stringResource(R.string.create_problem_section),
                        placeholder = stringResource(R.string.create_problem_placeholder),
                        supporting = stringResource(R.string.create_problem_hint),
                        error = when {
                            state.problemEmpty -> stringResource(R.string.create_err_problem_empty)
                            state.problemShort -> pluralStringResource(R.plurals.create_err_problem_short, MIN_PROBLEM_LENGTH, MIN_PROBLEM_LENGTH)
                            else -> null
                        },
                        singleLine = false,
                        minLines = 4,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (state.urgent) c.danger.soft else c.surface2)
                            .clickable { vm.update { it.copy(urgent = !it.urgent) } }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.FlashOn, contentDescription = null, tint = if (state.urgent) c.danger.ink else c.ink3)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.create_urgent), style = MaterialTheme.typography.titleSmall, color = c.ink)
                            Text(stringResource(R.string.create_urgent_hint), style = MaterialTheme.typography.bodySmall, color = c.ink3)
                        }
                        Switch(
                            checked = state.urgent,
                            onCheckedChange = { checked -> vm.update { it.copy(urgent = checked) } },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = c.danger.solid,
                                checkedThumbColor = Color.White,
                                uncheckedTrackColor = c.surface3,
                                uncheckedBorderColor = c.lineStrong,
                                uncheckedThumbColor = c.ink3,
                            ),
                        )
                    }
                }

                RfCard(Modifier.fillMaxWidth()) {
                    SectionTitle(stringResource(R.string.create_photos_section))
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.create_photos_hint), style = MaterialTheme.typography.bodySmall, color = c.ink3)
                    Spacer(Modifier.height(12.dp))
                    PhotoPicker(state.photos, onAdd = vm::addPhotos, onRemove = vm::removePhoto)
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun DeviceGrid(selected: String?, onSelect: (String) -> Unit) {
    val options = DeviceTypes.codes + OTHER_DEVICE
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { code ->
                    DeviceChip(code, selected == code, onClick = { onSelect(code) }, modifier = Modifier.weight(1f))
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun DeviceChip(code: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Rf.colors
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) c.accentSoft else c.surface2)
            .border(1.dp, if (selected) c.accent else c.line, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            if (code == OTHER_DEVICE) Icons.Rounded.DevicesOther else DeviceTypes.icon(code),
            contentDescription = null,
            tint = if (selected) c.accentInk else c.ink2,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (code == OTHER_DEVICE) stringResource(R.string.device_unlisted) else stringResource(DeviceTypes.labelRes(code) ?: R.string.device_unlisted),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) c.accentInk else c.ink2,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun PhotoPicker(photos: List<PickedFile>, onAdd: (List<PickedFile>) -> Unit, onRemove: (PickedFile) -> Unit) {
    val container = LocalAppContainer.current
    val c = Rf.colors
    var cameraUri by rememberSaveable { mutableStateOf<android.net.Uri?>(null) }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val uri = cameraUri
        if (taken && uri != null) onAdd(listOf(container.files.describe(uri)))
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        onAdd(uris.map { container.files.describe(it) })
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(end = 4.dp)) {
        item {
            AddTile(Icons.Rounded.PhotoCamera, stringResource(R.string.files_camera)) {
                val uri = container.files.newCameraUri()
                cameraUri = uri
                camera.launch(uri)
            }
        }
        item {
            AddTile(Icons.Rounded.PhotoLibrary, stringResource(R.string.files_gallery)) {
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }
        items(photos, key = { it.uri.toString() }) { photo ->
            Box(Modifier.size(88.dp)) {
                AsyncImage(
                    model = photo.uri,
                    contentDescription = photo.name,
                    imageLoader = container.imageLoader,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(c.surface2),
                )
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable { onRemove(photo) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun AddTile(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    val c = Rf.colors
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .size(88.dp)
            .clip(shape)
            .background(c.accentSoft)
            .border(1.dp, c.accentLine, shape)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = c.accentInk)
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = c.accentInk)
    }
}
