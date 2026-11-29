package com.silvaspedro.ioslauncher.ui

import android.app.Application
import android.graphics.Rect
import android.view.View
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.silvaspedro.ioslauncher.data.AppInfo
import com.silvaspedro.ioslauncher.data.AppRepository
import com.silvaspedro.ioslauncher.data.HomeLayout
import com.silvaspedro.ioslauncher.data.LayoutStore
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

/** Onde um ícone está: numa página da Tela de Início ou na Dock. */
sealed interface Slot {
    data class Page(val index: Int) : Slot
    data object Dock : Slot
}

@OptIn(FlowPreview::class)
class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = AppRepository(application)
    private val store = LayoutStore(application)

    private val _apps = MutableStateFlow<Map<String, AppInfo>>(emptyMap())
    val apps: StateFlow<Map<String, AppInfo>> = _apps.asStateFlow()

    private val _layout = MutableStateFlow(HomeLayout())
    val layout: StateFlow<HomeLayout> = _layout.asStateFlow()

    private val _editMode = MutableStateFlow(false)
    val editMode: StateFlow<Boolean> = _editMode.asStateFlow()

    private val _homePressed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** Botão Home apertado enquanto o launcher já estava em primeiro plano. */
    val homePressed: SharedFlow<Unit> = _homePressed

    private var loaded = false

    init {
        viewModelScope.launch {
            refresh()
            repo.changes().debounce(300).collect { refresh() }
        }
    }

    private suspend fun refresh() {
        val list = repo.loadApps()
        _apps.value = list.associateBy { it.key }
        val base = if (loaded) _layout.value else store.load()
        loaded = true
        commit(reconcile(base, list))
    }

    /** Remove apps desinstalados e coloca apps novos no fim das páginas. */
    private fun reconcile(saved: HomeLayout?, apps: List<AppInfo>): HomeLayout {
        val keys = apps.map { it.key }.toSet()
        if (saved == null) {
            val dockPkgs = repo.defaultDockPackages()
            val dock = dockPkgs.mapNotNull { pkg -> apps.firstOrNull { it.component.packageName == pkg }?.key }
                .take(DOCK_MAX)
            val rest = apps.map { it.key }.filterNot { it in dock }
            return HomeLayout(pages = rest.chunked(PER_PAGE), dock = dock)
        }
        val dock = saved.dock.filter { it in keys }
        val pages = saved.pages.map { page -> page.filter { it in keys } }.toMutableList()
        val hidden = saved.hidden.filter { it in keys }.toSet()
        val placed = (dock + pages.flatten() + hidden).toSet()
        val newcomers = apps.map { it.key }.filterNot { it in placed }

        val mutablePages = pages.map { it.toMutableList() }.toMutableList()
        for (key in newcomers) {
            val last = mutablePages.lastOrNull()
            if (last == null || last.size >= PER_PAGE) mutablePages += mutableListOf(key) else last += key
        }
        return HomeLayout(mutablePages.filter { it.isNotEmpty() }, dock, hidden)
    }

    private fun commit(layout: HomeLayout) {
        _layout.value = layout
        store.save(layout)
    }

    fun locate(key: String): Pair<Slot, Int>? {
        val l = _layout.value
        l.dock.indexOf(key).takeIf { it >= 0 }?.let { return Slot.Dock to it }
        l.pages.forEachIndexed { p, page ->
            page.indexOf(key).takeIf { it >= 0 }?.let { return Slot.Page(p) to it }
        }
        return null
    }

    /**
     * Move um ícone para [target] na posição [targetIndex]. Se a página encher,
     * o último ícone "transborda" para a próxima. Se a Dock estiver cheia, os
     * ícones trocam de lugar.
     */
    fun move(key: String, target: Slot, targetIndex: Int) {
        val (source, sourceIndex) = locate(key) ?: return
        val l = _layout.value
        val pages = l.pages.map { it.toMutableList() }.toMutableList()
        val dock = l.dock.toMutableList()

        when (source) {
            Slot.Dock -> dock.removeAt(sourceIndex)
            is Slot.Page -> pages[source.index].removeAt(sourceIndex)
        }

        when (target) {
            Slot.Dock -> {
                val idx = targetIndex.coerceIn(0, dock.size)
                if (dock.size >= DOCK_MAX && source is Slot.Page) {
                    val swapIdx = idx.coerceAtMost(dock.size - 1)
                    val displaced = dock.removeAt(swapIdx)
                    dock.add(swapIdx, key)
                    pages[source.index].add(sourceIndex.coerceAtMost(pages[source.index].size), displaced)
                } else {
                    dock.add(idx, key)
                }
            }
            is Slot.Page -> {
                while (pages.size <= target.index) pages += mutableListOf<String>()
                val page = pages[target.index]
                page.add(targetIndex.coerceIn(0, page.size), key)
                var p = target.index
                while (p < pages.size) {
                    if (pages[p].size > PER_PAGE) {
                        val overflow = pages[p].removeAt(pages[p].lastIndex)
                        if (p + 1 >= pages.size) pages += mutableListOf<String>()
                        pages[p + 1].add(0, overflow)
                    }
                    p++
                }
            }
        }
        commit(l.copy(pages = pages.filter { it.isNotEmpty() }, dock = dock))
    }

    /** "Remover da Tela de Início": o app continua instalado. */
    fun hideFromHome(key: String) {
        val l = _layout.value
        commit(
            l.copy(
                pages = l.pages.map { page -> page - key }.filter { it.isNotEmpty() },
                dock = l.dock - key,
                hidden = l.hidden + key,
            )
        )
    }

    fun setEditMode(enabled: Boolean) { _editMode.value = enabled }

    fun onHomePressed() { _homePressed.tryEmit(Unit) }

    fun launch(app: AppInfo, view: View, bounds: Rect?) = repo.launch(app, view, bounds)

    fun uninstall(app: AppInfo) = repo.uninstall(app)

    companion object {
        const val COLUMNS = 4
        const val ROWS = 6
        const val PER_PAGE = COLUMNS * ROWS
        const val DOCK_MAX = 4
    }
}
