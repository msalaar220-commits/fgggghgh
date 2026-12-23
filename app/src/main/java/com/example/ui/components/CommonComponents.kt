package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonContainer
import com.example.ui.theme.ClinicalTeal
import com.example.ui.theme.ClinicalTealContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.OnAlertCrimsonContainer
import com.example.ui.theme.OnClinicalTealContainer
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.OnWarmAmberContainer
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberContainer
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

fun formatPkr(amount: Double): String {
  val fmt = NumberFormat.getNumberInstance(Locale.US).apply {
    maximumFractionDigits = 0
  }
  return "PKR ${fmt.format(amount)}"
}

fun formatTimestamp(timestamp: Timestamp?): String {
  if (timestamp == null) return "Just now"
  return try {
    SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(timestamp.toDate())
  } catch (_: Exception) {
    "Recent"
  }
}

fun statusLabel(raw: String): String =
  raw.replace('_', ' ').replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }

@Composable
fun StatusPill(
  status: String,
  modifier: Modifier = Modifier,
) {
  val (bg, fg) = when (status.lowercase()) {
    "approved", "delivered", "paid", "collected", "completed", "ready_for_pickup" ->
      EmeraldContainer to OnEmeraldContainer
    "placed", "accepted", "confirmed", "assigned", "collecting", "in_transit", "preparing", "picked_up", "under_review" ->
      ClinicalTealContainer to OnClinicalTealContainer
    "pending", "submitted", "verification", "unassigned", "more_info_required", "held" ->
      WarmAmberContainer to OnWarmAmberContainer
    "rejected", "cancelled", "suspended", "failed" ->
      AlertCrimsonContainer to OnAlertCrimsonContainer
    else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
  }

  Surface(
    color = bg,
    shape = RoundedCornerShape(999.dp),
    modifier = modifier,
  ) {
    Text(
      text = statusLabel(status),
      color = fg,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun RxBadge(
  requiresPrescription: Boolean,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = if (requiresPrescription) WarmAmberContainer else EmeraldContainer,
    shape = RoundedCornerShape(8.dp),
    modifier = modifier,
  ) {
    Text(
      text = if (requiresPrescription) "Rx Required" else "OTC",
      color = if (requiresPrescription) OnWarmAmberContainer else OnEmeraldContainer,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

@Composable
fun MetricCard(
  title: String,
  value: String,
  subtitle: String? = null,
  accent: Color = MaterialTheme.colorScheme.primary,
  modifier: Modifier = Modifier,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shape = MaterialTheme.shapes.large,
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        color = accent,
        fontWeight = FontWeight.Bold,
      )
      if (!subtitle.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shape = MaterialTheme.shapes.large,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .fillMaxWidth()
        .padding(28.dp),
    ) {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.size(56.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp),
          )
        }
      }
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (!actionLabel.isNullOrBlank() && onAction != null) {
        Spacer(modifier = Modifier.height(16.dp))
        Button(
          onClick = onAction,
          shape = MaterialTheme.shapes.medium,
          contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        ) {
          Text(actionLabel)
        }
      }
    }
  }
}

@Composable
fun LoadingCard(message: String = "Loading marketplace data…") {
  Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier
      .fillMaxWidth()
      .padding(32.dp),
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      CircularProgressIndicator(
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(32.dp),
        strokeWidth = 3.dp,
      )
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun ErrorCard(message: String) {
  Card(
    colors = CardDefaults.cardColors(containerColor = AlertCrimsonContainer),
    border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.3f)),
    shape = MaterialTheme.shapes.large,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(16.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.ErrorOutline,
        contentDescription = "Error",
        tint = AlertCrimson,
        modifier = Modifier.size(22.dp),
      )
      Spacer(modifier = Modifier.width(12.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = OnAlertCrimsonContainer,
      )
    }
  }
}

@Composable
fun QuantityStepper(
  value: Long,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant,
    shape = RoundedCornerShape(12.dp),
    modifier = modifier,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(onClick = onDecrement) {
        Icon(
          imageVector = Icons.Outlined.Remove,
          contentDescription = "Decrease quantity",
          modifier = Modifier.size(18.dp),
          tint = MaterialTheme.colorScheme.primary,
        )
      }
      Text(
        text = value.toString(),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = 4.dp),
      )
      IconButton(onClick = onIncrement) {
        Icon(
          imageVector = Icons.Outlined.Add,
          contentDescription = "Increase quantity",
          modifier = Modifier.size(18.dp),
          tint = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
fun AccessRestrictedCard(
  title: String,
  body: String,
  modifier: Modifier = Modifier,
) {
  EmptyStateCard(
    icon = Icons.Outlined.VerifiedUser,
    title = title,
    subtitle = body,
    modifier = modifier,
  )
}

@Composable
fun SectionHeader(
  title: String,
  actionText: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier = modifier.fillMaxWidth(),
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onBackground,
    )
    if (!actionText.isNullOrBlank() && onAction != null) {
      Surface(
        onClick = onAction,
        color = Color.Transparent,
        shape = RoundedCornerShape(8.dp),
      ) {
        Text(
          text = actionText,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
        )
      }
    }
  }
}

@Composable
fun TrustLineChip(
  icon: ImageVector = Icons.Outlined.MedicalServices,
  label: String,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shape = RoundedCornerShape(999.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = EmeraldPrimary,
        modifier = Modifier.size(14.dp),
      )
      Spacer(modifier = Modifier.width(5.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
