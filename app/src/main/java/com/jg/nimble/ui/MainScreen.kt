package com.jg.nimble.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.jg.nimble.data.Task
import com.jg.nimble.ui.theme.NimbleBlack
import com.jg.nimble.ui.theme.NimbleGrayBackground
import com.jg.nimble.ui.theme.NimbleGrayMuted
import com.jg.nimble.ui.theme.NimbleWhite
import com.jg.nimble.ui.theme.NimbleYellow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun MainScreen(
    viewModel: TaskViewModel,
    hasCalendarPermission: Boolean,
    hasOverlayPermission: Boolean,
    onRequestCalendarPermission: () -> Unit,
    onRequestOverlayPermission: () -> Unit
) {
    val tasks by viewModel.tasks.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val sortAscending by viewModel.sortAscending.collectAsState()

    var showEditor by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<Task?>(null) }

    Scaffold(
        containerColor = NimbleGrayBackground,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NimbleBlack)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onRequestOverlayPermission) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = "Ativar traço flutuante",
                            tint = if (hasOverlayPermission) NimbleYellow else NimbleWhite
                        )
                    }

                    Text(
                        text = "Agenda",
                        style = MaterialTheme.typography.titleLarge,
                        color = NimbleWhite
                    )

                    IconButton(onClick = onRequestCalendarPermission) {
                        Icon(
                            imageVector = if (hasCalendarPermission) {
                                Icons.Default.EventAvailable
                            } else {
                                Icons.Default.EventBusy
                            },
                            contentDescription = "Permissão Google Agenda",
                            tint = if (hasCalendarPermission) NimbleYellow else NimbleWhite
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(NimbleYellow)
                )
            }
        },
        floatingActionButton = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    onClick = {
                        editingTask = null
                        showEditor = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = NimbleWhite,
                    border = BorderStroke(2.dp, NimbleBlack)
                ) {
                    Box(
                        modifier = Modifier.padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Nova atividade",
                            tint = NimbleYellow,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .background(NimbleWhite, RectangleShape)
                    .border(1.5.dp, NimbleBlack, RectangleShape)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Buscar",
                    tint = NimbleBlack,
                    modifier = Modifier.size(22.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Buscar atividade...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NimbleGrayMuted
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = NimbleBlack),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Limpar busca",
                        tint = NimbleBlack,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { viewModel.onSearchQueryChange("") }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }

                Icon(
                    imageVector = Icons.Default.SwapVert,
                    contentDescription = if (sortAscending) "Mais próximas primeiro" else "Mais distantes primeiro",
                    tint = NimbleBlack,
                    modifier = Modifier
                        .size(24.dp)
                        .clickable { viewModel.toggleSortOrder() }
                )
            }

            if (tasks.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isBlank()) {
                            "Nenhuma atividade agendada.\nToque no lápis abaixo para anotar."
                        } else {
                            "Nenhum resultado para \"$searchQuery\"."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = NimbleBlack
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    items(tasks, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            onToggleDone = { viewModel.toggleDone(task) },
                            onEdit = {
                                editingTask = task
                                showEditor = true
                            },
                            onDelete = { viewModel.deleteTask(task) }
                        )
                    }
                }
            }
        }

        if (showEditor) {
            TaskEditorDialog(
                initialTask = editingTask,
                onDismiss = { showEditor = false },
                onConfirm = { title, desc, dateTime ->
                    viewModel.saveTask(editingTask, title, desc, dateTime)
                    showEditor = false
                }
            )
        }
    }
}

@Composable
private fun TaskCard(
    task: Task,
    onToggleDone: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormatter = remember {
        SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", Locale("pt", "BR"))
    }
    val formattedDate = remember(task.dateTime) {
        task.dateTime?.let { dateFormatter.format(Date(it)) } ?: "Sem data"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NimbleWhite, RectangleShape)
            .border(1.5.dp, NimbleBlack, RectangleShape)
            .clickable { onEdit() }
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(NimbleWhite, RectangleShape)
                    .border(2.dp, NimbleBlack, RectangleShape)
                    .clickable { onToggleDone() },
                contentAlignment = Alignment.Center
            ) {
                if (task.done) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Concluída",
                        tint = NimbleBlack,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (task.done) NimbleGrayMuted else NimbleBlack,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Apagar atividade",
                tint = NimbleBlack,
                modifier = Modifier
                    .size(20.dp)
                    .clickable { onDelete() }
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(
            thickness = 1.dp,
            color = NimbleBlack
        )
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formattedDate,
                style = MaterialTheme.typography.labelMedium,
                color = NimbleGrayMuted
            )

            if (!task.description.isNullOrBlank()) {
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.labelMedium,
                    color = NimbleGrayMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun TaskEditorDialog(
    initialTask: Task?,
    onDismiss: () -> Unit,
    onConfirm: (title: String, description: String?, dateTime: Long?) -> Unit
) {
    val context = LocalContext.current

    var title by remember { mutableStateOf(initialTask?.title ?: "") }
    var description by remember { mutableStateOf(initialTask?.description ?: "") }
    var hasSchedule by remember { mutableStateOf(initialTask?.dateTime != null) }

    val calendar = remember {
        Calendar.getInstance().apply {
            if (initialTask?.dateTime != null) {
                timeInMillis = initialTask.dateTime
            } else {
                add(Calendar.HOUR_OF_DAY, 1)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }
        }
    }
    var selectedDateTime by remember { mutableStateOf(calendar.timeInMillis) }

    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")) }
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale("pt", "BR")) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NimbleWhite,
            border = BorderStroke(2.dp, NimbleBlack),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (initialTask == null) "Nova atividade" else "Editar atividade",
                    style = MaterialTheme.typography.titleMedium,
                    color = NimbleBlack
                )

                HorizontalDivider(thickness = 1.5.dp, color = NimbleBlack)

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Título *",
                        style = MaterialTheme.typography.labelMedium,
                        color = NimbleBlack
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NimbleWhite, RectangleShape)
                            .border(1.5.dp, NimbleBlack, RectangleShape)
                            .padding(10.dp)
                    ) {
                        if (title.isEmpty()) {
                            Text(
                                text = "Ex: Consulta médica",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NimbleGrayMuted
                            )
                        }
                        BasicTextField(
                            value = title,
                            onValueChange = { title = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = NimbleBlack),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Descrição (opcional)",
                        style = MaterialTheme.typography.labelMedium,
                        color = NimbleBlack
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 64.dp)
                            .background(NimbleWhite, RectangleShape)
                            .border(1.5.dp, NimbleBlack, RectangleShape)
                            .padding(10.dp)
                    ) {
                        if (description.isEmpty()) {
                            Text(
                                text = "Detalhes adicionais...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NimbleGrayMuted
                            )
                        }
                        BasicTextField(
                            value = description,
                            onValueChange = { description = it },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = NimbleBlack),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Checkbox customizado (mesmo visual reto do card) para ativar/desativar data e Google Agenda
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { hasSchedule = !hasSchedule }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(if (hasSchedule) NimbleYellow else NimbleWhite, RectangleShape)
                            .border(1.5.dp, NimbleBlack, RectangleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (hasSchedule) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Agendar data e hora",
                                tint = NimbleBlack,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Adicionar data/hora",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NimbleBlack
                    )
                }

                if (hasSchedule) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cal = Calendar.getInstance().apply { timeInMillis = selectedDateTime }
                                DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        cal.set(year, month, dayOfMonth)
                                        selectedDateTime = cal.timeInMillis
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                            shape = RectangleShape,
                            border = BorderStroke(1.5.dp, NimbleBlack),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = dateFormatter.format(Date(selectedDateTime)),
                                color = NimbleBlack,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val cal = Calendar.getInstance().apply { timeInMillis = selectedDateTime }
                                TimePickerDialog(
                                    context,
                                    { _, hourOfDay, minute ->
                                        cal.set(Calendar.HOUR_OF_DAY, hourOfDay)
                                        cal.set(Calendar.MINUTE, minute)
                                        cal.set(Calendar.SECOND, 0)
                                        selectedDateTime = cal.timeInMillis
                                    },
                                    cal.get(Calendar.HOUR_OF_DAY),
                                    cal.get(Calendar.MINUTE),
                                    true
                                ).show()
                            },
                            shape = RectangleShape,
                            border = BorderStroke(1.5.dp, NimbleBlack),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = timeFormatter.format(Date(selectedDateTime)),
                                color = NimbleBlack,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.5.dp, NimbleBlack)
                    ) {
                        Text(text = "Cancelar", color = NimbleBlack)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            onConfirm(
                                title,
                                description,
                                if (hasSchedule) selectedDateTime else null
                            )
                        },
                        enabled = title.isNotBlank(),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.5.dp, NimbleBlack),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NimbleYellow,
                            contentColor = NimbleBlack
                        )
                    ) {
                        Text(text = "Salvar")
                    }
                }
            }
        }
    }
}