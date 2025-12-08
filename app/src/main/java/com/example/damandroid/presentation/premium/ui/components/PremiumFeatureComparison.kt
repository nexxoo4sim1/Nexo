package com.example.damandroid.presentation.premium.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Tableau de comparaison des features entre les plans
 * Design professionnel type SaaS
 */
@Composable
fun PremiumFeatureComparison(
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "Compare Plans",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(bottom = 20.dp)
            )
            
            // Features list
            val features = listOf(
                FeatureItem("Activities per month", listOf("1", "5", "10", "∞")),
                FeatureItem("Unlimited Activities", listOf("✗", "✗", "✗", "✓")),
                FeatureItem("Advanced Analytics", listOf("✗", "✓", "✓", "✓")),
                FeatureItem("Priority Support", listOf("✗", "✗", "✓", "✓")),
                FeatureItem("Custom Branding", listOf("✗", "✗", "✓", "✓")),
                FeatureItem("Featured Listing", listOf("✗", "✗", "✓", "✓")),
                FeatureItem("White Label Solution", listOf("✗", "✗", "✗", "✓")),
                FeatureItem("Export Reports", listOf("✗", "✗", "✓", "✓"))
            )
            
            features.forEach { feature ->
                FeatureComparisonRow(
                    featureName = feature.name,
                    values = feature.values,
                    modifier = Modifier.fillMaxWidth()
                )
                if (feature != features.last()) {
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }
    }
}

data class FeatureItem(
    val name: String,
    val values: List<String> // [FREE, NORMAL, GOLD, PLATINUM]
)

@Composable
private fun FeatureComparisonRow(
    featureName: String,
    values: List<String>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = featureName,
            fontSize = 14.sp,
            color = Color.White,
            modifier = Modifier.weight(1f)
        )
        
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            values.forEachIndexed { index, value ->
                val color = when (index) {
                    0 -> Color(0xFF9E9E9E) // FREE - Gray
                    1 -> Color(0xFF2196F3) // NORMAL - Blue
                    2 -> Color(0xFFFFD700) // GOLD - Gold
                    3 -> Color(0xFF9C27B0) // PLATINUM - Purple
                    else -> Color.White
                }
                
                Box(
                    modifier = Modifier
                        .width(50.dp)
                        .height(30.dp)
                        .background(
                            color.copy(alpha = 0.2f),
                            RoundedCornerShape(8.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = value,
                        fontSize = 14.sp,
                        fontWeight = if (value == "✓") FontWeight.Bold else FontWeight.Normal,
                        color = if (value == "✓") Color(0xFF4CAF50) else color
                    )
                }
            }
        }
    }
}

