package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import com.example.ui.icons.CameraAlt
import com.example.ui.icons.Cameraswitch
import com.example.ui.icons.ErrorOutline
import com.example.ui.icons.PhotoLibrary
import com.example.ui.icons.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.SampleFoodPhotographFactory
import com.example.domain.FullHealthProfile
import com.example.domain.NutrientKey
import com.example.domain.ScannerFailureReason
import com.example.domain.ScannerMode
import com.example.ui.NutritionHubState
import com.example.ui.NutritionViewModel
import com.example.ui.ScannerUiState
import com.example.ui.components.HudSystemWindow
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVitality
import com.example.ui.theme.SubtleViolet
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FoodScannerScreen(
    fullProfile: FullHealthProfile,
    hubState: NutritionHubState,
    scannerState: ScannerUiState,
    searchQuery: String,
    nutritionViewModel: NutritionViewModel,
    onNavigateToNutritionDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeMode by remember { mutableStateOf(ScannerMode.CAMERA) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraActivatedByUser by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var uploadedPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var barcodeInputText by remember { mutableStateOf("") }
    var showManualBarcodeFallbackDialog by remember { mutableStateOf(false) }

    LaunchedEffect(fullProfile) {
        nutritionViewModel.syncUserProfile(fullProfile)
    }

    // Request CAMERA permission ONLY after explicit user button click
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            cameraActivatedByUser = true
            nutritionViewModel.resetScannerState()
        } else {
            cameraActivatedByUser = false
            nutritionViewModel.onCameraPermissionDenied()
        }
    }

    // System Camera Capture fallback launcher (for desktop / emulators)
    val systemCameraBitmapLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { capturedBitmap: Bitmap? ->
        if (capturedBitmap != null) {
            val optimizedBitmap = com.example.core.HairPhotoStorage.downscaleBitmap(capturedBitmap)
            uploadedPreviewBitmap = optimizedBitmap
            nutritionViewModel.analyzeFoodBitmap(
                bitmap = optimizedBitmap,
                sourceMode = activeMode,
                preferBarcodeExtraction = (activeMode == ScannerMode.BARCODE)
            )
        }
    }

    // Zero-permission Android Photo Picker per Google Play Policy with 10MB + magic-byte validation
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            when (val result = com.example.core.HairPhotoStorage.validateAndDecodeUri(context, uri)) {
                is com.example.core.PhotoUploadValidationResult.Success -> {
                    uploadedPreviewBitmap = result.bitmap
                    nutritionViewModel.analyzeFoodBitmap(
                        bitmap = result.bitmap,
                        sourceMode = activeMode,
                        preferBarcodeExtraction = (activeMode == ScannerMode.BARCODE)
                    )
                }
                is com.example.core.PhotoUploadValidationResult.Rejected -> {
                    Log.w("FoodScannerScreen", "Rejected uploaded image: ${result.reason}")
                }
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 4 Scanner Mode Selector Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            FlowRow(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = activeMode == ScannerMode.CAMERA,
                    onClick = { activeMode = ScannerMode.CAMERA },
                    label = { Text("Camera AI", style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                    leadingIcon = { Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    modifier = Modifier.testTag("scanner_mode_camera")
                )
                FilterChip(
                    selected = activeMode == ScannerMode.IMAGE_UPLOAD,
                    onClick = { activeMode = ScannerMode.IMAGE_UPLOAD },
                    label = { Text("Photo Upload", style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                    leadingIcon = { Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    modifier = Modifier.testTag("scanner_mode_upload")
                )
                FilterChip(
                    selected = activeMode == ScannerMode.BARCODE,
                    onClick = { activeMode = ScannerMode.BARCODE },
                    label = { Text("Barcode", style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                    leadingIcon = { Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    modifier = Modifier.testTag("scanner_mode_barcode")
                )
                FilterChip(
                    selected = activeMode == ScannerMode.MANUAL_SEARCH,
                    onClick = { activeMode = ScannerMode.MANUAL_SEARCH },
                    label = { Text("Search", style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    modifier = Modifier.testTag("scanner_mode_manual")
                )
            }
        }

        // If a scan result is ready for review & confirmation, display the Result Confirmation screen
        when (val state = scannerState) {
            is ScannerUiState.ReviewResult -> {
                ScannerResultConfirmationView(
                    draft = state.draft,
                    fullProfile = fullProfile,
                    customCatalog = hubState.customRecipes.map { it.toCatalogItem() },
                    capturedBitmap = uploadedPreviewBitmap,
                    onUpdateDishName = { nutritionViewModel.updateScanDraftDishName(it) },
                    onUpdateMealSlot = { nutritionViewModel.updateScanDraftMealSlot(it) },
                    onUpdatePreparationMethod = { nutritionViewModel.updateScanDraftPreparationMethod(it) },
                    onUpdateTotalGrams = { nutritionViewModel.updateScanDraftTotalGrams(it) },
                    onUpdateIngredientGrams = { id, g -> nutritionViewModel.updateScanDraftIngredientGrams(id, g) },
                    onRemoveIngredient = { id -> nutritionViewModel.removeScanDraftIngredient(id) },
                    onAddCatalogIngredient = { food, g -> nutritionViewModel.addCatalogIngredientToScanDraft(food, g) },
                    onUpdatePackagedCorrection = { name, brand, g, ing, alg ->
                        nutritionViewModel.updateScanDraftPackagedCorrection(name, brand, g, ing, alg)
                    },
                    onConfirmAndLog = {
                        nutritionViewModel.confirmAndLogScannedFood(
                            onSuccessNavigate = onNavigateToNutritionDashboard
                        )
                    },
                    onAddToMealPlan = { dayIndex, slot ->
                        nutritionViewModel.addScannedDraftToMealPlan(
                            dayIndex = dayIndex,
                            slot = slot,
                            onSuccessNavigate = onNavigateToNutritionDashboard
                        )
                    },
                    onScanAnother = { nutritionViewModel.resetScannerState() },
                    modifier = Modifier.weight(1f)
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Loading / Analyzing Progress Card
                    if (state is ScannerUiState.AnalyzingImage || state is ScannerUiState.QueryingBarcode) {
                        item {
                            HudSystemWindow(
                                title = "AI Scanner Processing",
                                accentColor = ElectricBlue,
                                modifier = Modifier.widthIn(max = 760.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Text(
                                        text = if (state is ScannerUiState.AnalyzingImage) {
                                            state.statusText
                                        } else if (state is ScannerUiState.QueryingBarcode) {
                                            "QUERYING OPEN FOOD FACTS REGISTRY FOR BARCODE ${state.barcode}..."
                                        } else {
                                            "PROCESSING..."
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Explicit Failure Handling Card (Permission denied, Unrecognized image, Barcode not found, API/Network failure)
                    if (state is ScannerUiState.Failure) {
                        item {
                            val failure = state.failure
                            HudSystemWindow(
                                title = "Scanner Alert: ${failure.reason.title}",
                                accentColor = MaterialTheme.colorScheme.error,
                                modifier = Modifier.widthIn(max = 760.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ErrorOutline,
                                        contentDescription = "Scanner Error",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = failure.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.error,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = failure.recoveryHint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    when (failure.reason) {
                                        ScannerFailureReason.CAMERA_PERMISSION_DENIED -> {
                                            Button(
                                                onClick = {
                                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text("Enable Camera", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    nutritionViewModel.resetScannerState()
                                                    activeMode = ScannerMode.IMAGE_UPLOAD
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text("Photo Upload", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                            }
                                        }

                                        ScannerFailureReason.BARCODE_NOT_FOUND -> {
                                            Button(
                                                onClick = { showManualBarcodeFallbackDialog = true },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("enter_packaged_product_manually_button"),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Enter Manually", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    nutritionViewModel.resetScannerState()
                                                    activeMode = ScannerMode.MANUAL_SEARCH
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text("Manual Search", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                            }
                                        }

                                        else -> {
                                            Button(
                                                onClick = { nutritionViewModel.resetScannerState() },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text("Dismiss & Retry", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    nutritionViewModel.resetScannerState()
                                                    activeMode = ScannerMode.MANUAL_SEARCH
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text("Manual Search", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Active Scanner Mode Content
                    when (activeMode) {
                        ScannerMode.CAMERA -> {
                            item {
                                CameraFoodRecognitionSection(
                                    hasCameraPermission = hasCameraPermission,
                                    cameraActivatedByUser = cameraActivatedByUser,
                                    useFrontCamera = useFrontCamera,
                                    onRequestCameraPermission = {
                                        if (hasCameraPermission) {
                                            cameraActivatedByUser = true
                                        } else {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                    onToggleFrontRearCamera = { useFrontCamera = !useFrontCamera },
                                    onLaunchSystemCamera = {
                                        if (hasCameraPermission) {
                                            systemCameraBitmapLauncher.launch(null)
                                        } else {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                    onBitmapCaptured = { bmp ->
                                        uploadedPreviewBitmap = bmp
                                        nutritionViewModel.analyzeFoodBitmap(
                                            bitmap = bmp,
                                            sourceMode = ScannerMode.CAMERA,
                                            preferBarcodeExtraction = false
                                        )
                                    }
                                )
                            }
                        }

                        ScannerMode.IMAGE_UPLOAD -> {
                            item {
                                ImageUploadScannerSection(
                                    previewBitmap = uploadedPreviewBitmap,
                                    onOpenPhotoPicker = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onAnalyzeBitmap = { bmp ->
                                        uploadedPreviewBitmap = bmp
                                        nutritionViewModel.analyzeFoodBitmap(
                                            bitmap = bmp,
                                            sourceMode = ScannerMode.IMAGE_UPLOAD,
                                            preferBarcodeExtraction = false
                                        )
                                    }
                                )
                            }
                        }

                        ScannerMode.BARCODE -> {
                            item {
                                BarcodeScannerSection(
                                    barcodeInput = barcodeInputText,
                                    onBarcodeInputChanged = { barcodeInputText = it },
                                    onQueryBarcode = { code ->
                                        barcodeInputText = code
                                        nutritionViewModel.lookupBarcode(code)
                                    },
                                    onUploadBarcodePhoto = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onScanRenderedBarcodeFrame = {
                                        val barcodeBmp = SampleFoodPhotographFactory.renderSampleBitmap(
                                            SampleFoodPhotographFactory.SamplePhotoPreset.BARCODE_LABEL
                                        )
                                        uploadedPreviewBitmap = barcodeBmp
                                        nutritionViewModel.analyzeFoodBitmap(
                                            bitmap = barcodeBmp,
                                            sourceMode = ScannerMode.BARCODE,
                                            preferBarcodeExtraction = true
                                        )
                                    },
                                    onOpenManualBarcodeEntry = { showManualBarcodeFallbackDialog = true }
                                )
                            }
                        }

                        ScannerMode.MANUAL_SEARCH -> {
                            item {
                                ManualScannerSearchSection(
                                    searchQuery = searchQuery,
                                    hubState = hubState,
                                    onSearchQueryChanged = { nutritionViewModel.updateSearchQuery(it) },
                                    onSearchLiveApis = { nutritionViewModel.searchExternalDatabases() },
                                    onSelectFoodForScannerReview = { food ->
                                        nutritionViewModel.openCatalogFoodInScannerReview(food)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showManualBarcodeFallbackDialog) {
        val initialBarcode = (scannerState as? ScannerUiState.Failure)?.failure?.failedBarcode
            ?: barcodeInputText.ifBlank { "8901234567890" }
        NewManualBarcodeProductDialog(
            initialBarcode = initialBarcode,
            onDismiss = { showManualBarcodeFallbackDialog = false },
            onSubmit = { code, name, brand, servingG, kcal100, prot100, carbs100, fat100, fiber100, ingText, allergensCsv ->
                nutritionViewModel.startManualBarcodeCorrection(
                    barcodeDigits = code,
                    productName = name,
                    brand = brand,
                    servingGrams = servingG,
                    caloriesPer100g = kcal100,
                    proteinPer100g = prot100,
                    carbsPer100g = carbs100,
                    fatPer100g = fat100,
                    fiberPer100g = fiber100,
                    ingredientsText = ingText,
                    allergensCsv = allergensCsv
                )
                showManualBarcodeFallbackDialog = false
            }
        )
    }
}

@Composable
private fun CameraFoodRecognitionSection(
    hasCameraPermission: Boolean,
    cameraActivatedByUser: Boolean,
    useFrontCamera: Boolean,
    onRequestCameraPermission: () -> Unit,
    onToggleFrontRearCamera: () -> Unit,
    onLaunchSystemCamera: () -> Unit,
    onBitmapCaptured: (Bitmap) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val imageCapture = remember { ImageCapture.Builder().build() }
    var cameraErrorNote by remember { mutableStateOf<String?>(null) }

    HudSystemWindow(
        title = "Mode 1: Camera Food Recognition (Multimodal AI Vision)",
        modifier = Modifier.widthIn(max = 760.dp)
    ) {
        Text(
            text = "Capture a meal photograph using your mobile or desktop camera. The image is analyzed by Firebase AI Logic multimodal vision to identify dishes, ingredients, confidence, and deterministic ICMR-NIN / USDA nutrients.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (!hasCameraPermission || !cameraActivatedByUser) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "CAMERA STANDBY • PERMISSION REQUESTED ONLY ON ACTION",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Camera access is never requested automatically. Tap below when you are ready to activate the live camera feed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onRequestCameraPermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("request_camera_permission_button"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Enable Camera & Start Scanner", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        } else {
            // Live CameraX PreviewView with Front/Rear camera toggle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                val previewView = remember { PreviewView(context) }
                DisposableEffect(useFrontCamera, lifecycleOwner) {
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    val executor = ContextCompat.getMainExecutor(context)
                    val listener = Runnable {
                        try {
                            val provider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val selector = if (useFrontCamera) {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            } else {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            }
                            provider.unbindAll()
                            if (provider.hasCamera(selector)) {
                                provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                                cameraErrorNote = null
                            } else if (provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_FRONT_CAMERA,
                                    preview,
                                    imageCapture
                                )
                                cameraErrorNote = "Using available front/webcam camera."
                            } else {
                                cameraErrorNote = "No hardware camera stream detected on this device/emulator; use System Camera or Sample Photograph below."
                            }
                        } catch (e: Exception) {
                            cameraErrorNote = "Camera preview unavailable (${e.localizedMessage}); use System Camera or Sample Photograph below."
                        }
                    }
                    cameraProviderFuture.addListener(listener, executor)
                    onDispose {
                        try {
                            cameraProviderFuture.get().unbindAll()
                        } catch (_: Exception) {
                        }
                    }
                }

                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (cameraErrorNote != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = cameraErrorNote!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberAlert
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val executor = ContextCompat.getMainExecutor(context)
                        imageCapture.takePicture(
                            executor,
                            object : ImageCapture.OnImageCapturedCallback() {
                                override fun onCaptureSuccess(image: ImageProxy) {
                                    try {
                                        val bmp = image.toBitmap()
                                        onBitmapCaptured(bmp)
                                    } catch (e: Exception) {
                                        Log.e("CameraCapture", "Bitmap conversion failed", e)
                                    } finally {
                                        image.close()
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    Log.w("CameraCapture", "CameraX capture fallback to system camera: ${exception.message}")
                                    onLaunchSystemCamera()
                                }
                            }
                        )
                    },
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("capture_live_camera_photo_button"),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Capture & Scan", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onToggleFrontRearCamera,
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("switch_camera_lens_button"),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.Cameraswitch, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (useFrontCamera) "Rear Lens" else "Front Lens", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onLaunchSystemCamera,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("open_system_camera_button"),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text("Open System Camera", style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "REAL MULTIMODAL AI VISION TEST PHOTOGRAPHS",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val bmp = SampleFoodPhotographFactory.renderSampleBitmap(
                        SampleFoodPhotographFactory.SamplePhotoPreset.INDIAN_THALI
                    )
                    onBitmapCaptured(bmp)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("scan_sample_thali_photo_button"),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("Scan Thali Photo", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    val bmp = SampleFoodPhotographFactory.renderSampleBitmap(
                        SampleFoodPhotographFactory.SamplePhotoPreset.HIGH_PROTEIN_BOWL
                    )
                    onBitmapCaptured(bmp)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("scan_sample_protein_bowl_button"),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("Scan Protein Bowl", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ImageUploadScannerSection(
    previewBitmap: Bitmap?,
    onOpenPhotoPicker: () -> Unit,
    onAnalyzeBitmap: (Bitmap) -> Unit
) {
    HudSystemWindow(
        title = "Mode 2: Food Image Upload (Zero-Permission Photo Picker)",
        accentColor = SubtleViolet,
        modifier = Modifier.widthIn(max = 760.dp)
    ) {
        Text(
            text = "Select any meal photograph from your device gallery using the Android Photo Picker (no storage permissions required) for server-side Firebase AI Logic multimodal analysis.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (previewBitmap != null) {
            Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = "Selected Food Photograph",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = { onAnalyzeBitmap(previewBitmap) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reanalyze_uploaded_photo_button"),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text("Re-Analyze Selected Photo", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Button(
            onClick = onOpenPhotoPicker,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pick_food_photo_button"),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Select Food Photo from Gallery", style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "OR UPLOAD RENDERED MEAL PHOTOGRAPH FOR LIVE AI VISION TEST",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    onAnalyzeBitmap(
                        SampleFoodPhotographFactory.renderSampleBitmap(
                            SampleFoodPhotographFactory.SamplePhotoPreset.INDIAN_THALI
                        )
                    )
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("Upload Thali Photo", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    onAnalyzeBitmap(
                        SampleFoodPhotographFactory.renderSampleBitmap(
                            SampleFoodPhotographFactory.SamplePhotoPreset.HIGH_PROTEIN_BOWL
                        )
                    )
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("Upload Bowl Photo", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BarcodeScannerSection(
    barcodeInput: String,
    onBarcodeInputChanged: (String) -> Unit,
    onQueryBarcode: (String) -> Unit,
    onUploadBarcodePhoto: () -> Unit,
    onScanRenderedBarcodeFrame: () -> Unit,
    onOpenManualBarcodeEntry: () -> Unit
) {
    val realBarcodes = remember {
        listOf(
            "3017620422003" to "EAN-13: 3017620422003 (Nutella Spread)",
            "5449000000996" to "EAN-13: 5449000000996 (Coca-Cola Classic)",
            "737628064502" to "UPC-A: 737628064502 (Thai Rice Noodles)",
            "3228857000166" to "EAN-13: 3228857000166 (Whole Grain Bread)"
        )
    }

    HudSystemWindow(
        title = "Mode 3: EAN / UPC Barcode Scanner (Open Food Facts v2)",
        accentColor = ElectricBlue,
        modifier = Modifier.widthIn(max = 760.dp)
    ) {
        Text(
            text = "Scan an EAN-13, EAN-8, UPC-A, or UPC-E barcode from a package photograph or enter the barcode digits directly to query live Open Food Facts product records, serving size, ingredients, and allergen alerts.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = barcodeInput,
                onValueChange = onBarcodeInputChanged,
                label = { Text("Enter EAN / UPC Barcode (6–14 digits)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("barcode_input_field")
            )
            Button(
                onClick = { onQueryBarcode(barcodeInput) },
                modifier = Modifier.testTag("query_barcode_button"),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Lookup", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onUploadBarcodePhoto,
                modifier = Modifier
                    .weight(1f)
                    .testTag("upload_barcode_image_button"),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Barcode Photo", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            OutlinedButton(
                onClick = onScanRenderedBarcodeFrame,
                modifier = Modifier
                    .weight(1f)
                    .testTag("scan_sample_barcode_frame_button"),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Sample Barcode", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "REAL EAN / UPC BARCODE EXAMPLES (LIVE OPEN FOOD FACTS LOOKUP)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            realBarcodes.forEach { (code, label) ->
                AssistChip(
                    onClick = { onQueryBarcode(code) },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    modifier = Modifier.testTag("sample_barcode_$code")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onOpenManualBarcodeEntry,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("manual_barcode_entry_button"),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Manual Product Label Entry", style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
private fun ManualScannerSearchSection(
    searchQuery: String,
    hubState: NutritionHubState,
    onSearchQueryChanged: (String) -> Unit,
    onSearchLiveApis: () -> Unit,
    onSelectFoodForScannerReview: (com.example.domain.FoodCatalogItem) -> Unit
) {
    HudSystemWindow(
        title = "Mode 4: Manual Food Search & Scanner Confirmation",
        accentColor = EmeraldVitality,
        modifier = Modifier.widthIn(max = 760.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChanged,
                label = { Text("Search ICMR-NIN, USDA FDC, or Open Food Facts", maxLines = 1) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("scanner_manual_search_input")
            )
            Button(
                onClick = onSearchLiveApis,
                enabled = !hubState.isSearchingRemote,
                modifier = Modifier.testTag("scanner_live_api_search_button"),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(if (hubState.isSearchingRemote) "..." else "Live API", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }

        if (hubState.remoteSearchNote != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = hubState.remoteSearchNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        hubState.searchResults.take(12).forEach { food ->
            val kcal100 = food.nutrientsPer100g[NutrientKey.CALORIES.key]?.roundToInt() ?: 0
            val prot100 = food.nutrientsPer100g[NutrientKey.PROTEIN.key] ?: 0.0
            Surface(
                onClick = { onSelectFoodForScannerReview(food) },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .testTag("scanner_manual_food_${food.foodId}")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = food.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${food.sourceType.label} • $kcal100 kcal & ${prot100}g protein / 100g",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "REVIEW & EDIT",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun NewManualBarcodeProductDialog(
    initialBarcode: String,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, Double, Double, Double, Double, Double, Double?, String, String) -> Unit
) {
    var barcode by remember { mutableStateOf(initialBarcode) }
    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var servingGrams by remember { mutableStateOf("100") }
    var calories100 by remember { mutableStateOf("250") }
    var protein100 by remember { mutableStateOf("10") }
    var carbs100 by remember { mutableStateOf("30") }
    var fat100 by remember { mutableStateOf("8") }
    var fiber100 by remember { mutableStateOf("4") }
    var ingredients by remember { mutableStateOf("") }
    var allergens by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manual Packaged Product Entry") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it },
                    label = { Text("EAN / UPC Barcode") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("manual_barcode_name_input")
                )
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Brand") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = servingGrams,
                        onValueChange = { servingGrams = it },
                        label = { Text("Serving (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = calories100,
                        onValueChange = { calories100 = it },
                        label = { Text("kcal / 100g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = protein100,
                        onValueChange = { protein100 = it },
                        label = { Text("Protein/100g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = carbs100,
                        onValueChange = { carbs100 = it },
                        label = { Text("Carbs/100g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fat100,
                        onValueChange = { fat100 = it },
                        label = { Text("Fat/100g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = ingredients,
                    onValueChange = { ingredients = it },
                    label = { Text("Package Ingredients") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = allergens,
                    onValueChange = { allergens = it },
                    label = { Text("Allergens (comma-separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSubmit(
                            barcode,
                            name,
                            brand,
                            servingGrams.toDoubleOrNull() ?: 100.0,
                            calories100.toDoubleOrNull() ?: 200.0,
                            protein100.toDoubleOrNull() ?: 0.0,
                            carbs100.toDoubleOrNull() ?: 0.0,
                            fat100.toDoubleOrNull() ?: 0.0,
                            fiber100.toDoubleOrNull(),
                            ingredients,
                            allergens
                        )
                    }
                },
                modifier = Modifier.testTag("submit_manual_barcode_button")
            ) {
                Text("CREATE & REVIEW")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL") }
        }
    )
}
