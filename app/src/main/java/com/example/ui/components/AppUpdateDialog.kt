package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppLanguage
import com.example.util.AppUpdateStatus
import com.example.util.AppUpdateUiState
import com.example.util.AppUpdater

@Composable
fun AppUpdateDialog(
    updateState: AppUpdateUiState,
    onRetryCheck: () -> Unit,
    onStartDownload: () -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onInstallNow: () -> Unit,
    onDismiss: () -> Unit,
    onOpenAppDetailsSettings: () -> Unit = {},
    onOpenReleaseInBrowser: (String) -> Unit = {}
) {
    if (!updateState.showDialog) return
    val lang = LocalAppLanguage.current
    val status = updateState.status

    val canDismissOutside = status !is AppUpdateStatus.Downloading

    AlertDialog(
        onDismissRequest = {
            if (canDismissOutside) onDismiss()
        },
        modifier = Modifier.testTag("app_update_dialog"),
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            val (iconVec, tint, bg) = when (status) {
                is AppUpdateStatus.UpToDate -> Triple(
                    Icons.Default.CheckCircle,
                    Color(0xFF059669),
                    Color(0xFF10B981).copy(alpha = 0.14f)
                )
                is AppUpdateStatus.Downloading -> Triple(
                    Icons.Default.CloudDownload,
                    Color(0xFF0284C7),
                    Color(0xFF0284C7).copy(alpha = 0.14f)
                )
                is AppUpdateStatus.ReadyToInstall -> when {
                    status.signatureMismatch -> Triple(
                        Icons.Default.Security,
                        Color(0xFFD97706),
                        Color(0xFFF59E0B).copy(alpha = 0.14f)
                    )
                    status.needsUnknownSourcePermission -> Triple(
                        Icons.Default.Security,
                        Color(0xFF059669),
                        Color(0xFF10B981).copy(alpha = 0.14f)
                    )
                    else -> Triple(
                        Icons.Default.InstallMobile,
                        Color(0xFF059669),
                        Color(0xFF10B981).copy(alpha = 0.14f)
                    )
                }
                is AppUpdateStatus.Error -> Triple(
                    Icons.Default.ErrorOutline,
                    MaterialTheme.colorScheme.error,
                    MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                )
                else -> Triple(
                    Icons.Default.SystemUpdate,
                    Color(0xFF2563EB),
                    Color(0xFF2563EB).copy(alpha = 0.14f)
                )
            }
            Surface(
                shape = CircleShape,
                color = bg,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconVec,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        },
        title = {
            val titleText = when (status) {
                is AppUpdateStatus.Checking -> lang.pick("አፕዴት በመፈተሽ ላይ...", "Checking for Updates...")
                is AppUpdateStatus.UpToDate -> lang.pick("አዲስ አፕዴት የለም", "You're Up to Date")
                is AppUpdateStatus.UpdateAvailable -> lang.pick("አዲስ አፕዴት ተገኝቷል!", "New Update Available!")
                is AppUpdateStatus.Downloading -> lang.pick("አፑን በማውረድ ላይ...", "Downloading Update...")
                is AppUpdateStatus.ReadyToInstall -> when {
                    status.signatureMismatch -> lang.pick(
                        "የቆየው አፕ አንዴ መጥፋት አለበት",
                        "One-Time Uninstall Needed"
                    )
                    status.needsUnknownSourcePermission -> lang.pick(
                        "የመጫኛ ፍቃድ ያስፈልጋል",
                        "Install Permission Needed"
                    )
                    else -> lang.pick("ለመጫን ዝግጁ ነው!", "Ready to Install!")
                }
                is AppUpdateStatus.Error -> lang.pick("አፕዴት አልተሳካም", "Update Failed")
                is AppUpdateStatus.Idle -> lang.pick("የአፕ ሁኔታ", "App Update")
            }
            Text(
                text = titleText,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (status) {
                    is AppUpdateStatus.Checking -> {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("update_checking_spinner"),
                            strokeWidth = 3.5.dp
                        )
                        Text(
                            text = lang.pick(
                                "እባክዎ ይጠብቁ፤ ከGitHub አዲስ የአፕ ስሪት መለቀቁን እያረጋገጥን ነው...",
                                "Please wait while checking GitHub for a newer version..."
                            ),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    is AppUpdateStatus.UpToDate -> {
                        Text(
                            text = lang.pick(
                                "በስልክዎ ላይ ያለው አፕ የቅርብ ጊዜው ነው። ምንም አዲስ አፕዴት አልተለቀቀም።",
                                "You already have the latest version installed. No new update has been published yet."
                            ),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF10B981).copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "Version v${status.currentVersionName} (Build ${status.currentVersionCode})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF059669),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    is AppUpdateStatus.UpdateAvailable -> {
                        Text(
                            text = lang.pick(
                                "አዲስ የWag Seyum School አፕ ስሪት ተለቋል። አሮጌውን ሳያጠፉ በቀጥታ ማዘመን ይችላሉ።",
                                "A new Wag Seyum School release is ready. You can download and update directly without uninstalling."
                            ),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = lang.pick("አዲሱ ስሪት:", "New Version:"),
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "v${status.release.versionName}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = lang.pick("የአሁኑ ስሪት:", "Current:"),
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "v${status.currentVersionName}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (status.release.apkSizeBytes > 0L) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = lang.pick("የፋይል መጠን:", "Download Size:"),
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = AppUpdater.formatSizeMb(status.release.apkSizeBytes),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is AppUpdateStatus.Downloading -> {
                        val animatedProgress by animateFloatAsState(
                            targetValue = (status.progressPercent / 100f).coerceIn(0f, 1f),
                            label = "apk_download_progress"
                        )
                        Text(
                            text = "${status.progressPercent}%",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0284C7),
                            modifier = Modifier.testTag("update_progress_percent")
                        )

                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .testTag("update_progress_bar"),
                            color = Color(0xFF0284C7),
                            trackColor = Color(0xFF0284C7).copy(alpha = 0.16f),
                            strokeCap = StrokeCap.Round
                        )

                        Text(
                            text = "${status.downloadedMb} / ${status.totalMb}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = lang.pick(
                                "ከ1% እስከ 100% እየወረደ ነው፤ እባክዎ አፑን ሳይዘጉ ይጠብቁ...",
                                "Downloading from 1% to 100%. Please keep the app open..."
                            ),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    is AppUpdateStatus.ReadyToInstall -> {
                        if (status.signatureMismatch) {
                            Text(
                                text = lang.pick(
                                    "በስልክዎ ላይ ያለው የቆየው የሙከራ አፕ ከአዲሱ (v${status.release.versionName}) ጋር የፊርማ ቁልፉ ስለሚለይ በቀጥታ መደረብ አልቻለም።",
                                    "Your current test build uses a different signing key from v${status.release.versionName}, so Android won't overwrite it directly."
                                ),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFF59E0B).copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, Color(0xFFD97706).copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = lang.pick(
                                        "1. መጀመሪያ 'አዲሱን በBrowser አውርድ' የሚለውን ይንኩ።\n2. ከዚያ 'አሮጌውን አጥፋ' ነክተው Uninstall ይበሉና የወረደውን አንዴ ይጫኑ።\nከዚያ በኋላ ሁሉም አፕዴቶች በቀጥታ ይጫናሉ!",
                                        "1. Tap 'Download in Browser' first.\n2. Tap 'App Info / Uninstall' to remove the old build once, then install the downloaded APK.\nAll future updates will install in-place!"
                                    ),
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = { onOpenReleaseInBrowser(status.release.apkUrl) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("update_browser_download_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenInBrowser,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(lang.pick("1. አዲሱን በBrowser አውርድ", "1. Download in Browser"))
                            }
                        } else if (status.needsUnknownSourcePermission) {
                            Text(
                                text = lang.pick(
                                    "አፑ 100% ወርዷል! ለመጫን በቅድሚያ 'Allow from this source' የሚለውን አንድ ጊዜ ያብሩ፣ ከዚያ ሲመለሱ በራሱ ይጫናል።",
                                    "Download reached 100%! Enable 'Allow from this source' once in Settings, then return here to install."
                                ),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Text(
                                text = lang.pick(
                                    "አዲሱ አፕ (v${status.release.versionName}) 100% ወርዷል። አሁን 'ጫን (Install)' የሚለውን ይንኩና ስልኩ ሲጨርስ 'Open' ይንኩ።",
                                    "Update v${status.release.versionName} is 100% downloaded. Tap 'Install Update' below, then tap 'Open' when finished."
                                ),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    is AppUpdateStatus.Error -> {
                        Text(
                            text = lang.pick(status.messageAm, status.messageEn),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }

                    is AppUpdateStatus.Idle -> Unit
                }
            }
        },
        confirmButton = {
            when (status) {
                is AppUpdateStatus.UpToDate -> {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("update_ok_btn")
                    ) {
                        Text(lang.pick("እሺ", "OK"))
                    }
                }
                is AppUpdateStatus.UpdateAvailable -> {
                    Button(
                        onClick = onStartDownload,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                        modifier = Modifier.testTag("update_download_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(lang.pick("አሁን አፕዴት አድርግ", "Update Now"))
                    }
                }
                is AppUpdateStatus.ReadyToInstall -> {
                    if (status.signatureMismatch) {
                        Button(
                            onClick = onOpenAppDetailsSettings,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                            modifier = Modifier.testTag("update_uninstall_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(lang.pick("2. አሮጌውን አጥፋ", "2. App Info / Uninstall"))
                        }
                    } else if (status.needsUnknownSourcePermission) {
                        Button(
                            onClick = onOpenPermissionSettings,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            modifier = Modifier.testTag("update_permission_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(lang.pick("ፍቃድ ስጥ (Settings)", "Allow Install"))
                        }
                    } else {
                        Button(
                            onClick = onInstallNow,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            modifier = Modifier.testTag("update_install_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.InstallMobile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(lang.pick("አሁን ጫን (Install)", "Install Update"))
                        }
                    }
                }
                is AppUpdateStatus.Error -> {
                    Button(
                        onClick = onRetryCheck,
                        modifier = Modifier.testTag("update_retry_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(lang.pick("እንደገና ሞክር", "Retry"))
                    }
                }
                else -> Unit
            }
        },
        dismissButton = {
            when (status) {
                is AppUpdateStatus.UpToDate -> {
                    TextButton(
                        onClick = onRetryCheck,
                        modifier = Modifier.testTag("update_recheck_btn")
                    ) {
                        Text(lang.pick("እንደገና ፈትሽ", "Check Again"))
                    }
                }
                is AppUpdateStatus.UpdateAvailable,
                is AppUpdateStatus.ReadyToInstall,
                is AppUpdateStatus.Error,
                is AppUpdateStatus.Checking -> {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("update_close_btn")
                    ) {
                        Text(lang.pick("ዝጋ", "Close"))
                    }
                }
                else -> Unit
            }
        }
    )
}
