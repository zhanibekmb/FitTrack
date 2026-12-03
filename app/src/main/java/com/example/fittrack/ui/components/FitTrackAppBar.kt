package com.example.fittrack.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.fittrack.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FitTrackAppBar(title: String, onBack: (() -> Unit)? = null) {
    TopAppBar(title = {
        if (onBack == null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("//", color = MaterialTheme.colorScheme.tertiary,
                style = MaterialTheme.typography.headlineMedium)
            Text("FITTRACK", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        } else Text(title, style = MaterialTheme.typography.titleMedium,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }, navigationIcon = {
        if (onBack != null) IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back))
        }
    }, colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background))
}
