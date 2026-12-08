package com.example.client.ui.screens

import android.opengl.GLSurfaceView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.client.engine.gl.RS3Renderer
import com.example.client.ui.components.EldergenOutlinedTextField
import com.example.client.ui.viewmodel.GameViewModel
import com.example.server.model.GameMode

@Composable
fun AuthScreen(viewModel: GameViewModel) {
    var isCreateAccount by remember { mutableStateOf(false) }
    var selectedMode by remember { mutableStateOf(GameMode.PG_13_ADVENTURE) }

    var username by remember { mutableStateOf("HeroKnight") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var lastClickAt by remember { mutableLongStateOf(0L) }
    val authError by viewModel.authError.collectAsState()
    val isDark = selectedMode == GameMode.MATURE_18_PLUS

    val keyboardController = LocalSoftwareKeyboardController.current

    val previewRenderer = remember {
        RS3Renderer().apply {
            isLoginPreview = true
        }
    }
    LaunchedEffect(isDark) {
        previewRenderer.isDarkMode = isDark
    }

    var glViewRef by remember { mutableStateOf<GLSurfaceView?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            glViewRef?.onPause()
            glViewRef = null
        }
    }

    val submitAction = {
        val now = System.currentTimeMillis()
        if (now - lastClickAt >= 450L) {
            lastClickAt = now
            keyboardController?.hide()
            if (isCreateAccount) {
                viewModel.createAccount(username, password, confirmPassword, selectedMode)
            } else {
                viewModel.login(username, password, selectedMode)
            }
        }
    }

    val goldAccent = Color(0xFFFFD54F)
    val stoneFrame = Color(0xE6221D18)
    val borderCol = if (isDark) Color(0xFFB71C1C) else Color(0xFF8D6E63)

    Box(modifier = Modifier.fillMaxSize()) {
        // Scenic Animated 3D Castle & Terrain OpenGL Background
        AndroidView(
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    isFocusable = false
                    isFocusableInTouchMode = false
                    setEGLContextClientVersion(2)
                    setRenderer(previewRenderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    glViewRef = this
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Subtle atmospheric vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x66000000), Color(0x880D0906), Color(0xAA000000))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Stylized Game Title Logo
            Surface(
                color = Color(0xCC18130E),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(2.dp, goldAccent)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = goldAccent, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Eldergen-Shattered-Realms",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Serif,
                            color = goldAccent
                        )
                    }
                    Text(
                        text = if (isDark) "18+ DARK REALM EDITION" else "ELDERGEN 3D SERVER ENGINE",
                        fontSize = 11.sp,
                        letterSpacing = 2.sp,
                        color = Color(0xFFD7CCC8)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Classic Dark Stone Modal Box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .background(stoneFrame, RoundedCornerShape(12.dp))
                    .border(3.dp, borderCol, RoundedCornerShape(12.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isCreateAccount) "Create New Adventurer" else "Welcome to Eldergen",
                    color = goldAccent,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Realm Selection Row (PG-13 vs 18+)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedMode = GameMode.PG_13_ADVENTURE },
                        color = if (!isDark) Color(0xFF2E4A35) else Color(0xFF2B241E),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.5.dp, if (!isDark) Color(0xFF69F0AE) else Color.Gray)
                    ) {
                        Text(
                            text = "PG-13 Realm",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedMode = GameMode.MATURE_18_PLUS },
                        color = if (isDark) Color(0xFF5A1A1A) else Color(0xFF2B241E),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.5.dp, if (isDark) Color(0xFFFF5252) else Color.Gray)
                    ) {
                        Text(
                            text = "18+ Dark Realm",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                EldergenOutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        viewModel.clearAuthError()
                    },
                    label = "Username",
                    placeholder = "Enter Username",
                    leadingIcon = {
                        Icon(Icons.Default.Person, contentDescription = null, tint = goldAccent)
                    },
                    accentColor = goldAccent,
                    isPassword = false,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Next,
                    modifier = Modifier.testTag("login_username_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                EldergenOutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        viewModel.clearAuthError()
                    },
                    label = "Password",
                    placeholder = "Enter Password",
                    leadingIcon = {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = goldAccent)
                    },
                    accentColor = goldAccent,
                    isPassword = true,
                    keyboardType = KeyboardType.Password,
                    imeAction = if (isCreateAccount) ImeAction.Next else ImeAction.Done,
                    onSubmit = {
                        if (!isCreateAccount) submitAction()
                    },
                    modifier = Modifier.testTag("login_password_input")
                )

                if (isCreateAccount) {
                    Spacer(modifier = Modifier.height(10.dp))
                    EldergenOutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            viewModel.clearAuthError()
                        },
                        label = "Confirm Password",
                        placeholder = "Confirm Password",
                        leadingIcon = {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = goldAccent)
                        },
                        accentColor = goldAccent,
                        isPassword = true,
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                        onSubmit = { submitAction() },
                        modifier = Modifier.testTag("confirm_password_input")
                    )
                }

                // Inline error/status feedback
                authError?.let { err ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = Color(0xAA6A1B1A),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            color = Color(0xFFFFCDD2),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = submitAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("login_submit_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) Color(0xFFC62828) else Color(0xFF8D4E1D),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (isCreateAccount) "CREATE ACCOUNT" else "LOGIN",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                TextButton(
                    onClick = {
                        val now = System.currentTimeMillis()
                        if (now - lastClickAt >= 350L) {
                            lastClickAt = now
                            isCreateAccount = !isCreateAccount
                            viewModel.clearAuthError()
                        }
                    },
                    modifier = Modifier.testTag("toggle_create_account_button")
                ) {
                    Text(
                        text = if (isCreateAccount) "Already have an account? Sign In" else "New User? Create Account",
                        color = goldAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
