package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.ReferenceEntry
import com.example.i18n.LocalAppLanguage
import com.example.i18n.bi
import com.example.ui.components.DossierCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionRuleHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalDeskColors

/**
 * Intentionally manual Homeopathy Reference Library.
 * Strictly decoupled: never receives clinical notes or chart data, never prefills search,
 * never ranks remedies or matches symptoms, never suggests potency/dose, and has NO button
 * to copy/add a remedy into a treatment record.
 */
@Composable
fun ReferenceLibraryScreen(
    references: List<ReferenceEntry>,
    activeCaseId: String?,
    bookmarkedIds: Set<String>,
    onSearch: (String) -> List<ReferenceEntry>,
    onSaveReference: (ReferenceEntry) -> Unit,
    onDeleteReference: (String) -> Unit,
    onToggleBookmark: ((String) -> Unit)?,
    isSheet: Boolean = false
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current

    // Always starts completely empty (never prefilled from case findings).
    var query by remember { mutableStateOf("") }
    var onlyBookmarked by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<ReferenceEntry?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val filtered = remember(references, query, onlyBookmarked, bookmarkedIds) {
        val base = onSearch(query)
        if (onlyBookmarked && activeCaseId != null) base.filter { it.id in bookmarkedIds } else base
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 900.dp).fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = if (isSheet) 4.dp else 16.dp,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SectionRuleHeader(
                    title = bi(lang, "Homeopathy Reference Library", "होम्योपैथी संदर्भ पुस्तकालय"),
                    accent = cs.tertiary,
                    trailing = {
                        Button(
                            onClick = {
                                editingEntry = null
                                showEditor = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = cs.tertiary),
                            modifier = Modifier.testTag("add_reference_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(bi(lang, "Add Note", "जोड़ें"))
                        }
                    }
                )
                NoticeBanner(
                    text = bi(
                        lang,
                        "Independent manual reference area. Searches are never prefilled from clinical notes or charts, and opening or bookmarking a reference never alters any clinical field or treatment record.",
                        "स्वतंत्र संदर्भ क्षेत्र। खोज कभी नैदानिक नोट्स या कुंडली से स्वतः भरी नहीं जाती। किसी संदर्भ को खोलने या बुकमार्क करने से कोई नैदानिक या उपचार अभिलेख नहीं बदलता।"
                    )
                )
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(bi(lang, "Search remedy, synonym, text title, or chapter…", "दवा, पर्याय, ग्रंथ या अध्याय खोजें…"))
                    },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Outlined.Clear, contentDescription = bi(lang, "Clear", "साफ़ करें"))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("reference_search_input")
                )
                if (activeCaseId != null) {
                    Row(modifier = Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !onlyBookmarked,
                            onClick = { onlyBookmarked = false },
                            label = { Text(bi(lang, "All (${references.size})", "सभी (${references.size})")) }
                        )
                        FilterChip(
                            selected = onlyBookmarked,
                            onClick = { onlyBookmarked = true },
                            label = { Text(bi(lang, "Bookmarked (${bookmarkedIds.size})", "बुकमार्क (${bookmarkedIds.size})")) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    DossierCard {
                        Text(
                            text = bi(lang, "No reference entries match your query.", "आपकी खोज से कोई संदर्भ नहीं मिला।"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { entry ->
                    val isBookmarked = entry.id in bookmarkedIds
                    DossierCard(accentBarColor = cs.tertiary) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.remedyName.ifBlank { entry.textTitle },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                                if (entry.synonyms.isNotBlank()) {
                                    Text(
                                        text = "${bi(lang, "Synonyms", "पर्याय")}: ${entry.synonyms}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                            if (activeCaseId != null && onToggleBookmark != null) {
                                IconButton(
                                    onClick = { onToggleBookmark(entry.id) },
                                    modifier = Modifier.testTag("bookmark_ref_${entry.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = bi(lang, "Toggle case bookmark", "बुकमार्क बदलें"),
                                        tint = if (isBookmarked) cs.tertiary else cs.outline
                                    )
                                }
                            }
                            IconButton(onClick = {
                                editingEntry = entry
                                showEditor = true
                            }) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = bi(lang, "Edit reference", "संदर्भ संपादित करें"),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        val meta = listOfNotNull(
                            entry.textTitle.takeIf(String::isNotBlank),
                            entry.edition.takeIf(String::isNotBlank),
                            entry.chapterOrPage.takeIf(String::isNotBlank)
                        ).joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Text(meta, style = MaterialTheme.typography.bodySmall, color = cs.tertiary)
                        }
                        if (entry.isBuiltInSample) {
                            Spacer(Modifier.height(4.dp))
                            StatusPill(
                                text = bi(lang, "INDEX PLACEHOLDER", "सूची प्रारूप"),
                                fg = cs.onTertiaryContainer,
                                bg = cs.tertiaryContainer,
                                mono = true
                            )
                        }
                        if (entry.contentNotes.isNotBlank()) {
                            HorizontalDivider(color = desk.hairline, modifier = Modifier.padding(vertical = 8.dp))
                            Text(entry.contentNotes, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        ReferenceEditorDialog(
            existing = editingEntry,
            onDismiss = {
                showEditor = false
                editingEntry = null
            },
            onSave = {
                onSaveReference(it)
                showEditor = false
                editingEntry = null
            },
            onDelete = editingEntry?.let { entry ->
                {
                    onDeleteReference(entry.id)
                    showEditor = false
                    editingEntry = null
                }
            }
        )
    }
}

@Composable
private fun ReferenceEditorDialog(
    existing: ReferenceEntry?,
    onDismiss: () -> Unit,
    onSave: (ReferenceEntry) -> Unit,
    onDelete: (() -> Unit)?
) {
    val lang = LocalAppLanguage.current
    var remedy by rememberSaveable { mutableStateOf(existing?.remedyName.orEmpty()) }
    var synonyms by rememberSaveable { mutableStateOf(existing?.synonyms.orEmpty()) }
    var title by rememberSaveable { mutableStateOf(existing?.textTitle.orEmpty()) }
    var edition by rememberSaveable { mutableStateOf(existing?.edition.orEmpty()) }
    var chapter by rememberSaveable { mutableStateOf(existing?.chapterOrPage.orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(existing?.contentNotes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existing == null) bi(lang, "Add Reference Material", "संदर्भ सामग्री जोड़ें")
                else bi(lang, "Edit Reference Entry", "संदर्भ संपादित करें")
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = bi(
                        lang,
                        "Store only your own notes and excerpts from materials you have the right to use.",
                        "केवल अपने नोट्स और वही सामग्री सहेजें जिसके उपयोग का आपके पास अधिकार हो।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(value = remedy, onValueChange = { remedy = it }, label = { Text(bi(lang, "Remedy / topic name", "दवा / विषय का नाम")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = synonyms, onValueChange = { synonyms = it }, label = { Text(bi(lang, "Synonyms / abbreviations", "पर्याय / संक्षिप्त नाम")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(bi(lang, "Source text title *", "स्रोत ग्रंथ का नाम *")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = edition, onValueChange = { edition = it }, label = { Text(bi(lang, "Edition", "संस्करण")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text(bi(lang, "Chapter or page", "अध्याय या पृष्ठ")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(bi(lang, "Personal study notes / excerpts", "अध्ययन टिप्पणियाँ")) }, minLines = 4, modifier = Modifier.fillMaxWidth())
                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(bi(lang, "Delete entry", "हटाएँ"))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val now = System.currentTimeMillis()
                    onSave(
                        ReferenceEntry(
                            id = existing?.id.orEmpty(),
                            remedyName = remedy.trim(),
                            synonyms = synonyms.trim(),
                            textTitle = title.trim(),
                            edition = edition.trim(),
                            chapterOrPage = chapter.trim(),
                            contentNotes = notes.trim(),
                            isBuiltInSample = false,
                            createdAtMillis = existing?.createdAtMillis ?: now,
                            updatedAtMillis = now
                        )
                    )
                },
                enabled = remedy.isNotBlank() || title.isNotBlank()
            ) { Text(bi(lang, "Save", "सहेजें")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(bi(lang, "Cancel", "रद्द करें")) } }
    )
}
