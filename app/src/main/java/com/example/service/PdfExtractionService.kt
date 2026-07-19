package com.example.service

import android.util.Log
import com.itextpdf.text.pdf.PdfReader
import com.itextpdf.text.pdf.parser.PdfTextExtractor
import java.io.ByteArrayInputStream

object PdfExtractionService {
    private const val TAG = "PdfExtractionService"

    /**
     * Extracts text page-by-page from the given PDF byte array.
     */
    fun extractTextFromPdf(pdfBytes: ByteArray): String {
        val textBuilder = StringBuilder()
        var reader: PdfReader? = null
        try {
            reader = PdfReader(ByteArrayInputStream(pdfBytes))
            val numberOfPages = reader.numberOfPages
            Log.d(TAG, "Extracting text from PDF with $numberOfPages pages.")
            
            for (i in 1..numberOfPages) {
                try {
                    val pageText = PdfTextExtractor.getTextFromPage(reader, i)
                    if (pageText.isNotBlank()) {
                        textBuilder.append("--- Page $i ---\n")
                        textBuilder.append(pageText)
                        textBuilder.append("\n")
                    }
                } catch (pageEx: Exception) {
                    Log.e(TAG, "Error extracting page $i", pageEx)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load PDF bytes into PdfReader", e)
        } finally {
            try {
                reader?.close()
            } catch (closeEx: Exception) {
                Log.e(TAG, "Error closing PdfReader", closeEx)
            }
        }
        return textBuilder.toString()
    }
}
