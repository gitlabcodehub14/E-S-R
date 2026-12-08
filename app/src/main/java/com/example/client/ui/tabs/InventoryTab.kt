package com.example.client.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.client.ui.components.ItemVectorIcon
import com.example.client.ui.viewmodel.GameViewModel

@Composable
fun InventoryTab(viewModel: GameViewModel) {
    val inventory by viewModel.inventory.collectAsState()
    val highAlchPending by viewModel.highAlchPending.collectAsState()

    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var targetIndex by remember { mutableStateOf<Int?>(null) }
    var pointerRootOffset by remember { mutableStateOf(Offset.Zero) }
    val slotBounds = remember { mutableStateMapOf<Int, Rect>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
    ) {
        if (highAlchPending) {
            Text(
                text = "Tap an item to High Alch",
                color = Color(0xFFFFD54F),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(inventory, key = { it.index }) { slot ->
                val isDragging = draggingIndex == slot.index
                val isTarget = targetIndex == slot.index

                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            when {
                                isDragging -> Color(0xFF4A3D2F)
                                isTarget -> Color(0xFF2E5939)
                                highAlchPending && slot.item != null -> Color(0xFF3E351A)
                                else -> Color(0xFF28211A)
                            }
                        )
                        .border(
                            width = if (isTarget || isDragging) 1.5.dp else 1.dp,
                            color = when {
                                isTarget -> Color(0xFF69F0AE)
                                isDragging -> Color(0xFFFFD54F)
                                else -> Color(0xFF4A3C30)
                            },
                            shape = RoundedCornerShape(5.dp)
                        )
                        .onGloballyPositioned { coords ->
                            slotBounds[slot.index] = coords.boundsInRoot()
                        }
                        .pointerInput(slot.index) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { startOffset ->
                                    if (slot.item != null) {
                                        draggingIndex = slot.index
                                        val rect = slotBounds[slot.index]
                                        if (rect != null) {
                                            pointerRootOffset = Offset(rect.left + startOffset.x, rect.top + startOffset.y)
                                        }
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    pointerRootOffset += dragAmount
                                    targetIndex = slotBounds.entries
                                        .firstOrNull { (_, r) -> r.contains(pointerRootOffset) }?.key
                                },
                                onDragEnd = {
                                    val from = draggingIndex
                                    val to = targetIndex
                                    if (from != null && to != null && from != to) {
                                        viewModel.swapInventorySlots(from, to)
                                    }
                                    draggingIndex = null
                                    targetIndex = null
                                },
                                onDragCancel = {
                                    draggingIndex = null
                                    targetIndex = null
                                }
                            )
                        }
                        .clickable {
                            if (slot.item != null) {
                                viewModel.handleInventorySlotTap(slot.index)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    slot.item?.let { item ->
                        ItemVectorIcon(iconKey = item.iconKey, size = 24.dp)
                        if (slot.quantity > 1 || item.stackable) {
                            val qtyLabel = when {
                                slot.quantity >= 100000 -> "${slot.quantity / 1000}K"
                                else -> "${slot.quantity}"
                            }
                            Text(
                                text = qtyLabel,
                                color = Color(0xFFFFEB3B),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(horizontal = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
