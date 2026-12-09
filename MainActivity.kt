package com.clikads.earn

import android.os.Bundle
import android.app.Activity
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd
import com.google.android.libraries.ads.mobile.sdk.rewarded.OnUserEarnedRewardListener
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError

private val Green = Color(0xFF087F5B)
private val Pale = Color(0xFFE8F5EF)
private val Ink = Color(0xFF17352B)

private const val ADMOB_APP_ID = "ca-app-pub-9501586418626169~9469826055"
private const val PRODUCTION_REWARDED_AD_UNIT_ID = "ca-app-pub-9501586418626169/1953016852"
// Keep test ads enabled during development. Change only after release checks are complete.
private const val USE_TEST_ADS = true // Set false only after secure production setup and testing.
private const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
private val ACTIVE_REWARDED_AD_UNIT_ID: String
    get() = if (USE_TEST_ADS) TEST_REWARDED_AD_UNIT_ID else PRODUCTION_REWARDED_AD_UNIT_ID

class MainActivity : ComponentActivity() {
    private var rewardedAd by mutableStateOf<RewardedAd?>(null)
    private var adStatus by mutableStateOf("বিজ্ঞাপন প্রস্তুত হচ্ছে…")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ClikApp(
                adReady = rewardedAd != null,
                adStatus = adStatus,
                onWatchAd = { showRewardedAd() }
            )
        }
        initializeAds()
    }

    private fun initializeAds() {
        Thread {
            MobileAds.initialize(
                this,
                InitializationConfig.Builder(ADMOB_APP_ID).build()
            ) {
                runOnUiThread { loadRewardedAd() }
            }
        }.start()
    }

    private fun loadRewardedAd() {
        adStatus = "বিজ্ঞাপন লোড হচ্ছে…"
        RewardedAd.load(
            AdRequest.Builder(ACTIVE_REWARDED_AD_UNIT_ID).build(),
            object : AdLoadCallback<RewardedAd> {
                override fun onAdLoaded(ad: RewardedAd) {
                    runOnUiThread {
                        rewardedAd = ad
                        adStatus = "বিজ্ঞাপন দেখার জন্য প্রস্তুত"
                    }
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    runOnUiThread {
                        rewardedAd = null
                        adStatus = "বিজ্ঞাপন এখন পাওয়া যাচ্ছে না। পরে চেষ্টা করুন।"
                    }
                    Log.e("ClikAds", "Rewarded ad load failed: ${adError.message}")
                }
            }
        )
    }

    private fun showRewardedAd() {
        val ad = rewardedAd
        if (ad == null) {
            Toast.makeText(this, "বিজ্ঞাপন এখনো প্রস্তুত নয়। একটু পরে চেষ্টা করুন।", Toast.LENGTH_SHORT).show()
            loadRewardedAd()
            return
        }

        ad.adEventCallback = object : RewardedAdEventCallback {
            override fun onAdShowedFullScreenContent() { }

            override fun onAdImpression() { }

            override fun onAdClicked() { }

            override fun onAdDismissedFullScreenContent() {
                runOnUiThread {
                    rewardedAd = null
                    loadRewardedAd()
                }
            }

            override fun onAdFailedToShowFullScreenContent(error: FullScreenContentError) {
                runOnUiThread {
                    rewardedAd = null
                    adStatus = "বিজ্ঞাপন দেখানো যায়নি। আবার চেষ্টা করুন।"
                    loadRewardedAd()
                }
                Log.e("ClikAds", "Rewarded ad show failed: ${error.message}")
            }
        }

        ad.show(this, object : OnUserEarnedRewardListener {
            override fun onUserEarnedReward(rewardItem: com.google.android.libraries.ads.mobile.sdk.rewarded.RewardItem) {
                // Do NOT credit points on-device. Add points only after verified server-side SSV.
                runOnUiThread {
                    Toast.makeText(
                        this@MainActivity,
                        "বিজ্ঞাপন দেখা সম্পন্ন। পয়েন্ট যোগ করতে সার্ভার যাচাই প্রয়োজন।",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        })
    }
}

@Composable
fun ClikApp(adReady: Boolean, adStatus: String, onWatchAd: () -> Unit) {
    var page by remember { mutableStateOf("home") }
    var phone by remember { mutableStateOf("") }
    var loggedIn by remember { mutableStateOf(false) }
    var points by remember { mutableIntStateOf(0) }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Green, secondary = Color(0xFF42A982),
            background = Color(0xFFF6FAF8), surface = Color.White
        )
    ) {
        if (!loggedIn) {
            LoginScreen(phone, { phone = it }) {
                // Demo-only local sign-in. Replace with Firebase Phone Auth before release.
                if (phone.length >= 10) loggedIn = true
            }
        } else {
            Scaffold(
                containerColor = Color(0xFFF6FAF8),
                bottomBar = {
                    NavigationBar(containerColor = Color.White) {
                        NavigationBarItem(page == "home", { page = "home" },
                            icon = { Icon(Icons.Default.Home, null) }, label = { Text("Home") })
                        NavigationBarItem(page == "wallet", { page = "wallet" },
                            icon = { Icon(Icons.Default.AccountBalanceWallet, null) }, label = { Text("Wallet") })
                        NavigationBarItem(page == "history", { page = "history" },
                            icon = { Icon(Icons.Default.History, null) }, label = { Text("History") })
                    }
                }
            ) { padding ->
                when (page) {
                    "home" -> HomeScreen(padding, points, adReady, adStatus, onWatchAd)
                    "wallet" -> WalletScreen(padding, points)
                    else -> HistoryScreen(padding)
                }
            }
        }
    }
}

@Composable
fun LoginScreen(phone: String, onPhone: (String) -> Unit, onContinue: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Color(0xFFF6FAF8)).padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.size(68.dp).background(Green, RoundedCornerShape(22.dp)), Alignment.Center) {
            Icon(Icons.Default.PlayCircleFilled, null, tint = Color.White, modifier = Modifier.size(40.dp))
        }
        Spacer(Modifier.height(22.dp))
        Text("Clik Ads And Eran Money", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text("ভিডিও দেখে পয়েন্ট অর্জন করুন", color = Color.Gray)
        Spacer(Modifier.height(32.dp))
        Text("মোবাইল নম্বর", fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = phone, onValueChange = onPhone,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("01XXXXXXXXX") },
            leadingIcon = { Icon(Icons.Default.Phone, null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("Continue")
        }
        Spacer(Modifier.height(10.dp))
        Text("ডেমো লগইন: OTP যাচাই এখনো যুক্ত করা হয়নি।", color = Color.Gray, fontSize = 12.sp)
    }
}

@Composable
fun HomeScreen(padding: PaddingValues, points: Int, adReady: Boolean, adStatus: String, onWatch: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("স্বাগতম 👋", color = Color.Gray, fontSize = 15.sp)
            Text("আপনার ড্যাশবোর্ড", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Ink)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Green), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.fillMaxWidth().padding(22.dp)) {
                    Text("আপনার মোট পয়েন্ট", color = Color.White.copy(alpha = .85f))
                    Text("$points Points", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                    Text("রিওয়ার্ড ব্যালেন্স সার্ভার থেকে যাচাই হবে", color = Color.White.copy(alpha = .8f), fontSize = 12.sp)
                }
            }
        }
        item {
            Text("আজকের সুযোগ", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink)
            Card(shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.OndemandVideo, null, tint = Green, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Rewarded Video", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text("সম্পূর্ণ ভিডিও দেখুন, যোগ্য হলে পয়েন্ট পান", color = Color.Gray, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onWatch, modifier = Modifier.fillMaxWidth(), enabled = adReady) {
                        Icon(Icons.Default.PlayArrow, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Watch Ad")
                    }
                    Text(adStatus, color = Color.Gray, fontSize = 11.sp)
                    Text("ডেভেলপমেন্টে Google Test Ad চলছে। বাস্তব পয়েন্ট দিতে Server-side verification লাগবে।", color = Color.Gray, fontSize = 10.sp)
                }
            }
        }
        item {
            Text("দ্রুত অ্যাক্সেস", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickTile("Wallet", Icons.Default.AccountBalanceWallet, Modifier.weight(1f))
                QuickTile("Rewards", Icons.Default.Star, Modifier.weight(1f))
            }
        }
        item {
            Text("নিরাপদ ব্যবহার", fontWeight = FontWeight.Bold, color = Ink)
            Text("বিজ্ঞাপনে কৃত্রিম ক্লিক বা বারবার ভুয়া ভিউ নয়। কেবল বিজ্ঞাপন নেটওয়ার্ক অনুমোদিত rewarded ad ব্যবহার করুন।",
                color = Color.Gray, fontSize = 12.sp)
        }
    }
}

@Composable
fun QuickTile(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = Green, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun WalletScreen(padding: PaddingValues, points: Int) {
    var amount by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("বিকাশ") }
    LazyColumn(Modifier.fillMaxSize().padding(padding).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("My Wallet", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)
            Card(colors = CardDefaults.cardColors(containerColor = Pale), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text("Available points", color = Color.Gray)
                    Text("$points Points", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Green)
                }
            }
        }
        item {
            Text("Withdraw Request", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text("পেমেন্ট চালুর আগে পয়েন্ট-টাকা রেট ও ন্যূনতম উত্তোলন নির্ধারণ করতে হবে।", color = Color.Gray, fontSize = 12.sp)
            OutlinedTextField(amount, { amount = it }, label = { Text("উত্তোলনের পরিমাণ (৳)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            Text("পেমেন্ট মাধ্যম", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = method == "বিকাশ", onClick = { method = "বিকাশ" }, label = { Text("বিকাশ") })
                FilterChip(selected = method == "নগদ", onClick = { method = "নগদ" }, label = { Text("নগদ") })
            }
            OutlinedTextField(number, { number = it }, label = { Text("$method নম্বর") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
            Button(onClick = { }, modifier = Modifier.fillMaxWidth(), enabled = false) {
                Text("Request Withdrawal (Backend প্রয়োজন)")
            }
            Text("নিরাপত্তার জন্য পেমেন্ট অনুরোধ সার্ভারে যাচাই করে অনুমোদন করতে হবে।", color = Color.Gray, fontSize = 11.sp)
        }
    }
}

@Composable
fun HistoryScreen(padding: PaddingValues) {
    Column(Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
        Text("Transaction History", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(12.dp))
        Card(shape = RoundedCornerShape(18.dp)) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ReceiptLong, null, tint = Green)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("এখনো কোনো লেনদেন নেই", fontWeight = FontWeight.SemiBold)
                    Text("আপনার আয় ও উত্তোলনের ইতিহাস এখানে দেখা যাবে।", color = Color.Gray, fontSize = 12.sp)
                }
            }
        }
    }
}
