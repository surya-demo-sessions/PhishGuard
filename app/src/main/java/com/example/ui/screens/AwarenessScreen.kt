package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AwarenessContent
import com.example.data.AwarenessTopic
import com.example.ui.components.CyberCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberNavyBg
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.RiskHigh
import com.example.ui.theme.RiskHighBg
import com.example.ui.theme.RiskLow
import com.example.ui.theme.RiskLowBg
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun AwarenessScreen(
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Guides, 1 = Quiz
  var expandedTopicId by rememberSaveable { mutableStateOf<String?>(AwarenessContent.topics.first().id) }

  var questionIndex by rememberSaveable { mutableIntStateOf(0) }
  var selectedOption by rememberSaveable { mutableStateOf<Int?>(null) }
  var quizScore by rememberSaveable { mutableIntStateOf(0) }
  var quizFinished by rememberSaveable { mutableStateOf(false) }

  val previewPainter =
    if (LocalInspectionMode.current) painterResource(R.drawable.img_awareness_banner_1798285075613)
    else null

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Awareness Centre",
            style = MaterialTheme.typography.titleLarge,
            color = CyberTextPrimary,
          )
          Text(
            text = "Learn to spot phishing & test your instincts",
            style = MaterialTheme.typography.bodySmall,
            color = CyberTextSecondary,
          )
        }
        IconButton(onClick = onOpenSettings) {
          Icon(
            imageVector = Icons.Outlined.Settings,
            contentDescription = "Settings",
            tint = CyberTextSecondary,
          )
        }
      }
    }

    // Banner Artwork
    item {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .aspectRatio(16f / 7.5f)
            .clip(RoundedCornerShape(20.dp))
            .background(CyberSurface),
      ) {
        AsyncImage(
          model = R.drawable.img_awareness_banner_1798285075613,
          contentDescription = "Cybersecurity awareness illustration",
          placeholder = previewPainter,
          error = previewPainter,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(listOf(Color.Transparent, CyberNavyBg.copy(alpha = 0.85f)))
              )
        )
        Text(
          text = "Human awareness is your strongest firewall.",
          style = MaterialTheme.typography.titleMedium,
          color = CyberTextPrimary,
          modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
        )
      }
    }

    // Guides / Quiz TabRow
    item {
      Surface(shape = RoundedCornerShape(14.dp), color = CyberSurfaceElevated) {
        TabRow(
          selectedTabIndex = selectedMode,
          containerColor = Color.Transparent,
          contentColor = ElectricBlue,
          indicator = { tabPositions ->
            TabRowDefaults.SecondaryIndicator(
              modifier = Modifier.tabIndicatorOffset(tabPositions[selectedMode]),
              color = ElectricBlue,
            )
          },
          divider = {},
        ) {
          Tab(
            selected = selectedMode == 0,
            onClick = { selectedMode = 0 },
            text = { Text("Safety Guides (8)") },
            modifier = Modifier.testTag("tab_guides"),
          )
          Tab(
            selected = selectedMode == 1,
            onClick = { selectedMode = 1 },
            text = { Text("Interactive Quiz") },
            modifier = Modifier.testTag("tab_quiz"),
          )
        }
      }
    }

    if (selectedMode == 0) {
      items(AwarenessContent.topics, key = { it.id }) { topic ->
        TopicExpandCard(
          topic = topic,
          expanded = expandedTopicId == topic.id,
          onToggle = { expandedTopicId = if (expandedTopicId == topic.id) null else topic.id },
        )
      }
    } else {
      item {
        val questions = AwarenessContent.quizQuestions
        if (quizFinished) {
          CyberCard(borderColor = ElectricBlue.copy(alpha = 0.45f)) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(22.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = RiskLow,
                modifier = Modifier.size(48.dp),
              )
              Text(
                text = "Quiz Complete!",
                style = MaterialTheme.typography.headlineMedium,
                color = CyberTextPrimary,
              )
              Text(
                text = "$quizScore / ${questions.size}",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                color = ElectricBlue,
              )
              Text(
                text =
                  when {
                    quizScore >= 7 -> "Sharp cybersecurity instincts! You spotted nearly every trap."
                    quizScore >= 5 -> "Solid foundation — review the safety guides for the ones you missed."
                    else -> "Great practice run! Read the Safety Guides tab and try again."
                  },
                style = MaterialTheme.typography.bodyMedium,
                color = CyberTextSecondary,
              )
              Button(
                onClick = {
                  questionIndex = 0
                  selectedOption = null
                  quizScore = 0
                  quizFinished = false
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("retry_quiz_button"),
                shape = RoundedCornerShape(14.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = ElectricBlue,
                    contentColor = CyberNavyBg,
                  ),
              ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Retake Quiz")
              }
            }
          }
        } else {
          val q = questions[questionIndex]
          CyberCard {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "QUESTION ${questionIndex + 1} OF ${questions.size}",
                  style = MaterialTheme.typography.labelSmall,
                  color = ElectricBlue,
                )
                Text(
                  text = "Score: $quizScore",
                  style = MaterialTheme.typography.labelSmall,
                  color = RiskLow,
                )
              }
              Text(
                text = q.question,
                style = MaterialTheme.typography.titleMedium,
                color = CyberTextPrimary,
              )
              q.options.forEachIndexed { idx, option ->
                val isSelected = selectedOption == idx
                val isCorrect = idx == q.correctIndex
                val answered = selectedOption != null
                val borderCol =
                  when {
                    answered && isCorrect -> RiskLow
                    answered && isSelected && !isCorrect -> RiskHigh
                    else -> CyberBorder
                  }
                val bgCol =
                  when {
                    answered && isCorrect -> RiskLowBg
                    answered && isSelected && !isCorrect -> RiskHighBg
                    else -> CyberSurfaceElevated
                  }
                Surface(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(12.dp))
                      .clickable(enabled = !answered) {
                        selectedOption = idx
                        if (idx == q.correctIndex) quizScore += 1
                      }
                      .testTag("quiz_option_$idx"),
                  shape = RoundedCornerShape(12.dp),
                  color = bgCol,
                  border = BorderStroke(1.dp, borderCol),
                ) {
                  Text(
                    text = option,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CyberTextPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                  )
                }
              }

              if (selectedOption != null) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = CyberNavyBg.copy(alpha = 0.8f),
                  border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.35f)),
                ) {
                  Text(
                    text = q.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = CyberTextSecondary,
                    modifier = Modifier.padding(12.dp),
                  )
                }
                Button(
                  onClick = {
                    if (questionIndex + 1 < questions.size) {
                      questionIndex += 1
                      selectedOption = null
                    } else {
                      quizFinished = true
                    }
                  },
                  modifier = Modifier.fillMaxWidth().height(48.dp).testTag("quiz_next_button"),
                  shape = RoundedCornerShape(12.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = ElectricBlue,
                      contentColor = CyberNavyBg,
                    ),
                ) {
                  Text(if (questionIndex + 1 < questions.size) "Next Question" else "View Score")
                }
              }
            }
          }
        }
      }
    }

    item {
      SectionHeader(title = "Golden Rule")
      CyberCard {
        Text(
          text = "Stop • Check the real domain • Never share OTPs or PINs • Verify inside official apps.",
          style = MaterialTheme.typography.bodyMedium,
          color = ElectricBlue,
          modifier = Modifier.padding(14.dp),
        )
      }
      Spacer(Modifier.height(6.dp))
    }
  }
}

@Composable
private fun TopicExpandCard(topic: AwarenessTopic, expanded: Boolean, onToggle: () -> Unit) {
  CyberCard(borderColor = if (expanded) ElectricBlue.copy(alpha = 0.45f) else CyberBorder) {
    Column(modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(38.dp).clip(CircleShape).background(ElectricBlue.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = topicIcon(topic.iconKey),
            contentDescription = null,
            tint = ElectricBlue,
            modifier = Modifier.size(20.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(text = topic.title, style = MaterialTheme.typography.titleMedium, color = CyberTextPrimary)
          Text(text = topic.subtitle, style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
        }
        Icon(
          imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
          contentDescription = if (expanded) "Collapse" else "Expand",
          tint = CyberTextSecondary,
        )
      }
      AnimatedVisibility(visible = expanded) {
        Column(
          modifier = Modifier.padding(top = 12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = topic.summary,
            style = MaterialTheme.typography.bodySmall,
            color = CyberTextPrimary,
          )
          topic.keyTips.forEach { tip ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Box(
                modifier =
                  Modifier.padding(top = 6.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(ElectricBlue)
              )
              Text(text = tip, style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
            }
          }
        }
      }
    }
  }
}

private fun topicIcon(key: String): ImageVector =
  when (key) {
    "shield" -> Icons.Outlined.Shield
    "radar" -> Icons.Outlined.Radar
    "link" -> Icons.Outlined.Link
    "mail" -> Icons.Outlined.MailOutline
    "key" -> Icons.Outlined.VpnKey
    "lock" -> Icons.Outlined.Lock
    "globe" -> Icons.Outlined.Language
    else -> Icons.Outlined.WarningAmber
  }
