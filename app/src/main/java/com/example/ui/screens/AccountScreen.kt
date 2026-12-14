package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.HamyarUiState
import com.example.ui.components.ElderPrimaryButton
import com.example.ui.components.toPersianDigits

@Composable
fun AccountScreen(
    state: HamyarUiState,
    onRegister: (String, String, String, () -> Unit) -> Unit,
    onLogin: (String, String, () -> Unit) -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: (() -> Unit) -> Unit,
    onToggleLargeText: (Boolean) -> Unit,
    onSaveServerUrl: (String) -> Unit
) {
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var serverUrlInput by remember(state.session.serverHttpsUrl) {
        mutableStateOf(state.session.serverHttpsUrl)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Auth or User Profile Card
        item {
            val user = state.currentUser
            if (user == null) {
                AuthFormCard(
                    isBusy = state.isBusy,
                    onRegister = onRegister,
                    onLogin = onLogin
                )
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Person,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(user.fullName, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "موبایل: ${toPersianDigits(user.phone)}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        val myAdsCount = state.allListings.count { it.userId == user.id }
                        Text(
                            text = "آگهی‌های ثبت‌شده شما: ${toPersianDigits(myAdsCount.toString())} مورد",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onLogout,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("logout_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("خروج از حساب")
                            }
                            Button(
                                onClick = { showDeleteConfirm = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("delete_account_button")
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("حذف حساب")
                            }
                        }
                    }
                }
            }
        }

        // 2. Elder Accessibility Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.FormatSize,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text("نوشته‌های درشت‌تر", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "مناسب سالمندان و خوانایی راحت‌تر متن‌ها",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = state.session.largeTextMode,
                        onCheckedChange = onToggleLargeText,
                        modifier = Modifier.testTag("large_text_switch")
                    )
                }
            }
        }

        // 3. HTTPS Host Connection Card (syncs with user's PHP/MySQL server)
        item {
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("اتصال امن به سرور همیار روستا (HTTPS)", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = if (state.session.serverHttpsUrl.isBlank()) {
                            "هم‌اکنون در حالت ذخیره‌سازی سریع روی گوشی هستید. پس از نصب فایل‌های PHP/MySQL روی هاست خود، آدرس https دامنه را اینجا وارد کنید."
                        } else {
                            "متصل به سرور امن: ${state.session.serverHttpsUrl}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = serverUrlInput,
                        onValueChange = { serverUrlInput = it },
                        label = { Text("آدرس HTTPS سایت (مثلاً https://hamyarroosta.ir)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("server_https_url_input")
                    )
                    OutlinedButton(
                        onClick = { onSaveServerUrl(serverUrlInput) },
                        enabled = !state.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("server_sync_button")
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ذخیره و همگام‌سازی امن HTTPS")
                    }
                }
            }
        }

        // 4. Privacy Policy & Security Safeguards
        item {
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("حریم خصوصی و امنیت کاربران", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "• رمزهای عبور با الگوریتم امن هش می‌شوند و هرگز به شکل متن ساده ذخیره نمی‌شوند.\n• تمام ارتباطات برنامه فقط از طریق HTTPS رمزنگاری‌شده انجام می‌شود.\n• تصویر گواهینامه رانندگان خصوصی است و هرگز در بخش عمومی نمایش داده نمی‌شود.\n• هر زمان می‌توانید حساب کاربری و تمام اطلاعات خود را به طور کامل حذف کنید.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { showPrivacyDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_privacy_policy_button")
                    ) {
                        Icon(Icons.Rounded.PrivacyTip, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("مشاهده متن کامل حریم خصوصی")
                    }
                }
            }
        }
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(onDismiss = { showPrivacyDialog = false })
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف دائمی حساب کاربری؟", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = "با تأیید این گزینه، حساب کاربری، آگهی‌ها، پیام‌ها، درخواست‌های حمل‌ونقل و اطلاعات پروفایل شما برای همیشه حذف خواهد شد و قابل بازگشت نیست.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAccount { showDeleteConfirm = false }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text("بله، حسابم حذف شود")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun AuthFormCard(
    isBusy: Boolean,
    onRegister: (String, String, String, () -> Unit) -> Unit,
    onLogin: (String, String, () -> Unit) -> Unit
) {
    var isRegisterMode by remember { mutableStateOf(true) }
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isRegisterMode) "ثبت‌نام سریع در همیار روستا" else "ورود به حساب کاربری",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "مشاهده و جست‌وجوی آگهی‌ها بدون ورود آزاد است. برای ثبت آگهی، نوبت پزشک، درخواست خودرو یا پیام‌دادن وارد شوید.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = { isRegisterMode = true },
                    color = if (isRegisterMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("auth_mode_register")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "ثبت‌نام جدید",
                            color = if (isRegisterMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Surface(
                    onClick = { isRegisterMode = false },
                    color = if (!isRegisterMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("auth_mode_login")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "ورود با حساب قبلی",
                            color = if (!isRegisterMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (isRegisterMode) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("نام و نام خانوادگی") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_name_input")
                )
            }

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("شماره موبایل (مثلاً 09123456789)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_phone_input")
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("رمز عبور (حداقل ۶ کاراکتر)") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_password_input")
            )

            ElderPrimaryButton(
                text = if (isRegisterMode) "ثبت‌نام و ورود" else "ورود به برنامه",
                enabled = !isBusy,
                onClick = {
                    if (isRegisterMode) {
                        onRegister(fullName, phone, password) {
                            password = ""
                        }
                    } else {
                        onLogin(phone, password) {
                            password = ""
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                tag = "auth_submit_button"
            )
        }
    }
}

@Composable
private fun PrivacyPolicyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("سیاست حریم خصوصی همیار روستا", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "۱. اطلاعاتی که دریافت می‌شود:",
                    fontWeight = FontWeight.Bold
                )
                Text("برای مشاهده آگهی‌ها هیچ اطلاعاتی دریافت نمی‌شود. برای ثبت آگهی، نوبت‌گیری یا ارسال پیام، فقط نام، شماره موبایل و رمز عبور هش‌شده شما نگهداری می‌شود.")
                Text(
                    "۲. محرمانگی مدارک رانندگان:",
                    fontWeight = FontWeight.Bold
                )
                Text("عکس گواهینامه رانندگان فقط جهت احراز هویت توسط مدیر سامانه در پوشه خصوصی و خارج از دسترس عمومی ذخیره می‌شود و هیچ کاربر دیگری به آن دسترسی ندارد.")
                Text(
                    "۳. امنیت ارتباطات و دسترسی‌ها:",
                    fontWeight = FontWeight.Bold
                )
                Text("تمام ارتباطات با سرور منحصراً از طریق HTTPS رمزنگاری‌شده انجام می‌شود. انتخاب عکس فقط با انتخابگر رسمی اندروید انجام شده و برنامه دسترسی گسترده به حافظه گوشی نمی‌گیرد.")
                Text(
                    "۴. حق حذف کامل حساب کاربری:",
                    fontWeight = FontWeight.Bold
                )
                Text("کاربر می‌تواند هر زمان از بخش «حساب من» دکمه «حذف حساب» را بزند تا حساب، آگهی‌ها، پیام‌ها و مدارک او به صورت دائمی پاک شود.")
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("متوجه شدم") }
        }
    )
}
