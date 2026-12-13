package com.example.familyos.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.familyos.domain.LibraryVisualStudyPdfRenderer
import com.example.familyos.model.BookCategory
import com.example.familyos.model.LibraryBook
import com.example.familyos.model.StudyArea
import com.example.familyos.model.StudyReflectionNote
import com.example.familyos.model.VisualDiagramStyle
import com.example.familyos.model.VisualStudyAiUiState
import com.example.familyos.model.VisualStudyCard
import java.io.File

@Composable
fun rememberLocalImageBitmap(path: String): ImageBitmap? {
  return remember(path) {
    if (path.isBlank()) null
    else runCatching {
      val file = File(path)
      if (!file.exists()) null
      else BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    }.getOrNull()
  }
}

private fun bookSpinePalette(category: BookCategory): Pair<Color, Color> = when (category) {
  BookCategory.FICTION -> Color(0xFF4F46E5) to Color(0xFF818CF8)
  BookCategory.PERSONAL_GROWTH -> Color(0xFF0F766E) to Color(0xFF2DD4BF)
  BookCategory.SCIENCE_TECH -> Color(0xFF0369A1) to Color(0xFF38BDF8)
  BookCategory.HISTORY_BIOGRAPHY -> Color(0xFF9A3412) to Color(0xFFFB923C)
  BookCategory.PARENTING_FAMILY -> Color(0xFF9D174D) to Color(0xFFF472B6)
  BookCategory.KIDS_YOUTH -> Color(0xFFD97706) to Color(0xFFFBBF24)
  BookCategory.COOKING_HOME -> Color(0xFF15803D) to Color(0xFF4ADE80)
  BookCategory.ACADEMIC_REFERENCE -> Color(0xFF334155) to Color(0xFF94A3B8)
}

/**
 * Illustrated Home Library & Visual Learning Hero Banner.
 */
@Composable
fun LibrarySanctuaryVisualBanner(
  booksCount: Int,
  coversCount: Int,
  visualCardsCount: Int,
  onOpenAiVisualStudio: () -> Unit,
  onOpenVisualFlashcards: () -> Unit
) {
  Card(
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("library_sanctuary_visual_banner")
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(148.dp)
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_library_sanctuary_banner_1796929539887),
          contentDescription = "Sunlit family home library and study desk illustration",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize()
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = 0.08f), Color.Black.copy(alpha = 0.72f))
              )
            )
        )
        Column(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
          Text(
            text = "Visual Library & Study Studio",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
          )
          Text(
            text = "$booksCount books • $coversCount uploaded covers • $visualCardsCount visual study cards",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.92f)
          )
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Button(
          onClick = onOpenAiVisualStudio,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("open_ai_visual_study_studio_button")
        ) {
          Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("AI Visual Card", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FilledTonalButton(
          onClick = onOpenVisualFlashcards,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("open_visual_flashcard_deck_button")
        ) {
          Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Flashcards", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
  }
}

/**
 * Adaptive Visual Bookshelf Cover Grid with zero-permission Photo Picker for uploading real book covers.
 */
@Composable
fun VisualBookshelfGridSection(
  books: List<LibraryBook>,
  onPickCoverForBook: (bookId: String, uri: Uri) -> Unit,
  onClearCoverForBook: (bookId: String) -> Unit,
  onIncrementPages: (LibraryBook, Int) -> Unit,
  onEditBook: (LibraryBook) -> Unit,
  onVisualizeBook: (LibraryBook) -> Unit,
  onZoomImage: (title: String, path: String) -> Unit
) {
  var pendingCoverBookId by remember { mutableStateOf<String?>(null) }
  val coverPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    val targetId = pendingCoverBookId
    pendingCoverBookId = null
    if (uri != null && !targetId.isNullOrBlank()) {
      onPickCoverForBook(targetId, uri)
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
    val columns = if (maxWidth >= 680.dp) 3 else 2
    val rows = books.chunked(columns)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      rows.forEach { rowBooks ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          rowBooks.forEach { book ->
            val coverBmp = rememberLocalImageBitmap(book.coverImagePath)
            val (gradStart, gradEnd) = bookSpinePalette(book.category)

            Card(
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier
                .weight(1f)
                .clickable { onEditBook(book) }
                .testTag("visual_book_card_${book.id}")
            ) {
              Column {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .background(Brush.linearGradient(listOf(gradStart, gradEnd)))
                    .clickable {
                      if (book.coverImagePath.isNotBlank()) {
                        onZoomImage(book.title, book.coverImagePath)
                      } else {
                        pendingCoverBookId = book.id
                        coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                      }
                    }
                ) {
                  if (coverBmp != null) {
                    Image(
                      bitmap = coverBmp,
                      contentDescription = "Book cover for ${book.title}",
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxSize()
                    )
                  } else {
                    Column(
                      modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                      verticalArrangement = Arrangement.SpaceBetween
                    ) {
                      Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.22f)
                      ) {
                        Text(
                          text = book.category.displayName.substringBefore(" "),
                          style = MaterialTheme.typography.labelSmall,
                          color = Color.White,
                          fontWeight = FontWeight.Bold,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                      }
                      Column {
                        Icon(
                          Icons.AutoMirrored.Filled.MenuBook,
                          contentDescription = null,
                          tint = Color.White.copy(alpha = 0.85f),
                          modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                          text = book.title,
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.ExtraBold,
                          color = Color.White,
                          maxLines = 3,
                          overflow = TextOverflow.Ellipsis
                        )
                      }
                    }
                  }

                  // Floating Photo Picker Badge
                  Surface(
                    onClick = {
                      pendingCoverBookId = book.id
                      coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                      .align(Alignment.TopEnd)
                      .padding(8.dp)
                      .size(36.dp)
                      .testTag("pick_cover_${book.id}")
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        Icons.Default.AddAPhoto,
                        contentDescription = "Upload book cover for ${book.title}",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                      )
                    }
                  }

                  // Progress Pill
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                      .align(Alignment.BottomStart)
                      .padding(8.dp)
                  ) {
                    Text(
                      text = "${book.progressPercent}%",
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                  }
                }

                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = book.author.ifBlank { book.shelfLocation },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  LinearProgressIndicator(
                    progress = { (book.progressPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(6.dp)
                      .clip(RoundedCornerShape(4.dp))
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    FilledTonalButton(
                      onClick = { onIncrementPages(book, 15) },
                      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier.weight(1f)
                    ) {
                      Text("+15p", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                      onClick = { onVisualizeBook(book) },
                      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier.weight(1f)
                    ) {
                      Icon(Icons.Default.AutoAwesome, contentDescription = "Visualize book concept", modifier = Modifier.size(14.dp))
                    }
                  }
                  if (book.coverImagePath.isNotBlank()) {
                    Text(
                      text = "Remove cover photo",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.error,
                      modifier = Modifier
                        .clickable { onClearCoverForBook(book.id) }
                        .padding(top = 2.dp)
                    )
                  }
                }
              }
            }
          }
          repeat(columns - rowBooks.size) {
            Spacer(Modifier.weight(1f))
          }
        }
      }
    }
  }
}

/**
 * Study Area Photo & Visual Setup Board Strip — attaches hero room photos and inspiration gallery images.
 */
@Composable
fun StudyAreaVisualBoardSection(
  studyAreas: List<StudyArea>,
  onAttachHeroPhoto: (areaId: String, uri: Uri) -> Unit,
  onAddGalleryPhoto: (areaId: String, uri: Uri) -> Unit,
  onRemoveGalleryPhoto: (areaId: String, path: String) -> Unit,
  onZoomImage: (title: String, path: String) -> Unit
) {
  if (studyAreas.isEmpty()) return

  var pendingHeroAreaId by remember { mutableStateOf<String?>(null) }
  var pendingGalleryAreaId by remember { mutableStateOf<String?>(null) }

  val heroPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    val id = pendingHeroAreaId
    pendingHeroAreaId = null
    if (uri != null && !id.isNullOrBlank()) onAttachHeroPhoto(id, uri)
  }
  val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    val id = pendingGalleryAreaId
    pendingGalleryAreaId = null
    if (uri != null && !id.isNullOrBlank()) onAddGalleryPhoto(id, uri)
  }

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("study_area_visual_setup_boards")
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Column {
        Text(
          text = "Study Area Photos & Visual Setup Boards",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold
        )
        Text(
          text = "Capture your desk layout, lighting, and tidy study-zone reference photos.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }

      studyAreas.forEach { area ->
        val heroBmp = rememberLocalImageBitmap(area.heroPhotoPath)
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 1.dp,
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(area.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                  text = "${area.roomLocation} • ${area.lightingProfile}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalButton(
                  onClick = {
                    pendingHeroAreaId = area.id
                    heroPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                  },
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("set_area_hero_photo_${area.id}")
                ) {
                  Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(if (heroBmp == null) "Room Photo" else "Change", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                  onClick = {
                    pendingGalleryAreaId = area.id
                    galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                  },
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("add_area_board_photo_${area.id}")
                ) {
                  Text("+ Board", style = MaterialTheme.typography.labelSmall)
                }
              }
            }

            if (heroBmp != null) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(156.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { onZoomImage(area.name, area.heroPhotoPath) }
              ) {
                Image(
                  bitmap = heroBmp,
                  contentDescription = "Photo of ${area.name}",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize()
                )
                Surface(
                  shape = CircleShape,
                  color = Color.Black.copy(alpha = 0.55f),
                  modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(32.dp)
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.ZoomIn, contentDescription = "Zoom photo", tint = Color.White, modifier = Modifier.size(18.dp))
                  }
                }
              }
            }

            if (area.setupPhotoPaths.isNotEmpty()) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                area.setupPhotoPaths.forEach { photoPath ->
                  val thumb = rememberLocalImageBitmap(photoPath)
                  if (thumb != null) {
                    Box(
                      modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onZoomImage("${area.name} Setup Board", photoPath) }
                    ) {
                      Image(
                        bitmap = thumb,
                        contentDescription = "Setup board photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                      )
                      Surface(
                        onClick = { onRemoveGalleryPhoto(area.id, photoPath) },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                          .align(Alignment.TopEnd)
                          .padding(4.dp)
                          .size(22.dp)
                      ) {
                        Box(contentAlignment = Alignment.Center) {
                          Icon(Icons.Default.Close, contentDescription = "Remove photo", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

/**
 * Gallery of AI Visual Study Cards & Concept Diagrams with Print, PDF Share & Flashcard launch.
 */
@Composable
fun VisualStudyCardsGallerySection(
  cards: List<VisualStudyCard>,
  books: List<LibraryBook>,
  onOpenStudio: () -> Unit,
  onOpenFlashcards: () -> Unit,
  onDeleteCard: (String) -> Unit,
  onZoomImage: (title: String, path: String) -> Unit,
  onStatusBanner: (String) -> Unit
) {
  val context = LocalContext.current

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("visual_study_cards_gallery")
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "AI Visual Study Cards & Diagrams (${cards.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
          )
          Text(
            text = "Concept maps, labeled diagrams & printable illustrated study sheets",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        FilledTonalButton(
          onClick = onOpenStudio,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.testTag("gallery_create_visual_card_button")
        ) {
          Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Create")
        }
      }

      if (cards.isEmpty()) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(Icons.Default.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            Text("No visual study diagrams yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
              text = "Turn any book chapter, science concept, or math idea into a visual study card you can flip and print.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onOpenStudio, shape = RoundedCornerShape(14.dp)) {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Generate First Visual Study Card")
            }
          }
        }
      } else {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          cards.forEach { card ->
            val bmp = rememberLocalImageBitmap(card.imagePath)
            val bookTitle = books.firstOrNull { it.id == card.linkedBookId }?.title.orEmpty()
            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.width(248.dp)
            ) {
              Column {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                    .clickable {
                      if (card.imagePath.isNotBlank()) onZoomImage(card.title, card.imagePath)
                    }
                ) {
                  if (bmp != null) {
                    Image(
                      bitmap = bmp,
                      contentDescription = card.title,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxSize()
                    )
                  }
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                      .align(Alignment.TopStart)
                      .padding(8.dp)
                  ) {
                    Text(
                      text = card.diagramStyle.shortLabel,
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                  }
                }
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Text(card.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(
                    text = card.keyTakeaway,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    FilledTonalButton(
                      onClick = {
                        val sheet = LibraryVisualStudyPdfRenderer.renderVisualCardBitmap(card, bookTitle)
                        LibraryVisualStudyPdfRenderer.printVisualStudySheet(context, sheet, card.title)
                          .onFailure { onStatusBanner(it.message ?: "Print unavailable.") }
                      },
                      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier.weight(1f)
                    ) {
                      Icon(Icons.Default.Print, contentDescription = "Print card", modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Print", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                      onClick = {
                        val sheet = LibraryVisualStudyPdfRenderer.renderVisualCardBitmap(card, bookTitle)
                        LibraryVisualStudyPdfRenderer.shareVisualStudyPdf(context, sheet, "StudyCard_${card.id}")
                          .onFailure { onStatusBanner(it.message ?: "Could not share PDF.") }
                      },
                      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier.weight(1f)
                    ) {
                      Icon(Icons.Default.Share, contentDescription = "Export PDF", modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("PDF", style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(
                      onClick = { onDeleteCard(card.id) },
                      modifier = Modifier.size(36.dp)
                    ) {
                      Icon(Icons.Default.Delete, contentDescription = "Delete card", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                  }
                }
              }
            }
          }
        }
        OutlinedButton(
          onClick = onOpenFlashcards,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Icon(Icons.Default.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Launch Visual Flashcard Review Deck")
        }
      }
    }
  }
}

/**
 * Compact visual photo/diagram bar embedded inside each Study Reflection Note card.
 */
@Composable
fun StudyNoteVisualAttachmentBar(
  note: StudyReflectionNote,
  linkedBookTitle: String,
  onAttachNotePhoto: (noteId: String, uri: Uri) -> Unit,
  onClearNotePhoto: (noteId: String) -> Unit,
  onGenerateAiVisualForNote: (StudyReflectionNote) -> Unit,
  onZoomImage: (title: String, path: String) -> Unit,
  onStatusBanner: (String) -> Unit
) {
  val context = LocalContext.current
  val bmp = rememberLocalImageBitmap(note.attachmentImagePath)
  val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) onAttachNotePhoto(note.id, uri)
  }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    if (bmp != null) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(168.dp)
          .clip(RoundedCornerShape(14.dp))
          .clickable { onZoomImage(note.title.ifBlank { "Study Note Visual" }, note.attachmentImagePath) }
      ) {
        Image(
          bitmap = bmp,
          contentDescription = "Visual attachment for ${note.title}",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize()
        )
        if (note.isAiGeneratedVisual) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
            modifier = Modifier
              .align(Alignment.TopStart)
              .padding(8.dp)
          ) {
            Text(
              text = "AI Visual Diagram",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
          }
        }
        Surface(
          onClick = { onClearNotePhoto(note.id) },
          shape = CircleShape,
          color = Color.Black.copy(alpha = 0.65f),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(8.dp)
            .size(30.dp)
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Close, contentDescription = "Remove attached visual", tint = Color.White, modifier = Modifier.size(16.dp))
          }
        }
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      OutlinedButton(
        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        shape = RoundedCornerShape(10.dp)
      ) {
        Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(if (bmp == null) "Attach Photo" else "Change Photo", style = MaterialTheme.typography.labelSmall)
      }
      FilledTonalButton(
        onClick = { onGenerateAiVisualForNote(note) },
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        shape = RoundedCornerShape(10.dp)
      ) {
        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("AI Diagram", style = MaterialTheme.typography.labelSmall)
      }
      OutlinedButton(
        onClick = {
          val sheet = LibraryVisualStudyPdfRenderer.renderVisualNoteBitmap(note, linkedBookTitle)
          LibraryVisualStudyPdfRenderer.printVisualStudySheet(context, sheet, note.title.ifBlank { "Study Note" })
            .onFailure { onStatusBanner(it.message ?: "Print unavailable.") }
        },
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        shape = RoundedCornerShape(10.dp)
      ) {
        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Print Note", style = MaterialTheme.typography.labelSmall)
      }
    }
  }
}

/**
 * Full-screen AI Visual Study Studio Dialog (`gemini-nano-banana-2.1`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiVisualStudyStudioDialog(
  initialTopic: String,
  initialTakeaway: String,
  initialBookId: String,
  initialNoteId: String,
  books: List<LibraryBook>,
  aiState: VisualStudyAiUiState,
  onGenerate: (topic: String, takeaway: String, style: VisualDiagramStyle, bookId: String, noteId: String, createNote: Boolean) -> Unit,
  onClearState: () -> Unit,
  onStatusBanner: (String) -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  var topic by remember(initialTopic) { mutableStateOf(initialTopic) }
  var takeaway by remember(initialTakeaway) { mutableStateOf(initialTakeaway) }
  var selectedStyle by remember { mutableStateOf(VisualDiagramStyle.CONCEPT_MAP) }
  var selectedBookId by remember(initialBookId) { mutableStateOf(initialBookId) }
  var alsoCreateNote by remember { mutableStateOf(initialNoteId.isBlank()) }

  com.example.familyos.ui.components.SafeAreaDialogHost(
    onDismissRequest = {
      onClearState()
      onDismiss()
    },
    dismissOnClickOutside = false,
    backdropColor = MaterialTheme.colorScheme.background
  ) {
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = MaterialTheme.colorScheme.background
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(
            onClick = {
              onClearState()
              onDismiss()
            },
            modifier = Modifier.minimumInteractiveComponentSize()
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close Visual Study Studio")
          }
          Column(modifier = Modifier.weight(1f)) {
            Text("AI Visual Study Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            Text("Generate concept maps, labeled diagrams & visual flashcards", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
        HorizontalDivider()

        LazyColumn(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          item { Spacer(Modifier.height(4.dp)) }

          item {
            OutlinedTextField(
              value = topic,
              onValueChange = { topic = it },
              label = { Text("Concept or Topic to Visualize") },
              placeholder = { Text("e.g. Photosynthesis cycle, Compound interest snowball, Solar system") },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("visual_studio_topic_input")
            )
          }

          item {
            OutlinedTextField(
              value = takeaway,
              onValueChange = { takeaway = it },
              label = { Text("Key Takeaway or Memory Cue (Optional)") },
              placeholder = { Text("e.g. Sunlight + water + CO2 create glucose and oxygen") },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth()
            )
          }

          item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("Visual Diagram Style", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VisualDiagramStyle.entries.forEach { st ->
                  FilterChip(
                    selected = selectedStyle == st,
                    onClick = { selectedStyle = st },
                    label = { Text(st.displayName) }
                  )
                }
              }
            }
          }

          if (books.isNotEmpty()) {
            item {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Link to Book (Optional)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  FilterChip(
                    selected = selectedBookId.isBlank(),
                    onClick = { selectedBookId = "" },
                    label = { Text("General Topic") }
                  )
                  books.take(10).forEach { b ->
                    FilterChip(
                      selected = selectedBookId == b.id,
                      onClick = {
                        selectedBookId = b.id
                        if (topic.isBlank()) topic = b.title
                      },
                      label = { Text(b.title.take(24)) }
                    )
                  }
                }
              }
            }
          }

          if (initialNoteId.isBlank()) {
            item {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text("Also create a Visual Flashcard Note", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = alsoCreateNote, onCheckedChange = { alsoCreateNote = it })
              }
            }
          }

          item {
            val isLoading = aiState is VisualStudyAiUiState.Loading
            Button(
              enabled = !isLoading && topic.isNotBlank(),
              onClick = { onGenerate(topic, takeaway, selectedStyle, selectedBookId, initialNoteId, alsoCreateNote) },
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("visual_studio_generate_button")
            ) {
              if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(10.dp))
                Text("Synthesizing Visual Diagram (30–60s)...")
              } else {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Generate AI Visual Study Card")
              }
            }
          }

          when (aiState) {
            is VisualStudyAiUiState.Loading -> {
              item {
                Card(
                  shape = RoundedCornerShape(18.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    CircularProgressIndicator()
                    Text(
                      text = "Designing ${aiState.style.displayName} for \"${aiState.topic}\"...",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold
                    )
                    Text(
                      text = "High-resolution educational diagrams typically take 30 to 60 seconds.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
              }
            }
            is VisualStudyAiUiState.Error -> {
              item {
                Card(
                  shape = RoundedCornerShape(16.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Unable to Generate Visual", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                  }
                }
              }
            }
            is VisualStudyAiUiState.Success -> {
              item {
                val card = aiState.card
                val bmp = rememberLocalImageBitmap(card.imagePath)
                val bookTitle = books.firstOrNull { it.id == card.linkedBookId }?.title.orEmpty()
                Card(
                  shape = RoundedCornerShape(20.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Saved to Your Visual Study Library!", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    if (bmp != null) {
                      Image(
                        bitmap = bmp,
                        contentDescription = card.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                          .fillMaxWidth()
                          .aspectRatio(1f)
                          .clip(RoundedCornerShape(14.dp))
                      )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                      OutlinedButton(
                        onClick = {
                          val sheet = LibraryVisualStudyPdfRenderer.renderVisualCardBitmap(card, bookTitle)
                          LibraryVisualStudyPdfRenderer.shareVisualStudyPdf(context, sheet, "StudyCard_${card.id}")
                            .onFailure { onStatusBanner(it.message ?: "Share failed.") }
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                          .weight(1f)
                          .heightIn(min = 48.dp)
                      ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export PDF", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                      }
                      Button(
                        onClick = {
                          val sheet = LibraryVisualStudyPdfRenderer.renderVisualCardBitmap(card, bookTitle)
                          LibraryVisualStudyPdfRenderer.printVisualStudySheet(context, sheet, card.title)
                            .onFailure { onStatusBanner(it.message ?: "Print failed.") }
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                          .weight(1f)
                          .heightIn(min = 48.dp)
                      ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Print Card", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                      }
                    }
                  }
                }
              }
            }
            VisualStudyAiUiState.Idle -> Unit
          }

          item { Spacer(Modifier.height(24.dp)) }
        }
      }
    }
  }
}

private data class FlashcardReviewItem(
  val id: String,
  val title: String,
  val badge: String,
  val imagePath: String,
  val backSummary: String,
  val actionPrompt: String
)

/**
 * Interactive Visual Flashcard Flip Deck combining AI Visual Study Cards and Study Notes.
 */
@Composable
fun VisualFlashcardReviewDialog(
  cards: List<VisualStudyCard>,
  notes: List<StudyReflectionNote>,
  onOpenVisualStudio: () -> Unit,
  onDismiss: () -> Unit
) {
  val deck = remember(cards, notes) {
    val fromCards = cards.map {
      FlashcardReviewItem(
        id = it.id,
        title = it.title,
        badge = it.diagramStyle.displayName,
        imagePath = it.imagePath,
        backSummary = it.keyTakeaway,
        actionPrompt = "Explain the key parts of '${it.topic}' aloud in your own words."
      )
    }
    val cardNoteIds = cards.mapNotNull { it.linkedNoteId.takeIf { id -> id.isNotBlank() } }.toSet()
    val fromNotes = notes.filter { it.id !in cardNoteIds }.map {
      FlashcardReviewItem(
        id = it.id,
        title = it.title.ifBlank { it.noteType.displayName },
        badge = if (it.attachmentImagePath.isNotBlank()) "Visual Note" else it.noteType.displayName,
        imagePath = it.attachmentImagePath,
        backSummary = listOf(it.quoteOrHighlight, it.reflectionBody).filter { s -> s.isNotBlank() }.joinToString("\n\n"),
        actionPrompt = it.actionItem.ifBlank { "Recall how this idea connects to your current reading." }
      )
    }
    fromCards + fromNotes
  }

  var index by remember { mutableIntStateOf(0) }
  var flipped by remember(index) { mutableStateOf(false) }
  val current = deck.getOrNull(index.coerceIn(0, (deck.size - 1).coerceAtLeast(0)))

  com.example.familyos.ui.components.SafeAreaDialogHost(
    onDismissRequest = onDismiss,
    dismissOnClickOutside = false,
    backdropColor = MaterialTheme.colorScheme.background
  ) {
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = MaterialTheme.colorScheme.background
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close Flashcards")
          }
          Column(modifier = Modifier.weight(1f)) {
            Text("Visual Study Flashcards", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            Text(
              text = if (deck.isEmpty()) "No study cards yet" else "Card ${index + 1} of ${deck.size} • Tap card to flip",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        HorizontalDivider()

        if (current == null) {
          Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
              Text("Create your first visual flashcard!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Button(onClick = { onDismiss(); onOpenVisualStudio() }, shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Open AI Visual Study Studio")
              }
            }
          }
        } else {
          Column(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            val bmp = rememberLocalImageBitmap(current.imagePath)
            Card(
              onClick = { flipped = !flipped },
              shape = RoundedCornerShape(26.dp),
              colors = CardDefaults.cardColors(
                containerColor = if (flipped) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.surfaceContainerLow
              ),
              elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("visual_flashcard_flip_surface")
            ) {
              Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                  Text(
                    text = if (flipped) "ANSWER & RECALL" else current.badge.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                  )
                }

                if (!flipped) {
                  if (bmp != null) {
                    Image(
                      bitmap = bmp,
                      contentDescription = current.title,
                      contentScale = ContentScale.Fit,
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(16.dp))
                    )
                  }
                  Text(
                    text = current.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                  )
                  Text(
                    text = "Tap card to flip and check your takeaway",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                } else {
                  Text(
                    text = current.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = current.backSummary.ifBlank { "No summary written yet." },
                    style = MaterialTheme.typography.bodyLarge
                  )
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                  ) {
                    Text(
                      text = "Next Action: ${current.actionPrompt}",
                      style = MaterialTheme.typography.bodySmall,
                      fontWeight = FontWeight.SemiBold,
                      modifier = Modifier.padding(12.dp)
                    )
                  }
                }
              }
            }
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            OutlinedButton(
              enabled = index > 0,
              onClick = { index = (index - 1).coerceAtLeast(0) },
              shape = RoundedCornerShape(14.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous card", modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Prev", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
            FilledTonalButton(
              onClick = { flipped = !flipped },
              shape = RoundedCornerShape(14.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
            ) {
              Icon(Icons.Default.Flip, contentDescription = "Flip card", modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Flip", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
            Button(
              enabled = index < deck.lastIndex,
              onClick = { index = (index + 1).coerceAtMost(deck.lastIndex) },
              shape = RoundedCornerShape(14.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
            ) {
              Text("Next", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
              Spacer(Modifier.width(4.dp))
              Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next card", modifier = Modifier.size(18.dp))
            }
          }
        }
      }
    }
  }
}

/**
 * Full-screen tap-to-inspect viewer for book covers, study area setup photos, and AI study diagrams.
 */
@Composable
fun FullScreenVisualImageDialog(
  title: String,
  imagePath: String,
  onDismiss: () -> Unit
) {
  val bmp = rememberLocalImageBitmap(imagePath)
  com.example.familyos.ui.components.SafeAreaDialogHost(
    onDismissRequest = onDismiss,
    dismissOnClickOutside = true,
    backdropColor = Color.Black
  ) {
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = Color.Black
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
          )
          IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Default.Close, contentDescription = "Close image preview", tint = Color.White)
          }
        }
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(12.dp),
          contentAlignment = Alignment.Center
        ) {
          if (bmp != null) {
            Image(
              bitmap = bmp,
              contentDescription = title,
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxSize()
            )
          } else {
            Text("Image file not found on device.", color = Color.White)
          }
        }
      }
    }
  }
}
