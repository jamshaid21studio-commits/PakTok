package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PakCrimson
import com.example.ui.theme.PakCyan
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountEditSheet(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (
        displayName: String,
        username: String,
        phoneNumber: String,
        paymentMethod: String,
        paymentNumber: String,
        bio: String,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(profile.userId) { mutableStateOf(profile.displayName) }
    var username by remember(profile.userId) { mutableStateOf(profile.username) }
    var phoneNumber by remember(profile.userId) { mutableStateOf(profile.phoneNumber) }
    var paymentMethod by remember(profile.userId) {
        mutableStateOf(profile.paymentMethod.ifBlank { "JazzCash" })
    }
    var paymentNumber by remember(profile.userId) { mutableStateOf(profile.paymentNumber) }
    var bio by remember(profile.userId) { mutableStateOf(profile.bio) }

    val methods = listOf("JazzCash", "Easypaisa", "Bank Account")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Mera Account Banao",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
            )
            Text(
                text = "Apna Naam, Phone Number aur JazzCash / Easypaisa payout details set karein",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )

            PakTokInputField(
                value = name,
                onValueChange = { name = it },
                label = "Apna Naam (Ex: Ahmed)",
                testTag = "account_name_input",
            )
            PakTokInputField(
                value = username,
                onValueChange = { username = it },
                label = "Username (Ex: @ahmed_lahore)",
                testTag = "account_username_input",
            )
            PakTokInputField(
                value = phoneNumber,
                onValueChange = { if (it.length <= 20) phoneNumber = it },
                label = "Phone Number (Ex: +923001234567)",
                keyboardType = KeyboardType.Phone,
                testTag = "account_phone_input",
            )

            Text(
                text = "Payment Method",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                methods.forEach { method ->
                    val selected = paymentMethod == method
                    FilterChip(
                        selected = selected,
                        onClick = { paymentMethod = method },
                        label = { Text(method) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PakCyan,
                            selectedLabelColor = Color.Black,
                            containerColor = ObsidianElevated,
                            labelColor = Color.White,
                        ),
                    )
                }
            }

            PakTokInputField(
                value = paymentNumber,
                onValueChange = { if (it.length <= 20) paymentNumber = it },
                label = "Payout Number (Ex: 03001234567)",
                keyboardType = KeyboardType.Phone,
                testTag = "account_number_input",
            )
            PakTokInputField(
                value = bio,
                onValueChange = { if (it.length <= 200) bio = it },
                label = "Bio (Ex: Lahore se hun)",
                testTag = "account_bio_input",
            )

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = { onSave(name, username, phoneNumber, paymentMethod, paymentNumber, bio) },
                colors = ButtonDefaults.buttonColors(containerColor = PakCrimson, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_account_button"),
            ) {
                Text("ACCOUNT SAVE KARO", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacySheet(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (
        videoVisibility: String,
        comments: String,
        downloadAllowed: Boolean,
        giftsFrom: String,
        messagesFrom: String,
        accountPrivate: Boolean,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var videoVisibility by remember(profile.userId) { mutableStateOf(profile.privacyVideoVisibility) }
    var comments by remember(profile.userId) { mutableStateOf(profile.privacyComments) }
    var downloadAllowed by remember(profile.userId) { mutableStateOf(profile.privacyDownloadAllowed) }
    var giftsFrom by remember(profile.userId) { mutableStateOf(profile.privacyGiftsFrom) }
    var messagesFrom by remember(profile.userId) { mutableStateOf(profile.privacyMessagesFrom) }
    var accountPrivate by remember(profile.userId) { mutableStateOf(profile.privacyAccountPrivate) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Privacy Setting",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
            )

            PrivacyDropdownRow(
                label = "Video Kaun Dekhe?",
                selected = videoVisibility,
                options = listOf("Sub Log", "Sirf Followers", "Sirf Main"),
                onSelected = { videoVisibility = it },
            )
            PrivacyDropdownRow(
                label = "Comment Kaun Kare?",
                selected = comments,
                options = listOf("Sub Log", "Sirf Followers", "Koi Nahi"),
                onSelected = { comments = it },
            )
            PrivacySwitchRow(
                label = "Download Allow Karein?",
                checked = downloadAllowed,
                onCheckedChange = { downloadAllowed = it },
            )
            PrivacyDropdownRow(
                label = "Gift Kaun Bheje?",
                selected = giftsFrom,
                options = listOf("Sub Log", "Sirf Followers"),
                onSelected = { giftsFrom = it },
            )
            PrivacyDropdownRow(
                label = "Message Kaun Kare?",
                selected = messagesFrom,
                options = listOf("Sub Log", "Sirf Followers", "Koi Nahi"),
                onSelected = { messagesFrom = it },
            )
            PrivacySwitchRow(
                label = "Private Account?",
                checked = accountPrivate,
                onCheckedChange = { accountPrivate = it },
            )

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = {
                    onSave(
                        videoVisibility,
                        comments,
                        downloadAllowed,
                        giftsFrom,
                        messagesFrom,
                        accountPrivate,
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PakCyan, contentColor = Color.Black),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_privacy_button"),
            ) {
                Text("SAVE KARO", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PrivacyDropdownRow(
    label: String,
    selected: String,
    options: List<String>,
    onSelected: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            Box {
                Surface(
                    color = ObsidianElevated,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.clickable { expanded = true },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(selected, style = MaterialTheme.typography.labelLarge, color = PakCyan)
                        Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = PakCyan)
                    }
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    options.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                onSelected(option)
                                expanded = false
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacySwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = PakCyan,
                ),
            )
        }
    }
}

@Composable
fun PakTokInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    testTag: String,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = ObsidianElevated,
            unfocusedContainerColor = ObsidianElevated,
            focusedBorderColor = PakCyan,
            unfocusedBorderColor = ObsidianBorder,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedLabelColor = PakCyan,
            unfocusedLabelColor = TextSecondary,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    )
}
