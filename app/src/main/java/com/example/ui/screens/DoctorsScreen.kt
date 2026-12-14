package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ApprovalStatus
import com.example.data.local.DoctorEntity
import com.example.data.local.DoctorSlotEntity
import com.example.ui.HamyarUiState
import com.example.ui.components.ElderPrimaryButton
import com.example.ui.components.HamyarEmptyState
import com.example.ui.components.HamyarHeroBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.dialPhone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DoctorsScreen(
    state: HamyarUiState,
    onRequireLogin: () -> Unit,
    onRegisterDoctor: (String, String, String, String, String, () -> Unit) -> Unit,
    onAddSlot: (Long, String, String) -> Unit,
    onBookSlot: (Long, String, () -> Unit) -> Unit
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0=پزشکان و نوبت‌گیری, 1=نوبت‌های من, 2=بخش پزشکان
    var slotToBook by remember { mutableStateOf<Pair<DoctorEntity, DoctorSlotEntity>?>(null) }

    val approvedDoctors = remember(state.doctors) {
        state.doctors.filter { it.status == ApprovalStatus.APPROVED }
    }
    val myBookedSlots = remember(state.doctorSlots, state.currentUser) {
        val uid = state.currentUser?.id
        if (uid == null) emptyList() else state.doctorSlots.filter { it.booked && it.bookedByUserId == uid }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HamyarHeroBanner(
                drawableRes = R.drawable.img_clinic_banner_1797245275179,
                title = "پزشک و نوبت‌دهی روستایی",
                subtitle = "مشاهده روزها و ساعت‌های خالی پزشکان تأییدشده و رزرو آسان نوبت"
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf("نوبت‌گیری", "نوبت‌های من", "بخش پزشکان")
                tabs.forEachIndexed { idx, label ->
                    val active = selectedSection == idx
                    Surface(
                        onClick = { selectedSection = idx },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("doctors_tab_$idx"),
                        shape = MaterialTheme.shapes.medium,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        when (selectedSection) {
            0 -> {
                if (approvedDoctors.isEmpty()) {
                    item {
                        HamyarEmptyState(
                            icon = Icons.Rounded.MedicalServices,
                            title = "هنوز پزشکی ثبت نشده است",
                            description = "پزشکان منطقه پس از ثبت‌نام و تأیید مدیر، روزها و ساعت‌های خالی خود را در این بخش قرار می‌دهند.",
                            actionLabel = "ثبت‌نام پزشک",
                            onAction = { selectedSection = 2 }
                        )
                    }
                } else {
                    items(approvedDoctors, key = { it.id }) { doctor ->
                        val slots = state.doctorSlots.filter { it.doctorId == doctor.id }
                        DoctorCard(
                            doctor = doctor,
                            slots = slots,
                            onSelectSlot = { slot ->
                                if (state.currentUser == null) {
                                    onRequireLogin()
                                } else {
                                    slotToBook = doctor to slot
                                }
                            }
                        )
                    }
                }
            }

            1 -> {
                if (state.currentUser == null) {
                    item {
                        HamyarEmptyState(
                            icon = Icons.Rounded.EventAvailable,
                            title = "برای دیدن نوبت‌های خود وارد شوید",
                            description = "پس از ورود با شماره موبایل، تمام نوبت‌های رزروشده شما اینجا نمایش داده می‌شود.",
                            actionLabel = "ورود به حساب",
                            onAction = onRequireLogin
                        )
                    }
                } else if (myBookedSlots.isEmpty()) {
                    item {
                        HamyarEmptyState(
                            icon = Icons.Rounded.EventAvailable,
                            title = "هنوز نوبتی رزرو نکرده‌اید",
                            description = "از بخش «نوبت‌گیری» پزشک مورد نظر و ساعت خالی را انتخاب کنید.",
                            actionLabel = "مشاهده پزشکان",
                            onAction = { selectedSection = 0 }
                        )
                    }
                } else {
                    items(myBookedSlots, key = { it.id }) { slot ->
                        val doc = state.doctors.firstOrNull { it.id == slot.doctorId }
                        BookedAppointmentCard(slot = slot, doctor = doc)
                    }
                }
            }

            2 -> {
                item {
                    DoctorPortalCard(
                        villages = state.villages,
                        existingDoctor = state.myDoctorProfile,
                        existingSlots = state.myDoctorProfile?.let { doc ->
                            state.doctorSlots.filter { it.doctorId == doc.id }
                        } ?: emptyList(),
                        isLoggedIn = state.currentUser != null,
                        isBusy = state.isBusy,
                        onRequireLogin = onRequireLogin,
                        onRegisterDoctor = onRegisterDoctor,
                        onAddSlot = onAddSlot
                    )
                }
            }
        }
    }

    slotToBook?.let { (doctor, slot) ->
        BookSlotDialog(
            doctor = doctor,
            slot = slot,
            isBusy = state.isBusy,
            onDismiss = { slotToBook = null },
            onConfirm = { note ->
                onBookSlot(slot.id, note) { slotToBook = null }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DoctorCard(
    doctor: DoctorEntity,
    slots: List<DoctorSlotEntity>,
    onSelectSlot: (DoctorSlotEntity) -> Unit
) {
    val context = LocalContext.current
    val openSlots = slots.filter { !it.booked }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("دکتر ${doctor.fullName}", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = doctor.specialty,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedButton(
                    onClick = { dialPhone(context, doctor.phone) },
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Phone, contentDescription = "تماس", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تماس")
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                Text("${doctor.village} — ${doctor.clinicAddress}", style = MaterialTheme.typography.bodyMedium)
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.tertiary)
                Text("روزهای حضور: ${doctor.workingDays}", style = MaterialTheme.typography.bodyMedium)
            }

            Text(
                text = if (openSlots.isEmpty()) "فعلاً ساعت خالی ثبت نشده است" else "ساعت‌های خالی برای نوبت‌گیری:",
                style = MaterialTheme.typography.titleSmall
            )

            if (openSlots.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    openSlots.forEach { slot ->
                        Button(
                            onClick = { onSelectSlot(slot) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("book_slot_${slot.id}")
                        ) {
                            Text("${slot.dayLabel} • ${slot.timeLabel}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookedAppointmentCard(
    slot: DoctorSlotEntity,
    doctor: DoctorEntity?
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "نوبت رزروشده: ${slot.dayLabel} ساعت ${slot.timeLabel}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (doctor != null) {
                Text("پزشک: دکتر ${doctor.fullName} (${doctor.specialty})", style = MaterialTheme.typography.bodyLarge)
                Text("نشانی: ${doctor.village} — ${doctor.clinicAddress}", style = MaterialTheme.typography.bodyMedium)
                if (!slot.patientNote.isNullOrBlank()) {
                    Text("یادداشت شما: ${slot.patientNote}", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(4.dp))
                ElderPrimaryButton(
                    text = "تماس با مطب",
                    icon = Icons.Rounded.Phone,
                    containerColor = MaterialTheme.colorScheme.secondary,
                    onClick = { dialPhone(context, doctor.phone) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun DoctorPortalCard(
    villages: List<String>,
    existingDoctor: DoctorEntity?,
    existingSlots: List<DoctorSlotEntity>,
    isLoggedIn: Boolean,
    isBusy: Boolean,
    onRequireLogin: () -> Unit,
    onRegisterDoctor: (String, String, String, String, String, () -> Unit) -> Unit,
    onAddSlot: (Long, String, String) -> Unit
) {
    var specialty by remember { mutableStateOf("") }
    var selectedVillage by remember { mutableStateOf(villages.firstOrNull() ?: "روستای بالا") }
    var clinicAddress by remember { mutableStateOf("") }
    var medicalCode by remember { mutableStateOf("") }
    var workingDays by remember { mutableStateOf("شنبه تا چهارشنبه") }

    var newSlotDay by remember { mutableStateOf("شنبه") }
    var newSlotTime by remember { mutableStateOf("۱۰:۰۰") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (existingDoctor == null) {
                Text("ثبت‌نام پزشکان و درمانگاه‌ها", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "پس از ثبت اطلاعات و تأیید مدیر، می‌توانید روزها و ساعت‌های نوبت‌دهی خود را تعیین کنید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = specialty,
                    onValueChange = { specialty = it },
                    label = { Text("تخصص (مثلاً پزشک عمومی، مامایی، دندانپزشک)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("doctor_specialty_input")
                )

                OutlinedTextField(
                    value = medicalCode,
                    onValueChange = { medicalCode = it },
                    label = { Text("شماره نظام پزشکی") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("doctor_code_input")
                )

                Text("روستا:", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(villages) { v ->
                        FilterChip(
                            selected = selectedVillage == v,
                            onClick = { selectedVillage = v },
                            label = { Text(v) }
                        )
                    }
                }

                OutlinedTextField(
                    value = clinicAddress,
                    onValueChange = { clinicAddress = it },
                    label = { Text("نشانی مطب یا خانه بهداشت") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("doctor_address_input")
                )

                OutlinedTextField(
                    value = workingDays,
                    onValueChange = { workingDays = it },
                    label = { Text("روزهای کاری (مثلاً شنبه، دوشنبه، چهارشنبه)") },
                    modifier = Modifier.fillMaxWidth()
                )

                ElderPrimaryButton(
                    text = if (isLoggedIn) "ثبت اطلاعات پزشک" else "ورود برای ثبت‌نام پزشک",
                    enabled = !isBusy,
                    onClick = {
                        if (!isLoggedIn) onRequireLogin()
                        else onRegisterDoctor(specialty, selectedVillage, clinicAddress, medicalCode, workingDays) {}
                    },
                    modifier = Modifier.fillMaxWidth(),
                    tag = "doctor_register_submit_btn"
                )
            } else {
                Text("پنل مدیریت نوبت دکتر ${existingDoctor.fullName}", style = MaterialTheme.typography.titleLarge)
                StatusPill(status = existingDoctor.status)
                Text("${existingDoctor.specialty} • ${existingDoctor.village}", style = MaterialTheme.typography.bodyMedium)

                if (existingDoctor.status == ApprovalStatus.APPROVED) {
                    Text("افزودن ساعت کاری جدید برای نوبت‌گیری مردم:", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newSlotDay,
                            onValueChange = { newSlotDay = it },
                            label = { Text("روز (مثلاً شنبه)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newSlotTime,
                            onValueChange = { newSlotTime = it },
                            label = { Text("ساعت (مثلاً ۱۰:۳۰)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    ElderPrimaryButton(
                        text = "افزودن این ساعت به فهرست نوبت‌ها",
                        icon = Icons.Rounded.Add,
                        containerColor = MaterialTheme.colorScheme.secondary,
                        onClick = { onAddSlot(existingDoctor.id, newSlotDay, newSlotTime) },
                        modifier = Modifier.fillMaxWidth(),
                        tag = "doctor_add_slot_btn"
                    )

                    if (existingSlots.isNotEmpty()) {
                        Text("ساعت‌های ثبت‌شده شما:", style = MaterialTheme.typography.titleSmall)
                        existingSlots.forEach { slot ->
                            Surface(
                                color = if (slot.booked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${slot.dayLabel} — ${slot.timeLabel}", fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (slot.booked) "رزرو توسط ${slot.bookedByName ?: "بیمار"}" else "خالی",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "اطلاعات شما در انتظار تأیید مدیر است. پس از تأیید، امکان افزودن ساعت‌های نوبت فعال می‌شود.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BookSlotDialog(
    doctor: DoctorEntity,
    slot: DoctorSlotEntity,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تأیید رزرو نوبت", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("پزشک: دکتر ${doctor.fullName} (${doctor.specialty})")
                Text("زمان انتخابی: ${slot.dayLabel} ساعت ${slot.timeLabel}", fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("توضیح کوتاه یا علت مراجعه (اختیاری)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(note) },
                enabled = !isBusy,
                modifier = Modifier.testTag("confirm_book_slot_btn")
            ) {
                Text("رزرو قطعی نوبت")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
