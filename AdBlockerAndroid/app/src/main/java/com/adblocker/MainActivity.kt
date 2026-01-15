package com.adblocker

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.adblocker.data.BlocklistManager
import com.adblocker.data.UserManager
import com.adblocker.service.AdBlockVpnService
import com.adblocker.ui.theme.AdBlockerTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    
    private lateinit var userManager: UserManager
    private lateinit var blocklistManager: BlocklistManager
    private var isLoggedIn by mutableStateOf(false)
    
    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            startVpnService()
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        userManager = UserManager(this)
        blocklistManager = BlocklistManager(this)
        isLoggedIn = userManager.isLoggedIn()
        
        setContent {
            AdBlockerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Crossfade(targetState = isLoggedIn, label = "ScreenTransition") { loggedIn ->
                        if (loggedIn) {
                            MainScreen()
                        } else {
                            LoginScreen()
                        }
                    }
                }
            }
        }
    }
    
    @Composable
    fun LoginScreen() {
        var username by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var errorMessage by remember { mutableStateOf("") }
        var isLoading by remember { mutableStateOf(false) }
        
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.background
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        modifier = Modifier.size(80.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(16.dp)
                                .size(48.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Text(
                        text = "Secure Access",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    
                    Text(
                        text = "Sign in to manage your protection",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Spacer(modifier = Modifier.height(32.dp))
                    
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username") },
                        leadingIcon = { Icon(Icons.Default.Person, null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, null) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    
                    if (errorMessage.isNotEmpty()) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(32.dp))
                    
                    Button(
                        onClick = {
                            isLoading = true
                            if (userManager.authenticate(username, password)) {
                                isLoggedIn = true
                            } else {
                                errorMessage = "Incorrect username or password"
                            }
                            isLoading = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                        } else {
                            Text("Login", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
    
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun MainScreen() {
        var isVpnRunning by remember { mutableStateOf(AdBlockVpnService.isRunning) }
        var blockedCount by remember { mutableIntStateOf(AdBlockVpnService.blockedCount) }
        var allowedCount by remember { mutableIntStateOf(AdBlockVpnService.allowedCount) }
        var domainsCount by remember { mutableIntStateOf(blocklistManager.getBlockedDomainsCount()) }
        var isUpdating by remember { mutableStateOf(false) }
        
        LaunchedEffect(Unit) {
            while (true) {
                isVpnRunning = AdBlockVpnService.isRunning
                blockedCount = AdBlockVpnService.blockedCount
                allowedCount = AdBlockVpnService.allowedCount
                delay(1000)
            }
        }
        
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { 
                        Text("Ad Blocker Pro", fontWeight = FontWeight.ExtraBold) 
                    },
                    actions = {
                        IconButton(onClick = {
                            userManager.logout()
                            isLoggedIn = false
                        }) {
                            Icon(Icons.AutoMirrored.Filled.Logout, "Logout", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(24.dp))
                
                // Animated Status Circle
                StatusIndicator(isActive = isVpnRunning)
                
                Spacer(modifier = Modifier.height(32.dp))
                
                // Action Button
                Button(
                    onClick = {
                        if (isVpnRunning) stopVpnService() else requestVpnPermission()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isVpnRunning) MaterialTheme.colorScheme.errorContainer 
                                         else MaterialTheme.colorScheme.primary,
                        contentColor = if (isVpnRunning) MaterialTheme.colorScheme.error 
                                       else MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = if (isVpnRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (isVpnRunning) "Deactivate Protection" else "Activate Protection",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Spacer(modifier = Modifier.height(32.dp))
                
                // Stats Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    StatBox(
                        modifier = Modifier.weight(1f),
                        label = "Blocked",
                        value = blockedCount.toString(),
                        icon = Icons.Default.Block,
                        color = Color(0xFFE57373)
                    )
                    StatBox(
                        modifier = Modifier.weight(1f),
                        label = "Allowed",
                        value = allowedCount.toString(),
                        icon = Icons.Default.CheckCircle,
                        color = Color(0xFF81C784)
                    )
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Blocklist Info Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(20.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Database", style = MaterialTheme.typography.labelLarge)
                            Text(
                                "$domainsCount domains",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        
                        FilledIconButton(
                            onClick = {
                                isUpdating = true
                                lifecycleScope.launch {
                                    val result = blocklistManager.updateFromOnline()
                                    domainsCount = blocklistManager.getBlockedDomainsCount()
                                    isUpdating = false
                                    
                                    val message = if (result.isSuccess) {
                                        "Updated: ${result.getOrNull()} domains total"
                                    } else {
                                        "Update failed: ${result.exceptionOrNull()?.message}"
                                    }
                                    Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
                                }
                            },
                            enabled = !isUpdating,
                            modifier = Modifier.size(56.dp)
                        ) {
                            if (isUpdating) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Refresh, "Update")
                            }
                        }
                    }
                }
            }
        }
    }
    
    @Composable
    fun StatusIndicator(isActive: Boolean) {
        val transition = rememberInfiniteTransition(label = "Pulse")
        val scale by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "PulseScale"
        )
        
        Box(contentAlignment = Alignment.Center) {
            if (isActive) {
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f * scale))
                )
            }
            
            Surface(
                modifier = Modifier.size(120.dp),
                shape = CircleShape,
                color = if (isActive) Color(0xFF4CAF50).copy(alpha = 0.1f) 
                        else MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                border = BorderStroke(
                    2.dp, 
                    if (isActive) Color(0xFF4CAF50) else MaterialTheme.colorScheme.error
                )
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isActive) Icons.Default.Security else Icons.Default.SecurityUpdateWarning,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = if (isActive) Color(0xFF4CAF50) else MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isActive) "ACTIVE" else "INACTIVE",
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        color = if (isActive) Color(0xFF4CAF50) else MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
    
    @Composable
    fun StatBox(modifier: Modifier, label: String, value: String, icon: ImageVector, color: Color) {
        Card(
            modifier = modifier,
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = color)
                Text(label, style = MaterialTheme.typography.labelMedium, color = color.copy(alpha = 0.8f))
            }
        }
    }
    
    private fun requestVpnPermission() {
        val intent = VpnService.prepare(this)
        if (intent != null) {
            vpnPermissionLauncher.launch(intent)
        } else {
            startVpnService()
        }
    }
    
    private fun startVpnService() {
        val intent = Intent(this, AdBlockVpnService::class.java).apply {
            action = "START"
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }
    
    private fun stopVpnService() {
        val intent = Intent(this, AdBlockVpnService::class.java).apply {
            action = "STOP"
        }
        startService(intent)
    }
}
