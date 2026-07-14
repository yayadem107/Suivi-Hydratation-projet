package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.WaterIntake
import com.example.ui.DailyIntakeHistory
import com.example.ui.WaterViewModel
import com.example.ui.theme.ElegantBorderColor
import com.example.ui.theme.ElegantCyanContainer
import com.example.ui.theme.ElegantCyanPrimary
import com.example.ui.theme.ElegantCyanSecondary
import com.example.ui.theme.ElegantDarkBackground
import com.example.ui.theme.ElegantDarkSurface
import com.example.ui.theme.ElegantMutedText
import com.example.ui.theme.ElegantRed
import com.example.ui.theme.MyApplicationTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

// =============================================================================
// ACTIVITY
// =============================================================================

class MainActivity : ComponentActivity() {
    private val viewModel: WaterViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    HydrationScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

// =============================================================================
// STATEFUL SCREEN (relié au ViewModel réel - utilisé par l'app)
// =============================================================================

@Composable
fun HydrationScreen(
    viewModel: WaterViewModel,
    modifier: Modifier = Modifier
) {
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val todayIntake by viewModel.todayIntakeMl.collectAsStateWithLifecycle()
    val streak by viewModel.streakDays.collectAsStateWithLifecycle()
    val todayRecords by viewModel.todayRecords.collectAsStateWithLifecycle()
    val goalMl by viewModel.goalMl.collectAsStateWithLifecycle()
    val last7Days by viewModel.last7DaysIntake.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()

    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.setNotificationsEnabled(true)
            Toast.makeText(context, "Rappels activés !", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(
                context,
                "Permission refusée. Les notifications ne peuvent pas être affichées.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    HydrationScreenContent(
        progress = progress,
        todayIntakeMl = todayIntake,
        streakDays = streak,
        todayRecords = todayRecords,
        goalMl = goalMl,
        last7Days = last7Days,
        notificationsEnabled = notificationsEnabled,
        onAddWater = { amount -> viewModel.addWater(amount) },
        onUndoLast = { viewModel.undoLast() },
        onResetToday = { viewModel.resetToday() },
        onUpdateGoal = { newGoal -> viewModel.updateGoal(newGoal) },
        onRemoveRecord = { record -> viewModel.removeRecord(record) },
        onToggleNotifications = { enabled ->
            if (enabled) {
                val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                } else {
                    true
                }

                if (hasPermission) {
                    viewModel.setNotificationsEnabled(true)
                    Toast.makeText(context, "Rappels activés !", Toast.LENGTH_SHORT).show()
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            } else {
                viewModel.setNotificationsEnabled(false)
                Toast.makeText(context, "Rappels désactivés !", Toast.LENGTH_SHORT).show()
            }
        },
        onTestNotification = {
            viewModel.triggerInstantReminder()
            Toast.makeText(context, "Rappel de test planifié !", Toast.LENGTH_SHORT).show()
        },
        modifier = modifier
    )
}

// =============================================================================
// STATELESS SCREEN (aucune dépendance au ViewModel -> previewable à 100%)
// =============================================================================

@Composable
fun HydrationScreenContent(
    progress: Float,
    todayIntakeMl: Int,
    streakDays: Int,
    todayRecords: List<WaterIntake>,
    goalMl: Int,
    last7Days: List<DailyIntakeHistory>,
    notificationsEnabled: Boolean,
    onAddWater: (Int) -> Unit,
    onUndoLast: () -> Unit,
    onResetToday: () -> Unit,
    onUpdateGoal: (Int) -> Unit,
    onRemoveRecord: (WaterIntake) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onTestNotification: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    var showResetConfirmation by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }

    if (showResetConfirmation) {
        AlertDialog(
            onDismissRequest = { showResetConfirmation = false },
            title = { Text("Réinitialiser l'hydratation", fontWeight = FontWeight.Bold) },
            text = { Text("Voulez-vous vraiment effacer votre historique de consommation pour aujourd'hui ?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ElegantRed),
                    onClick = {
                        onResetToday()
                        showResetConfirmation = false
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        Toast.makeText(context, "Hydratation réinitialisée !", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Réinitialiser")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmation = false }) {
                    Text("Annuler")
                }
            }
        )
    }

    if (showGoalDialog) {
        GoalDialog(
            currentGoal = goalMl,
            onDismiss = { showGoalDialog = false },
            onConfirm = { newGoal ->
                onUpdateGoal(newGoal)
                showGoalDialog = false
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                Toast.makeText(context, "Objectif mis à jour à $newGoal ml !", Toast.LENGTH_SHORT).show()
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ElegantDarkBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "OBJECTIF JOURNALIER",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = ElegantCyanPrimary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Hydratation",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            letterSpacing = (-0.5).sp
                        )
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(ElegantDarkSurface)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Whatshot,
                            contentDescription = "Série de jours",
                            tint = ElegantCyanPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "$streakDays ${if (streakDays > 1) "Jours" else "Jour"}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                    }

                    IconButton(
                        onClick = { showGoalDialog = true },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElegantDarkSurface)
                            .testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Modifier l'objectif",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressWater(
                            progress = progress,
                            currentAmountMl = todayIntakeMl,
                            goalMl = goalMl,
                            modifier = Modifier.testTag("today_progress_circle")
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        val remainingMl = (goalMl - todayIntakeMl).coerceAtLeast(0)
                        StatCard(
                            label = "Restant",
                            value = "$remainingMl ml",
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            label = "Série",
                            value = "$streakDays ${if (streakDays > 1) "Jours" else "Jour"}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Button(
                        onClick = {
                            onAddWater(250)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            Toast.makeText(context, "+250 ml d'eau !", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElegantCyanPrimary,
                            contentColor = Color(0xFF00363D)
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .testTag("add_250ml_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WaterDrop,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "Ajouter 250ml",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onAddWater(500)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                Toast.makeText(context, "+500 ml d'eau !", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ElegantCyanPrimary),
                            border = BorderStroke(1.dp, ElegantBorderColor),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("add_500ml_button")
                        ) {
                            Text("+500 ml", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                        }

                        OutlinedButton(
                            onClick = {
                                onUndoLast()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                Toast.makeText(context, "Dernier ajout annulé !", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = ElegantMutedText,
                                disabledContentColor = ElegantMutedText.copy(alpha = 0.3f)
                            ),
                            border = BorderStroke(1.dp, ElegantBorderColor),
                            shape = RoundedCornerShape(16.dp),
                            enabled = todayRecords.isNotEmpty(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("undo_button")
                        ) {
                            Text("Annuler", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                        }

                        OutlinedButton(
                            onClick = { showResetConfirmation = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ElegantRed.copy(alpha = 0.9f)),
                            border = BorderStroke(1.dp, ElegantBorderColor),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("reset_button")
                        ) {
                            Text("Reset", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }

                item {
                    WaterBarChart(
                        historyList = last7Days,
                        goalMl = goalMl,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                item {
                    NotificationReminderCard(
                        enabled = notificationsEnabled,
                        onToggle = { enabled ->
                            onToggleNotifications(enabled)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onTestClick = onTestNotification
                    )
                }

                item {
                    Text(
                        text = "Historique d'aujourd'hui",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        ),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                if (todayRecords.isEmpty()) {
                    item { EmptyHistoryCard() }
                } else {
                    items(todayRecords, key = { it.id }) { record ->
                        WaterLogItem(
                            record = record,
                            onDelete = {
                                onRemoveRecord(record)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                Toast.makeText(context, "Entrée supprimée", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }
}

// =============================================================================
// SOUS-COMPOSANTS
// =============================================================================

@Composable
private fun GoalDialog(
    currentGoal: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var goalInput by remember { mutableStateOf(currentGoal.toString()) }
    var isError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Objectif quotidien",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Définissez votre objectif de consommation quotidienne en millilitres (ml) :",
                    style = MaterialTheme.typography.bodyMedium.copy(color = ElegantMutedText)
                )

                OutlinedTextField(
                    value = goalInput,
                    onValueChange = { newValue ->
                        if (newValue.all { it.isDigit() }) {
                            goalInput = newValue
                            val parsed = newValue.toIntOrNull() ?: 0
                            isError = newValue.isEmpty() || parsed <= 0 || parsed > 10000
                        }
                    },
                    label = { Text("Objectif (ml)") },
                    singleLine = true,
                    isError = isError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElegantCyanPrimary,
                        unfocusedBorderColor = ElegantBorderColor,
                        focusedLabelColor = ElegantCyanPrimary,
                        unfocusedLabelColor = ElegantMutedText,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_input_field")
                )

                if (isError) {
                    Text(
                        text = "Veuillez entrer une valeur valide entre 1 et 10000 ml.",
                        color = ElegantRed,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(1500, 2000, 2500, 3000).forEach { preset ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElegantDarkBackground)
                                .clickable {
                                    goalInput = preset.toString()
                                    isError = false
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$preset ml",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (goalInput == preset.toString()) ElegantCyanPrimary else Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isError && goalInput.isNotEmpty(),
                onClick = { onConfirm(goalInput.toIntOrNull() ?: 2000) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElegantCyanPrimary,
                    contentColor = Color(0xFF00363D)
                )
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = ElegantMutedText)
            ) {
                Text("Annuler")
            }
        },
        containerColor = ElegantDarkSurface,
        shape = RoundedCornerShape(28.dp)
    )
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(ElegantDarkSurface)
            .padding(16.dp)
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = ElegantMutedText,
                    fontWeight = FontWeight.Medium
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
    }
}

@Composable
private fun EmptyHistoryCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(ElegantDarkSurface)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Opacity,
                contentDescription = null,
                tint = ElegantMutedText.copy(alpha = 0.4f),
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = "Aucune gorgée aujourd'hui.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = ElegantMutedText,
                    fontWeight = FontWeight.Medium
                ),
                textAlign = TextAlign.Center
            )
            Text(
                text = "Commencez à boire de l'eau pour rester hydraté.",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = ElegantMutedText.copy(alpha = 0.7f)
                ),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun CircularProgressWater(
    progress: Float,
    currentAmountMl: Int,
    goalMl: Int,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "progressAnimation"
    )

    val animatedAmountMl by animateFloatAsState(
        targetValue = currentAmountMl.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "amountAnimation"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(260.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 16.dp.toPx()
            val center = size.center
            val radius = (size.minDimension - strokeWidth) / 2

            drawCircle(
                color = ElegantDarkSurface,
                radius = radius,
                center = center,
                style = Stroke(width = strokeWidth)
            )

            val sweepAngle = animatedProgress * 360f
            drawArc(
                color = ElegantCyanPrimary,
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            drawArc(
                color = ElegantCyanPrimary.copy(alpha = 0.25f),
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                style = Stroke(width = strokeWidth + 6.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val currentLiters = animatedAmountMl / 1000f
            val goalLiters = goalMl.toFloat() / 1000f

            Text(
                text = String.format(Locale.US, "%.2f", currentLiters),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = (-1.5).sp,
                    fontSize = 54.sp
                )
            )

            Text(
                text = String.format(Locale.US, "/ %.2f L", goalLiters),
                style = MaterialTheme.typography.titleMedium.copy(
                    color = ElegantMutedText,
                    fontWeight = FontWeight.Medium
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ElegantCyanContainer)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${(animatedProgress * 100).toInt()}% COMPLÉTÉ",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = ElegantCyanPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                )
            }
        }
    }
}

@Composable
fun WaterLogItem(
    record: WaterIntake,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val timeString = formatter.format(Date(record.timestamp))

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ElegantDarkSurface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ElegantCyanContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.LocalCafe,
                    contentDescription = null,
                    tint = ElegantCyanPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column {
                Text(
                    text = "${record.amountMl} ml d'eau",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
                Text(
                    text = "Enregistré à $timeString",
                    style = MaterialTheme.typography.bodySmall.copy(color = ElegantMutedText)
                )
            }
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("delete_item_button_${record.id}")
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Supprimer l'entrée",
                tint = ElegantRed.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun WaterBarChart(
    historyList: List<DailyIntakeHistory>,
    goalMl: Int,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = ElegantDarkSurface),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Consommation (7 derniers jours)",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            )
            Spacer(modifier = Modifier.height(16.dp))

            val maxAmount = remember(historyList, goalMl) {
                val maxHistory = historyList.maxOfOrNull { it.amountMl } ?: 0
                maxOf(maxHistory, goalMl, 1000).toFloat()
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                historyList.forEach { history ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ElegantDarkBackground)
                            )

                            val fillRatio = (history.amountMl.toFloat() / maxAmount).coerceIn(0f, 1f)
                            if (fillRatio > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight(fillRatio)
                                        .width(12.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (history.isGoalReached) ElegantCyanPrimary else ElegantCyanSecondary
                                        )
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = history.dayLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (history.isGoalReached) ElegantCyanPrimary else ElegantMutedText,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = "${history.amountMl}ml",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontSize = 9.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationReminderCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onTestClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = ElegantDarkSurface),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(ElegantCyanContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (enabled) Icons.Default.Notifications else Icons.Default.NotificationsOff,
                        contentDescription = null,
                        tint = ElegantCyanPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column {
                    Text(
                        text = "Rappels d'eau",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (enabled) "Rappel toutes les 2 heures" else "Désactivé",
                        style = MaterialTheme.typography.bodySmall.copy(color = ElegantMutedText)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (enabled) {
                    TextButton(
                        onClick = onTestClick,
                        colors = ButtonDefaults.textButtonColors(contentColor = ElegantCyanPrimary)
                    ) {
                        Text(
                            text = "Tester",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Switch(
                    checked = enabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ElegantCyanPrimary,
                        checkedTrackColor = ElegantCyanContainer,
                        uncheckedThumbColor = ElegantMutedText,
                        uncheckedTrackColor = ElegantDarkBackground
                    ),
                    modifier = Modifier.testTag("notification_reminder_switch")
                )
            }
        }
    }
}

// =============================================================================
// PREVIEWS — l'app complète est visible directement dans Android Studio
// =============================================================================

private val previewRecords = listOf(
    WaterIntake(id = 1, amountMl = 250, timestamp = System.currentTimeMillis() - 3_600_000),
    WaterIntake(id = 2, amountMl = 500, timestamp = System.currentTimeMillis() - 7_200_000),
    WaterIntake(id = 3, amountMl = 250, timestamp = System.currentTimeMillis() - 10_800_000)
)

private val previewHistory = listOf(
    DailyIntakeHistory(dayLabel = "Lun", dateLabel = "07/07", amountMl = 1800, isGoalReached = false),
    DailyIntakeHistory(dayLabel = "Mar", dateLabel = "08/07", amountMl = 2200, isGoalReached = true),
    DailyIntakeHistory(dayLabel = "Mer", dateLabel = "09/07", amountMl = 1500, isGoalReached = false),
    DailyIntakeHistory(dayLabel = "Jeu", dateLabel = "10/07", amountMl = 2000, isGoalReached = true),
    DailyIntakeHistory(dayLabel = "Ven", dateLabel = "11/07", amountMl = 1750, isGoalReached = false),
    DailyIntakeHistory(dayLabel = "Sam", dateLabel = "12/07", amountMl = 2500, isGoalReached = true),
    DailyIntakeHistory(dayLabel = "Dim", dateLabel = "13/07", amountMl = 1000, isGoalReached = false)
)

@Preview(
    name = "Écran complet - Rempli",
    showBackground = true,
    showSystemUi = true,
    backgroundColor = 0xFF111318
)
@Composable
private fun HydrationScreenFullPreview() {
    MyApplicationTheme {
        HydrationScreenContent(
            progress = 0.65f,
            todayIntakeMl = 1300,
            streakDays = 5,
            todayRecords = previewRecords,
            goalMl = 2000,
            last7Days = previewHistory,
            notificationsEnabled = true,
            onAddWater = {},
            onUndoLast = {},
            onResetToday = {},
            onUpdateGoal = {},
            onRemoveRecord = {},
            onToggleNotifications = {},
            onTestNotification = {}
        )
    }
}

@Preview(
    name = "Écran complet - Vide",
    showBackground = true,
    showSystemUi = true,
    backgroundColor = 0xFF111318
)
@Composable
private fun HydrationScreenEmptyPreview() {
    MyApplicationTheme {
        HydrationScreenContent(
            progress = 0f,
            todayIntakeMl = 0,
            streakDays = 0,
            todayRecords = emptyList(),
            goalMl = 2000,
            last7Days = previewHistory,
            notificationsEnabled = false,
            onAddWater = {},
            onUndoLast = {},
            onResetToday = {},
            onUpdateGoal = {},
            onRemoveRecord = {},
            onToggleNotifications = {},
            onTestNotification = {}
        )
    }
}

@Preview(name = "Cercle de progression", showBackground = true, backgroundColor = 0xFF111318)
@Composable
private fun CircularProgressWaterPreview() {
    MyApplicationTheme {
        CircularProgressWater(
            progress = 0.65f,
            currentAmountMl = 1300,
            goalMl = 2000
        )
    }
}

@Preview(name = "Carte de rappels", showBackground = true, backgroundColor = 0xFF111318)
@Composable
private fun NotificationReminderCardPreview() {
    MyApplicationTheme {
        NotificationReminderCard(
            enabled = true,
            onToggle = {},
            onTestClick = {}
        )
    }
}