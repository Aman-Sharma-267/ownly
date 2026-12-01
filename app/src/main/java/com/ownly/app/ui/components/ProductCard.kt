package com.ownly.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ownly.app.data.model.Product
import com.ownly.app.data.model.WarrantyStatus
import com.ownly.app.data.model.daysLeft
import com.ownly.app.ui.theme.BrandMist
import com.ownly.app.ui.theme.WarrantyExpired
import com.ownly.app.ui.theme.WarrantyExpiring
import com.ownly.app.ui.theme.WarrantyHealthy
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun warrantyColor(status: WarrantyStatus): Color = when (status) {
    WarrantyStatus.EXPIRED -> WarrantyExpired
    WarrantyStatus.EXPIRING -> WarrantyExpiring
    WarrantyStatus.HEALTHY -> WarrantyHealthy
    WarrantyStatus.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
}

/** Pill badge like "35 days left" / "Warranty ended" / "No warranty on record". */
@Composable
fun WarrantyBadge(warrantyEndDate: Long?, modifier: Modifier = Modifier) {
    val status = WarrantyStatus.of(warrantyEndDate)
    val label = when (status) {
        WarrantyStatus.NONE -> "No warranty"
        WarrantyStatus.EXPIRED -> "Warranty ended"
        else -> {
            val d = daysLeft(warrantyEndDate)
            if (d == 0) "Expires today" else "$d days left"
        }
    }
    val tint = warrantyColor(status)
    Surface(
        color = tint.copy(alpha = 0.10f),
        contentColor = tint,
        shape = RoundedCornerShape(50),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(6.dp)
                    .background(tint, CircleShape),
            )
            Spacer(Modifier.width(6.dp))
            Text(text = label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** Product card shown on the Home screen. */
@Composable
fun ProductCard(
    product: Product,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (product.photoUrl != null) {
                CloudImage(
                    model = product.photoUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(BrandMist),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Inventory2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    product.name.ifBlank { "Unnamed product" },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                )
                val brand = product.brand.ifBlank { null }
                if (brand != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        brand,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(8.dp))
                WarrantyBadge(product.warrantyEndDate)
            }
            product.price?.let { price ->
                Spacer(Modifier.width(8.dp))
                Text(
                    text = formatPrice(price),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
        }
    }
}

fun formatPrice(price: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.getDefault())
    nf.maximumFractionDigits = 2
    return "₹" + nf.format(price)
}

private val dayFormat = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
fun formatDate(millis: Long): String = dayFormat.format(Date(millis))
