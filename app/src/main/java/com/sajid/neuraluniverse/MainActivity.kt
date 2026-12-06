package com.sajid.neuraluniverse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sajid.neuraluniverse.data.BookmarkEntity
import com.sajid.neuraluniverse.data.LessonProgressEntity
import com.sajid.neuraluniverse.data.NoteEntity
import com.sajid.neuraluniverse.data.QuizAttemptEntity
import com.sajid.neuraluniverse.data.UserSettings
import com.sajid.neuraluniverse.data.calculateScore
import com.sajid.neuraluniverse.data.cranialNerves
import com.sajid.neuraluniverse.data.lessons
import com.sajid.neuraluniverse.data.pathways
import com.sajid.neuraluniverse.data.questions
import com.sajid.neuraluniverse.data.structures
import com.sajid.neuraluniverse.ui.BrainControls
import com.sajid.neuraluniverse.ui.BrainViewer
import com.sajid.neuraluniverse.ui.SajidTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as SajidApplication
        val settings = UserSettings(applicationContext)
        setContent { SajidApp(app, settings) }
    }
}

private data class Destination(val route: String, val en: String, val ps: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun SajidApp(app: SajidApplication, settings: UserSettings) {
    val language by settings.language.collectAsStateWithLifecycle("en")
    val onboardingDone by settings.onboardingComplete.collectAsStateWithLifecycle(false)
    val pashto = language == "ps"
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val route by navController.currentBackStackEntryAsState()
    val currentRoute = route?.destination?.route ?: "home"
    val dao = remember { app.database.sajidDao() }
    val bottomDestinations = listOf(
        Destination("home", "Home", "کور", Icons.Default.Home),
        Destination("brain", "Explore", "سپړنه", Icons.Default.Explore),
        Destination("learn", "Learn", "زده کړه", Icons.AutoMirrored.Filled.MenuBook),
        Destination("notes", "Notes", "یادښتونه", Icons.Default.NoteAlt),
        Destination("settings", "Settings", "امستنې", Icons.Default.Settings)
    )
    SajidTheme {
        androidx.compose.runtime.CompositionLocalProvider(
            LocalLayoutDirection provides if (pashto) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            if (!onboardingDone) {
                Onboarding(pashto) { scope.launch { settings.completeOnboarding() } }
            } else {
                val snackbar = remember { SnackbarHostState() }
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbar) },
                    topBar = {
                        TopAppBar(
                            title = { Text("SAJID", fontWeight = FontWeight.Bold) },
                            actions = { Text("ADVANCED 3D NEUROSCIENCE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(end = 16.dp)) }
                        )
                    },
                    bottomBar = {
                        NavigationBar {
                            bottomDestinations.forEach { destination ->
                                val selected = when (destination.route) {
                                    "learn" -> currentRoute in setOf("learn", "anatomy", "pathways", "library", "nerves", "quiz", "progress")
                                    else -> currentRoute == destination.route
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(destination.route) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(destination.icon, contentDescription = tx(destination.en, destination.ps, pashto)) },
                                    label = { Text(tx(destination.en, destination.ps, pashto), maxLines = 1) }
                                )
                            }
                        }
                    }
                ) { padding ->
                    NavHost(navController, startDestination = "home", modifier = Modifier.padding(padding)) {
                        composable("home") { HomeScreen(pashto, navController::navigate) }
                        composable("brain") { BrainScreen(dao, pashto, snackbar) }
                        composable("learn") { LearnHub(pashto, navController::navigate) }
                        composable("anatomy") { AnatomyScreen(dao, pashto) }
                        composable("pathways") { PathwayScreen(pashto) }
                        composable("library") { LibraryScreen(dao, pashto) }
                        composable("nerves") { NervesScreen(pashto) }
                        composable("notes") { NotesScreen(dao, pashto) }
                        composable("quiz") { QuizScreen(dao, pashto) }
                        composable("progress") { ProgressScreen(dao, pashto) }
                        composable("settings") { SettingsScreen(settings, pashto) }
                    }
                }
            }
        }
    }
}

private fun tx(en: String, ps: String, pashto: Boolean) = if (pashto) ps else en

@Composable
private fun Onboarding(pashto: Boolean, onContinue: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("SAJID", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(tx("ADVANCED 3D NEUROSCIENCE", "پرمختللې ۳ډي عصبي علوم", pashto), color = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.height(28.dp))
        Text(tx("Explore the nervous system through anatomy, pathways, and guided learning.", "د اناتومي، عصبي لارو او زده کړې له لارې عصبي سیستم وپېژنئ.", pashto), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        Text(tx("Educational content only. Not a diagnostic or treatment tool.", "یوازې د زده کړې لپاره. د تشخیص یا درملنې وسیله نه ده.", pashto), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(30.dp))
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) { Text(tx("Begin learning", "زده کړه پیل کړئ", pashto)) }
    }
}

@Composable
private fun HomeScreen(pashto: Boolean, navigate: (String) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(tx("Explore the human brain", "د انسان مغز وپېژنئ", pashto), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Text(tx("Interactive anatomy and structured neuroscience learning.", "متقابله اناتومي او منظمې عصبي زده کړې.", pashto), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(
            onClick = { navigate("brain") },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp)) {
                Icon(Icons.Default.Spa, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(32.dp))
                Spacer(Modifier.height(12.dp))
                Text(tx("3D Brain Explorer", "د مغز ۳ډي سپړونکی", pashto), style = MaterialTheme.typography.titleLarge)
                Text(tx("Rotate, zoom, and inspect modeled regions.", "څرخ، لویوالی او جوړې شوې سیمې وګورئ.", pashto), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Text(tx("OPEN EXPLORER  →", "سپړونکی پرانیزئ  ←", pashto), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
        Text(tx("Study modules", "د زده کړې برخې", pashto), style = MaterialTheme.typography.titleLarge)
        val modules = listOf(
            Triple("anatomy", "Brain anatomy", "د مغز اناتومي"),
            Triple("pathways", "Neural pathways", "عصبي لارې"),
            Triple("library", "Neuroscience library", "د عصبي علومو کتابتون"),
            Triple("nerves", "Cranial nerves", "دماغي اعصاب"),
            Triple("quiz", "Knowledge check", "د پوهې ارزونه"),
            Triple("progress", "Learning progress", "د زده کړې پرمختګ")
        )
        modules.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (route, en, ps) ->
                    Card(onClick = { navigate(route) }, modifier = Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Text(tx(en, ps, pashto), modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Text(tx("Your notes are stored only on this device.", "ستاسو یادښتونه یوازې په همدې وسیله کې ساتل کېږي.", pashto), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BrainScreen(dao: com.sajid.neuraluniverse.data.SajidDao, pashto: Boolean, snackbar: SnackbarHostState) {
    var controls by remember { mutableStateOf<BrainControls?>(null) }
    var selected by remember { mutableStateOf<String?>(null) }
    var pan by rememberSaveable { mutableStateOf(false) }
    var internalView by rememberSaveable { mutableStateOf(false) }
    var modelLoaded by remember { mutableStateOf(false) }
    var modelError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val bookmarks by dao.observeBookmarks().collectAsStateWithLifecycle(emptyList())
    val selectedStructure = structures.firstOrNull { it.id == selected }
    LaunchedEffect(controls, pan, internalView) {
        controls?.setPanMode(pan)
        controls?.setInternalView(internalView)
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(tx("3D Brain Explorer", "د مغز ۳ډي سپړونکی", pashto), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(tx("Drag to rotate · pinch to zoom · tap a mesh", "د څرخولو لپاره کش کړئ · د لویولو لپاره دوه ګوتې وکاروئ", pashto), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = {
                val id = selected
                if (id != null) scope.launch {
                    if (bookmarks.any { it.structureId == id }) dao.removeBookmark(id)
                    else dao.saveBookmark(BookmarkEntity(id, System.currentTimeMillis()))
                }
            }, enabled = selected != null) {
                Icon(Icons.Default.Bookmarks, contentDescription = tx("Bookmark selected region", "سیمه خوندي کړئ", pashto), tint = if (bookmarks.any { it.structureId == selected }) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Card(modifier = Modifier.fillMaxWidth().weight(1f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background), border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)) {
            Box(Modifier.fillMaxSize()) {
                BrainViewer(
                    modifier = Modifier.fillMaxSize(),
                    onReady = { controls = it },
                    onSelection = { selected = it },
                    onModelStatus = {
                        modelError = it
                        modelLoaded = it == null
                    }
                )
                if (!modelLoaded || modelError != null) {
                    Surface(
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                    ) {
                        Text(
                            modelError ?: tx("Loading anatomical model…", "Loading anatomical model…", pashto),
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("front", "left", "right", "top", "bottom", "back").forEach { view ->
                TextButton(onClick = { controls?.setView(view) }, modifier = Modifier.weight(1f).heightIn(min = 40.dp)) {
                    Text(view.replaceFirstChar(Char::uppercase), maxLines = 1, style = MaterialTheme.typography.labelSmall)
                }
            }
            TextButton(onClick = {
                controls?.reset()
                internalView = false
            }) { Text(tx("Reset", "بیا", pashto), style = MaterialTheme.typography.labelSmall) }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(tx("Rotate", "څرخ", pashto), color = if (!pan) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
            FilterChip(selected = pan, onClick = { pan = !pan; controls?.setPanMode(pan) }, label = { Text(tx("Pan", "لېږد", pashto)) })
            Spacer(Modifier.weight(1f))
            Text(tx("Zoom", "لویوالی", pashto), style = MaterialTheme.typography.labelMedium)
            IconButton(onClick = { controls?.zoomBy(1.15f) }) { Text("+", style = MaterialTheme.typography.titleLarge) }
            IconButton(onClick = { controls?.zoomBy(0.87f) }) { Text("−", style = MaterialTheme.typography.titleLarge) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = internalView, onClick = { internalView = !internalView }, label = { Text("Internal meshes") })
        }
        if (selectedStructure != null) {
            Card(Modifier.fillMaxWidth().heightIn(max = 190.dp).padding(bottom = 6.dp)) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (pashto) selectedStructure.pashtoName ?: selectedStructure.name else selectedStructure.name,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { controls?.clearSelection(); selected = null }) { Text(tx("Close", "بند", pashto)) }
                    }
                    Text(selectedStructure.category, color = MaterialTheme.colorScheme.secondary)
                    Text("Location: ${selectedStructure.location}", modifier = Modifier.padding(top = 6.dp))
                    if (selectedStructure.relationships.isNotBlank()) {
                        Text("Anatomical relationships: ${selectedStructure.relationships}", modifier = Modifier.padding(top = 4.dp))
                    }
                    Text(selectedStructure.function, modifier = Modifier.padding(top = 6.dp))
                    Text("Important connections: ${selectedStructure.connections}", modifier = Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    Text("References: ${selectedStructure.reference}", modifier = Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            Text(
                "Tap an anatomical mesh for its overview. Internal meshes appear when Internal meshes is enabled.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun LearnHub(pashto: Boolean, navigate: (String) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tx("Learning center", "د زده کړې مرکز", pashto), style = MaterialTheme.typography.headlineMedium)
        Text(tx("Choose a reference module or check your knowledge.", "د معلوماتو یوه برخه وټاکئ یا خپله پوهه وازمویئ.", pashto), color = MaterialTheme.colorScheme.onSurfaceVariant)
        listOf(
            Triple("anatomy", "Anatomy reference", "Structure descriptions and search."),
            Triple("pathways", "Neural pathways", "Origins, stations, crossings, and destinations."),
            Triple("library", "Neuroscience library", "Organized lessons by level."),
            Triple("nerves", "Cranial nerves", "A concise guide to cranial nerves I–XII."),
            Triple("quiz", "Assessment", "Practice questions with explanations."),
            Triple("progress", "Progress", "Your saved study activity.")
        ).forEach { (route, title, desc) ->
            Card(onClick = { navigate(route) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(tx(title, title, pashto), style = MaterialTheme.typography.titleMedium)
                    Text(tx(desc, desc, pashto), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AnatomyScreen(dao: com.sajid.neuraluniverse.data.SajidDao, pashto: Boolean) {
    var search by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("All") }
    var selected by remember { mutableStateOf<String?>(null) }
    val bookmarks by dao.observeBookmarks().collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    val categories = listOf("All", "Cerebrum", "Diencephalon", "Brainstem", "Cerebellum", "Limbic system")
    val filtered = structures.filter {
        (category == "All" || it.category == category) &&
            (search.isBlank() || it.name.contains(search, true) || it.function.contains(search, true))
    }.sortedBy { it.name }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(tx("Brain anatomy", "د مغز اناتومي", pashto), style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(search, { search = it }, modifier = Modifier.fillMaxWidth(), label = { Text(tx("Search structures", "جوړښتونه ولټوئ", pashto)) }, singleLine = true)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.forEach { item -> FilterChip(selected = category == item, onClick = { category = item }, label = { Text(tx(item, item, pashto)) }) }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { structure ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).clickable { selected = if (selected == structure.id) null else structure.id }) {
                                Text(structure.name, style = MaterialTheme.typography.titleMedium)
                                Text(structure.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    if (bookmarks.any { it.structureId == structure.id }) dao.removeBookmark(structure.id)
                                    else dao.saveBookmark(BookmarkEntity(structure.id, System.currentTimeMillis()))
                                }
                            }) { Icon(Icons.Default.Bookmarks, contentDescription = tx("Save bookmark", "خوندي کول", pashto), tint = if (bookmarks.any { it.structureId == structure.id }) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                        if (selected == structure.id) {
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            Text("Location: ${structure.location}")
                            Text("Function: ${structure.function}", modifier = Modifier.padding(top = 4.dp))
                            Text("Connections: ${structure.connections}", modifier = Modifier.padding(top = 4.dp))
                            Text("Reference: ${structure.reference}", modifier = Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            if (filtered.isEmpty()) item { EmptyState(tx("No matching structures", "جوړښت ونه موندل شو", pashto)) }
        }
    }
}

@Composable
private fun PathwayScreen(pashto: Boolean) {
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text(tx("Neural pathways", "عصبي لارې", pashto), style = MaterialTheme.typography.headlineSmall)
            Text(tx("Educational route summaries; they do not represent every anatomical variant.", "د زده کړې لپاره د لارو لنډیز؛ ټول اناتومیک توپیرونه نه ښيي.", pashto), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(pathways) { pathway ->
            Card(Modifier.fillMaxWidth().clickable { selected = if (selected == pathway.name) null else pathway.name }) {
                Column(Modifier.padding(16.dp)) {
                    Text(pathway.name, style = MaterialTheme.typography.titleMedium)
                    Text(pathway.function, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (selected == pathway.name) {
                        Spacer(Modifier.height(8.dp))
                        pathway.stations.forEachIndexed { index, station ->
                            Row(verticalAlignment = Alignment.Top) {
                                Text("${index + 1}.", color = MaterialTheme.colorScheme.secondary, modifier = Modifier.width(28.dp))
                                Text(station, modifier = Modifier.weight(1f))
                            }
                            if (index != pathway.stations.lastIndex) Text("↓", color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 8.dp))
                        }
                        Text(pathway.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                    } else {
                        Text(tx("Tap to expand course", "د مسیر لپاره کلیک وکړئ", pashto), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryScreen(dao: com.sajid.neuraluniverse.data.SajidDao, pashto: Boolean) {
    var filter by rememberSaveable { mutableStateOf("All") }
    val completed by dao.observeCompletedLessons().collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    val visible = lessons.filter { filter == "All" || it.level == filter }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(tx("Neuroscience library", "د عصبي علومو کتابتون", pashto), style = MaterialTheme.typography.headlineSmall)
        Text(tx("Concise lesson outlines with source-based terminology. Full lesson narratives are not included yet.", "لنډ درسونه د علمي اصطلاحاتو پر بنسټ. بشپړ درسي متنونه لا نه دي شامل.", pashto), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("All", "Beginner", "Intermediate", "Advanced").forEach { level ->
                FilterChip(filter == level, onClick = { filter = level }, label = { Text(level) })
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(visible, key = { it.id }) { lesson ->
                val isDone = completed.any { it.lessonId == lesson.id }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text(lesson.title, style = MaterialTheme.typography.titleMedium)
                        Text("${lesson.level} · ${lesson.summary}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = {
                            scope.launch {
                                if (!isDone) dao.markLessonComplete(LessonProgressEntity(lesson.id, System.currentTimeMillis()))
                            }
                        }) { Text(if (isDone) tx("Completed", "بشپړ شو", pashto) else tx("Mark outline studied", "د مطالعې نښه", pashto)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun NervesScreen(pashto: Boolean) {
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text(tx("Cranial nerves I–XII", "دماغي اعصاب I–XII", pashto), style = MaterialTheme.typography.headlineSmall)
            Text(tx("Educational overview; clinical details are intentionally limited.", "د زده کړې لنډیز؛ کلینیکي جزئیات قصداً محدود دي.", pashto), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                Text(tx("No. / nerve", "شمېره / عصب", pashto), Modifier.weight(1.3f), fontWeight = FontWeight.Bold)
                Text(tx("Type", "ډول", pashto), Modifier.weight(0.7f), fontWeight = FontWeight.Bold)
                Text(tx("Core function", "اصلي دنده", pashto), Modifier.weight(1.4f), fontWeight = FontWeight.Bold)
            }
        }
        items(cranialNerves) { nerve ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Row {
                        Text("${nerve.number}. ${nerve.name}", Modifier.weight(1.3f), fontWeight = FontWeight.SemiBold)
                        Text(nerve.type, Modifier.weight(0.7f), color = MaterialTheme.colorScheme.secondary)
                    }
                    Text(nerve.function, modifier = Modifier.padding(top = 4.dp))
                    Text("Origin / course: ${nerve.origin}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun NotesScreen(dao: com.sajid.neuraluniverse.data.SajidDao, pashto: Boolean) {
    val notes by dao.observeNotes().collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    var search by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<NoteEntity?>(null) }
    var createOpen by rememberSaveable { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<NoteEntity?>(null) }
    val visible = notes.filter { it.title.contains(search, true) || it.body.contains(search, true) || it.category.contains(search, true) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tx("Scientific notes", "علمي یادښتونه", pashto), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            Button(onClick = { editing = null; createOpen = true }) { Text(tx("New note", "نوی یادښت", pashto)) }
        }
        OutlinedTextField(search, { search = it }, modifier = Modifier.fillMaxWidth(), label = { Text(tx("Search notes", "یادښتونه ولټوئ", pashto)) }, singleLine = true)
        if (visible.isEmpty()) {
            EmptyState(if (search.isBlank()) tx("No notes yet. Create a private note stored on this device.", "تر اوسه یادښت نشته. په دې وسیله کې شخصي یادښت جوړ کړئ.", pashto) else tx("No matching notes.", "مناسب یادښت ونه موندل شو.", pashto))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(visible, key = { it.id }) { note ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).clickable { editing = note; createOpen = true }) {
                                    Text(note.title, style = MaterialTheme.typography.titleMedium)
                                    Text(note.category, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(onClick = { deleteTarget = note }) { Text(tx("Delete", "ړنګول", pashto)) }
                            }
                            Text(note.body, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            Text(tx("Updated ${java.text.DateFormat.getDateInstance().format(note.modifiedAt)}", "سمون: ${java.text.DateFormat.getDateInstance().format(note.modifiedAt)}", pashto), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
        }
    }
    if (createOpen) NoteEditorDialog(
        note = editing,
        pashto = pashto,
        onDismiss = { createOpen = false },
        onSave = { title, body, category ->
            scope.launch {
                val now = System.currentTimeMillis()
                if (editing == null) dao.insertNote(NoteEntity(title = title, body = body, category = category, createdAt = now, modifiedAt = now))
                else dao.updateNote(editing!!.copy(title = title, body = body, category = category, modifiedAt = now))
                createOpen = false
                editing = null
            }
        }
    )
    deleteTarget?.let { note ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(tx("Delete this note?", "دا یادښت ړنګ کړئ؟", pashto)) },
            text = { Text(tx("This permanently removes the note from this device.", "دا یادښت له دې وسیلې څخه د تل لپاره ړنګوي.", pashto)) },
            confirmButton = { TextButton(onClick = { scope.launch { dao.deleteNote(note.id); deleteTarget = null } }) { Text(tx("Delete", "ړنګول", pashto)) } },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text(tx("Cancel", "لغوه", pashto)) } }
        )
    }
}

@Composable
private fun NoteEditorDialog(
    note: NoteEntity?,
    pashto: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var title by remember(note?.id) { mutableStateOf(note?.title.orEmpty()) }
    var body by remember(note?.id) { mutableStateOf(note?.body.orEmpty()) }
    var category by remember(note?.id) { mutableStateOf(note?.category ?: "Anatomy") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (note == null) tx("New note", "نوی یادښت", pashto) else tx("Edit note", "یادښت سم کړئ", pashto)) },
        text = {
            Column(Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it.take(100) }, label = { Text(tx("Title", "سرلیک", pashto)) }, singleLine = true)
                OutlinedTextField(body, { body = it.take(10_000) }, label = { Text(tx("Note", "یادښت", pashto)) }, minLines = 4)
                Text(tx("Category", "ډول", pashto), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Anatomy", "Physiology", "Neurology", "Research", "Personal learning", "Other").take(3).forEach {
                        FilterChip(category == it, onClick = { category = it }, label = { Text(it, maxLines = 1) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Research", "Personal learning", "Other").forEach {
                        FilterChip(category == it, onClick = { category = it }, label = { Text(it, maxLines = 1) })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { if (title.isNotBlank()) onSave(title.trim(), body.trim(), category) }, enabled = title.isNotBlank()) { Text(tx("Save", "ساتل", pashto)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tx("Cancel", "لغوه", pashto)) } }
    )
}

@Composable
private fun QuizScreen(dao: com.sajid.neuraluniverse.data.SajidDao, pashto: Boolean) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    var finished by rememberSaveable { mutableStateOf(false) }
    var result by rememberSaveable { mutableIntStateOf(0) }
    val answers = rememberSaveable { mutableStateOf(List(questions.size) { -1 }) }
    val scope = rememberCoroutineScope()
    if (finished) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(tx("Assessment complete", "ارزونه بشپړه شوه", pashto), style = MaterialTheme.typography.headlineSmall)
            Text("$result / ${questions.size}", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
            Text(tx("Practice score only; this does not establish medical competence.", "یوازې د تمرین نمره ده؛ طبي وړتیا نه ثابتوي.", pashto), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = { index = 0; selected = -1; finished = false; result = 0; answers.value = List(questions.size) { -1 } }, modifier = Modifier.padding(top = 16.dp)) {
                Text(tx("Try again", "بیا هڅه", pashto))
            }
        }
        return
    }
    val question = questions[index]
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text(tx("Knowledge check", "د پوهې ارزونه", pashto), style = MaterialTheme.typography.headlineSmall)
        Text("${index + 1} / ${questions.size} · ${question.topic}", color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 8.dp))
        Text(question.prompt, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(vertical = 18.dp))
        question.options.forEachIndexed { optionIndex, option ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable { if (selected == -1) selected = optionIndex },
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        selected == -1 -> MaterialTheme.colorScheme.surface
                        optionIndex == question.answerIndex -> MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                        optionIndex == selected -> MaterialTheme.colorScheme.error.copy(alpha = 0.18f)
                        else -> MaterialTheme.colorScheme.surface
                    }
                )
            ) {
                Text(option, modifier = Modifier.fillMaxWidth().padding(15.dp))
            }
        }
        if (selected >= 0) {
            Text(if (selected == question.answerIndex) tx("Correct", "سم ځواب", pashto) else tx("Review this answer", "دا ځواب بیا وګورئ", pashto), color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
            Text(question.explanation, modifier = Modifier.padding(top = 4.dp))
            Button(
                onClick = {
                    answers.value = answers.value.toMutableList().also { it[index] = selected }
                    if (index == questions.lastIndex) {
                        result = calculateScore(answers.value, questions)
                        finished = true
                        scope.launch { dao.insertAttempt(QuizAttemptEntity(topic = "Mixed neuroscience", score = result, total = questions.size, completedAt = System.currentTimeMillis())) }
                    } else {
                        index++
                        selected = -1
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
            ) { Text(if (index == questions.lastIndex) tx("Finish", "پای", pashto) else tx("Next question", "بله پوښتنه", pashto)) }
        }
    }
}

@Composable
private fun ProgressScreen(dao: com.sajid.neuraluniverse.data.SajidDao, pashto: Boolean) {
    val attempts by dao.observeAttempts().collectAsStateWithLifecycle(emptyList())
    val lessonsDone by dao.observeCompletedLessons().collectAsStateWithLifecycle(emptyList())
    val bookmarks by dao.observeBookmarks().collectAsStateWithLifecycle(emptyList())
    val average = if (attempts.isEmpty()) null else attempts.map { it.score.toFloat() / it.total }.average() * 100
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tx("Learning progress", "د زده کړې پرمختګ", pashto), style = MaterialTheme.typography.headlineSmall)
        MetricCard(tx("Lesson outlines studied", "مطالعه شوي درسونه", pashto), lessonsDone.size.toString())
        MetricCard(tx("Quiz attempts", "د ازموینې هڅې", pashto), attempts.size.toString())
        MetricCard(tx("Average quiz score", "د ازموینو منځنۍ نمره", pashto), average?.let { "%.0f%%".format(it) } ?: "—")
        MetricCard(tx("Saved anatomy structures", "خوندي شوي اناتومي جوړښتونه", pashto), bookmarks.size.toString())
        Text(tx("Recent assessments", "وروستۍ ارزونې", pashto), style = MaterialTheme.typography.titleLarge)
        if (attempts.isEmpty()) EmptyState(tx("Complete a quiz to see your history here.", "د تاریخچې لپاره یوه ازموینه بشپړه کړئ.", pashto))
        attempts.take(8).forEach { attempt ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(attempt.topic, Modifier.weight(1f))
                    Text("${attempt.score}/${attempt.total}", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(tx("Activity is stored locally. Scores are educational practice, not professional certification.", "فعالیت په وسیله کې ساتل کېږي. نمرې یوازې د زده کړې تمرین دی، مسلکي تصدیق نه دی.", pashto), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsScreen(settings: UserSettings, pashto: Boolean) {
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tx("Settings", "امستنې", pashto), style = MaterialTheme.typography.headlineSmall)
        Text(tx("Language", "ژبه", pashto), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!pashto, onClick = { scope.launch { settings.setLanguage("en") } }, label = { Text("English") })
            FilterChip(pashto, onClick = { scope.launch { settings.setLanguage("ps") } }, label = { Text("پښتو") })
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(tx("Educational disclaimer", "د زده کړې خبرتیا", pashto), style = MaterialTheme.typography.titleMedium)
                Text(tx("SAJID provides general educational information only. It is not a medical device and does not diagnose, treat, or replace advice from a qualified health professional.", "SAJID یوازې عمومي تعلیمي معلومات وړاندې کوي. دا طبي وسیله نه ده، تشخیص او درملنه نه کوي او د روغتیاپال مشوره نه بدلوي.", pashto), modifier = Modifier.padding(top = 8.dp))
            }
        }
        Text(tx("Privacy", "محرمیت", pashto), style = MaterialTheme.typography.titleMedium)
        Text(tx("No account or network permission is used. Notes, quiz history, bookmarks, and settings remain on this device.", "حساب یا شبکې اجازه نه کارول کېږي. یادښتونه، د ازموینې تاریخچه، نښې او امستنې په همدې وسیله کې ساتل کېږي.", pashto), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MetricCard(title: String, value: String) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EmptyState(message: String) {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
