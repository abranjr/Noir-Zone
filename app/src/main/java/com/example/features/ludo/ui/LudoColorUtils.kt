package com.example.features.ludo.ui

import androidx.compose.ui.graphics.Color
import com.example.features.ludo.domain.LudoColor
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoBlueSoft
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.LudoGreenSoft
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoRedSoft
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowDark
import com.example.ui.theme.LudoYellowSoft

fun LudoColor.primaryColor(): Color = when (this) {
    LudoColor.RED -> LudoRed
    LudoColor.GREEN -> LudoGreen
    LudoColor.YELLOW -> LudoYellow
    LudoColor.BLUE -> LudoBlue
}

fun LudoColor.softColor(): Color = when (this) {
    LudoColor.RED -> LudoRedSoft
    LudoColor.GREEN -> LudoGreenSoft
    LudoColor.YELLOW -> LudoYellowSoft
    LudoColor.BLUE -> LudoBlueSoft
}

fun LudoColor.darkColor(): Color = when (this) {
    LudoColor.RED -> LudoRedDark
    LudoColor.GREEN -> LudoGreenDark
    LudoColor.YELLOW -> LudoYellowDark
    LudoColor.BLUE -> LudoBlueDark
}
