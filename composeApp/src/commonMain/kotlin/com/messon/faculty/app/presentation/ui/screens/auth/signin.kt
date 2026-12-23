package com.messon.faculty.app.presentation.ui.screens.auth
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.touchlab.kermit.Logger
import com.messon.faculty.app.core.auth.GoogleAuth
import com.messon.faculty.app.domain.dataModel.NotificationState
import com.messon.faculty.app.domain.dataModel.PermissionStatus
import com.messon.faculty.app.domain.provider.DeviceInfoProvider
import com.messon.faculty.app.presentation.ui.uiState.AuthState
import com.messon.faculty.app.presentation.viewmodel.AuthViewModel
import com.messon.faculty.app.presentation.viewmodel.NotificationViewModel
import com.messon.faculty.composeapp.generated.resources.Res
import com.messon.faculty.composeapp.generated.resources.google
import com.messon.faculty.composeapp.generated.resources.publicsansbold
import com.messon.faculty.composeapp.generated.resources.publicsansmedium
import com.messon.faculty.composeapp.generated.resources.publicsansregular
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.compose.BindEffect
import dev.icerock.moko.permissions.compose.rememberPermissionsControllerFactory
import dev.icerock.moko.permissions.notifications.REMOTE_NOTIFICATION
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch
import multiplatform.network.cmptoast.ToastGravity
import multiplatform.network.cmptoast.ToastPadding
import multiplatform.network.cmptoast.showToast
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import kotlin.coroutines.cancellation.CancellationException

@Composable
fun SignInScreen(
    modifier: Modifier = Modifier,
    onBtnClick: () -> Unit,
    isCircularProgressVisible: Boolean
) {
    ConstraintLayout(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val (statusBarBox, illustrationRef, headingRef, subtitleRef, googleBtn, textRef, circularProgressOverlay) = createRefs()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding() + 5.dp)
                .background(MaterialTheme.colorScheme.background)
                .constrainAs(statusBarBox) {
                    top.linkTo(parent.top)
                    start.linkTo(parent.start)
                }
        )

        Box(
            modifier = Modifier
                .size(160.dp)
                .background(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f),
                    shape = RoundedCornerShape(80.dp)
                )
                .constrainAs(illustrationRef) {
                    top.linkTo(statusBarBox.bottom, margin = 40.dp)
                    start.linkTo(parent.start)
                    end.linkTo(parent.end)
                }
        ) {
            Text(
                text = "🍱",
                fontSize = 56.sp,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Text(
            text = "Login to MessOn",
            fontFamily = FontFamily(Font(Res.font.publicsansbold)),
            fontSize = 28.sp,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .constrainAs(headingRef) {
                    top.linkTo(illustrationRef.bottom, margin = 28.dp)
                    start.linkTo(parent.start)
                    end.linkTo(parent.end)
                }
        )

        Text(
            text = "Your daily campus mess companion",
            fontFamily = FontFamily(Font(Res.font.publicsansregular)),
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .constrainAs(subtitleRef) {
                    top.linkTo(headingRef.bottom, margin = 8.dp)
                    start.linkTo(parent.start)
                    end.linkTo(parent.end)
                }
        )

        Button(
            onClick = { onBtnClick() },
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 2.dp,
                pressedElevation = 4.dp
            ),
            modifier = Modifier
                .constrainAs(googleBtn) {
                    top.linkTo(subtitleRef.bottom, margin = 48.dp)
                    start.linkTo(parent.start)
                    end.linkTo(parent.end)
                    width = Dimension.fillToConstraints
                }
                .height(56.dp)
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(28.dp)
                )
        ) {
            Icon(
                painter = painterResource(Res.drawable.google),
                contentDescription = "Google Logo",
                tint = Color.Unspecified,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Continue with Google",
                fontSize = 14.sp,
                fontFamily = FontFamily(Font(Res.font.publicsansmedium)),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Text(
            text = "By continuing, you agree to our User Agreement and acknowledge that you understand the Privacy Policy",
            fontFamily = FontFamily(Font(Res.font.publicsansregular)),
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .constrainAs(textRef) {
                    bottom.linkTo(parent.bottom, margin = 48.dp)
                    start.linkTo(parent.start)
                    end.linkTo(parent.end)
                    width = Dimension.fillToConstraints
                }
                .padding(horizontal = 40.dp)
        )

        if (isCircularProgressVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable(enabled = false) {}
                    .constrainAs(circularProgressOverlay) {
                        top.linkTo(parent.top)
                        bottom.linkTo(parent.bottom)
                        start.linkTo(parent.start)
                        end.linkTo(parent.end)
                    },
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.size(90.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 4.dp,
                            strokeCap = StrokeCap.Round,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SignInRoute(
    googleAuth: GoogleAuth,
    viewModel: AuthViewModel,
    notificationViewModel: NotificationViewModel,
    deviceInfoProvider: DeviceInfoProvider,
    onLoginSuccess: () -> Unit
) {
    val authState by viewModel.uiState.collectAsStateWithLifecycle()
    val notificationUiState by notificationViewModel.uiState.collectAsStateWithLifecycle()
    Logger.withTag("Notification kumar").d { "SignInRoute recompose: authState=$authState" }

    // moko-permissions controller — created once per composition
    val permissionsControllerFactory = rememberPermissionsControllerFactory()
    val permissionsController = remember(permissionsControllerFactory) {
        permissionsControllerFactory.createPermissionsController()
    }

    // Bind controller to lifecycle — required on Android for the permission launcher to work
    BindEffect(permissionsController)

    // Composition-scoped coroutine — survives LaunchedEffect restarts
    val coroutineScope = rememberCoroutineScope()

    // One-shot navigation latch
    var hasNavigated by remember { mutableStateOf(false) }
    val navigateOnce = {
        if (!hasNavigated) {
            hasNavigated = true
            Logger.withTag("Notification kumar").d { "▶ navigateOnce → calling onLoginSuccess" }
            onLoginSuccess()
        }
    }

    LaunchedEffect(notificationUiState.notificationState) {
        Logger.withTag("Notification kumar").d { "▶ notificationState changed: ${notificationUiState.notificationState}" }
        when (notificationUiState.notificationState) {
            is NotificationState.Registered,
            is NotificationState.PermissionDenied,
            is NotificationState.Error -> navigateOnce()
            else -> Unit
        }
    }

    // Guard against re-triggering permission flow on recomposition / Success re-emission
    var handledAuthSuccess by remember { mutableStateOf(false) }

    SignInScreen(
        onBtnClick = { viewModel.onGoogleClick(googleAuth) },
        isCircularProgressVisible = authState is AuthState.Loading
    )

    // ---- AuthState.Success → request permission → register ----
    LaunchedEffect(authState) {
        when (val current = authState) {
            is AuthState.Success -> {
                Logger.withTag("Notification kumar").d { "▶ Success branch entered, handledAuthSuccess=$handledAuthSuccess" }
                if (handledAuthSuccess) return@LaunchedEffect
                handledAuthSuccess = true

                val deviceInfo = deviceInfoProvider.getDeviceInfo()
                Logger.withTag("Notification kumar").d { "▶ deviceInfo=$deviceInfo" }

                val currentStatus = notificationViewModel.checkPermission()
                Logger.withTag("Notification kumar").d { "▶ checkPermission=$currentStatus" }

                if (currentStatus == PermissionStatus.GRANTED) {
                    Logger.withTag("Notification kumar").d { "▶ already granted, calling registerDevice" }
                    notificationViewModel.registerDevice(deviceInfo)
                } else {
                    Logger.withTag("Notification kumar").d { "▶ not granted, launching providePermission" }
                    coroutineScope.launch {
                        Logger.withTag("Notification kumar").d { "▶ coroutine started: calling providePermission" }
                        val granted = try {
                            permissionsController.providePermission(Permission.REMOTE_NOTIFICATION)
                            true
                        } catch (e: CancellationException) {
                            Logger.withTag("Notification kumar").d { "▶ providePermission cancelled" }
                            throw e
                        } catch (e: Exception) {
                            Logger.withTag("Notification kumar").e { "▶ providePermission failed: $e" }
                            false
                        }
                        Logger.withTag("Notification kumar").d { "▶ providePermission returned: granted=$granted" }
                        notificationViewModel.onPermissionResult(
                            if (granted) PermissionStatus.GRANTED else PermissionStatus.DENIED,
                            deviceInfo
                        )
                        Logger.withTag("Notification kumar").d { "▶ onPermissionResult called" }
                    }
                }
            }
            is AuthState.Error -> {
                showToast(
                    textSize = 14.sp,
                    message = current.message,
                    backgroundColor = Color.DarkGray,
                    textColor = Color.White,
                    gravity = ToastGravity.Top,
                    padding = ToastPadding(12),
                )
            }
            else -> Unit
        }
    }

    // ---- NotificationState → navigate once ----
    LaunchedEffect(notificationUiState.notificationState) {
        when (notificationUiState.notificationState) {
            is NotificationState.Registered,
            is NotificationState.PermissionDenied,
            is NotificationState.Error -> navigateOnce()
            else -> Unit
        }
    }
}