package com.lpginventory.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.lpginventory.data.model.SyncStatus
import com.lpginventory.data.model.TankStatus
import com.lpginventory.data.model.TransactionStatus

// ═══════════════════════════════════════════════════
//  Material 3 Color Schemes
// ═══════════════════════════════════════════════════

private val LightColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = OnPrimaryContainer,
    secondary = Secondary,
    onSecondary = OnSecondary,
    secondaryContainer = SecondaryContainer,
    onSecondaryContainer = OnSecondaryContainer,
    tertiary = Tertiary,
    onTertiary = OnTertiary,
    tertiaryContainer = TertiaryContainer,
    onTertiaryContainer = OnTertiaryContainer,
    background = Background,
    onBackground = OnBackground,
    surface = Surface,
    onSurface = OnSurface,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = OnSurfaceVariant,
    outline = Outline,
    outlineVariant = OutlineVariant,
    error = Error,
    onError = OnError,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer,
    inverseSurface = InverseSurface,
    inverseOnSurface = InverseOnSurface,
    inversePrimary = InversePrimary,
    scrim = Scrim,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    inverseSurface = DarkInverseSurface,
    inverseOnSurface = DarkInverseOnSurface,
    inversePrimary = DarkInversePrimary,
    scrim = Scrim,
)

// ═══════════════════════════════════════════════════
//  Extended Colors — domain-specific status colors
// ═══════════════════════════════════════════════════

@Immutable
data class StatusColorPair(
    val color: Color,
    val container: Color,
)

@Immutable
data class TankStatusColors(
    val filled: StatusColorPair,
    val empty: StatusColorPair,
    val forRefill: StatusColorPair,
    val damaged: StatusColorPair,
    val forReturn: StatusColorPair,
) {
    fun forStatus(status: TankStatus): StatusColorPair = when (status) {
        TankStatus.FILLED -> filled
        TankStatus.EMPTY -> empty
        TankStatus.FOR_REFILL -> forRefill
        TankStatus.DAMAGED -> damaged
        TankStatus.FOR_RETURN -> forReturn
    }
}

@Immutable
data class TransactionStatusColors(
    val draft: StatusColorPair,
    val pendingSignature: StatusColorPair,
    val finalized: StatusColorPair,
    val voided: StatusColorPair,
) {
    fun forStatus(status: TransactionStatus): StatusColorPair = when (status) {
        TransactionStatus.DRAFT -> draft
        TransactionStatus.PENDING_SIGNATURE -> pendingSignature
        TransactionStatus.FINALIZED -> finalized
        TransactionStatus.VOIDED -> voided
    }
}

@Immutable
data class SyncStatusColors(
    val pending: StatusColorPair,
    val inProgress: StatusColorPair,
    val synced: StatusColorPair,
    val failed: StatusColorPair,
) {
    fun forStatus(status: SyncStatus): StatusColorPair = when (status) {
        SyncStatus.PENDING -> pending
        SyncStatus.IN_PROGRESS -> inProgress
        SyncStatus.SYNCED -> synced
        SyncStatus.FAILED -> failed
    }
}

@Immutable
data class ExtendedColors(
    val tank: TankStatusColors,
    val transaction: TransactionStatusColors,
    val sync: SyncStatusColors,
)

// ── Light extended colors ──
private val LightExtendedColors = ExtendedColors(
    tank = TankStatusColors(
        filled = StatusColorPair(TankFilled, TankFilledContainer),
        empty = StatusColorPair(TankEmpty, TankEmptyContainer),
        forRefill = StatusColorPair(TankForRefill, TankForRefillContainer),
        damaged = StatusColorPair(TankDamaged, TankDamagedContainer),
        forReturn = StatusColorPair(TankForReturn, TankForReturnContainer),
    ),
    transaction = TransactionStatusColors(
        draft = StatusColorPair(TransactionDraft, TransactionDraftContainer),
        pendingSignature = StatusColorPair(TransactionPendingSig, TransactionPendingSigContainer),
        finalized = StatusColorPair(TransactionFinalized, TransactionFinalizedContainer),
        voided = StatusColorPair(TransactionVoided, TransactionVoidedContainer),
    ),
    sync = SyncStatusColors(
        pending = StatusColorPair(SyncPending, SyncPendingContainer),
        inProgress = StatusColorPair(SyncInProgress, SyncInProgressContainer),
        synced = StatusColorPair(SyncSynced, SyncSyncedContainer),
        failed = StatusColorPair(SyncFailed, SyncFailedContainer),
    ),
)

// ── Dark extended colors ──
private val DarkExtendedColors = ExtendedColors(
    tank = TankStatusColors(
        filled = StatusColorPair(DarkTankFilled, DarkTankFilledContainer),
        empty = StatusColorPair(DarkTankEmpty, DarkTankEmptyContainer),
        forRefill = StatusColorPair(DarkTankForRefill, DarkTankForRefillContainer),
        damaged = StatusColorPair(DarkTankDamaged, DarkTankDamagedContainer),
        forReturn = StatusColorPair(DarkTankForReturn, DarkTankForReturnContainer),
    ),
    transaction = TransactionStatusColors(
        draft = StatusColorPair(DarkTransactionDraft, DarkTransactionDraftContainer),
        pendingSignature = StatusColorPair(DarkTransactionPendingSig, DarkTransactionPendingSigContainer),
        finalized = StatusColorPair(DarkTransactionFinalized, DarkTransactionFinalizedContainer),
        voided = StatusColorPair(DarkTransactionVoided, DarkTransactionVoidedContainer),
    ),
    sync = SyncStatusColors(
        pending = StatusColorPair(DarkSyncPending, DarkSyncPendingContainer),
        inProgress = StatusColorPair(DarkSyncInProgress, DarkSyncInProgressContainer),
        synced = StatusColorPair(DarkSyncSynced, DarkSyncSyncedContainer),
        failed = StatusColorPair(DarkSyncFailed, DarkSyncFailedContainer),
    ),
)

// ═══════════════════════════════════════════════════
//  CompositionLocal — access via LpgTheme.extendedColors
// ═══════════════════════════════════════════════════

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

object LpgTheme {
    val extendedColors: ExtendedColors
        @Composable get() = LocalExtendedColors.current
}

// ═══════════════════════════════════════════════════
//  App Theme Composable
// ═══════════════════════════════════════════════════

@Composable
fun LpgInventoryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.surface.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LpgTypography,
            shapes = LpgShapes,
            content = content,
        )
    }
}
