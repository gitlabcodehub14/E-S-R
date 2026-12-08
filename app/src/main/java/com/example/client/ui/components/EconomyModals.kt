package com.example.client.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.client.ui.viewmodel.GameViewModel
import com.example.server.model.ItemCatalog

@Composable
fun BankModal(viewModel: GameViewModel) {
    val bankItems by viewModel.bankItems.collectAsState()
    var selectedTab by remember { mutableStateOf(0) }

    Dialog(onDismissRequest = { viewModel.closeModals() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF28211A), RoundedCornerShape(10.dp))
                .border(2.dp, Color(0xFF8D6E63), RoundedCornerShape(10.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Bank of Eldergen", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                IconButton(onClick = { viewModel.closeModals() }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close Bank", tint = Color.White)
                }
            }

            // Classic Bank Tabs
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("All", "Gear", "Resources").forEachIndexed { idx, label ->
                    Surface(
                        color = if (selectedTab == idx) Color(0xFF5D4838) else Color(0xFF1A1510),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.clickable { selectedTab = idx }
                    ) {
                        Text(label, color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(Color(0xFF1A1510), RoundedCornerShape(6.dp))
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(bankItems) { bItem ->
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .background(Color(0xFF2F2720), RoundedCornerShape(4.dp))
                            .border(1.dp, Color(0xFF5D4838), RoundedCornerShape(4.dp))
                            .clickable { viewModel.withdrawFromBank(bItem, 1) },
                        contentAlignment = Alignment.Center
                    ) {
                        ItemVectorIcon(iconKey = bItem.item.iconKey, size = 26.dp)
                        Text(
                            text = "${bItem.quantity}",
                            color = Color.Yellow,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = { viewModel.depositInventoryToBank() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8D4E1D))
                ) {
                    Text("Deposit Inventory", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text("Tap item to withdraw 1", color = Color.LightGray, fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterVertically))
            }
        }
    }
}

@Composable
fun ShopModal(viewModel: GameViewModel) {
    val inventory by viewModel.inventory.collectAsState()
    val player by viewModel.currentPlayer.collectAsState()
    val stock = listOf(
        ItemCatalog.RUNE_SCIMITAR,
        ItemCatalog.SHARK,
        ItemCatalog.LAW_RUNE,
        ItemCatalog.FIRE_RUNE,
        ItemCatalog.AIR_RUNE
    )

    Dialog(onDismissRequest = { viewModel.closeModals() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF28211A), RoundedCornerShape(10.dp))
                .border(2.dp, Color(0xFF8D6E63), RoundedCornerShape(10.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("General & Gear Shop", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("${player.gold} GP", color = Color.Yellow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))

            Text("Tap to Buy:", color = Color(0xFF69F0AE), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(stock) { item ->
                    Column(
                        modifier = Modifier
                            .background(Color(0xFF1A1510), RoundedCornerShape(6.dp))
                            .border(1.dp, Color(0xFF5D4838), RoundedCornerShape(6.dp))
                            .clickable { viewModel.buyShopItem(item) }
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ItemVectorIcon(iconKey = item.iconKey, size = 24.dp)
                        Text(item.name, color = Color.White, fontSize = 9.sp, maxLines = 1)
                        Text("${item.value} GP", color = Color.Yellow, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("Tap Inventory Item to Sell:", color = Color(0xFFFFAB91), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
            ) {
                items(inventory.filter { it.item != null && it.item.id != ItemCatalog.COINS.id }) { slot ->
                    slot.item?.let { item ->
                        val sellVal = (item.value * 0.6f).toInt().coerceAtLeast(5)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.sellInventorySlotToShop(slot.index) }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${item.name} (x${slot.quantity})", color = Color.White, fontSize = 11.sp)
                            Text("Sell +$sellVal GP", color = Color.Yellow, fontSize = 11.sp)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = { viewModel.closeModals() }, modifier = Modifier.align(Alignment.End)) {
                Text("Close")
            }
        }
    }
}

@Composable
fun GrandExchangeModal(viewModel: GameViewModel) {
    val listings by viewModel.marketListings.collectAsState()
    val player by viewModel.currentPlayer.collectAsState()

    var selectedItem by remember { mutableStateOf(ItemCatalog.LOGS) }
    var isBuyOffer by remember { mutableStateOf(false) }
    var qtyInput by remember { mutableStateOf("1") }
    var priceInput by remember { mutableStateOf("50") }
    var activeSlotIndex by remember { mutableStateOf<Int?>(null) }

    Dialog(onDismissRequest = { viewModel.closeModals() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF28211A), RoundedCornerShape(10.dp))
                .border(2.dp, Color(0xFFFFD54F), RoundedCornerShape(10.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Grand Exchange (8 Slots)", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                IconButton(onClick = { viewModel.closeModals() }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close GE", tint = Color.White)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            // 8 GE Offer Slots
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(115.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(8) { idx ->
                    val myOffer = listings.filter { it.sellerId == player.id }.getOrNull(idx)
                    Column(
                        modifier = Modifier
                            .height(52.dp)
                            .background(Color(0xFF1A1510), RoundedCornerShape(5.dp))
                            .border(1.dp, Color(0xFF6D5344), RoundedCornerShape(5.dp))
                            .clickable {
                                if (myOffer != null) viewModel.fulfillOrCollectGeListing(myOffer)
                                else activeSlotIndex = idx
                            }
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (myOffer != null) {
                            Text(if (myOffer.isBuyOffer) "BUY" else "SELL", color = Color(0xFF69F0AE), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            Text(myOffer.itemName, color = Color.White, fontSize = 8.sp, maxLines = 1)
                            Text("${myOffer.quantity}x${myOffer.pricePerUnit}", color = Color.Yellow, fontSize = 8.sp)
                        } else {
                            Text("Slot ${idx + 1}", color = Color.Gray, fontSize = 9.sp)
                            Text("+ Offer", color = Color(0xFFFFD54F), fontSize = 8.sp)
                        }
                    }
                }
            }

            // Create Offer Panel when empty slot tapped
            activeSlotIndex?.let { slotIdx ->
                Spacer(modifier = Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1E1914), RoundedCornerShape(6.dp))
                        .padding(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { isBuyOffer = true }, colors = ButtonDefaults.buttonColors(containerColor = if (isBuyOffer) Color(0xFF2E7D32) else Color.DarkGray)) {
                            Text("Buy Offer", fontSize = 10.sp)
                        }
                        Button(onClick = { isBuyOffer = false }, colors = ButtonDefaults.buttonColors(containerColor = if (!isBuyOffer) Color(0xFF8D4E1D) else Color.DarkGray)) {
                            Text("Sell Offer", fontSize = 10.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(ItemCatalog.LOGS, ItemCatalog.IRON_ORE, ItemCatalog.SHARK, ItemCatalog.RUNE_SCIMITAR).forEach { it ->
                            Surface(
                                color = if (selectedItem.id == it.id) Color(0xFF5D4838) else Color(0xFF2B231B),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.clickable { selectedItem = it }
                            ) {
                                Text(it.name.split(" ").first(), color = Color.White, fontSize = 9.sp, modifier = Modifier.padding(4.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EldergenOutlinedTextField(
                            value = qtyInput,
                            onValueChange = { ch -> qtyInput = ch.filter { it.isDigit() } },
                            label = "Qty",
                            placeholder = "1",
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                            fontSizeSp = 12,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ge_qty_input")
                        )
                        EldergenOutlinedTextField(
                            value = priceInput,
                            onValueChange = { ch -> priceInput = ch.filter { it.isDigit() } },
                            label = "Price",
                            placeholder = "10",
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done,
                            fontSizeSp = 12,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ge_price_input")
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            val q = qtyInput.toIntOrNull()?.coerceAtLeast(1) ?: 1
                            val p = priceInput.toLongOrNull()?.coerceAtLeast(1L) ?: 10L
                            viewModel.postGeOffer(slotIdx, selectedItem, q, p, isBuyOffer)
                            activeSlotIndex = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Confirm Offer", fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text("Live World Listings (Tap to Fill):", color = Color(0xFF69F0AE), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
            ) {
                items(listings) { listing ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.fulfillOrCollectGeListing(listing) }
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${if (listing.isBuyOffer) "[BUY]" else "[SELL]"} ${listing.quantity}x ${listing.itemName}", color = Color.White, fontSize = 10.sp)
                        Text("${listing.pricePerUnit} GP ea", color = Color.Yellow, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun TradeModal(viewModel: GameViewModel) {
    val trade by viewModel.activeTrade.collectAsState()
    val inventory by viewModel.inventory.collectAsState()
    val session = trade ?: return

    val myTotal = session.myOfferedItems.sumOf { it.first.value * it.second } + session.myOfferedGold
    val partnerTotal = session.partnerOfferedItems.sumOf { it.first.value * it.second } + session.partnerOfferedGold

    Dialog(onDismissRequest = { viewModel.declineTrade() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF28211A), RoundedCornerShape(10.dp))
                .border(2.dp, Color(0xFF8D6E63), RoundedCornerShape(10.dp))
                .padding(14.dp)
        ) {
            Text(
                text = if (session.step == 1) "Trading with ${session.partnerName}" else "Confirm Trade (Screen 2/2)",
                color = Color(0xFFFFD54F),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )

            if (session.itemRemovedWarning) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(Color(0xAA8E0000), RoundedCornerShape(4.dp))
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = Color.Yellow, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Trade modified! Item was removed.", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(Color(0xFF1A1510), RoundedCornerShape(6.dp))
                        .padding(6.dp)
                ) {
                    Text("Your Offer ($myTotal GP)", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    session.myOfferedItems.forEach { (item, qty) ->
                        Text(
                            text = "• ${qty}x ${item.name} (tap to remove)",
                            color = Color(0xFFFFAB91),
                            fontSize = 9.sp,
                            modifier = Modifier.clickable(enabled = session.step == 1) { viewModel.removeTradeOfferItem(item) }
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(Color(0xFF1A1510), RoundedCornerShape(6.dp))
                        .padding(6.dp)
                ) {
                    Text("${session.partnerName} ($partnerTotal GP)", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    session.partnerOfferedItems.forEach { (item, qty) ->
                        Text("• ${qty}x ${item.name}", color = Color(0xFF80DEEA), fontSize = 9.sp)
                    }
                    if (session.partnerOfferedGold > 0) {
                        Text("• ${session.partnerOfferedGold} Coins", color = Color.Yellow, fontSize = 9.sp)
                    }
                }
            }

            if (session.step == 1) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("Tap Inventory to Offer:", color = Color.LightGray, fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                    inventory.mapNotNull { it.item }.distinctBy { it.id }.take(4).forEach { item ->
                        Surface(
                            color = Color(0xFF3A3026),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.clickable { viewModel.addTradeOfferItem(item) }
                        ) {
                            Text("+ ${item.name.split(" ").first()}", color = Color.White, fontSize = 9.sp, modifier = Modifier.padding(5.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Button(onClick = { viewModel.declineTrade() }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))) {
                    Text("Decline", fontSize = 11.sp)
                }
                Button(onClick = { viewModel.acceptTradeStep() }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))) {
                    Text(if (session.step == 1) "Accept Offer" else "Confirm Trade", fontSize = 11.sp)
                }
            }
        }
    }
}
