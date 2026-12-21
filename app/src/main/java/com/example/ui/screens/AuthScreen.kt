package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.bi
import com.example.security.VaultCrypto
import com.example.security.VaultState
import com.example.ui.components.DossierCard
import com.example.ui.components.LanguageToggleButton
import com.example.ui.components.NoticeBanner
import com.example.ui.theme.LocalDeskColors

@Composable
fun AuthScreen(
    vaultState: VaultState,
    isBusy: Boolean,
    errorMessage: String?,
    onCreateVault: (passphrase: String, confirm: String, practitionerLabel: String) -> Unit,
    onUnlock: (passphrase: String) -> Unit,
    onToggleLanguage: () -> Unit,
    onClearError: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val isSetup = vaultState is VaultState.NeedsSetup

    var passphrase by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var practitionerLabel by rememberSaveable { mutableStateOf("") }
    var showPass by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        LanguageToggleButton(
            language = lang,
            onToggle = onToggleLanguage,
            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, LocalDeskColors.current.hairline),
                shadowElevation = 2.dp,
                modifier = Modifier.size(116.dp).testTag("auth_brand_logo")
            ) {
                Image(
                    painter = painterResource(R.drawable.planet_homeo_logo),
                    contentDescription = bi(lang, "Planet Homeo logo", "प्लैनेट होम्यो लोगो"),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp))
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = bi(lang, "Private Case Desk", "निजी केस डेस्क"),
                style = MaterialTheme.typography.headlineMedium,
                color = cs.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = bi(lang, "Kundli & Homeopathy", "कुंडली एवं होम्योपैथी"),
                style = MaterialTheme.typography.titleMedium,
                color = cs.secondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = bi(
                    lang,
                    "Single-practitioner · Local-first · Offline vault",
                    "एकल चिकित्सक · स्थानीय संग्रहण · ऑफ़लाइन तिजोरी"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(22.dp))

            DossierCard(accentBarColor = cs.primary) {
                Text(
                    text = if (isSetup) {
                        bi(lang, "Create Private Vault Passphrase", "निजी तिजोरी का पासफ़्रेज़ बनाएँ")
                    } else {
                        bi(lang, "Unlock Practitioner Vault", "चिकित्सक तिजोरी अनलॉक करें")
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = cs.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isSetup) {
                        bi(
                            lang,
                            "Records are encrypted locally with AES-256-GCM before being saved. Choose a strong passphrase (at least ${VaultCrypto.MIN_PASSPHRASE_LENGTH} characters). No record is readable while locked.",
                            "सहेजने से पहले सभी अभिलेख स्थानीय रूप से AES-256-GCM से एन्क्रिप्ट किए जाते हैं। कम से कम ${VaultCrypto.MIN_PASSPHRASE_LENGTH} अक्षरों का मजबूत पासफ़्रेज़ चुनें।"
                        )
                    } else {
                        bi(
                            lang,
                            "Enter your passphrase to unlock local records. No case data is accessible while locked.",
                            "स्थानीय अभिलेख खोलने के लिए अपना पासफ़्रेज़ दर्ज करें। लॉक रहने पर कोई केस डेटा उपलब्ध नहीं है।"
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )

                Spacer(Modifier.height(14.dp))

                OutlinedTextField(
                    value = passphrase,
                    onValueChange = {
                        passphrase = it
                        if (errorMessage != null) onClearError()
                    },
                    label = { Text(bi(lang, "Passphrase", "पासफ़्रेज़")) },
                    singleLine = true,
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                imageVector = if (showPass) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = bi(lang, "Toggle passphrase visibility", "पासफ़्रेज़ दिखाएँ या छिपाएँ")
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = if (isSetup) ImeAction.Next else ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (!isSetup && !isBusy) {
                                onUnlock(passphrase)
                            }
                        }
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("auth_passphrase_input")
                )

                if (isSetup) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = confirm,
                        onValueChange = {
                            confirm = it
                            if (errorMessage != null) onClearError()
                        },
                        label = { Text(bi(lang, "Confirm passphrase", "पासफ़्रेज़ की पुष्टि करें")) },
                        singleLine = true,
                        visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("auth_confirm_input")
                    )

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = practitionerLabel,
                        onValueChange = { practitionerLabel = it },
                        label = { Text(bi(lang, "Practitioner label (optional, for audit stamp)", "चिकित्सक नाम/लेबल (वैकल्पिक)")) },
                        singleLine = true,
                        supportingText = {
                            Text(
                                bi(
                                    lang,
                                    "Not required. Used only to record who finalised a treatment entry.",
                                    "आवश्यक नहीं। केवल उपचार अभिलेख अंतिम करने वाले के रिकॉर्ड हेतु।"
                                )
                            )
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        modifier = Modifier.fillMaxWidth().testTag("auth_label_input")
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    NoticeBanner(text = errorMessage, isWarning = true)
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (isSetup) {
                            onCreateVault(passphrase, confirm, practitionerLabel)
                        } else {
                            onUnlock(passphrase)
                        }
                    },
                    enabled = !isBusy && passphrase.isNotEmpty() && (!isSetup || confirm.isNotEmpty()),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("auth_submit_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = cs.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        if (isSetup) {
                            bi(lang, "Create Vault & Open Desk", "तिजोरी बनाएँ और खोलें")
                        } else {
                            bi(lang, "Unlock Vault", "तिजोरी खोलें")
                        }
                    )
                }

                if (isSetup) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = LocalDeskColors.current.hairline)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = bi(
                                lang,
                                "If you forget this passphrase, encrypted records on this device cannot be recovered without a separate encrypted backup.",
                                "पासफ़्रेज़ भूल जाने पर अलग एन्क्रिप्टेड बैकअप के बिना डेटा पुनर्प्राप्त नहीं किया जा सकता।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            NoticeBanner(
                text = bi(
                    lang,
                    "Authorised practitioner only. No external AI, no network transmission, no analytics. Do not store real patient records until you verify access control, storage, backup restore, and applicable record-handling rules in Settings.",
                    "केवल अधिकृत चिकित्सक हेतु। कोई बाहरी AI या नेटवर्क अपलोड नहीं। सेटिंग्स में सुरक्षा, बैकअप और नियम सत्यापित करने तक वास्तविक रोगी डेटा न सहेजें।"
                ),
                isWarning = false
            )
        }
    }
}
