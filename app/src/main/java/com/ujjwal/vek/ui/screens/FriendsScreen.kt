package com.ujjwal.vek.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ujjwal.vek.data.UserCloudRepository
import com.ujjwal.vek.data.UserProfile
import com.ujjwal.vek.ui.theme.*

@Composable
fun FriendsScreen(
    isSignedIn: Boolean,
    userProfile: UserProfile?,
    onGoogleSignInClick: () -> Unit,
    onRefreshProfile: () -> Unit
) {
    val context = LocalContext.current
    var friendCodeInput by remember { mutableStateOf("") }
    var leaderboard by remember { mutableStateOf<List<UserProfile>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(userProfile) {
        if (userProfile != null) {
            isLoading = true
            UserCloudRepository.fetchLeaderboard(userProfile.friends) {
                leaderboard = it
                isLoading = false
            }
        }
    }

    if (!isSignedIn || userProfile == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AmoledBlack)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(64.dp))
            Spacer(Modifier.height(14.dp))
            Text("Friends & Leaderboard", color = GoldPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Apne doston ke sath study hours aur wake-up streak compare karne ke liye Google se sign in karo.",
                color = TextSecondary,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onGoogleSignInClick,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color.Black),
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text("Continue with Google", fontWeight = FontWeight.Bold)
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Friends & Leaderboard", color = GoldPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))

            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardDark)
                    .border(1.dp, GoldBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text("Aapka Friend Code", color = TextSecondary, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                Text(userProfile.friendCode, color = GoldPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Doston ko ye code bhejo taaki wo aapko add kar sakein.", color = TextSecondary, fontSize = 11.sp)
            }

            Spacer(Modifier.height(12.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = friendCodeInput,
                    onValueChange = { friendCodeInput = it.uppercase() },
                    label = { Text("Enter Friend Code (VEK-XXXX)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        focusedLabelColor = GoldPrimary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
                IconButton(
                    onClick = {
                        UserCloudRepository.addFriendByCode(friendCodeInput) { ok, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            if (ok) {
                                friendCodeInput = ""
                                onRefreshProfile()
                            }
                        }
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(GoldPrimary)
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = "Add Friend", tint = Color.Black)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Study Hours Ranking", color = GoldSoft, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        if (isLoading) {
            item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GoldPrimary)
                }
            }
        } else {
            itemsIndexed(leaderboard) { index, item ->
                val isMe = item.uid == userProfile.uid
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isMe) Color(0xFF261F0E) else CardDark)
                        .border(1.dp, if (isMe) GoldPrimary else Color.DarkGray, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("#${index + 1}", color = GoldPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(if (isMe) "${item.name} (You)" else item.name, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("Streak: ${item.wakeUpStreak} days • ${item.friendCode}", color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                    Text("${item.totalStudyMinutes}m", color = GoldPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
