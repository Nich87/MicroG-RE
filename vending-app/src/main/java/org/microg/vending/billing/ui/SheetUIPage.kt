// Modified by NPatch contributors for embedded billing integration (2026).
/*
 * SPDX-FileCopyrightText: 2024 microG Project Team
 * SPDX-License-Identifier: Apache-2.0
 */

package org.microg.vending.billing.ui

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import com.android.vending.R
import org.microg.vending.billing.TAG
import org.microg.vending.billing.containsAny
import org.microg.vending.billing.core.ui.*
import org.microg.vending.billing.ui.logic.BillingUiViewState
import org.microg.vending.billing.ui.logic.InAppBillingViewModel
import org.microg.vending.billing.ui.theme.InAppBillingTheme
import org.microg.vending.billing.ui.widgets.LoadingDialog
import org.microg.vending.billing.ui.widgets.PasswdInputDialog

val LocalBillingUiViewState =
    compositionLocalOf<BillingUiViewState> { error("No default value provided.") }

private val LocalBillingImageLoader = staticCompositionLocalOf<ImageLoader> {
    error("No billing image loader provided.")
}

@RequiresApi(21)
@Composable
fun BillingUiPage(viewModel: InAppBillingViewModel) {
    val context = LocalContext.current.applicationContext
    val imageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components { add(SvgDecoder.Factory()) }
            .build()
    }
    DisposableEffect(imageLoader) {
        onDispose { imageLoader.shutdown() }
    }
    InAppBillingTheme {
        CompositionLocalProvider(
            LocalBillingUiViewState provides viewModel.billingUiViewState,
            LocalBillingImageLoader provides imageLoader
        ) {
            BillingUiView(viewModel.billingUiViewState)
        }
        LoadingDialog(viewModel.loadingDialogVisible)
        PasswdInputDialog(viewModel.passwdInputViewState)
    }
}

@Composable
private fun BillingUiView(viewState: BillingUiViewState) {
    if (!viewState.visible)
        return
    BackHandler(true) {
        if (Log.isLoggable(TAG, Log.DEBUG)) Log.d(TAG, "OnBackPressed")
    }
    Surface(
        modifier = Modifier.fillMaxWidth().wrapContentHeight(),
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding()
        ) {
            UIComponents(viewState)
        }
    }
}

@Composable
private fun UIComponents(viewState: BillingUiViewState) {
    val uiComponents = viewState.showScreen.uiComponents ?: return
    val headerComponents = uiComponents.headerComponents
    val contentComponents = uiComponents.contentComponents
    val footerComponents = uiComponents.footerComponents
    val action = viewState.showScreen.action
    if (headerComponents.isNotEmpty()) {
        Column(
            modifier = Modifier
                .wrapContentHeight(Alignment.CenterVertically)
                .wrapContentWidth()
        ) {
            for (component in headerComponents) {
                if (component.uiInfo?.uiType == UIType.BILLING_PROFILE_MORE_OPTION_BUTTON_SHOW_HIDEABLE_INSTRUMENT)
                    continue
                UIComponent(Modifier, component, viewState)
            }
        }
    }
    if (contentComponents.isNotEmpty() || footerComponents.isNotEmpty()) {
        Column(
            modifier = Modifier
                .applyUITypePadding(viewState.showScreen.uiInfo?.uiType)
                .wrapContentHeight(Alignment.CenterVertically)
                .wrapContentWidth()
                .verticalScroll(rememberScrollState())
        ) {
            for (component in contentComponents) {
                UIComponent(
                    Modifier,
                    component,
                    viewState
                )
            }
            if (viewState.showScreen.uiInfo?.uiType == UIType.PURCHASE_ERROR_SCREEN) {
                Box(
                    modifier = Modifier
                        .padding(top = 40.dp)
                )
            }

            for (component in footerComponents) {
                UIComponent(Modifier, component, viewState)
            }
        }
    }

    Box(modifier = Modifier.padding(top = 15.dp))
    if (action?.type == ActionType.DELAY && action.delay != null) {
        viewState.onClickAction(action)
    }
}

@Composable
private fun UIComponent(
    modifier: Modifier = Modifier,
    component: BComponent,
    viewState: BillingUiViewState
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .applyViewInfo(
                component.viewInfo
            )
            .wrapContentHeight(align = Alignment.CenterVertically),
    ) {
        when (val type = component.viewType) {
            ViewType.ICONTEXTCOMBINATIONVIEW -> IconTextCombinationView(
                modifier = applyAlignment(Modifier, component.viewInfo),
                component.iconTextCombinationView!!
            )

            ViewType.CLICKABLETEXTVIEW -> {
                val clickableText = component.clickableTextView!!
                ClickableTextView(
                    modifier = applyAlignment(
                        applyAlignment(Modifier, component.viewInfo),
                        clickableText.playTextView?.viewInfo
                    ),
                    clickableText
                )
            }

            ViewType.VIEWGROUP -> ViewGroup(
                modifier = applyAlignment(Modifier, component.viewInfo),
                component.viewGroup!!
            )

            ViewType.DIVIDERVIEW -> DividerView(
                modifier = applyAlignment(Modifier, component.viewInfo)
            )

            ViewType.MODULOIMAGEVIEW -> {
                val moduloImage = component.moduloImageView!!
                ModuloImageView(
                    modifier = applyAlignment(
                        applyAlignment(Modifier, component.viewInfo),
                        moduloImage.imageView?.viewInfo
                    ),
                    moduloImage
                )
            }

            ViewType.BUTTONGROUPVIEW -> ButtonGroupView(
                modifier = applyAlignment(Modifier, component.viewInfo),
                viewState,
                component.buttonGroupView!!
            )

            ViewType.INSTRUMENTITEMVIEW -> InstrumentItemView(
                modifier = applyAlignment(Modifier, component.viewInfo),
                viewState,
                component.instrumentItemView!!
            )

            else -> Log.d(TAG, "invalid component type $type")
        }
    }
}

@Composable
private fun PlayTextView(
    modifier: Modifier = Modifier,
    data: BPlayTextView
) {
    val textColor = getColorByType(data.textInfo?.colorType)
        ?: LocalContentColor.current
    var textValue = ""
    if (data.textSpan.isNotEmpty()) {
        data.textSpan.forEach {
            when (it.textSpanType) {
                TextSpanType.BULLETSPAN -> textValue += "\u2022 "
                else -> {
                    if (Log.isLoggable(TAG, Log.DEBUG)) Log.d(TAG, "Unknown TextSpan type")
                }
            }
        }
    }
    val fontSize = getFontSizeByType(data.textInfo?.styleType)
    textValue += data.text
    HtmlText(
        text = textValue,
        color = textColor,
        fontSize = fontSize,
        textAlign = getTextAlignment(data.textInfo),
        maxLines = data.textInfo?.maxLines ?: Int.MAX_VALUE,
        modifier = modifier.applyViewInfo(data.viewInfo),
        lineHeight = fontSize.times(1.3)
    )
}

@Composable
private fun IconTextCombinationView(
    modifier: Modifier = Modifier,
    data: BIconTextCombinationView
) {
    Column(modifier = modifier.fillMaxWidth().wrapContentHeight()) {
        //角标
        data.badgeTextView?.let {
            PlayTextView(
                modifier = applyAlignment(Modifier, it.viewInfo),
                data = it
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().wrapContentHeight(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            data.headerImageView?.let { header ->
                ImageView(
                    data = header,
                    modifier = applyAlignment(Modifier, header.viewInfo),
                )
                val firstLine = data.middleTextViewList?.firstOrNull()
                val firstText = data.playTextView ?: firstLine?.playTextView1 ?: firstLine?.playTextView2
                if ((header.viewInfo?.endMargin ?: 0f) <= 0f &&
                    (data.viewInfo?.startMargin ?: 0f) <= 0f &&
                    (firstText?.viewInfo?.startMargin ?: 0f) <= 0f
                ) {
                    Spacer(Modifier.width(16.dp))
                }
            }
            data.playTextView?.let {
                PlayTextView(modifier = applyAlignment(Modifier, it.viewInfo), data = it)
            }
            val footer = data.footerImageGroup?.takeIf { it.imageViews.isNotEmpty() }
            if (data.middleTextViewList == null && footer == null) return
            Column(
                modifier = applyAlignment(Modifier.weight(1f), data.viewInfo)
                    .applyViewInfo(data.viewInfo)
                    .wrapContentHeight(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                for (line in data.middleTextViewList.orEmpty()) {
                    SingleLineTextView(line)
                }
            }
            if (footer != null) {
                val viewInfo = footer.viewInfo
                Column(
                    modifier = applyAlignment(Modifier, viewInfo)
                        .applyViewInfo(viewInfo)
                        .wrapContentHeight()
                        .wrapContentWidth()
                ) {
                    footer.imageViews.forEach {
                        ImageView(
                            data = it,
                            modifier = applyAlignment(Modifier, it.viewInfo),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SingleLineTextView(line: BSingleLineTextView) {
    val text1 = line.playTextView1
    val text2 = line.playTextView2
    val alignText2End = text2?.textInfo?.textAlignmentType == TextAlignmentType.TEXT_ALIGNMENT_VIEW_END ||
        text2?.viewInfo?.gravityList?.containsAny(listOf(BGravity.END, BGravity.RIGHT)) == true
    val rowModifier = if (alignText2End) Modifier.fillMaxWidth() else Modifier.wrapContentWidth()
    Row(
        modifier = rowModifier.wrapContentHeight(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (text1 != null) {
            val modifier = if (alignText2End) Modifier.weight(1f) else Modifier.wrapContentWidth()
            PlayTextView(applyAlignment(modifier, text1.viewInfo), text1)
        } else if (alignText2End) {
            Spacer(Modifier.weight(1f))
        }
        if (text2 != null) {
            if (!alignText2End && text1 != null && (text2.viewInfo?.startMargin ?: 0f) <= 0f) {
                Spacer(Modifier.width(6.dp))
            }
            PlayTextView(applyAlignment(Modifier.wrapContentWidth(), text2.viewInfo), text2)
        }
    }
}

@Composable
private fun ClickableTextView(
    modifier: Modifier = Modifier,
    data: BClickableTextView
) {
    val playTextView = data.playTextView ?: return
    if (playTextView.text.isEmpty())
        return
    PlayTextView(modifier, data = playTextView)
}

@Composable
private fun InstrumentItemView(
    modifier: Modifier = Modifier,
    viewState: BillingUiViewState,
    data: BInstrumentItemView
) {
    var newModify = modifier
        .wrapContentHeight()
        .fillMaxWidth()
    newModify = when (data.action?.uiInfo?.uiType) {
        UIType.BILLING_PROFILE_EXISTING_INSTRUMENT,
        UIType.BILLING_PROFILE_OPTION_ADD_PLAY_CREDIT,
        UIType.BILLING_PROFILE_OPTION_REDEEM_CODE,
        UIType.BILLING_PROFILE_OPTION_CREATE_INSTRUMENT -> {
            newModify.clickable {
                viewState.onClickAction(data.action)
            }
        }

        else -> newModify
    }

    Row(
        modifier = newModify,
        verticalAlignment = Alignment.CenterVertically
    ) {
        data.icon?.let { icon ->
            ImageView(
                data = icon,
                modifier = applyAlignment(Modifier, icon.viewInfo),
                size = DpSize(32.dp, 32.dp)
            )
            if ((icon.viewInfo?.endMargin ?: 0f) <= 0f && (data.text?.viewInfo?.startMargin ?: 0f) <= 0f) {
                Spacer(Modifier.width(16.dp))
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Center
        ) {
            for (text in listOfNotNull(data.text, data.tips, data.extraInfo)) {
                PlayTextView(applyAlignment(Modifier, text.viewInfo).wrapContentSize(), text)
            }
        }
        data.state?.let {
            ImageView(
                data = it,
                modifier = applyAlignment(Modifier, it.viewInfo),
                size = DpSize(32.dp, 32.dp)
            )
        }
    }
}

@Composable
private fun ButtonGroupView(
    modifier: Modifier = Modifier,
    viewState: BillingUiViewState,
    data: BButtonGroupView
) {
    if (data.buttonViewList.isNullOrEmpty())
        return
    Row(
        modifier = modifier
            .wrapContentHeight(align = Alignment.CenterVertically)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        data.buttonViewList.forEach {
            Button(
                onClick = { viewState.onClickAction(it.action) },
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minWidth = 1.dp, minHeight = 44.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = it.text
                )
            }
        }
    }
}

@Composable
private fun ImageView(
    modifier: Modifier = Modifier,
    data: BImageView,
    size: DpSize? = null,
) {
    ((if (isSystemInDarkTheme()) data.darkUrl else data.lightUrl) ?: data.darkUrl
    ?: data.lightUrl)?.let { url ->
        val info = data.viewInfo
        val isThumbnail = info?.width != null && info.width == info.height && info.width >= 32f
        val imageModifier = modifier.applyViewInfo(info).applySize(size)
        AsyncImage(
            modifier = if (isThumbnail) imageModifier.clip(RoundedCornerShape(8.dp)) else imageModifier,
            model = url,
            imageLoader = LocalBillingImageLoader.current,
            contentDescription = info?.contentDescription,
            colorFilter = getColorFilter(data.imageInfo),
            contentScale = getContentScale(data.imageInfo) ?: ContentScale.Fit
        )
    }
    data.animation?.let {
        if (it.type == AnimationType.CHECK_MARK.value) {
            AnimatedVector(
                modifier = modifier
                    .applyViewInfo(data.viewInfo)
                    .applySize(size),
                R.drawable.anim_check_mark
            )
        }
    }
    data.iconView?.let {
        when (it.type) {
            1 -> Icon(
                Icons.Filled.CheckCircle,
                modifier = modifier
                    .applyViewInfo(data.viewInfo)
                    .size(24.dp),
                contentDescription = data.viewInfo?.contentDescription
            )

            3 -> Icon(
                Icons.Filled.KeyboardArrowRight,
                modifier = modifier
                    .applyViewInfo(data.viewInfo)
                    .size(24.dp),
                contentDescription = data.viewInfo?.contentDescription
            )

            21 -> Icon(
                Icons.Filled.ArrowBack,
                modifier = modifier
                    .applyViewInfo(data.viewInfo)
                    .size(48.dp),
                contentDescription = data.viewInfo?.contentDescription
            )

            23 -> {
                val viewState = LocalBillingUiViewState.current
                val action = data.viewInfo?.action
                val handledByViewInfo = action?.uiInfo?.uiType == UIType.BILLING_PROFILE_SCREEN_ABANDON
                val closeModifier = modifier
                    .applyViewInfo(data.viewInfo)
                    .let { base ->
                        if (handledByViewInfo) base else base.clickable { viewState.onDismiss() }
                    }
                Box(
                    modifier = closeModifier,
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Close,
                        modifier = Modifier.size(20.dp),
                        contentDescription = data.viewInfo?.contentDescription,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            27 -> Icon(
                Icons.Outlined.Info,
                modifier = modifier
                    .applyViewInfo(data.viewInfo)
                    .size(14.dp),
                contentDescription = data.viewInfo?.contentDescription
            )

            29 -> {
                val hasExplicitSize = size != null || data.viewInfo?.width != null || data.viewInfo?.height != null
                Image(
                    painter = painterResource(R.drawable.ic_play_points),
                    modifier = modifier
                        .applyViewInfo(data.viewInfo)
                        .applySize(size)
                        .let { base -> if (hasExplicitSize) base else base.size(24.dp) },
                    contentDescription = data.viewInfo?.contentDescription,
                    contentScale = ContentScale.Fit
                )
            }

            99 -> Image(
                painter = painterResource(R.drawable.google_play),
                modifier = modifier
                    .applyViewInfo(data.viewInfo)
                    .applySize(size),
                contentDescription = data.viewInfo?.contentDescription,
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onBackground)
            )

            else -> if (Log.isLoggable(TAG, Log.DEBUG)) {
                Log.d(
                    TAG,
                    "Unhandled iconView type=${it.type}, size=${data.viewInfo?.width}x${data.viewInfo?.height}"
                )
            }
        }
    }
}

@Composable
private fun ModuloImageView(
    modifier: Modifier = Modifier,
    data: BModuloImageView
) {
    data.imageView?.let {
        ImageView(modifier = modifier, data = it)
    }
}

@Composable
private fun ViewGroup(
    modifier: Modifier = Modifier,
    data: BViewGroup
) {
    Row(
        modifier = modifier.fillMaxWidth().wrapContentHeight(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        data.imageView1?.let {
            ImageView(modifier = applyAlignment(Modifier, it.viewInfo), data = it)
        }
        data.imageView2?.let {
            ImageView(modifier = applyAlignment(Modifier, it.viewInfo), data = it)
        }
        data.playTextView?.let {
            PlayTextView(modifier = applyAlignment(Modifier, it.viewInfo), data = it)
        }
        data.imageView4?.let {
            ImageView(modifier = applyAlignment(Modifier, it.viewInfo), data = it)
        }
        data.imageView3?.let {
            Spacer(modifier = Modifier.weight(1f))
            ImageView(modifier = applyAlignment(Modifier, it.viewInfo), data = it)
        }
    }
}

@Composable
private fun DividerView(
    modifier: Modifier = Modifier
) {
    HorizontalDivider(
        modifier = modifier,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    )
}

@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
private fun AnimatedVector(modifier: Modifier = Modifier, @DrawableRes drawableId: Int) {
    val image = AnimatedImageVector.animatedVectorResource(drawableId)
    var atEnd by remember { mutableStateOf(false) }
    Image(
        painter = rememberAnimatedVectorPainter(image, atEnd),
        contentDescription = "",
        modifier = modifier
    )
    atEnd = true
}
