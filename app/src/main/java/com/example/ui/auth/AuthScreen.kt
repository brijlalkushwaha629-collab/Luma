package com.example.ui.auth

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MediaUtils
import com.example.ui.components.LumaAvatar
import com.example.ui.components.LumaWordmark
import com.example.ui.components.PrismButton
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.PrismGradientBrush
import com.example.ui.theme.PrismPink
import com.example.ui.theme.StoryRingBrush
import com.google.firebase.Firebase
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

private val COUNTRY_CODES = listOf(
    "+91" to "India",
    "+1" to "USA / Canada",
    "+44" to "UK",
    "+971" to "UAE",
    "+61" to "Australia",
    "+65" to "Singapore",
    "+49" to "Germany",
    "+81" to "Japan"
)

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var countryCode by remember { mutableStateOf("+91") }
    var showCountryMenu by remember { mutableStateOf(false) }
    var phoneInput by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }

    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var isOtpStep by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var resendSeconds by remember { mutableIntStateOf(0) }
    var showContent by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        showContent = true
    }

    LaunchedEffect(isOtpStep, resendSeconds) {
        if (isOtpStep && resendSeconds > 0) {
            delay(1000L)
            resendSeconds -= 1
        }
    }

    val fullPhoneE164 = remember(countryCode, phoneInput) {
        formatPhoneE164(countryCode, phoneInput)
    }
    val phoneDigitsCount = phoneInput.count { it.isDigit() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_auth_hero),
            contentDescription = "Luma prism aurora artwork",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x5508080F),
                            Color(0xAA08080F),
                            Color(0xF508080F),
                            DarkBackground
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp)
                .widthIn(max = 480.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier.height(16.dp))

            AnimatedVisibility(
                visible = showContent,
                enter = fadeIn() + slideInVertically { -24 }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_luma_logo),
                        contentDescription = "Luma emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .border(1.5.dp, PrismGradientBrush, RoundedCornerShape(26.dp))
                    )
                    Spacer(Modifier.height(18.dp))
                    LumaWordmark(fontSize = 40)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Share moments, stories & vertical reels in radiant color.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFFD6D6E8),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            AnimatedVisibility(
                visible = showContent,
                enter = fadeIn() + slideInVertically { 40 }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        FeaturePill(Icons.Rounded.AutoAwesome, "Prism Feed")
                        FeaturePill(Icons.Rounded.PlayCircle, "9:16 Reels")
                        FeaturePill(Icons.Rounded.Lock, "Live Chat")
                    }

                    Spacer(Modifier.height(6.dp))

                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = Color(0xCC121220),
                        border = BorderStroke(1.dp, Color(0x44A78BFA)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AnimatedContent(
                            targetState = isOtpStep,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "phoneAuthStep"
                        ) { otpMode ->
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = if (otpMode) "Verify OTP Code" else "Sign in with Phone",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = if (otpMode)
                                        "Enter the 6-digit verification code sent to $fullPhoneE164"
                                    else
                                        "Enter your mobile number to receive a secure SMS OTP code.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFAEAFC7),
                                    textAlign = TextAlign.Center
                                )

                                if (errorMessage != null) {
                                    Surface(
                                        color = Color(0x33EF4444),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = errorMessage ?: "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFFFB4B4),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                val darkFieldColors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PrismPink,
                                    unfocusedBorderColor = Color(0x44FFFFFF),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedLabelColor = PrismPink,
                                    unfocusedLabelColor = Color(0xFFAEAFC7),
                                    cursorColor = PrismPink
                                )

                                if (!otpMode) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box {
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = Color(0x22FFFFFF),
                                                border = BorderStroke(1.dp, Color(0x44FFFFFF)),
                                                modifier = Modifier
                                                    .height(56.dp)
                                                    .clickable { showCountryMenu = true }
                                                    .testTag("country_code_selector")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = countryCode,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = Color.White
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Rounded.ArrowDropDown,
                                                        contentDescription = "Select country code",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            DropdownMenu(
                                                expanded = showCountryMenu,
                                                onDismissRequest = { showCountryMenu = false }
                                            ) {
                                                COUNTRY_CODES.forEach { (code, name) ->
                                                    DropdownMenuItem(
                                                        text = { Text("$code  $name") },
                                                        onClick = {
                                                            countryCode = code
                                                            showCountryMenu = false
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        OutlinedTextField(
                                            value = phoneInput,
                                            onValueChange = { input ->
                                                phoneInput = input.filter { it.isDigit() }.take(15)
                                            },
                                            label = { Text("Phone Number") },
                                            placeholder = { Text("9876543210", color = Color(0x66FFFFFF)) },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Rounded.PhoneAndroid,
                                                    contentDescription = null,
                                                    tint = PrismPink,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = darkFieldColors,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("phone_number_input")
                                        )
                                    }

                                    PrismButton(
                                        text = "Send OTP",
                                        enabled = phoneDigitsCount >= 7,
                                        loading = isLoading,
                                        onClick = {
                                            errorMessage = null
                                            isLoading = true
                                            startPhoneVerification(
                                                context = context,
                                                phoneNumberE164 = fullPhoneE164,
                                                scope = scope,
                                                onCodeSent = { verId, token ->
                                                    isLoading = false
                                                    verificationId = verId
                                                    resendToken = token
                                                    isOtpStep = true
                                                    resendSeconds = 30
                                                },
                                                onAutoVerified = {
                                                    isLoading = false
                                                    onAuthSuccess()
                                                },
                                                onError = { msg ->
                                                    isLoading = false
                                                    errorMessage = msg
                                                }
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("send_otp_button")
                                    )
                                } else {
                                    OutlinedTextField(
                                        value = otpInput,
                                        onValueChange = { input ->
                                            otpInput = input.filter { it.isDigit() }.take(6)
                                        },
                                        label = { Text("6-Digit OTP") },
                                        placeholder = { Text("123456", color = Color(0x66FFFFFF)) },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.Sms,
                                                contentDescription = null,
                                                tint = PrismPink,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = darkFieldColors,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("otp_code_input")
                                    )

                                    PrismButton(
                                        text = "Verify & Continue",
                                        enabled = otpInput.length == 6 && verificationId != null,
                                        loading = isLoading,
                                        onClick = {
                                            val vId = verificationId ?: return@PrismButton
                                            errorMessage = null
                                            isLoading = true
                                            verifyOtpCode(
                                                verificationId = vId,
                                                otpCode = otpInput,
                                                scope = scope,
                                                onSuccess = {
                                                    isLoading = false
                                                    onAuthSuccess()
                                                },
                                                onError = { msg ->
                                                    isLoading = false
                                                    errorMessage = msg
                                                }
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("verify_otp_button")
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = {
                                                isOtpStep = false
                                                otpInput = ""
                                                errorMessage = null
                                            }
                                        ) {
                                            Text("Change Number", color = Color(0xFFD6D6E8))
                                        }

                                        TextButton(
                                            enabled = resendSeconds == 0 && !isLoading,
                                            onClick = {
                                                errorMessage = null
                                                isLoading = true
                                                startPhoneVerification(
                                                    context = context,
                                                    phoneNumberE164 = fullPhoneE164,
                                                    resendToken = resendToken,
                                                    scope = scope,
                                                    onCodeSent = { verId, token ->
                                                        isLoading = false
                                                        verificationId = verId
                                                        resendToken = token
                                                        resendSeconds = 30
                                                    },
                                                    onAutoVerified = {
                                                        isLoading = false
                                                        onAuthSuccess()
                                                    },
                                                    onError = { msg ->
                                                        isLoading = false
                                                        errorMessage = msg
                                                    }
                                                )
                                            }
                                        ) {
                                            Text(
                                                text = if (resendSeconds > 0) "Resend in ${resendSeconds}s" else "Resend OTP",
                                                color = if (resendSeconds > 0) Color(0xFF8B8DA8) else PrismPink
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Security,
                                        contentDescription = null,
                                        tint = Color(0xFF8B8DA8),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Protected by Firebase Phone Authentication",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF8B8DA8)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturePill(icon: ImageVector, label: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color(0x881A1A2E),
        border = BorderStroke(1.dp, Color(0x33FFFFFF))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PrismPink,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White
            )
        }
    }
}

@Composable
fun ProfileSetupScreen(
    onSubmit: (username: String, displayName: String, bio: String, website: String, phone: String, avatarData: String, onDone: (Boolean) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val authUser = Firebase.auth.currentUser
    val verifiedPhone = authUser?.phoneNumber.orEmpty()
    val phoneSuffix = verifiedPhone.filter { it.isDigit() }.takeLast(4).ifBlank { "luma" }
    val suggestedName = authUser?.displayName.orEmpty().ifBlank { "Luma Creator" }
    val suggestedUsername = "user_$phoneSuffix"

    var username by remember { mutableStateOf(suggestedUsername) }
    var displayName by remember { mutableStateOf(suggestedName) }
    var bio by remember { mutableStateOf("") }
    var website by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(verifiedPhone) }
    var avatarData by remember { mutableStateOf(authUser?.photoUrl?.toString().orEmpty()) }
    var isSaving by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            MediaUtils.compressUriToDataUri(context, uri, maxDimension = 320, quality = 65, cropRatio = "1:1")
                ?.let { avatarData = it }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LumaWordmark(fontSize = 30)
            Text(
                text = "Set up your creator profile",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Choose a unique username, photo, and bio so friends can find you on Luma.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Box(
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .clickable {
                        avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    .testTag("setup_avatar_picker"),
                contentAlignment = Alignment.BottomEnd
            ) {
                LumaAvatar(
                    avatarData = avatarData,
                    username = username,
                    size = 96.dp,
                    hasStoryRing = true
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(StoryRingBrush)
                        .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddAPhoto,
                        contentDescription = "Choose profile photo",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedLabelColor = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = username,
                onValueChange = { username = it.lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30) },
                label = { Text("Unique Username *") },
                prefix = { Text("@") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("setup_username_input")
            )

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it.take(50) },
                label = { Text("Display Name *") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("setup_displayname_input")
            )

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.take(200) },
                label = { Text("Bio") },
                placeholder = { Text("Tell the world what you create...") },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("setup_bio_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.take(30) },
                label = { Text("Verified Phone Number") },
                enabled = verifiedPhone.isBlank(),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("setup_phone_input")
            )

            OutlinedTextField(
                value = website,
                onValueChange = { website = it.take(200) },
                label = { Text("Website Link (optional)") },
                placeholder = { Text("https://...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(6.dp))

            PrismButton(
                text = "Launch Luma",
                enabled = username.length >= 3 && displayName.isNotBlank(),
                loading = isSaving,
                onClick = {
                    isSaving = true
                    onSubmit(username, displayName, bio, website, phone, avatarData) {
                        isSaving = false
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("setup_submit_button")
            )
        }
    }
}
