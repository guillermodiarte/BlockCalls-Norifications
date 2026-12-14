package com.guillehack.callblocker.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.guillehack.callblocker.data.model.BlockSource
import com.guillehack.callblocker.domain.util.DeviceContact

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddBlockedNumberSheet(
    contacts: List<DeviceContact>,
    hasContactsPermission: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        rawNumber: String,
        displayName: String,
        enabledSources: Set<BlockSource>,
        appUsernames: Map<BlockSource, String>
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val showContactsTab = hasContactsPermission && contacts.isNotEmpty()
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Número, 1 = Usuario, 2 = Contactos

    var rawNumber by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var contactFilter by remember { mutableStateOf("") }

    val selectedSources = remember {
        mutableStateMapOf<BlockSource, Boolean>().apply {
            put(BlockSource.NETWORK_CALL, true)
            put(BlockSource.WHATSAPP, true)
        }
    }
    val usernames = remember { mutableStateMapOf<BlockSource, String>() }

    val isUsernameMode = selectedTab == 1
    val isContactsMode = selectedTab == 2

    val activeSources = selectedSources.filterValues { it }.keys.filter { source ->
        if (isUsernameMode) source.supportsUsername else true
    }.toSet()

    val hasValidInput = if (isUsernameMode) {
        activeSources.any { !usernames[it].isNullOrBlank() }
    } else {
        rawNumber.isNotBlank() && activeSources.isNotEmpty()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Nueva regla de bloqueo",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Número") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Usuario") }
                )
                if (showContactsTab) {
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Contactos") }
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            if (isContactsMode) {
                OutlinedTextField(
                    value = contactFilter,
                    onValueChange = { contactFilter = it },
                    label = { Text("Buscar contacto") },
                    leadingIcon = { Icon(Icons.Rounded.Contacts, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                val filtered = remember(contacts, contactFilter) {
                    if (contactFilter.isBlank()) contacts
                    else contacts.filter {
                        it.name.contains(contactFilter, ignoreCase = true) ||
                            it.phoneNumber.contains(contactFilter, ignoreCase = true)
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    items(filtered) { contact ->
                        ListItem(
                            headlineContent = { Text(contact.name.ifBlank { contact.phoneNumber }) },
                            supportingContent = { Text(contact.phoneNumber) },
                            modifier = Modifier.clickable {
                                rawNumber = contact.phoneNumber
                                displayName = contact.name
                                selectedTab = 0
                            }
                        )
                        HorizontalDivider()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (!isUsernameMode) {
                        OutlinedTextField(
                            value = rawNumber,
                            onValueChange = { rawNumber = it },
                            label = { Text("Número de teléfono") },
                            placeholder = { Text("Ej: +54 9 11 1234-5678") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = {
                            Text(
                                if (isUsernameMode) "Etiqueta o nombre (opcional)"
                                else "Nombre o etiqueta (opcional)"
                            )
                        },
                        placeholder = { Text("Ej: Spam, Telemarketing, Juan...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = if (isUsernameMode) {
                            "Apps con bloqueo por nombre de usuario"
                        } else {
                            "Canales y aplicaciones a bloquear"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    val sourcesToShow = if (isUsernameMode) {
                        BlockSource.configurableApps.filter { it.supportsUsername }
                    } else {
                        listOf(BlockSource.NETWORK_CALL) + BlockSource.configurableApps
                    }

                    sourcesToShow.forEach { source ->
                        val isChecked = selectedSources[source] == true
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedSources[source] = !isChecked }
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { selectedSources[source] = it }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (source == BlockSource.WHATSAPP) {
                                            "WhatsApp y Business"
                                        } else {
                                            source.labelEs
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (source.supportsUsername) {
                                        Text(
                                            text = if (isUsernameMode) {
                                                "Ingresá el usuario debajo"
                                            } else {
                                                "Admite usuario opcional"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = isChecked && source.supportsUsername) {
                                OutlinedTextField(
                                    value = usernames[source].orEmpty(),
                                    onValueChange = { usernames[source] = it },
                                    label = {
                                        Text(
                                            if (isUsernameMode) "Usuario en ${source.labelEs}"
                                            else "Usuario en ${source.labelEs} (opcional)"
                                        )
                                    },
                                    placeholder = { Text("Ej: @usuario") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.AlternateEmail,
                                            contentDescription = null
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 48.dp, bottom = 8.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = {
                            onConfirm(
                                if (isUsernameMode) "" else rawNumber,
                                displayName,
                                activeSources,
                                usernames.toMap()
                            )
                        },
                        enabled = hasValidInput
                    ) {
                        Text("Bloquear")
                    }
                }
            }
        }
    }
}
