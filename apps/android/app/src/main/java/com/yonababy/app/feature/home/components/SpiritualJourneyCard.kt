package com.yonababy.app.feature.home.components

import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.R
import com.yonababy.app.ui.FuchsiaWash
import com.yonababy.core.designsystem.color.Fuchsia
import com.yonababy.core.designsystem.color.SpiritInk
import com.yonababy.core.designsystem.color.SpiritLilac
import com.yonababy.core.designsystem.color.SpiritMuted
import com.yonababy.core.designsystem.color.SpiritRose
import com.yonababy.core.designsystem.color.SpiritRoseWash
import com.yonababy.core.designsystem.color.SpiritSageWash
private val CardShape = RoundedCornerShape(24.dp)
@Composable
fun SpiritualJourneyCard(
    onClick: () -> Unit,
    onDailyReadingsClick: () -> Unit,
    onPrayersClick: () -> Unit,
    onPersonalContentClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, FuchsiaWash, CardShape)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(28.dp),


        colors = CardDefaults.cardColors(
            containerColor = FuchsiaWash
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.1.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(SpiritRoseWash)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector =ImageVector.vectorResource(R.drawable.ic_lotus),
                            contentDescription = null,
                            tint = SpiritRose,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.spiritual_journey),
                            color = SpiritRose,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Text(
                        text = stringResource(R.string.take_little_time_yourself_baby_today),
                        color = SpiritInk,
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = stringResource(R.string.begin_todays_journey),
                        color = SpiritMuted,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Image(
                    painter = painterResource(R.drawable.manevi_yolculuk),
                    contentDescription = stringResource(R.string.illustration_spiritual_journey),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .weight(0.78f)
                        .height(148.dp)
                        .clip(RoundedCornerShape(24.dp)),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpiritualShortcut(
                    modifier = Modifier.weight(1f),
                    title = "Günlük\nokumalar",
                    background = SpiritRoseWash,
                    onClick = onDailyReadingsClick
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_book),
                        contentDescription = null,
                        tint = SpiritRose,
                        modifier = Modifier.size(28.dp)
                    )
                }

                SpiritualShortcut(
                    modifier = Modifier.weight(1f),
                    title = "Dua ve\nniyetler",
                    background = SpiritSageWash,
                    onClick = onPrayersClick
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_filiz),
                        contentDescription = null,
                        tint = com.yonababy.app.ui.Sage,
                        modifier = Modifier.size(28.dp)
                    )
                }

                SpiritualShortcut(
                    modifier = Modifier.weight(1f),
                    title = "Sana özel\niçerikler",
                    background = SpiritLilac,
                    onClick = onPersonalContentClick
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_heart),
                        contentDescription = null,
                        tint = com.yonababy.app.ui.Spiritual,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(SpiritRose)
                        .clickable(onClick = onClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_right),
                        contentDescription = stringResource(R.string.begin_todays_journey),
                        tint = Color.White,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpiritualShortcut(
    modifier: Modifier = Modifier,
    title: String,
    background: Color,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = title.replace("\n", " ")
            }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(background),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }

        Text(
            text = title,
            color = SpiritInk,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}
