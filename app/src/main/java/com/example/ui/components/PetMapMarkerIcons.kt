package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.SportsBaseball
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EnergyLevel
import com.example.data.model.NearbyPetCandidate
import com.example.data.model.PlayActivity
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.MeadowSage
import com.example.ui.theme.TerracottaPrimary

enum class MarkerDisplayMode(val label: String) {
    BREED_AND_STYLE("Breed Icons"),
    PHOTO_PINS("Pet Photos")
}

enum class BreedArchetype(
    val displayName: String,
    val shortLabel: String,
    val accentColor: Color,
    val containerColor: Color
) {
    CORGI_LOW(
        displayName = "Corgi & Low-Rider",
        shortLabel = "Corgi",
        accentColor = Color(0xFFD97724),
        containerColor = Color(0xFFFFECD9)
    ),
    RETRIEVER(
        displayName = "Retriever & Lab",
        shortLabel = "Retriever",
        accentColor = Color(0xFFC5821A),
        containerColor = Color(0xFFFFF1D0)
    ),
    HERDER(
        displayName = "Aussie & Shepherd",
        shortLabel = "Herder",
        accentColor = Color(0xFF26736E),
        containerColor = Color(0xFFD6F2EE)
    ),
    BRACHY(
        displayName = "Frenchie & Pug",
        shortLabel = "Frenchie",
        accentColor = Color(0xFFB3445E),
        containerColor = Color(0xFFFFE0E7)
    ),
    SPITZ(
        displayName = "Husky & Spitz",
        shortLabel = "Husky",
        accentColor = Color(0xFF396594),
        containerColor = Color(0xFFDCEBFF)
    ),
    DOODLE(
        displayName = "Poodle & Doodle",
        shortLabel = "Curly",
        accentColor = Color(0xFF8C5383),
        containerColor = Color(0xFFF6E3F3)
    ),
    MIXED(
        displayName = "Friendly Pup",
        shortLabel = "Pup",
        accentColor = TerracottaPrimary,
        containerColor = Color(0xFFFFE2DB)
    );

    companion object {
        fun fromBreed(breed: String, avatarKey: String = ""): BreedArchetype {
            val normalized = breed.lowercase()
            return when {
                listOf("corgi", "pembroke", "cardigan", "dachshund", "basset", "wiener").any { it in normalized } -> CORGI_LOW
                listOf("golden", "retriever", "labrador", "lab ", "spaniel", "setter").any { it in normalized } ||
                    normalized == "lab" -> RETRIEVER
                listOf("aussie", "australian", "shepherd", "collie", "heeler", "kelpie").any { it in normalized } -> HERDER
                listOf("french", "frenchie", "bulldog", "pug", "boston", "boxer", "shih").any { it in normalized } -> BRACHY
                listOf("husky", "siberian", "malamute", "shiba", "akita", "spitz", "samoyed", "pomeranian").any { it in normalized } -> SPITZ
                listOf("poodle", "doodle", "bichon", "maltese", "terrier", "schnauzer").any { it in normalized } -> DOODLE
                avatarKey == "img_pet_corgi" -> CORGI_LOW
                avatarKey == "img_pet_golden" -> RETRIEVER
                avatarKey == "img_pet_aussie" -> HERDER
                avatarKey == "img_pet_frenchie" -> BRACHY
                avatarKey == "img_pet_husky" -> SPITZ
                else -> MIXED
            }
        }
    }
}

enum class PlayStyleVisual(
    val activityLabel: String,
    val shortLabel: String,
    val accentColor: Color,
    val containerColor: Color,
    val icon: ImageVector
) {
    FETCH(
        activityLabel = PlayActivity.FETCH.label,
        shortLabel = "Fetch",
        accentColor = Color(0xFF2F6F4E),
        containerColor = Color(0xFFD9F3E2),
        icon = Icons.Rounded.SportsBaseball
    ),
    TRAIL(
        activityLabel = PlayActivity.TRAIL_WALK.label,
        shortLabel = "Trails",
        accentColor = Color(0xFF4D6B2A),
        containerColor = Color(0xFFE5F2D2),
        icon = Icons.Rounded.Terrain
    ),
    OFF_LEASH(
        activityLabel = PlayActivity.OFF_LEASH_PLAY.label,
        shortLabel = "Zoomies",
        accentColor = Color(0xFFD95338),
        containerColor = Color(0xFFFFE2DB),
        icon = Icons.Rounded.Pets
    ),
    PUPPUCCINO(
        activityLabel = PlayActivity.PUPPUCCINO.label,
        shortLabel = "Cafe",
        accentColor = Color(0xFF8A5432),
        containerColor = Color(0xFFF6E5D8),
        icon = Icons.Rounded.LocalCafe
    ),
    AGILITY(
        activityLabel = PlayActivity.AGILITY.label,
        shortLabel = "Agility",
        accentColor = Color(0xFF7B4CA0),
        containerColor = Color(0xFFEDE1FA),
        icon = Icons.Rounded.Bolt
    ),
    GENTLE(
        activityLabel = PlayActivity.GENTLE_SOCIAL.label,
        shortLabel = "Gentle",
        accentColor = Color(0xFFC2466B),
        containerColor = Color(0xFFFFE0EA),
        icon = Icons.Rounded.Favorite
    );

    companion object {
        fun fromPet(activities: List<String>, energyLevel: EnergyLevel): PlayStyleVisual {
            val first = activities.firstOrNull().orEmpty()
            return entries.firstOrNull { it.activityLabel.equals(first, ignoreCase = true) }
                ?: when (energyLevel) {
                    EnergyLevel.HIGH_ENERGY -> AGILITY
                    EnergyLevel.CHILL -> GENTLE
                    EnergyLevel.MODERATE -> OFF_LEASH
                }
        }
    }
}

@Composable
fun BreedSilhouetteIcon(
    archetype: BreedArchetype,
    tint: Color,
    detailTint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        when (archetype) {
            BreedArchetype.CORGI_LOW -> {
                // Tall rounded upright fox ears + triangular face + muzzle blaze
                val headPath = Path().apply {
                    moveTo(w * 0.16f, h * 0.44f)
                    lineTo(w * 0.22f, h * 0.10f)
                    quadraticTo(w * 0.34f, h * 0.08f, w * 0.40f, h * 0.32f)
                    lineTo(w * 0.60f, h * 0.32f)
                    quadraticTo(w * 0.66f, h * 0.08f, w * 0.78f, h * 0.10f)
                    lineTo(w * 0.84f, h * 0.44f)
                    quadraticTo(w * 0.88f, h * 0.72f, w * 0.50f, h * 0.88f)
                    quadraticTo(w * 0.12f, h * 0.72f, w * 0.16f, h * 0.44f)
                    close()
                }
                drawPath(headPath, color = tint, style = Fill)

                // White fox-blaze down the nose bridge
                val blaze = Path().apply {
                    moveTo(w * 0.50f, h * 0.40f)
                    lineTo(w * 0.59f, h * 0.72f)
                    lineTo(w * 0.50f, h * 0.84f)
                    lineTo(w * 0.41f, h * 0.72f)
                    close()
                }
                drawPath(blaze, color = detailTint.copy(alpha = 0.85f), style = Fill)
                drawCircle(color = tint, radius = w * 0.07f, center = Offset(w * 0.50f, h * 0.74f))
            }

            BreedArchetype.RETRIEVER -> {
                // Smooth dome head + soft long floppy ears on both sides
                drawCircle(color = tint, radius = w * 0.31f, center = Offset(w * 0.50f, h * 0.52f))
                val leftEar = Path().apply {
                    moveTo(w * 0.24f, h * 0.32f)
                    quadraticTo(w * 0.06f, h * 0.44f, w * 0.12f, h * 0.74f)
                    quadraticTo(w * 0.19f, h * 0.84f, w * 0.28f, h * 0.64f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(w * 0.76f, h * 0.32f)
                    quadraticTo(w * 0.94f, h * 0.44f, w * 0.88f, h * 0.74f)
                    quadraticTo(w * 0.81f, h * 0.84f, w * 0.72f, h * 0.64f)
                    close()
                }
                drawPath(leftEar, color = tint, style = Fill)
                drawPath(rightEar, color = tint, style = Fill)
                drawOval(
                    color = detailTint.copy(alpha = 0.85f),
                    topLeft = Offset(w * 0.36f, h * 0.56f),
                    size = Size(w * 0.28f, h * 0.22f)
                )
                drawCircle(color = tint, radius = w * 0.065f, center = Offset(w * 0.50f, h * 0.63f))
            }

            BreedArchetype.HERDER -> {
                // Alert semi-tipped shepherd ears + fluffy cheek ruff
                val face = Path().apply {
                    moveTo(w * 0.19f, h * 0.46f)
                    lineTo(w * 0.23f, h * 0.16f)
                    lineTo(w * 0.36f, h * 0.28f)
                    lineTo(w * 0.64f, h * 0.28f)
                    lineTo(w * 0.77f, h * 0.16f)
                    lineTo(w * 0.81f, h * 0.46f)
                    lineTo(w * 0.89f, h * 0.60f)
                    quadraticTo(w * 0.70f, h * 0.88f, w * 0.50f, h * 0.88f)
                    quadraticTo(w * 0.30f, h * 0.88f, w * 0.11f, h * 0.60f)
                    close()
                }
                drawPath(face, color = tint, style = Fill)
                // Folded ear-tip accents
                drawLine(
                    color = detailTint.copy(alpha = 0.8f),
                    start = Offset(w * 0.23f, h * 0.24f),
                    end = Offset(w * 0.32f, h * 0.34f),
                    strokeWidth = w * 0.06f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = detailTint.copy(alpha = 0.8f),
                    start = Offset(w * 0.77f, h * 0.24f),
                    end = Offset(w * 0.68f, h * 0.34f),
                    strokeWidth = w * 0.06f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = detailTint, radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.68f))
            }

            BreedArchetype.BRACHY -> {
                // Iconic wide rounded Frenchie bat-ears + compact square muzzle
                drawOval(
                    color = tint,
                    topLeft = Offset(w * 0.13f, h * 0.10f),
                    size = Size(w * 0.26f, h * 0.40f)
                )
                drawOval(
                    color = tint,
                    topLeft = Offset(w * 0.61f, h * 0.10f),
                    size = Size(w * 0.26f, h * 0.40f)
                )
                drawOval(
                    color = tint,
                    topLeft = Offset(w * 0.18f, h * 0.34f),
                    size = Size(w * 0.64f, h * 0.54f)
                )
                // Inner ear curves & compact snout
                drawOval(
                    color = detailTint.copy(alpha = 0.75f),
                    topLeft = Offset(w * 0.20f, h * 0.18f),
                    size = Size(w * 0.11f, h * 0.18f)
                )
                drawOval(
                    color = detailTint.copy(alpha = 0.75f),
                    topLeft = Offset(w * 0.69f, h * 0.18f),
                    size = Size(w * 0.11f, h * 0.18f)
                )
                drawOval(
                    color = detailTint.copy(alpha = 0.9f),
                    topLeft = Offset(w * 0.34f, h * 0.60f),
                    size = Size(w * 0.32f, h * 0.20f)
                )
                drawCircle(color = tint, radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.66f))
            }

            BreedArchetype.SPITZ -> {
                // Sharp triangular wolf/husky ears + pointed cheek tufts + forehead mask
                val huskyHead = Path().apply {
                    moveTo(w * 0.18f, h * 0.48f)
                    lineTo(w * 0.24f, h * 0.10f)
                    lineTo(w * 0.42f, h * 0.30f)
                    lineTo(w * 0.58f, h * 0.30f)
                    lineTo(w * 0.76f, h * 0.10f)
                    lineTo(w * 0.82f, h * 0.48f)
                    lineTo(w * 0.90f, h * 0.62f)
                    lineTo(w * 0.50f, h * 0.90f)
                    lineTo(w * 0.10f, h * 0.62f)
                    close()
                }
                drawPath(huskyHead, color = tint, style = Fill)

                val mask = Path().apply {
                    moveTo(w * 0.50f, h * 0.36f)
                    lineTo(w * 0.68f, h * 0.58f)
                    lineTo(w * 0.50f, h * 0.84f)
                    lineTo(w * 0.32f, h * 0.58f)
                    close()
                }
                drawPath(mask, color = detailTint.copy(alpha = 0.88f), style = Fill)
                drawCircle(color = tint, radius = w * 0.065f, center = Offset(w * 0.50f, h * 0.70f))
            }

            BreedArchetype.DOODLE -> {
                // Fluffy cloud topknot + curly side ears + round snout
                drawCircle(color = tint, radius = w * 0.24f, center = Offset(w * 0.50f, h * 0.28f))
                drawCircle(color = tint, radius = w * 0.16f, center = Offset(w * 0.34f, h * 0.28f))
                drawCircle(color = tint, radius = w * 0.16f, center = Offset(w * 0.66f, h * 0.28f))
                // Curly drop ears
                drawOval(
                    color = tint,
                    topLeft = Offset(w * 0.12f, h * 0.36f),
                    size = Size(w * 0.22f, h * 0.40f)
                )
                drawOval(
                    color = tint,
                    topLeft = Offset(w * 0.66f, h * 0.36f),
                    size = Size(w * 0.22f, h * 0.40f)
                )
                // Face & muzzle puff
                drawCircle(color = tint, radius = w * 0.26f, center = Offset(w * 0.50f, h * 0.58f))
                drawCircle(
                    color = detailTint.copy(alpha = 0.9f),
                    radius = w * 0.12f,
                    center = Offset(w * 0.50f, h * 0.66f)
                )
                drawCircle(color = tint, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.63f))
            }

            BreedArchetype.MIXED -> {
                // Classic friendly pup head with tilted ears
                drawCircle(color = tint, radius = w * 0.30f, center = Offset(w * 0.50f, h * 0.54f))
                val leftEar = Path().apply {
                    moveTo(w * 0.25f, h * 0.34f)
                    lineTo(w * 0.11f, h * 0.24f)
                    lineTo(w * 0.14f, h * 0.60f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(w * 0.75f, h * 0.34f)
                    lineTo(w * 0.89f, h * 0.24f)
                    lineTo(w * 0.86f, h * 0.60f)
                    close()
                }
                drawPath(leftEar, color = tint, style = Fill)
                drawPath(rightEar, color = tint, style = Fill)
                drawCircle(
                    color = detailTint.copy(alpha = 0.85f),
                    radius = w * 0.11f,
                    center = Offset(w * 0.50f, h * 0.66f)
                )
                drawCircle(color = tint, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.63f))
            }
        }
    }
}

@Composable
fun PetCustomMapMarker(
    pet: NearbyPetCandidate,
    isSelected: Boolean,
    displayMode: MarkerDisplayMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val breedArchetype = BreedArchetype.fromBreed(pet.breed, pet.avatarKey)
    val playStyle = PlayStyleVisual.fromPet(pet.activities, pet.energyLevel)
    val pinHeadSize by animateDpAsState(
        targetValue = if (isSelected) 54.dp else 44.dp,
        animationSpec = spring(stiffness = 380f),
        label = "pin_head_size"
    )

    val outerColor = when {
        isSelected -> TerracottaPrimary
        pet.compatibilityScore >= 94 -> GoldenAmber
        else -> breedArchetype.accentColor
    }

    val markerDescription = buildString {
        append("${pet.name}, ${pet.breed}, ${playStyle.activityLabel} play style, ${pet.distanceKm} km away")
        if (pet.hasVerifiedDocs()) append(", Verified Pet")
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics { contentDescription = markerDescription }
            .clickable(onClick = onClick)
            .testTag("map_pet_pin_${pet.id}")
    ) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.size(width = pinHeadSize + 14.dp, height = pinHeadSize + 10.dp)
        ) {
            // Teardrop Map Pin Silhouette with Pointer Tip
            Canvas(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(width = pinHeadSize, height = pinHeadSize + 8.dp)
            ) {
                val w = size.width
                val headDiameter = w
                val radius = headDiameter / 2f
                val center = Offset(w / 2f, radius)

                val pointerPath = Path().apply {
                    moveTo(w * 0.24f, radius + radius * 0.52f)
                    lineTo(w * 0.50f, size.height)
                    lineTo(w * 0.76f, radius + radius * 0.52f)
                    close()
                }
                drawPath(pointerPath, color = outerColor, style = Fill)
                drawCircle(color = outerColor, radius = radius, center = center)
                drawCircle(
                    color = Color.White,
                    radius = radius - 3.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // Inner Pin Face: either Custom Breed Silhouette Icon or Pet Photo
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp)
                    .size(pinHeadSize - 8.dp)
                    .clip(CircleShape)
                    .background(breedArchetype.containerColor)
            ) {
                if (displayMode == MarkerDisplayMode.BREED_AND_STYLE) {
                    BreedSilhouetteIcon(
                        archetype = breedArchetype,
                        tint = breedArchetype.accentColor,
                        detailTint = Color.White,
                        modifier = Modifier.size((pinHeadSize - 16.dp))
                    )
                } else {
                    PetPhotoImage(
                        avatarKey = pet.avatarKey,
                        photoUri = pet.photoUri,
                        photoData = pet.photoData,
                        contentDescription = "${pet.name}, ${pet.breed}",
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Top-Right Play Style Medallion
            Surface(
                shape = CircleShape,
                color = playStyle.containerColor,
                border = BorderStroke(1.5.dp, Color.White),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-1).dp, y = (-2).dp)
                    .size(if (isSelected) 24.dp else 20.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = playStyle.icon,
                        contentDescription = playStyle.activityLabel,
                        tint = playStyle.accentColor,
                        modifier = Modifier.size(if (isSelected) 14.dp else 12.dp)
                    )
                }
            }

            // Top-Left Verified Pet Medallion (if vaccination documentation is provided)
            if (pet.hasVerifiedDocs()) {
                Surface(
                    shape = CircleShape,
                    color = MeadowSage,
                    border = BorderStroke(1.5.dp, Color.White),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = 1.dp, y = (-2).dp)
                        .size(if (isSelected) 20.dp else 17.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = "Verified Pet",
                            tint = Color.White,
                            modifier = Modifier.size(if (isSelected) 12.dp else 10.dp)
                        )
                    }
                }
            }
        }

        // Compact Label Pill: Name + Breed or Play Style at a glance
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isSelected) TerracottaPrimary else Color.White.copy(alpha = 0.96f),
            border = if (isSelected) null else BorderStroke(0.8.dp, breedArchetype.accentColor.copy(alpha = 0.45f)),
            shadowElevation = if (isSelected) 4.dp else 2.dp
        ) {
            Text(
                text = if (isSelected) {
                    "${pet.name} · ${breedArchetype.shortLabel}"
                } else {
                    "${pet.name} · ${playStyle.shortLabel}"
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = if (isSelected) Color.White else Color(0xFF231F1D),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapMarkerLegendCard(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("map_marker_legend_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Map Pin Guide",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("map_legend_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close map legend",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = "Breed Silhouettes",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BreedArchetype.entries.filter { it != BreedArchetype.MIXED }.forEach { breed ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = breed.containerColor,
                        border = BorderStroke(0.8.dp, breed.accentColor.copy(alpha = 0.45f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            BreedSilhouetteIcon(
                                archetype = breed,
                                tint = breed.accentColor,
                                detailTint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = breed.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF231F1D)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Text(
                text = "Play Style Badges",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PlayStyleVisual.entries.forEach { style ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = style.containerColor
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = style.icon,
                                contentDescription = null,
                                tint = style.accentColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = style.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = style.accentColor
                            )
                        }
                    }
                }
            }
        }
    }
}
