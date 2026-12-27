package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.ui.theme.GoldAccentSoft
import com.example.ui.theme.MintInkOnHero
import com.example.ui.theme.MutedMintOnHero
import kotlinx.coroutines.launch

private data class WelcomeSlide(
    val chipIcon: ImageVector,
    val chipLabel: String,
    val headline: String,
    val subtitle: String,
)

private val welcomeSlides = listOf(
    WelcomeSlide(
        chipIcon = Icons.Rounded.AccountBalanceWallet,
        chipLabel = "Smart Wallets",
        headline = "Money clarity,\nreimagined.",
        subtitle = "Organize virtual wallets, budgets, and daily spending in one calm mobile space.",
    ),
    WelcomeSlide(
        chipIcon = Icons.Rounded.AutoGraph,
        chipLabel = "Live Insights",
        headline = "Know every\ndollar moved.",
        subtitle = "See monthly cashflow, category limits, and balances update the moment you log.",
    ),
    WelcomeSlide(
        chipIcon = Icons.Rounded.VerifiedUser,
        chipLabel = "Private Sync",
        headline = "Goals and bills,\nalways on track.",
        subtitle = "Track savings rings and bill reminders backed privately by Google Sign-In.",
    ),
)

@Composable
fun LandingScreen(
    onOpenLogin: () -> Unit,
    onAutoSignInSuccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val pagerState = rememberPagerState(pageCount = { welcomeSlides.size })

    val portraitPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_landing_person_1798367886833)
    } else null
    val markPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.ic_clearledger_mark_1798366835939)
    } else null

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onAutoSignInSuccess,
            onUnauthenticated = { /* Stay on welcome screen */ },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF061510)),
    ) {
        // Full-bleed portrait photo
        AsyncImage(
            model = R.drawable.img_landing_person_1798367886833,
            contentDescription = null,
            placeholder = portraitPreview,
            error = portraitPreview,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle top vignette for crisp brand mark contrast
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xA604120E),
                            Color(0x4004120E),
                            Color.Transparent,
                        )
                    )
                )
        )

        // Seamless lower atmospheric fade covering the bottom third for Figma-crisp typography
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.44f to Color.Transparent,
                            0.60f to Color(0xCC061611),
                            0.74f to Color(0xF505140F),
                            1.0f to Color(0xFF04100C),
                        )
                    )
                )
        )

        // Floating foreground UI strictly pinned inside safe insets
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 460.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Minimal floating mobile header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AsyncImage(
                            model = R.drawable.ic_clearledger_mark_1798366835939,
                            contentDescription = stringResource(R.string.app_name),
                            placeholder = markPreview,
                            error = markPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    1.dp,
                                    Color.White.copy(alpha = 0.28f),
                                    RoundedCornerShape(10.dp),
                                ),
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = MintInkOnHero,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Surface(
                        color = Color.Black.copy(alpha = 0.30f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                    ) {
                        Text(
                            text = "PLANNING",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldAccentSoft,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                // Bottom Figma-style onboarding stack
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxWidth(),
                    ) { page ->
                        val slide = welcomeSlides[page]
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // Frosted micro badge
                            Surface(
                                color = Color.White.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = slide.chipIcon,
                                        contentDescription = null,
                                        tint = GoldAccentSoft,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = slide.chipLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MintInkOnHero,
                                    )
                                }
                            }

                            Text(
                                text = slide.headline,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 38.sp,
                                    lineHeight = 42.sp,
                                    letterSpacing = (-1.1).sp,
                                ),
                                color = MintInkOnHero,
                            )

                            Text(
                                text = slide.subtitle,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    lineHeight = 22.sp,
                                ),
                                color = MutedMintOnHero.copy(alpha = 0.92f),
                            )
                        }
                    }

                    // Animated pill page indicators
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(welcomeSlides.size) { index ->
                            val isSelected = pagerState.currentPage == index
                            val width by animateDpAsState(
                                targetValue = if (isSelected) 28.dp else 7.dp,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "indicator_width",
                            )
                            Box(
                                modifier = Modifier
                                    .height(7.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) GoldAccentSoft
                                        else Color.White.copy(alpha = 0.30f)
                                    )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Primary & Secondary pill CTAs
                    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        Button(
                            onClick = onOpenLogin,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFECF8F3),
                                contentColor = Color(0xFF061A14),
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("landing_get_started_button"),
                        ) {
                            Text(
                                text = "Get Started",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        Surface(
                            onClick = onOpenLogin,
                            color = Color.White.copy(alpha = 0.10f),
                            contentColor = MintInkOnHero,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("landing_nav_sign_in"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Log in",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    Text(
                        text = "Personal planning ledger · No real bank links",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedMintOnHero.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
