package com.soundimitate.designsystem.components

import com.soundimitate.designsystem.glassCardBrush
import com.soundimitate.designsystem.glassCardBorderBrush
import com.soundimitate.designsystem.glassCardShadow
import com.soundimitate.designsystem.textFieldColors
import com.soundimitate.designsystem.textSecondary

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Glassmorphism Card Component
 * Features: gradient purple background, blur effect, border, shadow
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = glassCardShadow(),
                spotColor = glassCardShadow()
            )
            .clip(RoundedCornerShape(16.dp))
            .background(
                brush = glassCardBrush()
            )
            .border(
                width = 1.dp,
                brush = glassCardBorderBrush(),
                shape = RoundedCornerShape(16.dp)
            )
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Glassmorphism Button Component
 */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    GlassCard(
        onClick = { if (enabled) onClick() },
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 24.dp)
        )
    }
}

/**
 * Glassmorphism Text Field Component
 */
@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    singleLine: Boolean = false
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                text = placeholder,
                color = textSecondary()
            )
        },
        modifier = modifier
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(12.dp),
                ambientColor = glassCardShadow(),
                spotColor = glassCardShadow()
            )
            .clip(RoundedCornerShape(12.dp))
            .background(
                brush = glassCardBrush()
            )
            .border(
                width = 1.dp,
                brush = glassCardBorderBrush(),
                shape = RoundedCornerShape(12.dp)
            ),
        colors = textFieldColors(),
        singleLine = singleLine
    )
}
