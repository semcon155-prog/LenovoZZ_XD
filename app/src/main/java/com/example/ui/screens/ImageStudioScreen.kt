package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.ProjectType
import com.example.ui.components.ChipSelectorRow
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagwatErrorCard
import com.example.ui.components.TagwatLoadingCard
import com.example.ui.viewmodel.ImageStudioState
import com.example.ui.viewmodel.StudioViewModel

private val IMAGE_MODES = listOf(
    "Text to Image", "Character Design", "Background Design", "Anime Images",
    "Cinematic Images", "Fantasy Art", "Product Photography",
    "YouTube Thumbnails", "Posters", "Concept Art"
)

private val ASPECT_RATIOS = listOf("1:1", "16:9", "9:16")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageStudioScreen(
    studioViewModel: StudioViewModel,
    onSaveImageInternal: suspend (Bitmap) -> String?,
    onExportImage: (Bitmap, String) -> Unit,
    onSaveProject: (title: String, type: String, summary: String, content: String, mediaPath: String?) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val state by studioViewModel.imageState.collectAsStateWithLifecycle()
    val prefill by studioViewModel.imagePrefillPrompt.collectAsStateWithLifecycle()

    var mode by rememberSaveable { mutableStateOf(IMAGE_MODES.first()) }
    var aspectRatio by rememberSaveable { mutableStateOf("16:9") }
    var prompt by rememberSaveable { mutableStateOf("") }
    var referenceBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(prefill) {
        if (prefill.isNotBlank()) {
            prompt = prefill
            studioViewModel.setImagePrefillPrompt("")
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            referenceBitmap = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
            }.getOrNull()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth()) {
            SectionHeader(
                title = strings.navImages,
                subtitle = "Powered by Gemini Nano Banana 2.1 — real AI image synthesis & editing",
                icon = Icons.Rounded.Image
            )

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                ChipSelectorRow(
                    label = "Image Style / Mode",
                    options = IMAGE_MODES,
                    selected = mode,
                    onSelected = { mode = it }
                )
                Spacer(Modifier.height(12.dp))
                ChipSelectorRow(
                    label = "Aspect Ratio",
                    options = ASPECT_RATIOS,
                    selected = aspectRatio,
                    onSelected = { aspectRatio = it }
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Image prompt") },
                    placeholder = { Text("Describe subject, lighting, mood, colors, and style...") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("image_prompt_input")
                )
                Spacer(Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (referenceBitmap == null) "Reference Image (Optional)" else "Change Reference")
                    }
                    if (referenceBitmap != null) {
                        OutlinedButton(onClick = { referenceBitmap = null }) {
                            Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Remove")
                        }
                    }
                }

                referenceBitmap?.let { bmp ->
                    Spacer(Modifier.height(10.dp))
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Reference input image",
                        modifier = Modifier
                            .height(120.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                }

                Spacer(Modifier.height(14.dp))
                GradientButton(
                    text = "Generate Image",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = {
                        studioViewModel.generateImage(
                            prompt = prompt,
                            stylePrefix = if (mode == "Text to Image") "" else mode,
                            aspectRatio = aspectRatio,
                            referenceBitmap = referenceBitmap,
                            onSaveInternal = onSaveImageInternal
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "generate_image_button"
                )
            }

            Spacer(Modifier.height(16.dp))

            when (val s = state) {
                is ImageStudioState.Idle -> Unit
                is ImageStudioState.Loading -> {
                    TagwatLoadingCard(message = "${strings.loadingImage} (30–60s)")
                }
                is ImageStudioState.Error -> {
                    TagwatErrorCard(
                        message = s.message,
                        onRetry = {
                            studioViewModel.generateImage(
                                prompt = prompt,
                                stylePrefix = if (mode == "Text to Image") "" else mode,
                                aspectRatio = aspectRatio,
                                referenceBitmap = referenceBitmap,
                                onSaveInternal = onSaveImageInternal
                            )
                        }
                    )
                }
                is ImageStudioState.Success -> {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            bitmap = s.bitmap.asImageBitmap(),
                            contentDescription = "Generated AI Image",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onExportImage(s.bitmap, prompt.take(30).ifBlank { "tagwat_image" })
                                },
                                modifier = Modifier.testTag("download_image_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.download)
                            }
                            OutlinedButton(
                                onClick = {
                                    onSaveProject(
                                        prompt.take(48).ifBlank { mode },
                                        ProjectType.IMAGE.label,
                                        s.usedPrompt.take(160),
                                        s.usedPrompt,
                                        s.savedPath
                                    )
                                },
                                modifier = Modifier.testTag("save_image_project_button")
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.saveProject)
                            }
                            OutlinedButton(
                                onClick = {
                                    studioViewModel.generateImage(
                                        prompt = prompt,
                                        stylePrefix = if (mode == "Text to Image") "" else mode,
                                        aspectRatio = aspectRatio,
                                        referenceBitmap = referenceBitmap,
                                        onSaveInternal = onSaveImageInternal
                                    )
                                }
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.regenerate)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
