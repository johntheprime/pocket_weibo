package com.pocketweibo.ui.screens.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.ui.theme.GrayDark
import com.pocketweibo.ui.theme.GrayLight
import com.pocketweibo.ui.theme.WeiboOrange

@Composable
internal fun ComposeTopBar(
    isSending: Boolean,
    sendEnabled: Boolean,
    onClose: () -> Unit,
    onSend: () -> Unit
) {
Row(
    modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
) {
    IconButton(onClick = onClose) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.close_cd),
            tint = GrayDark
        )
    }

    Text(
        text = stringResource(R.string.title_compose),
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = GrayDark
    )

    Button(
        onClick = onSend,
        enabled = sendEnabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = WeiboOrange,
            disabledContainerColor = GrayLight
        )
    ) {
        if (isSending) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
        } else {
            Text(stringResource(R.string.compose_send))
        }
    }
}

}

@Composable
internal fun ComposeActionBar(
    onPickImage: () -> Unit,
    onCameraClick: () -> Unit,
    onRemindClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        ActionButton(
            icon = Icons.Default.Image,
            label = stringResource(R.string.compose_label_image),
            onClick = onPickImage
        )
        ActionButton(
            icon = Icons.Default.PhotoCamera,
            label = stringResource(R.string.compose_label_camera),
            onClick = onCameraClick
        )
        ActionButton(
            icon = Icons.Default.Alarm,
            label = stringResource(R.string.compose_label_remind),
            contentDescription = stringResource(R.string.compose_remind_cd),
            onClick = onRemindClick
        )
    }
}
