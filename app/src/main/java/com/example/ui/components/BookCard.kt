package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.Book
import com.example.ui.theme.*

@Composable
fun BookCoverImage(
    coverKey: String,
    title: String,
    modifier: Modifier = Modifier,
    elevation: Dp = 6.dp
) {
    val isUrl = coverKey.startsWith("http://") || coverKey.startsWith("https://")
    
    // Select premium design profiles based on coverKey if not a URL
    val (brush, icon, iconColor) = remember(coverKey) {
        if (isUrl) {
            Triple(
                Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF475569))),
                Icons.Default.Book,
                Color.White
            )
        } else {
            when (coverKey) {
                "swordmaster" -> Triple(
                    Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF3F51B5), Color(0xFF00E5FF))),
                    Icons.Default.Bolt,
                    Color(0xFF00E5FF)
                )
                "alchemist" -> Triple(
                    Brush.linearGradient(listOf(Color(0xFF2C1A04), Color(0xFFD97706), Color(0xFFFCD34D))),
                    Icons.Default.Update, // representing clock/hourglass icon
                    Color(0xFFFBBF24)
                )
                "necromancer" -> Triple(
                    Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF10B981), Color(0xFF064E3B))),
                    Icons.Default.AddModerator, // representing shield/dungeon devouring icon
                    Color(0xFF34D399)
                )
                "windrider" -> Triple(
                    Brush.linearGradient(listOf(Color(0xFF065F46), Color(0xFF059669), Color(0xFF1F2937))),
                    Icons.Default.DirectionsBike,
                    Color(0xFF34D399)
                )
                "cherryblossom" -> Triple(
                    Brush.linearGradient(listOf(Color(0xFF312E81), Color(0xFFDB2777), Color(0xFFFBCFE8))),
                    Icons.Default.Favorite,
                    Color(0xFFF472B6)
                )
                "martialarts" -> Triple(
                    Brush.linearGradient(listOf(Color(0xFF000000), Color(0xFF451A03), Color(0xFFD97706))),
                    Icons.Default.AutoAwesome, // representing legendary dragon cauldron
                    Color(0xFFFBBF24)
                )
                else -> Triple(
                    Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF475569))),
                    Icons.Default.Book,
                    Color.White
                )
            }
        }
    }

    Box(
        modifier = modifier
            .shadow(elevation, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(brush)
            .testTag("book_cover_${coverKey}")
    ) {
        if (isUrl) {
            coil.compose.AsyncImage(
                model = coverKey,
                contentDescription = "Cover for $title",
                modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop
            )
        } else {
            // Draw underlying geometric depth lines for a highly polished luxury book cover look
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.04f),
                    radius = size.width * 0.7f,
                    center = Offset(size.width * 0.8f, size.height * 0.2f)
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.05f),
                    start = Offset(0f, size.height * 0.7f),
                    end = Offset(size.width, size.height * 0.4f),
                    strokeWidth = 3f
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.04f),
                    start = Offset(0f, size.height * 0.8f),
                    end = Offset(size.width, size.height * 0.5f),
                    strokeWidth = 5f
                )
            }
        }

        // Standard spine representation (Kindle edge binding highlight)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(7.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.35f),
                            Color.White.copy(alpha = 0.15f),
                            Color.Transparent
                        )
                    )
                )
                .align(Alignment.CenterStart)
        )

        // Contents (Only overlays if NOT a URL)
        if (!isUrl) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header Tag (Novel vs Manga badge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (coverKey.startsWith("manga")) "MANGA" else "NOVEL",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }

                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Central stylized title typography representing Kindle alignment
                Column {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        color = Color.White,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 19.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(2.dp)
                            .background(iconColor.copy(alpha = 0.8f))
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookListItem(
    book: Book,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("book_item_${book.id}")
    ) {
        Row(
            modifier = Modifier
                .padding(10.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BookCoverImage(
                coverKey = book.coverUrl,
                title = book.title,
                modifier = Modifier
                    .width(70.dp)
                    .height(105.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = "By ${book.author}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Rating",
                        tint = WarmOrangeAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = book.rating.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = book.status,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (book.status == "Completed") BrandTertiary else BrandSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Genres tags list
                BoxWithConstraints {
                    val availableWidth = maxWidth
                    val tags = book.genreListString.split(", ")
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        tags.take(2).forEach { tag ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = tag,
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}
