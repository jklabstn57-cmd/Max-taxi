package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.OwnerPaymentMasterConfig
import com.example.data.model.OwnerPaymentMasterEngine
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue

@Composable
fun MerchantQrCardAndroid(
    config: OwnerPaymentMasterConfig,
    amountInr: Int,
    bookingRef: String? = null,
    isTa: Boolean,
    showPayButton: Boolean = true,
    onUpiLaunched: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    val upiUri = remember(config.upiId, config.merchantName, amountInr, bookingRef) {
        OwnerPaymentMasterEngine.buildUpiPaymentUri(
            upiId = config.upiId,
            merchantName = config.merchantName,
            amountInr = amountInr,
            bookingRef = bookingRef
        )
    }

    val qrMatrix = remember(upiUri) {
        OwnerPaymentMasterEngine.buildDeterministicQrMatrix(upiUri)
    }

    val customBitmap = remember(config.qrImagePath) {
        val path = config.qrImagePath
        if (!path.isNullOrBlank()) {
            runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
        } else {
            null
        }
    }

    Surface(
        color = MidnightNavy.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, MaxGold.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("merchant_qr_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Crisp White Frame for Company Uploaded QR Image or Deterministic UPI QR
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(2.dp, MaxGold, RoundedCornerShape(12.dp))
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (customBitmap != null) {
                        Image(
                            bitmap = customBitmap.asImageBitmap(),
                            contentDescription = "${config.merchantName} QR",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(102.dp)
                                .testTag("company_uploaded_qr_image")
                        )
                    } else {
                        Canvas(
                            modifier = Modifier
                                .size(102.dp)
                                .testTag("generated_upi_qr_canvas")
                        ) {
                            val cellSize = size.width / 21f
                            qrMatrix.forEachIndexed { r, row ->
                                row.forEachIndexed { c, filled ->
                                    if (filled) {
                                        drawRect(
                                            color = MidnightNavy,
                                            topLeft = Offset(c * cellSize, r * cellSize),
                                            size = Size(cellSize + 0.4f, cellSize + 0.4f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = null,
                            tint = MaxGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (customBitmap != null) {
                                if (isTa) "நிறுவன QR குறியீடு" else "COMPANY MERCHANT QR"
                            } else {
                                if (isTa) "உடனடி UPI QR குறியீடு" else "OFFICIAL UPI QR"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaxGold,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp
                            )
                        )
                    }

                    Text(
                        text = config.merchantName,
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = TextPureWhite,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Surface(
                        color = ElectricCyan.copy(alpha = 0.08f),
                        border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                runCatching {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("UPI ID", config.upiId))
                                }
                                copied = true
                            }
                            .testTag("merchant_upi_id_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = config.upiId,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = if (isTa) "நகலெடு" else "Copy UPI",
                                tint = if (copied) StatusGreen else MaxGold,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Text(
                        text = if (isTa) "முன்பணம்: ₹$amountInr" else "Advance Payable: ₹$amountInr",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaxGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }
            }

            if (showPayButton) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUri)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }
                        onUpiLaunched?.invoke()
                    },
                    border = BorderStroke(1.dp, ElectricCyan),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("pay_via_upi_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Smartphone,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isTa) {
                            "UPI ஆப் மூலம் செலுத்தவும் (₹$amountInr)"
                        } else {
                            "Pay ₹$amountInr via UPI App"
                        },
                        color = ElectricCyan,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
