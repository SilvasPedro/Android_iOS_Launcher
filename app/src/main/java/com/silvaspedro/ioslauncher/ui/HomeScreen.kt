package com.silvaspedro.ioslauncher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toAndroidRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.silvaspedro.ioslauncher.data.AppInfo
import com.silvaspedro.ioslauncher.data.HomeLayout
import com.silvaspedro.ioslauncher.ui.LauncherViewModel.Companion.COLUMNS
import com.silvaspedro.ioslauncher.ui.LauncherViewModel.Companion.ROWS
import kotlinx.coroutines.delay

/** Estado do ícone sendo arrastado. */
private class DragState {
    var key by mutableStateOf<String?>(null)
    var pointer by mutableStateOf(Offset.Zero)
    var grabOffset = Offset.Zero
    var lastTarget: String? = null
    var lastMoveAt = 0L
}

@Composable
fun LauncherRoot(vm: LauncherViewModel) {
    var screen by remember { mutableStateOf(Size.Zero) }
    CompositionLocalProvider(LocalScreenSize provides screen) {
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged { screen = it.toSize() }
                .drawBehind { drawWallpaper(size) }
        ) {
            HomeScreen(vm)
        }
    }
}

@Composable
private fun HomeScreen(vm: LauncherViewModel) {
    val apps by vm.apps.collectAsStateWithLifecycle()
    val layout by vm.layout.collectAsStateWithLifecycle()
    val editMode by vm.editMode.collectAsStateWithLifecycle()
    val view = LocalView.current
    val density = LocalDensity.current
    val screen = LocalScreenSize.current

    // No modo de edição aparece uma página vazia extra no fim, para criar páginas novas.
    val pageCount = layout.pages.size.coerceAtLeast(1) + if (editMode) 1 else 0
    val pagerState = rememberPagerState { pageCount }

    val drag = remember { DragState() }
    val bounds = remember { mutableMapOf<String, Rect>() }
    var dockRect by remember { mutableStateOf(Rect.Zero) }
    var pendingRemoval by remember { mutableStateOf<AppInfo?>(null) }

    BackHandler(enabled = editMode) { vm.setEditMode(false) }

    LaunchedEffect(Unit) {
        vm.homePressed.collect {
            if (vm.editMode.value) vm.setEditMode(false) else pagerState.animateScrollToPage(0)
        }
    }

    fun hitTest(p: Offset, keys: List<String>): String? = keys.firstOrNull { k ->
        k != drag.key && bounds[k]?.let { r -> r.deflate(r.width * 0.15f).contains(p) } == true
    }

    // Reorganiza "ao vivo" enquanto o ícone passa por cima de outro no mesmo grupo.
    fun liveReorder(p: Offset) {
        val key = drag.key ?: return
        val (slot, _) = vm.locate(key) ?: return
        val l: HomeLayout = vm.layout.value
        val candidates = when (slot) {
            Slot.Dock -> if (dockRect.contains(p)) l.dock else return
            is Slot.Page -> if (slot.index == pagerState.currentPage) l.pages[slot.index] else return
        }
        val target = hitTest(p, candidates) ?: return
        val now = System.currentTimeMillis()
        if (target == drag.lastTarget && now - drag.lastMoveAt < 300) return
        drag.lastTarget = target
        drag.lastMoveAt = now
        vm.move(key, slot, candidates.indexOf(target))
    }

    // Ao soltar: move entre Dock e páginas, ou para outra página.
    fun drop() {
        val key = drag.key ?: return
        val p = drag.pointer
        val located = vm.locate(key)
        if (located != null) {
            val slot = located.first
            val l = vm.layout.value
            val current = pagerState.currentPage
            if (dockRect.contains(p)) {
                if (slot !is Slot.Dock) {
                    val idx = l.dock.count { k -> (bounds[k]?.center?.x ?: 0f) < p.x }
                    vm.move(key, Slot.Dock, idx)
                }
            } else if (slot is Slot.Dock || (slot as Slot.Page).index != current) {
                val page = l.pages.getOrNull(current).orEmpty()
                val target = hitTest(p, page)
                vm.move(key, Slot.Page(current), target?.let { page.indexOf(it) } ?: page.size)
            }
        }
        drag.key = null
        drag.lastTarget = null
    }

    val actions = IconActions(
        onTap = { app, rect -> vm.launch(app, view, rect.toAndroidRect()) },
        onRemove = { pendingRemoval = it },
        onEnterEdit = { vm.setEditMode(true) },
        onDragStart = { key, pointer, iconTopLeft ->
            drag.key = key
            drag.pointer = pointer
            drag.grabOffset = pointer - iconTopLeft
        },
        onDrag = { p ->
            drag.pointer = p
            liveReorder(p)
        },
        onDragEnd = { drop() },
        onBounds = { key, r -> bounds[key] = r },
    )

    // Segurar o ícone na borda da tela troca de página.
    val dragging = drag.key != null
    LaunchedEffect(dragging) {
        if (!dragging) return@LaunchedEffect
        val edge = with(density) { 28.dp.toPx() }
        var dir = 0
        var held = 0
        while (drag.key != null) {
            delay(100)
            val x = drag.pointer.x
            val d = when {
                x < edge -> -1
                x > screen.width - edge -> 1
                else -> 0
            }
            if (d != 0 && d == dir) held++ else { dir = d; held = 0 }
            if (held >= 5) {
                val target = pagerState.currentPage + d
                if (target in 0 until pagerState.pageCount) pagerState.animateScrollToPage(target)
                held = 0
            }
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { if (vm.editMode.value) vm.setEditMode(false) }
            }
    ) {
        val gridPadding = 22.dp
        val cellWidth = (maxWidth - gridPadding * 2) / COLUMNS
        val iconSize = min(cellWidth * 0.76f, 64.dp)

        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
            TopBar(editMode = editMode, onDone = { vm.setEditMode(false) })

            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val rowHeight = maxHeight / ROWS
                HomePager(
                    pagerState = pagerState,
                    layout = layout,
                    apps = apps,
                    iconSize = iconSize,
                    rowHeight = rowHeight,
                    gridPadding = gridPadding,
                    editMode = editMode,
                    draggedKey = drag.key,
                    actions = actions,
                )
            }

            Box(Modifier.fillMaxWidth().height(36.dp), contentAlignment = Alignment.Center) {
                if (pageCount > 1) PageIndicator(pageCount, pagerState.currentPage)
            }

            GlassPanel(
                shape = RoundedCornerShape(36.dp),
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .fillMaxWidth()
                    .height(iconSize + 30.dp)
                    .onGloballyPositioned { dockRect = it.boundsInRoot() },
            ) {
                LazyRow(
                    userScrollEnabled = false,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(layout.dock, key = { it }) { key ->
                        val app = apps[key]
                        if (app != null) {
                            AppIcon(
                                app = app,
                                iconSize = iconSize,
                                showLabel = false,
                                editMode = editMode,
                                isDragged = drag.key == key,
                                actions = actions,
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // Ícone "flutuando" sob o dedo.
        val draggedApp = drag.key?.let { apps[it] }
        if (draggedApp != null) {
            AppIconImage(
                app = draggedApp,
                iconSize = iconSize,
                modifier = Modifier
                    .offset { (drag.pointer - drag.grabOffset).round() }
                    .graphicsLayer {
                        scaleX = 1.12f
                        scaleY = 1.12f
                    },
            )
        }
    }

    pendingRemoval?.let { app ->
        RemoveAppDialog(
            app = app,
            onDismiss = { pendingRemoval = null },
            onHide = {
                vm.hideFromHome(app.key)
                pendingRemoval = null
            },
            onUninstall = {
                vm.uninstall(app)
                pendingRemoval = null
            },
        )
    }
}

@Composable
private fun HomePager(
    pagerState: PagerState,
    layout: HomeLayout,
    apps: Map<String, AppInfo>,
    iconSize: Dp,
    rowHeight: Dp,
    gridPadding: Dp,
    editMode: Boolean,
    draggedKey: String?,
    actions: IconActions,
) {
    HorizontalPager(
        state = pagerState,
        // Mantém todas as páginas compostas para o arraste não ser cancelado ao trocar de página.
        beyondViewportPageCount = 8,
        modifier = Modifier.fillMaxSize(),
    ) { page ->
        val keys = layout.pages.getOrNull(page).orEmpty()
        LazyVerticalGrid(
            columns = GridCells.Fixed(COLUMNS),
            userScrollEnabled = false,
            modifier = Modifier.fillMaxSize().padding(horizontal = gridPadding),
        ) {
            items(keys, key = { it }) { key ->
                val app = apps[key]
                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.height(rowHeight).animateItem(),
                ) {
                    if (app != null) {
                        AppIcon(
                            app = app,
                            iconSize = iconSize,
                            showLabel = true,
                            editMode = editMode,
                            isDragged = draggedKey == key,
                            actions = actions,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBar(editMode: Boolean, onDone: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(48.dp)) {
        if (editMode) {
            GlassPanel(
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDone,
                    ),
            ) {
                Text(
                    text = "OK",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun PageIndicator(count: Int, current: Int) {
    GlassPanel(shape = CircleShape) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            repeat(count) { i ->
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (i == current) Color.White else Color.White.copy(alpha = 0.4f))
                )
            }
        }
    }
}
