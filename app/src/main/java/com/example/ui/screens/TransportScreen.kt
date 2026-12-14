package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ApprovalStatus
import com.example.data.local.DriverEntity
import com.example.data.local.TransportRequestEntity
import com.example.data.local.TransportStatus
import com.example.data.local.VehicleType
import com.example.ui.HamyarUiState
import com.example.ui.components.ElderPrimaryButton
import com.example.ui.components.HamyarEmptyState
import com.example.ui.components.HamyarHeroBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.dialPhone
import com.example.ui.components.toPersianDigits
import com.example.ui.components.vehicleIcon
import java.io.File

@Composable
fun TransportScreen(
    state: HamyarUiState,
    onRequireLogin: () -> Unit,
    onCreateRequest: (String, String, String, String, String, String, () -> Unit) -> Unit,
    onAcceptRequest: (Long) -> Unit,
    onRegisterDriver: (String, List<String>, Uri?, Uri?, () -> Unit) -> Unit
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0=درخواست‌ها, 1=راننده‌ها, 2=ثبت‌نام راننده
    val approvedDrivers = remember(state.drivers) {
        state.drivers.filter { it.status == ApprovalStatus.APPROVED }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HamyarHeroBanner(
                drawableRes = R.drawable.img_transport_banner_1797245272015,
                title = "حمل‌ونقل و پیک روستایی",
                subtitle = "مسافربری، باربری کشاورزی و رساندن سفارش مغازه‌ها با موتور، ماشین و وانت"
            )
        }

        // Big elder-friendly 3-tab selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf("درخواست سفر/بار", "رانندگان مجاز", "ثبت‌نام راننده")
                tabs.forEachIndexed { idx, label ->
                    val active = selectedSection == idx
                    Surface(
                        onClick = { selectedSection = idx },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("transport_tab_$idx"),
                        shape = MaterialTheme.shapes.medium,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        when (selectedSection) {
            0 -> {
                item {
                    NewTransportRequestCard(
                        villages = state.villages,
                        isLoggedIn = state.currentUser != null,
                        isBusy = state.isBusy,
                        onRequireLogin = onRequireLogin,
                        onSubmit = onCreateRequest
                    )
                }

                item {
                    Text(
                        text = "درخواست‌های ثبت‌شده (${toPersianDigits(state.transportRequests.size.toString())})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (state.transportRequests.isEmpty()) {
                    item {
                        HamyarEmptyState(
                            icon = Icons.Rounded.LocalShipping,
                            title = "هنوز درخواستی ثبت نشده است",
                            description = "فرم بالا را پر کنید تا رانندگان روستاهای همجوار درخواست شما را ببینند و قبول کنند."
                        )
                    }
                } else {
                    items(state.transportRequests, key = { it.id }) { req ->
                        TransportRequestCard(
                            request = req,
                            currentUserId = state.currentUser?.id,
                            canAcceptAsDriver = state.myDriverProfile != null,
                            onAccept = { onAcceptRequest(req.id) }
                        )
                    }
                }
            }

            1 -> {
                if (approvedDrivers.isEmpty()) {
                    item {
                        HamyarEmptyState(
                            icon = Icons.Rounded.DirectionsCar,
                            title = "راننده تأییدشده‌ای ثبت نشده است",
                            description = "رانندگان پس از ارسال عکس چهره و گواهینامه و تأیید توسط مدیر، در این فهرست نمایش داده می‌شوند.",
                            actionLabel = "ثبت‌نام به عنوان راننده",
                            onAction = { selectedSection = 2 }
                        )
                    }
                } else {
                    items(approvedDrivers, key = { it.id }) { driver ->
                        ApprovedDriverCard(driver = driver)
                    }
                }
            }

            2 -> {
                item {
                    DriverRegistrationSection(
                        villages = state.villages,
                        existingDriver = state.myDriverProfile,
                        isLoggedIn = state.currentUser != null,
                        isBusy = state.isBusy,
                        onRequireLogin = onRequireLogin,
                        onRegister = onRegisterDriver
                    )
                }
            }
        }
    }
}

@Composable
private fun NewTransportRequestCard(
    villages: List<String>,
    isLoggedIn: Boolean,
    isBusy: Boolean,
    onRequireLogin: () -> Unit,
    onSubmit: (String, String, String, String, String, String, () -> Unit) -> Unit
) {
    var origin by remember { mutableStateOf(villages.firstOrNull() ?: "") }
    var destination by remember { mutableStateOf(villages.getOrNull(1) ?: "") }
    var cargoType by remember { mutableStateOf("مسافر") }
    var vehicleType by remember { mutableStateOf(VehicleType.CAR) }
    var scheduledTime by remember { mutableStateOf("همین الان") }
    var notes by remember { mutableStateOf("") }

    val cargoPresets = listOf("مسافر", "بار کشاورزی", "رساندن سفارش مغازه", "وسایل منزل")
    val vehicleOptions = listOf(VehicleType.MOTOR, VehicleType.CAR, VehicleType.PICKUP)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("ثبت درخواست سفر، بار یا پیک مغازه", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = origin,
                onValueChange = { origin = it },
                label = { Text("مبدأ (روستا یا نشانی)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transport_origin_input")
            )

            OutlinedTextField(
                value = destination,
                onValueChange = { destination = it },
                label = { Text("مقصد (روستا، شهر یا مغازه)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transport_destination_input")
            )

            Text("نوع نیاز:", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cargoPresets) { preset ->
                    FilterChip(
                        selected = cargoType == preset,
                        onClick = { cargoType = preset },
                        label = { Text(preset) }
                    )
                }
            }

            Text("وسیله مورد نیاز:", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                vehicleOptions.forEach { vt ->
                    FilterChip(
                        selected = vehicleType == vt,
                        onClick = { vehicleType = vt },
                        label = { Text(VehicleType.labelFa(vt)) },
                        leadingIcon = { Icon(vehicleIcon(vt), contentDescription = null, modifier = Modifier.size(18.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    )
                }
            }

            OutlinedTextField(
                value = scheduledTime,
                onValueChange = { scheduledTime = it },
                label = { Text("زمان حرکت (مثلاً امروز ساعت ۱۷)") },
                leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("توضیحات بیشتر (اختیاری)") },
                modifier = Modifier.fillMaxWidth()
            )

            ElderPrimaryButton(
                text = if (isLoggedIn) "ارسال درخواست به رانندگان" else "ورود برای ثبت درخواست",
                icon = Icons.Rounded.LocalShipping,
                enabled = !isBusy,
                onClick = {
                    if (!isLoggedIn) {
                        onRequireLogin()
                    } else {
                        onSubmit(origin, destination, cargoType, vehicleType, scheduledTime, notes) {
                            notes = ""
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                tag = "transport_submit_request_button"
            )
        }
    }
}

@Composable
private fun TransportRequestCard(
    request: TransportRequestEntity,
    currentUserId: Long?,
    canAcceptAsDriver: Boolean,
    onAccept: () -> Unit
) {
    val context = LocalContext.current
    val isAccepted = request.status == TransportStatus.ACCEPTED

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isAccepted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(vehicleIcon(request.vehicleType), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "${request.cargoType} (${VehicleType.labelFa(request.vehicleType)})",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Surface(
                    color = if (isAccepted) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (isAccepted) "قبول شد" else "در انتظار راننده",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text("از ${request.origin}  ←  به ${request.destination}", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "زمان: ${request.scheduledTime}  •  متقاضی: ${request.requesterName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (request.notes.isNotBlank()) {
                Text("توضیح: ${request.notes}", style = MaterialTheme.typography.bodySmall)
            }

            if (isAccepted && request.acceptedDriverName != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "راننده: ${request.acceptedDriverName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!request.acceptedDriverPhone.isNullOrBlank()) {
                                Button(
                                    onClick = { dialPhone(context, request.acceptedDriverPhone) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("تماس با راننده")
                                }
                            }
                            if (currentUserId == request.acceptedDriverUserId) {
                                OutlinedButton(
                                    onClick = { dialPhone(context, request.requesterPhone) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("تماس با مسافر")
                                }
                            }
                        }
                    }
                }
            } else if (canAcceptAsDriver && currentUserId != request.requesterId) {
                ElderPrimaryButton(
                    text = "قبول این درخواست",
                    icon = Icons.Rounded.CheckCircle,
                    containerColor = MaterialTheme.colorScheme.secondary,
                    onClick = onAccept,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "accept_transport_${request.id}"
                )
            }
        }
    }
}

@Composable
private fun ApprovedDriverCard(driver: DriverEntity) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                if (!driver.facePhotoUri.isNullOrBlank()) {
                    val model: Any = if (driver.facePhotoUri.startsWith("http")) {
                        driver.facePhotoUri
                    } else File(driver.facePhotoUri)
                    AsyncImage(
                        model = model,
                        contentDescription = "عکس راننده ${driver.fullName}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(vehicleIcon(driver.vehicleType), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(driver.fullName, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = VehicleType.labelFa(driver.vehicleType),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "محدوده کار: ${driver.villagesCsv}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = { dialPhone(context, driver.phone) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.Phone, contentDescription = "تماس", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("تماس")
            }
        }
    }
}

@Composable
private fun DriverRegistrationSection(
    villages: List<String>,
    existingDriver: DriverEntity?,
    isLoggedIn: Boolean,
    isBusy: Boolean,
    onRequireLogin: () -> Unit,
    onRegister: (String, List<String>, Uri?, Uri?, () -> Unit) -> Unit
) {
    var vehicleType by remember { mutableStateOf(VehicleType.PICKUP) }
    val selectedVillages = remember { mutableStateListOf<String>() }
    var facePhotoUri by remember { mutableStateOf<Uri?>(null) }
    var licensePhotoUri by remember { mutableStateOf<Uri?>(null) }

    val facePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        if (it != null) facePhotoUri = it
    }
    val licensePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        if (it != null) licensePhotoUri = it
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("ثبت‌نام رانندگان موتور، ماشین و وانت", style = MaterialTheme.typography.titleLarge)

            if (existingDriver != null) {
                StatusPill(status = existingDriver.status)
                Text(
                    text = "وسیله ثبت‌شده: ${VehicleType.labelFa(existingDriver.vehicleType)} — محدوده: ${existingDriver.villagesCsv}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "تصویر گواهینامه شما به صورت محرمانه ثبت شده و فقط توسط مدیر در پنل جداگانه قابل بررسی است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                    Text(
                        text = "امنیت مدارک: عکس گواهینامه شما کاملاً خصوصی می‌ماند و فقط برای مدیر سامانه قابل مشاهده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            Text("نوع وسیله نقلیه:", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(VehicleType.MOTOR, VehicleType.CAR, VehicleType.PICKUP).forEach { vt ->
                    FilterChip(
                        selected = vehicleType == vt,
                        onClick = { vehicleType = vt },
                        label = { Text(VehicleType.labelFa(vt)) }
                    )
                }
            }

            Text("روستاهای محدوده کار را انتخاب کنید:", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(villages) { village ->
                    val chosen = selectedVillages.contains(village)
                    FilterChip(
                        selected = chosen,
                        onClick = {
                            if (chosen) selectedVillages.remove(village) else selectedVillages.add(village)
                        },
                        label = { Text(village) }
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    facePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("driver_face_photo_btn")
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (facePhotoUri == null) "انتخاب عکس چهره راننده (الزامی)" else "عکس چهره انتخاب شد ✓")
            }

            OutlinedButton(
                onClick = {
                    licensePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("driver_license_photo_btn")
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (licensePhotoUri == null) "انتخاب عکس گواهینامه (محرمانه)" else "گواهینامه انتخاب شد (محرمانه) ✓")
            }

            ElderPrimaryButton(
                text = if (isLoggedIn) "ارسال مدارک برای تأیید مدیر" else "ورود برای ثبت‌نام راننده",
                enabled = !isBusy,
                onClick = {
                    if (!isLoggedIn) {
                        onRequireLogin()
                    } else {
                        onRegister(vehicleType, selectedVillages.toList(), facePhotoUri, licensePhotoUri) {
                            licensePhotoUri = null // Clear private reference from UI state immediately
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                tag = "driver_register_submit_btn"
            )
        }
    }
}
