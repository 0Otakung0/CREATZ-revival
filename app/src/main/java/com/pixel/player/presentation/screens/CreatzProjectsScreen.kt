package com.pixel.player.presentation.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pixel.player.data.database.CreatzDemoEntity
import com.pixel.player.data.database.CreatzProjectDao
import com.pixel.player.data.database.CreatzProjectEntity
import com.pixel.player.data.database.CreatzTrackEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class CreatzProjectsViewModel @Inject constructor(
    private val dao: CreatzProjectDao
) : ViewModel() {
    val projects = dao.observeProjects().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    fun createProject(title: String, type: String, genre: String, mood: String, description: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            dao.saveProject(
                CreatzProjectEntity(
                    title = title.trim(), type = type, genre = genre.trim(),
                    moodStory = mood.trim(), description = description.trim()
                )
            )
        }
    }

    fun deleteProject(id: Long) {
        viewModelScope.launch { dao.deleteProject(id) }
    }

    fun updateProject(project: CreatzProjectEntity) {
        viewModelScope.launch { dao.saveProject(project.copy(updatedAt = System.currentTimeMillis())) }
    }

    fun updateProjectStage(project: CreatzProjectEntity, stage: String) {
        updateProject(project.copy(stage = stage))
    }

    fun updateTrackStage(trackId: Long, stage: String) {
        viewModelScope.launch { dao.updateTrackStage(trackId, stage) }
    }

    fun addTrack(projectId: Long, title: String, currentCount: Int) {
        if (title.isBlank()) return
        viewModelScope.launch {
            dao.saveTrack(CreatzTrackEntity(projectId = projectId, title = title.trim(), sortOrder = currentCount))
        }
    }

    fun project(projectId: Long) = dao.observeProject(projectId)

    fun tracks(projectId: Long) = dao.observeTracks(projectId)

    fun addDemo(trackId: Long, title: String, uri: String) {
        viewModelScope.launch { dao.saveDemo(CreatzDemoEntity(trackId = trackId, title = title, audioUri = uri)) }
    }

    fun demos(trackId: Long) = dao.observeDemos(trackId)
}

@Composable
fun CreatzProjectsScreen(
    demoLibraryOnly: Boolean = false,
    viewModel: CreatzProjectsViewModel = hiltViewModel()
) {
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    var selectedProject by remember { mutableStateOf<CreatzProjectEntity?>(null) }
    var editingProject by remember { mutableStateOf<CreatzProjectEntity?>(null) }
    var showAddTrack by remember { mutableStateOf(false) }

    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                if (demoLibraryOnly) "Demo Library" else "Your creative workspace",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                if (demoLibraryOnly) "Your album and single projects, all in one place."
                else "Plan releases, shape tracklists and keep every demo version organized.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!demoLibraryOnly) {
                Button(onClick = { showCreate = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Create Album / Single")
                }
            }
            if (projects.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("No projects yet", style = MaterialTheme.typography.titleMedium)
                        Text("Create your first release to start building its concept and tracklist.")
                        if (demoLibraryOnly) Text("New projects can be created from the Home tab.")
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(projects, key = { it.id }) { project ->
                        Card(modifier = Modifier.fillMaxWidth().clickable { selectedProject = project }) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(project.title, style = MaterialTheme.typography.titleLarge)
                                    Text(project.type, color = MaterialTheme.colorScheme.primary)
                                }
                                if (project.genre.isNotBlank()) Text("Genre · ${project.genre}")
                                if (project.moodStory.isNotBlank()) Text("Mood / Story · ${project.moodStory}")
                                Text("Stage · ${project.stage}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (project.description.isNotBlank()) Text(project.description, maxLines = 2)
                                Text("Open project  →", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreateCreatzProjectDialog(
            onDismiss = { showCreate = false },
            onCreate = { title, type, genre, mood, description ->
                viewModel.createProject(title, type, genre, mood, description)
                showCreate = false
            }
        )
    }

    selectedProject?.let { project ->
        CreatzProjectDetailDialog(
            project = project,
            viewModel = viewModel,
            onDismiss = { selectedProject = null },
            onEdit = { latest -> editingProject = latest; selectedProject = null },
            onAddTrack = { showAddTrack = true },
            onDelete = { viewModel.deleteProject(project.id); selectedProject = null }
        )
    }
    editingProject?.let { project ->
        EditCreatzProjectDialog(
            project = project,
            onDismiss = { editingProject = null },
            onSave = { updated -> viewModel.updateProject(updated); editingProject = null }
        )
    }
    if (showAddTrack && selectedProject != null) {
        AddCreatzTrackDialog(
            project = selectedProject!!,
            viewModel = viewModel,
            onDismiss = { showAddTrack = false }
        )
    }
}

@Composable
private fun CreateCreatzProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("Album") }
    var genre by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New release") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { type = "Album" }) { Text(if (type == "Album") "✓ Album" else "Album") }
                    OutlinedButton(onClick = { type = "Single" }) { Text(if (type == "Single") "✓ Single" else "Single") }
                }
                OutlinedTextField(title, { title = it }, label = { Text("Release name") }, singleLine = true)
                OutlinedTextField(genre, { genre = it }, label = { Text("Genre") }, singleLine = true)
                OutlinedTextField(mood, { mood = it }, label = { Text("Mood / Story") }, singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text("Creative direction") }, minLines = 2)
            }
        },
        confirmButton = { Button(onClick = { onCreate(title, type, genre, mood, description) }, enabled = title.isNotBlank()) { Text("Create") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CreatzProjectDetailDialog(
    project: CreatzProjectEntity,
    viewModel: CreatzProjectsViewModel,
    onDismiss: () -> Unit,
    onEdit: (CreatzProjectEntity) -> Unit,
    onAddTrack: () -> Unit,
    onDelete: () -> Unit
) {
    val observedProject by viewModel.project(project.id).collectAsStateWithLifecycle(initialValue = project)
    // A project can disappear while this dialog is open (for example, after deletion elsewhere).
    // Keep the last valid snapshot as a safe fallback for the dialog's non-null UI contract.
    val currentProject = observedProject ?: project
    val tracks by viewModel.tracks(project.id).collectAsStateWithLifecycle(initialValue = emptyList())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(currentProject.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(currentProject.type, style = MaterialTheme.typography.bodyMedium)
                    StageCycleButton(
                        current = currentProject.stage,
                        onNext = { viewModel.updateProjectStage(currentProject, it) }
                    )
                }
                OutlinedButton(onClick = { onEdit(currentProject) }, modifier = Modifier.fillMaxWidth()) { Text("Edit release details") }
                Text("Tracklist", style = MaterialTheme.typography.titleMedium)
                if (tracks.isEmpty()) Text("No tracks added yet.")
                tracks.forEachIndexed { index, track ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${index + 1}. ${track.title}", modifier = Modifier.weight(1f))
                        StageCycleButton(
                            current = track.stage,
                            onNext = { viewModel.updateTrackStage(track.id, it) }
                        )
                    }
                    val demos by viewModel.demos(track.id).collectAsStateWithLifecycle(initialValue = emptyList())
                    demos.forEach { Text("     Demo: ${it.title}", style = MaterialTheme.typography.bodySmall) }
                    AddDemoAction(track = track, viewModel = viewModel)
                }
                OutlinedButton(onClick = onAddTrack) { Text("Add track") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        dismissButton = { TextButton(onClick = onDelete) { Text("Delete project") } }
    )
}

private val creatzStages = listOf("Idea", "Writing", "Recording", "Mixing", "Mastering", "Ready")

@Composable
private fun StageCycleButton(current: String, onNext: (String) -> Unit) {
    val next = creatzStages[(creatzStages.indexOf(current).takeIf { it >= 0 } ?: 0).let { (it + 1) % creatzStages.size }]
    OutlinedButton(onClick = { onNext(next) }) {
        Text(current)
    }
}

@Composable
private fun EditCreatzProjectDialog(
    project: CreatzProjectEntity,
    onDismiss: () -> Unit,
    onSave: (CreatzProjectEntity) -> Unit
) {
    val context = LocalContext.current
    var title by remember(project.id) { mutableStateOf(project.title) }
    var type by remember(project.id) { mutableStateOf(project.type) }
    var genre by remember(project.id) { mutableStateOf(project.genre) }
    var mood by remember(project.id) { mutableStateOf(project.moodStory) }
    var description by remember(project.id) { mutableStateOf(project.description) }
    var artworkUri by remember(project.id) { mutableStateOf(project.artworkUri) }
    val artworkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            artworkUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit release") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { type = "Album" }) { Text(if (type == "Album") "✓ Album" else "Album") }
                    OutlinedButton(onClick = { type = "Single" }) { Text(if (type == "Single") "✓ Single" else "Single") }
                }
                OutlinedTextField(title, { title = it }, label = { Text("Release name") }, singleLine = true)
                OutlinedTextField(genre, { genre = it }, label = { Text("Genre") }, singleLine = true)
                OutlinedTextField(mood, { mood = it }, label = { Text("Mood / Story") }, singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text("Creative direction") }, minLines = 2)
                OutlinedButton(onClick = { artworkPicker.launch(arrayOf("image/*")) }) {
                    Text(if (artworkUri == null) "Choose artwork" else "Change artwork")
                }
                if (artworkUri != null) {
                    Text("Artwork selected", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { artworkUri = null }) { Text("Remove artwork") }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(project.copy(
                        title = title.trim(),
                        type = type,
                        genre = genre.trim(),
                        moodStory = mood.trim(),
                        description = description.trim(),
                        artworkUri = artworkUri
                    ))
                },
                enabled = title.isNotBlank()
            ) { Text("Save changes") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddDemoAction(track: CreatzTrackEntity, viewModel: CreatzProjectsViewModel) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.addDemo(track.id, "Demo ${System.currentTimeMillis()}", uri.toString())
        }
    }
    TextButton(onClick = { picker.launch(arrayOf("audio/*")) }) { Text("＋ Add demo audio") }
}

@Composable
private fun AddCreatzTrackDialog(
    project: CreatzProjectEntity,
    viewModel: CreatzProjectsViewModel,
    onDismiss: () -> Unit
) {
    val tracks by viewModel.tracks(project.id).collectAsStateWithLifecycle(initialValue = emptyList())
    var title by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add track") },
        text = { OutlinedTextField(title, { title = it }, label = { Text("Track title") }, singleLine = true) },
        confirmButton = {
            Button(onClick = { viewModel.addTrack(project.id, title, tracks.size); onDismiss() }, enabled = title.isNotBlank()) {
                Text("Add")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
