package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.content.HadithItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object HadithCardRenderer {

    suspend fun shareHadithCard(context: Context, hadith: HadithItem) {
        val file = withContext(Dispatchers.IO) {
            val bitmap = renderBitmap(context, hadith)
            val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
            val outFile = File(sharedDir, "ywmi_hadith_${hadith.id}.png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            bitmap.recycle()
            outFile
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "${hadith.narrator}\n${hadith.text}\n\n${hadith.source} (${hadith.grade})\n— تطبيق يومي – YWMI"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "مشاركة بطاقة الحديث"))
    }

    private fun renderBitmap(context: Context, hadith: HadithItem): Bitmap {
        val width = 1080
        val height = 1080
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Draw generated emerald & gold background
        val bg = BitmapFactory.decodeResource(context.resources, R.drawable.img_hadith_card_bg)
        if (bg != null) {
            canvas.drawBitmap(bg, null, Rect(0, 0, width, height), Paint(Paint.ANTI_ALIAS_FLAG))
            bg.recycle()
        } else {
            canvas.drawColor(Color.parseColor("#06261E"))
        }

        // Subtle dark veil for ultra crisp text contrast
        val veil = Paint().apply { color = Color.argb(85, 4, 24, 18) }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), veil)

        val goldColor = Color.parseColor("#E3C46C")
        val ivoryColor = Color.parseColor("#FAF6EC")
        val mutedIvory = Color.parseColor("#CFE0DA")

        val amiri: Typeface = ResourcesCompat.getFont(context, R.font.amiri) ?: Typeface.SERIF
        val cairo: Typeface = ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.SANS_SERIF

        // Inner gold border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(140, 227, 196, 108)
            strokeWidth = 3f
        }
        canvas.drawRoundRect(58f, 58f, width - 58f, height - 58f, 36f, 36f, borderPaint)

        // Header title
        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
            textSize = 42f
            typeface = cairo
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("حديث اليوم", width / 2f, 175f, headerPaint)

        // Decorative divider
        val linePaint = Paint().apply {
            color = Color.argb(160, 227, 196, 108)
            strokeWidth = 2f
        }
        canvas.drawLine(width / 2f - 140f, 205f, width / 2f + 140f, 205f, linePaint)

        // Narrator
        val narratorPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedIvory
            textSize = 32f
            typeface = cairo
        }
        val narratorLayout = StaticLayout.Builder
            .obtain(hadith.narrator, 0, hadith.narrator.length, narratorPaint, width - 200)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(6f, 1.15f)
            .build()
        canvas.save()
        canvas.translate(100f, 260f)
        narratorLayout.draw(canvas)
        canvas.restore()

        // Main Hadith text
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ivoryColor
            textSize = 52f
            typeface = amiri
        }
        val hadithLayout = StaticLayout.Builder
            .obtain(hadith.text, 0, hadith.text.length, textPaint, width - 190)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(14f, 1.32f)
            .build()
        val bodyY = 260f + narratorLayout.height + 54f
        canvas.save()
        canvas.translate(95f, bodyY)
        hadithLayout.draw(canvas)
        canvas.restore()

        // Source & grade
        val sourcePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
            textSize = 30f
            typeface = cairo
        }
        val sourceText = "${hadith.source}\nالدرجة: ${hadith.grade}"
        val sourceLayout = StaticLayout.Builder
            .obtain(sourceText, 0, sourceText.length, sourcePaint, width - 200)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(6f, 1.2f)
            .build()
        canvas.save()
        canvas.translate(100f, height - 255f)
        sourceLayout.draw(canvas)
        canvas.restore()

        // Footer watermark
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(210, 227, 196, 108)
            textSize = 28f
            typeface = cairo
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("يومي – YWMI  |  رفيقك إلى الطاعة كل يوم", width / 2f, height - 102f, footerPaint)

        return bitmap
    }
}
