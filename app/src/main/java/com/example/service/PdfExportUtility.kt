package com.example.service

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import com.example.data.Holding
import com.example.ui.PortfolioSummary
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfExportUtility {

    /**
     * Exports the portfolio summary, holdings table, and AI-generated advisory report into a downloadable PDF document.
     */
    fun exportToPdf(
        context: Context,
        portfolioSummary: PortfolioSummary,
        holdings: List<Holding>,
        aiAdvisoryText: String?,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        try {
            val pdfDocument = PdfDocument()
            val paint = Paint()
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT)
            val currentDateStr = dateFormat.format(Date())

            // Page Dimensions (A4 standard: 595 x 842 postscript points)
            val pageWidth = 595
            val pageHeight = 842

            // ================= PAGE 1: PORTFOLIO SUMMARY & HOLDINGS =================
            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            var page = pdfDocument.startPage(pageInfo)
            var canvas = page.canvas

            var yPosition = 40f

            // 1. Draw PDF Header
            paint.color = 0xFF0D1B2A.toInt() // Dark Slate/Navy
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 18f
            canvas.drawText("TREVAL STOCK ANALYSER - WEALTH REPORT", 40f, yPosition, paint)
            yPosition += 20f

            paint.color = 0xFF555555.toInt()
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.textSize = 9f
            canvas.drawText("AIB-AXYS Research & Nairobi Securities Exchange (NSE) Advisory", 40f, yPosition, paint)
            yPosition += 12f
            canvas.drawText("Generated on: $currentDateStr", 40f, yPosition, paint)

            yPosition += 15f
            // Horizontal divider line
            paint.color = 0xFFCCCCCC.toInt()
            paint.strokeWidth = 1f
            canvas.drawLine(40f, yPosition, (pageWidth - 40).toFloat(), yPosition, paint)
            yPosition += 25f

            // 2. Portfolio Valuation Summary Box
            paint.color = 0xFFF4F6F9.toInt() // light gray box
            canvas.drawRect(40f, yPosition, (pageWidth - 40).toFloat(), yPosition + 70f, paint)

            paint.color = 0xFF0D1B2A.toInt()
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 11f
            canvas.drawText("PORTFOLIO VALUATION SUMMARY", 50f, yPosition + 20f, paint)

            paint.color = 0xFF333333.toInt()
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.textSize = 9f
            canvas.drawText("Total Valuation:", 50f, yPosition + 40f, paint)
            canvas.drawText("Total Cost Basis:", 220f, yPosition + 40f, paint)
            canvas.drawText("Net Profit / Loss:", 390f, yPosition + 40f, paint)

            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 11f
            paint.color = 0xFF2A9D8F.toInt() // Emerald teal for totals
            canvas.drawText("KES ${String.format(Locale.ROOT, "%,.2f", portfolioSummary.totalValue)}", 50f, yPosition + 55f, paint)
            paint.color = 0xFF333333.toInt()
            canvas.drawText("KES ${String.format(Locale.ROOT, "%,.2f", portfolioSummary.totalCost)}", 220f, yPosition + 55f, paint)

            if (portfolioSummary.totalPl >= 0) {
                paint.color = 0xFF2B9348.toInt() // gains green
                canvas.drawText("+KES ${String.format(Locale.ROOT, "%,.2f", portfolioSummary.totalPl)} (${String.format(Locale.ROOT, "%.2f%%", portfolioSummary.plPercentage)})", 390f, yPosition + 55f, paint)
            } else {
                paint.color = 0xFFD90429.toInt() // losses red
                canvas.drawText("KES ${String.format(Locale.ROOT, "%,.2f", portfolioSummary.totalPl)} (${String.format(Locale.ROOT, "%.2f%%", portfolioSummary.plPercentage)})", 390f, yPosition + 55f, paint)
            }

            yPosition += 95f

            // 3. Holdings Table Title
            paint.color = 0xFF0D1B2A.toInt()
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 12f
            canvas.drawText("EQUITY HOLDINGS ASSET DISTRIBUTION", 40f, yPosition, paint)
            yPosition += 15f

            // 4. Holdings Table Headers
            paint.color = 0xFFE2E8F0.toInt() // Light Slate background for header row
            canvas.drawRect(40f, yPosition, (pageWidth - 40).toFloat(), yPosition + 18f, paint)

            paint.color = 0xFF0D1B2A.toInt()
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 8.5f
            
            canvas.drawText("Ticker", 45f, yPosition + 12f, paint)
            canvas.drawText("Volume (Shares)", 110f, yPosition + 12f, paint)
            canvas.drawText("Avg Cost (KES)", 200f, yPosition + 12f, paint)
            canvas.drawText("Current Price (KES)", 300f, yPosition + 12f, paint)
            canvas.drawText("Market Value (KES)", 400f, yPosition + 12f, paint)
            canvas.drawText("Weight", 510f, yPosition + 12f, paint)

            yPosition += 18f

            // 5. Holdings Table Rows
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.textSize = 8.5f

            var isAlternativeRow = false
            for (h in holdings) {
                // Alternating row background for clean typography
                if (isAlternativeRow) {
                    paint.color = 0xFFF8FAFC.toInt()
                    canvas.drawRect(40f, yPosition, (pageWidth - 40).toFloat(), yPosition + 16f, paint)
                }
                isAlternativeRow = !isAlternativeRow

                paint.color = 0xFF333333.toInt()
                canvas.drawText(h.ticker, 45f, yPosition + 11f, paint)
                canvas.drawText(String.format(Locale.ROOT, "%,d", h.quantity), 110f, yPosition + 11f, paint)
                canvas.drawText(String.format(Locale.ROOT, "%,.2f", h.averagePrice), 200f, yPosition + 11f, paint)
                canvas.drawText(String.format(Locale.ROOT, "%,.2f", h.currentPrice), 300f, yPosition + 11f, paint)
                canvas.drawText(String.format(Locale.ROOT, "%,.2f", h.marketValue), 400f, yPosition + 11f, paint)

                val weight = if (portfolioSummary.totalValue > 0) (h.marketValue / portfolioSummary.totalValue) * 100.0 else 0.0
                canvas.drawText(String.format(Locale.ROOT, "%.1f%%", weight), 510f, yPosition + 11f, paint)

                yPosition += 16f

                // Safety: Avoid drawing table over page margin
                if (yPosition > pageHeight - 80f) {
                    // Draw Footer on current page
                    drawFooter(canvas, pageWidth, pageHeight, pageNumber)
                    pdfDocument.finishPage(page)
                    
                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    page = pdfDocument.startPage(pageInfo)
                    canvas = page.canvas
                    yPosition = 50f
                    
                    // Re-draw small header on page overflow
                    paint.color = 0xFF0D1B2A.toInt()
                    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    paint.textSize = 10f
                    canvas.drawText("HOLDINGS ASSET DISTRIBUTION (CONTINUED)", 40f, yPosition, paint)
                    yPosition += 15f
                }
            }

            // Draw Footer on Page 1
            drawFooter(canvas, pageWidth, pageHeight, pageNumber)
            pdfDocument.finishPage(page)

            // ================= PAGE 2 (and subsequent): AI INVESTMENT ADVISORY REPORT =================
            if (!aiAdvisoryText.isNullOrBlank()) {
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                yPosition = 50f

                // Header
                paint.color = 0xFF0D1B2A.toInt()
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.textSize = 14f
                canvas.drawText("AI PORTFOLIO INVESTMENT ADVISORY & STRATEGY", 40f, yPosition, paint)
                yPosition += 15f
                paint.color = 0xFFCCCCCC.toInt()
                paint.strokeWidth = 1f
                canvas.drawLine(40f, yPosition, (pageWidth - 40).toFloat(), yPosition, paint)
                yPosition += 25f

                // Prepare lines & paragraph wrapping
                paint.color = 0xFF222222.toInt()
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                paint.textSize = 10f

                val lines = aiAdvisoryText.split("\n")
                val textBoundsWidth = pageWidth - 80f // 40 margin on both sides

                for (rawLine in lines) {
                    val trimmed = rawLine.trim()
                    if (trimmed.isEmpty()) {
                        yPosition += 10f
                        continue
                    }

                    // Format headings or bullet points differently
                    when {
                        trimmed.startsWith("# ") -> {
                            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                            paint.textSize = 13f
                            paint.color = 0xFF0D1B2A.toInt()
                            yPosition += 10f
                            canvas.drawText(trimmed.substring(2), 40f, yPosition, paint)
                            yPosition += 18f
                        }
                        trimmed.startsWith("## ") -> {
                            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                            paint.textSize = 11f
                            paint.color = 0xFF0D1B2A.toInt()
                            yPosition += 8f
                            canvas.drawText(trimmed.substring(3), 40f, yPosition, paint)
                            yPosition += 16f
                        }
                        trimmed.startsWith("### ") || trimmed.startsWith("#### ") -> {
                            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                            paint.textSize = 10f
                            paint.color = 0xFF0D1B2A.toInt()
                            yPosition += 6f
                            val cleanHeading = if (trimmed.startsWith("### ")) trimmed.substring(4) else trimmed.substring(5)
                            canvas.drawText(cleanHeading, 40f, yPosition, paint)
                            yPosition += 14f
                        }
                        else -> {
                            // Standard body paragraph
                            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                            paint.textSize = 9.5f
                            paint.color = 0xFF333333.toInt()

                            val wrappedLines = wrapText(trimmed.replace("**", ""), paint, textBoundsWidth)
                            for (wl in wrappedLines) {
                                if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
                                    // Bullet point
                                    canvas.drawCircle(45f, yPosition - 3f, 2f, paint)
                                    canvas.drawText(wl.removePrefix("- ").removePrefix("* "), 55f, yPosition, paint)
                                } else {
                                    canvas.drawText(wl, 40f, yPosition, paint)
                                }
                                yPosition += 14f

                                // Safe Pagination
                                if (yPosition > pageHeight - 65f) {
                                    drawFooter(canvas, pageWidth, pageHeight, pageNumber)
                                    pdfDocument.finishPage(page)

                                    pageNumber++
                                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                                    page = pdfDocument.startPage(pageInfo)
                                    canvas = page.canvas
                                    yPosition = 50f

                                    // Restore paint states
                                    paint.color = 0xFF333333.toInt()
                                    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                                    paint.textSize = 9.5f
                                }
                            }
                        }
                    }
                }
                drawFooter(canvas, pageWidth, pageHeight, pageNumber)
                pdfDocument.finishPage(page)
            }

            // Save PDF to Public Downloads Folder via MediaStore on Android Q+, legacy files on older.
            val fileName = "AIB_AXYS_Wealth_Report_${System.currentTimeMillis() / 1000}.pdf"
            var savedPath = ""

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }

                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { os ->
                        pdfDocument.writeTo(os)
                    }
                    savedPath = "Downloads/$fileName"
                } else {
                    throw Exception("Failed to insert PDF record in MediaStore.")
                }
            } else {
                // Fallback for older devices/simulators: save directly in standard Downloads directory
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                
                val file = File(downloadsDir, fileName)
                FileOutputStream(file).use { os ->
                    pdfDocument.writeTo(os)
                }
                savedPath = file.absolutePath
            }

            pdfDocument.close()
            onSuccess(savedPath)

        } catch (e: Exception) {
            onFailure(e)
        }
    }

    private fun drawFooter(canvas: Canvas, pageWidth: Int, pageHeight: Int, pageNum: Int) {
        val paint = Paint().apply {
            color = 0xFFAAAAAA.toInt()
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawLine(40f, pageHeight - 40f, (pageWidth - 40).toFloat(), pageHeight - 40f, paint)
        canvas.drawText("AIB-AXYS Smart Wealth Advisor Report. For private research records only.", 40f, pageHeight - 25f, paint)
        canvas.drawText("Page $pageNum", (pageWidth - 75).toFloat(), pageHeight - 25f, paint)
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = ""

        for (word in words) {
            val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
            val width = paint.measureText(testLine)
            if (width > maxWidth) {
                if (currentLine.isNotEmpty()) {
                    lines.add(currentLine)
                }
                currentLine = word
            } else {
                currentLine = testLine
            }
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine)
        }
        return lines
    }
}
