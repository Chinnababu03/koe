package com.ringdo.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.ringdo.app.data.local.AppDatabase
import com.ringdo.app.presentation.fakecall.FakeCallActivity
import com.ringdo.app.presentation.theme.BentoCoral
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.firstOrNull

class FakeCallWidget : GlanceAppWidget() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun database(): AppDatabase
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val preset = try {
            val entryPoint = EntryPointAccessors.fromApplication(
                context.applicationContext,
                WidgetEntryPoint::class.java
            )
            entryPoint.database().fakeCallPresetDao().getRecent().firstOrNull()?.firstOrNull()
        } catch (_: Exception) {
            null
        }

        val callerName = preset?.callerName ?: "Mom"

        provideContent {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(BentoCoral))
                    .clickable {
                        val intent = Intent(context, FakeCallActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            putExtra("is_fake", true)
                            putExtra("caller_name", callerName)
                            putExtra("phone_number", preset?.phoneNumber ?: "")
                            putExtra("caller_photo_uri", preset?.callerPhotoUri)
                            putExtra("script_text", preset?.scriptText ?: "")
                            putExtra("from_widget", true)
                        }
                        context.startActivity(intent)
                    }
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "📞 Call\n$callerName",
                    style = TextStyle(
                        color = ColorProvider(androidx.compose.ui.graphics.Color.White)
                    )
                )
            }
        }
    }
}

class FakeCallWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FakeCallWidget()
}
