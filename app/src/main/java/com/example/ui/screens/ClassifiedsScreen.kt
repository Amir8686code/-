package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ListingEntity
import com.example.ui.HamyarUiState
import com.example.ui.components.ElderPrimaryButton
import com.example.ui.components.HamyarEmptyState
import com.example.ui.components.HamyarHeroBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.categoryIcon
import com.example.ui.components.dialPhone
import com.example.ui.components.formatToman
import com.example.ui.components.toPersianDigits
import java.io.File

@Composable
fun ClassifiedsScreen(
    state: HamyarUiState,
    onSearchChange: (String) -> Unit,
    onSelectVillage: (String?) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onRequireLogin: () -> Unit,
    onCreateListing: (String, String, String, String, String, Uri?, () -> Unit) -> Unit,
    onDeleteListing: (Long) -> Unit,
    onStartChat: (ListingEntity, String) -> Unit
) {
    var showPostDialog by remember { mutableStateOf(false) }
    var selectedListing by remember { mutableStateOf<ListingEntity?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HamyarHeroBanner(
                    drawableRes = R.drawable.img_village_banner_1797245273440,
                    title = state.config.appName,
                    subtitle = state.config.welcomeSubtitle
                )
            }

            // Elder-friendly Search Box
            item {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_ads_input"),
                    placeholder = { Text("جست‌وجو در آگهی‌ها (مثلاً گوشت، تراکتور، برق‌کار)...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "جست‌وجو") },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "پاک کردن")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
            }

            // Village Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "انتخاب روستا:",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = state.selectedVillage == null,
                                onClick = { onSelectVillage(null) },
                                label = { Text("همه روستاها") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                        items(state.villages) { village ->
                            FilterChip(
                                selected = state.selectedVillage == village,
                                onClick = {
                                    onSelectVillage(if (state.selectedVillage == village) null else village)
                                },
                                label = { Text(village) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            }

            // Category Filter Chips (the 6 requested categories)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "دسته‌بندی خدمات و آگهی‌ها:",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = state.selectedCategory == null,
                                onClick = { onSelectCategory(null) },
                                label = { Text("همه دسته‌ها") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            )
                        }
                        items(state.categories) { cat ->
                            FilterChip(
                                selected = state.selectedCategory == cat,
                                onClick = {
                                    onSelectCategory(if (state.selectedCategory == cat) null else cat)
                                },
                                label = { Text(cat) },
                                leadingIcon = {
                                    Icon(categoryIcon(cat), contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            )
                        }
                    }
                }
            }

            if (state.filteredListings.isEmpty()) {
                item {
                    HamyarEmptyState(
                        icon = Icons.Rounded.Storefront,
                        title = "هنوز آگهی در این بخش ثبت نشده است",
                        description = "هر کسی بدون ورود می‌تواند آگهی‌ها را ببیند. برای ثبت اولین آگهی روستا، دکمه زیر را لمس کنید.",
                        actionLabel = "ثبت آگهی جدید",
                        onAction = {
                            if (state.currentUser == null) onRequireLogin() else showPostDialog = true
                        }
                    )
                }
            } else {
                items(state.filteredListings, key = { it.id }) { listing ->
                    ListingCard(
                        listing = listing,
                        onClick = { selectedListing = listing }
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                if (state.currentUser == null) onRequireLogin() else showPostDialog = true
            },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
                .testTag("fab_post_ad"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("ثبت آگهی", style = MaterialTheme.typography.labelLarge) }
        )
    }

    if (showPostDialog) {
        PostListingDialog(
            villages = state.villages,
            categories = state.categories,
            isBusy = state.isBusy,
            onDismiss = { showPostDialog = false },
            onSubmit = { title, desc, price, village, cat, uri ->
                onCreateListing(title, desc, price, village, cat, uri) {
                    showPostDialog = false
                }
            }
        )
    }

    selectedListing?.let { item ->
        ListingDetailDialog(
            listing = item,
            currentUserId = state.currentUser?.id,
            onDismiss = { selectedListing = null },
            onDelete = {
                onDeleteListing(item.id)
                selectedListing = null
            },
            onSendMessage = { messageText ->
                if (state.currentUser == null) {
                    selectedListing = null
                    onRequireLogin()
                } else {
                    onStartChat(item, messageText)
                    selectedListing = null
                }
            }
        )
    }
}

@Composable
private fun ListingCard(
    listing: ListingEntity,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("listing_card_${listing.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (!listing.photoUri.isNullOrBlank()) {
                    val model: Any = if (listing.photoUri.startsWith("http")) {
                        listing.photoUri
                    } else {
                        File(listing.photoUri)
                    }
                    AsyncImage(
                        model = model,
                        contentDescription = listing.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = categoryIcon(listing.categoryName),
                        contentDescription = listing.categoryName,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = listing.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatToman(listing.priceToman),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = listing.village,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = listing.categoryName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PostListingDialog(
    villages: List<String>,
    categories: List<String>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String, Uri?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var selectedVillage by remember { mutableStateOf(villages.firstOrNull() ?: "روستای بالا") }
    var selectedCategory by remember { mutableStateOf(categories.firstOrNull() ?: "کشاورزی و دامداری") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }

    // Zero-permission Android Photo Picker (Play & Bazaar/Myket compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) photoUri = uri }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت آگهی جدید", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان آگهی (آزاد بنویسید)") },
                    placeholder = { Text("مثلاً: فروش عسل طبیعی یا تعمیر پمپ آب") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_ad_title_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("توضیحات کامل") },
                    placeholder = { Text("جزئیات کالا یا خدمت را با زبان ساده بنویسید...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_ad_desc_input")
                )

                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it },
                    label = { Text("قیمت به تومان (خالی = توافقی)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_ad_price_input")
                )

                Text("روستا:", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(villages) { v ->
                        FilterChip(
                            selected = selectedVillage == v,
                            onClick = { selectedVillage = v },
                            label = { Text(v) }
                        )
                    }
                }

                Text("دسته:", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { c ->
                        FilterChip(
                            selected = selectedCategory == c,
                            onClick = { selectedCategory = c },
                            label = { Text(c) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("post_ad_pick_photo")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (photoUri == null) "افزودن عکس آگهی (اختیاری)" else "عکس انتخاب شد — تغییر عکس")
                }

                if (photoUri != null) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = "پیش‌نمایش عکس آگهی",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(title, description, price, selectedVillage, selectedCategory, photoUri)
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("post_ad_submit_button")
            ) {
                Text("ثبت آگهی")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@Composable
private fun ListingDetailDialog(
    listing: ListingEntity,
    currentUserId: Long?,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSendMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var quickMessage by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(listing.title, style = MaterialTheme.typography.titleLarge)
                StatusPill(status = listing.status)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!listing.photoUri.isNullOrBlank()) {
                    val model: Any = if (listing.photoUri.startsWith("http")) {
                        listing.photoUri
                    } else {
                        File(listing.photoUri)
                    }
                    AsyncImage(
                        model = model,
                        contentDescription = listing.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                }

                Text(
                    text = formatToman(listing.priceToman),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "روستا: ${listing.village}  •  دسته: ${listing.categoryName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "آگهی‌دهنده: ${listing.sellerName} (${toPersianDigits(listing.sellerPhone)})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = listing.description,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                ElderPrimaryButton(
                    text = "تماس تلفنی با فروشنده",
                    icon = Icons.Rounded.Phone,
                    containerColor = MaterialTheme.colorScheme.secondary,
                    onClick = { dialPhone(context, listing.sellerPhone) },
                    modifier = Modifier.fillMaxWidth(),
                    tag = "listing_call_seller_button"
                )

                if (currentUserId != listing.userId) {
                    OutlinedTextField(
                        value = quickMessage,
                        onValueChange = { quickMessage = it },
                        label = { Text("ارسال پیام داخل برنامه") },
                        placeholder = { Text("سلام، این مورد هنوز موجود است؟") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val msg = quickMessage.ifBlank { "سلام، درباره آگهی «${listing.title}» پیام دادم." }
                            onSendMessage(msg)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("listing_chat_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("ارسال پیام در گفت‌وگو")
                    }
                } else {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("حذف این آگهی")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("بستن") }
        }
    )
}
