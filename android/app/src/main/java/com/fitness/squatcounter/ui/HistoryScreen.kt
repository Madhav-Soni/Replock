package com.fitness.squatcounter.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitness.squatcounter.ui.theme.Rl
import com.fitness.squatcounter.ui.theme.RlBottomBar
import com.fitness.squatcounter.ui.theme.RlTab

/**
 * PLACEHOLDER for the "History" tab so the tab bar works. The real screen (day picker,
 * earned time, workouts list) comes next, once the per-day ledger query exists.
 */
@Composable
fun HistoryScreen(
    onOpenToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Rl.Bg)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "History",
                color = Rl.TextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Every move adds up.",
                color = Rl.TextMuted,
                fontSize = 13.sp
            )
        }
        RlBottomBar(
            selected = RlTab.HISTORY,
            onSelect = { tab -> if (tab == RlTab.TODAY) onOpenToday() }
        )
    }
}