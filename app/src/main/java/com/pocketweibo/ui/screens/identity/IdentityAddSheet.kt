package com.pocketweibo.ui.screens.identity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R

/** Result of the in-sheet JSON batch import shown under "+". */
internal sealed interface IdentityImportUiState {
    data object Idle : IdentityImportUiState
    data object Importing : IdentityImportUiState
    data class Success(val imported: Int, val skipped: Int) : IdentityImportUiState
    data object Failed : IdentityImportUiState
}

private enum class IdentityAddSheetPage { Actions, Import }

/**
 * The "+" action in Identity Management opens this sheet, so batch import and its format
 * example live directly under adding an identity instead of a hidden overflow menu. A second page
 * shows the JSON format with a copyable example, file import, clipboard import and inline result.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IdentityAddSheet(
    importState: IdentityImportUiState,
    onDismissRequest: () -> Unit,
    onCreateIdentity: () -> Unit,
    onPickImportFile: () -> Unit,
    onImportFromClipboard: () -> Unit,
    onResetImportState: () -> Unit,
    onExportIdentities: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var page by rememberSaveable { mutableStateOf(IdentityAddSheetPage.Actions) }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        ) {
            when (page) {
                IdentityAddSheetPage.Actions -> IdentityAddActions(
                    onDismissRequest = onDismissRequest,
                    onCreateIdentity = onCreateIdentity,
                    onOpenImport = {
                        onResetImportState()
                        page = IdentityAddSheetPage.Import
                    },
                    onExportIdentities = onExportIdentities,
                )
                IdentityAddSheetPage.Import -> IdentityBatchImportContent(
                    importState = importState,
                    onBack = {
                        onResetImportState()
                        page = IdentityAddSheetPage.Actions
                    },
                    onDismissRequest = onDismissRequest,
                    onPickImportFile = onPickImportFile,
                    onImportFromClipboard = onImportFromClipboard,
                )
            }
        }
    }
}

@Composable
private fun IdentityAddActions(
    onDismissRequest: () -> Unit,
    onCreateIdentity: () -> Unit,
    onOpenImport: () -> Unit,
    onExportIdentities: () -> Unit,
) {
    Row(verticalAlignment = Alignment.Top) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.identity_add_sheet_title),
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.identity_add_sheet_subtitle),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        IconButton(onClick = onDismissRequest) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.close_cd),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        IdentityAddActionCard(
            icon = Icons.Default.PersonAdd,
            title = stringResource(R.string.identity_add_action_new_title),
            subtitle = stringResource(R.string.identity_add_action_new_desc),
            onClick = onCreateIdentity,
        )
        IdentityAddActionCard(
            icon = Icons.Default.FileOpen,
            title = stringResource(R.string.identity_add_action_import_title),
            subtitle = stringResource(R.string.identity_add_action_import_desc),
            onClick = onOpenImport,
        )
    }

    Spacer(modifier = Modifier.height(18.dp))
    Divider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
    Text(
        text = stringResource(R.string.identity_add_section_data),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp, bottom = 8.dp, start = 2.dp),
    )
    IdentityAddActionCard(
        icon = Icons.Default.Share,
        title = stringResource(R.string.identity_add_action_export_title),
        subtitle = stringResource(R.string.identity_add_action_export_desc),
        onClick = onExportIdentities,
    )
}

@Composable
private fun IdentityAddActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(21.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

