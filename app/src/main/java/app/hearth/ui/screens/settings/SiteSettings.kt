package app.hearth.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.hearth.server.manager.FolderSite
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SiteViewModel @Inject constructor(val site: FolderSite) : ViewModel() {
    val error = MutableStateFlow("")
    fun share(uri: Uri?) = viewModelScope.launch(Dispatchers.IO) {
        error.value = ""
        try { if (uri == null) site.unshare() else site.share(uri) }
        catch (e: Exception) { error.value = e.localizedMessage ?: "Could not share folder" }
    }
}

@Composable
internal fun SiteSettings(vm: SiteViewModel = hiltViewModel()) {
    val configured by vm.site.configured.collectAsState()
    val status by vm.site.status.collectAsState()
    val error by vm.error.collectAsState()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.share(uri)
    }
    Card {
        Column(Modifier.padding(16.dp)) {
            Text("Host a website", style = MaterialTheme.typography.titleMedium)
            Text("Anyone on your local network can read the selected folder at the phone’s address on port 8088. An index.html opens as a website. Other folders show a file list.")
            Text(error.ifBlank { status })
            TextButton(onClick = { picker.launch(null) }) { Text("Choose site folder") }
            if (configured) TextButton(onClick = { vm.share(null) }) { Text("Stop sharing") }
        }
    }
}
