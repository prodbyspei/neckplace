package com.neckplace.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.neckplace.app.auth.AuthRoutingPolicy
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.NeckplaceSecondaryButton
import com.neckplace.core.ui.components.PulseGlowRing
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceThemeTokens
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    val overline: String,
    val title: String,
    val subtitle: String,
    val showPendantLineArt: Boolean = false,
    val icon: ImageVector = Icons.Outlined.FavoriteBorder,
)

private val onboardingSlides = listOf(
    OnboardingSlide(
        overline = "FİZİKSEL BAĞ",
        title = "Kolyeni dokundur,\nbağı başlat",
        subtitle = "NTAG 213, 215, 216 ve 424 DNA etiketlerle kolyeni dijital sertifikana saniyeler içinde kaydet.",
        showPendantLineArt = true,
    ),
    OnboardingSlide(
        overline = "ANLIK BAĞ",
        title = "Tek dokunuşla\nkalp atışı gönder",
        subtitle = "Mesafelerden bağımsız özel titreşim ritmiyle partnerine \"seni düşünüyorum\" mesajı ulaştır.",
        icon = Icons.Outlined.FavoriteBorder,
    ),
    OnboardingSlide(
        overline = "ORTAK ANILAR",
        title = "Zaman kapsülleri\nve gizli notlar",
        subtitle = "Sadece kolyeyi okutunca açılan notlarla ve ortak tarihlerle hikayenizi ölümsüzleştirin.",
        icon = Icons.Outlined.Lock,
    ),
)

@Composable
fun NeckplaceSplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PulseGlowRing(
                size = 156.dp,
                showPendantLineArt = true,
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "NECKPLACE",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Fiziksel bağ, dijital anılar",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun OnboardingAuthScreen(
    initialPage: Int,
    hasPendingNfc: Boolean,
    isBackendConnected: Boolean,
    isSigningIn: Boolean,
    authErrorMessage: String?,
    showDebugPreviewOption: Boolean,
    onGoogleSignIn: () -> Unit,
    onDebugPreviewSignIn: () -> Unit,
    onOnboardingCompleted: () -> Unit,
) {
    val safeInitial = initialPage.coerceIn(0, AuthRoutingPolicy.LAST_ONBOARDING_PAGE)
    val pagerState = rememberPagerState(
        initialPage = safeInitial,
        pageCount = { AuthRoutingPolicy.ONBOARDING_PAGE_COUNT },
    )
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == AuthRoutingPolicy.LAST_ONBOARDING_PAGE

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionOverlineLabel(text = "NECKPLACE")
                if (!isLastPage) {
                    TextButton(
                        onClick = {
                            onOnboardingCompleted()
                            scope.launch {
                                pagerState.animateScrollToPage(AuthRoutingPolicy.LAST_ONBOARDING_PAGE)
                            }
                        },
                    ) {
                        Text(
                            text = "Geç",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(40.dp))
                }
            }

            if (hasPendingNfc) {
                Spacer(modifier = Modifier.height(8.dp))
                PendingNfcBanner()
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { page ->
                val slide = onboardingSlides[page]
                OnboardingSlideContent(slide = slide)
            }

            PagerDotsIndicator(
                pageCount = AuthRoutingPolicy.ONBOARDING_PAGE_COUNT,
                currentPage = pagerState.currentPage,
                onSelectPage = { index ->
                    scope.launch { pagerState.animateScrollToPage(index) }
                },
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (!authErrorMessage.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = authErrorMessage,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (!isLastPage) {
                NeckplacePrimaryButton(
                    text = "Devam",
                    onClick = {
                        val nextPage = (pagerState.currentPage + 1)
                            .coerceAtMost(AuthRoutingPolicy.LAST_ONBOARDING_PAGE)
                        if (nextPage == AuthRoutingPolicy.LAST_ONBOARDING_PAGE) {
                            onOnboardingCompleted()
                        }
                        scope.launch { pagerState.animateScrollToPage(nextPage) }
                    },
                )
            } else {
                if (isBackendConnected) {
                    NeckplacePrimaryButton(
                        text = if (isSigningIn) "Giriş yapılıyor..." else "Google ile Devam Et",
                        enabled = !isSigningIn,
                        onClick = {
                            onOnboardingCompleted()
                            onGoogleSignIn()
                        },
                    )
                    if (showDebugPreviewOption) {
                        Spacer(modifier = Modifier.height(10.dp))
                        NeckplaceSecondaryButton(
                            text = "Önizleme Modunda Devam Et (Debug)",
                            onClick = {
                                onOnboardingCompleted()
                                onDebugPreviewSignIn()
                            },
                        )
                    }
                } else {
                    if (showDebugPreviewOption) {
                        NeckplacePrimaryButton(
                            text = "Önizleme Modunda Devam Et",
                            onClick = {
                                onOnboardingCompleted()
                                onDebugPreviewSignIn()
                            },
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    NeckplaceSecondaryButton(
                        text = "Google Girişi (Yapılandırma Bekleniyor)",
                        onClick = {
                            onOnboardingCompleted()
                            onGoogleSignIn()
                        },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Bu derleme yerel önizleme modunda. Kolyeni ve ekranları denemek için yukarıdaki Önizleme düğmesini kullanabilirsin.",
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun OnboardingSlideContent(slide: OnboardingSlide) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        PulseGlowRing(
            size = 188.dp,
            showPendantLineArt = slide.showPendantLineArt,
            icon = slide.icon,
        )
        Spacer(modifier = Modifier.height(28.dp))
        SectionOverlineLabel(text = slide.overline)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = slide.title,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = slide.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PendingNfcBanner() {
    NeckplaceMetalCard(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = true,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.Nfc,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Okutulan kolye hazır",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Giriş yaptıktan sonra doğrudan kolye tarama ekranına yönlendirileceksin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PagerDotsIndicator(
    pageCount: Int,
    currentPage: Int,
    onSelectPage: (Int) -> Unit,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { index ->
            val selected = index == currentPage
            val width by animateDpAsState(
                targetValue = if (selected) 24.dp else 8.dp,
                label = "dotWidth",
            )
            val color by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primary else extended.hairline,
                label = "dotColor",
            )
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color)
                    .clickable { onSelectPage(index) },
            )
        }
    }
}
