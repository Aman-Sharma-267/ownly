package com.ownly.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.Card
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
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ownly.app.data.model.Product
import com.ownly.app.data.model.WarrantyStatus
import com.ownly.app.data.model.daysLeft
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

/** Badge like "35 days left" / "Warranty ended" / "No warranty on record". */
@Composable
fun WarrantyBadge(warrantyEndDate: Long?, modifier: Modifier = Modifier) {
    val status = WarrantyStatus.of(warrantyEndDate)
    val label = when (status) {
        WarrantyStatus.NONE -> "No warranty on record"
        WarrantyStatus.EXPIRED -> "Warranty ended"
        else -> {
            val d = daysLeft(warrantyEndDate)
            if (d == 0) "Expires today" else "$d days left"
        }
    }
    Surface(
        color = warrantyColor(status).copy(alpha = 0.12f),
        contentColor = warrantyColor(status),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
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
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (product.photoUrl != null) {
                AsyncImage(
                    model = product.photoUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Inventory2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(16.dp)
                            .size(40.dp),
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
                val sub = listOfNotNull(
                    product.brand.ifBlank { null },
                    product.price?.let { formatPrice(it) },
                ).joinToString(" · ")
                if (sub.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        sub,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(6.dp))
                WarrantyBadge(product.warrantyEndDate)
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
