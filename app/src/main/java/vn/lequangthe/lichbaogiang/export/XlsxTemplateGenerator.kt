package vn.lequangthe.lichbaogiang.export

import android.content.Context
import org.apache.poi.ss.usermodel.FillPatternType
import org.apache.poi.ss.usermodel.HorizontalAlignment
import org.apache.poi.ss.usermodel.IndexedColors
import org.apache.poi.ss.usermodel.VerticalAlignment
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.ByteArrayOutputStream
import java.io.File

object XlsxTemplateGenerator {

    fun taoMauFile(context: Context): File {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val f = File(dir, "Mau_Nhap_LichBaoGiang.xlsx")
        f.writeBytes(buildMauExcel())
        return f
    }

    fun buildMauExcel(): ByteArray {
        val wb = XSSFWorkbook()

        // Header style
        val fontHeader = wb.createFont().apply {
            fontName = "Times New Roman"
            bold = true
            fontHeightInPoints = 11
        }
        val styleHeader = wb.createCellStyle().apply {
            setFont(fontHeader)
            setAlignment(HorizontalAlignment.CENTER)
            setVerticalAlignment(VerticalAlignment.CENTER)
            fillForegroundColor = IndexedColors.LIGHT_GREEN.index
            fillPattern = FillPatternType.SOLID_FOREGROUND
        }

        // --- Sheet 1: TKB ---
        val sheetTkb = wb.createSheet("TKB")
        val r0 = sheetTkb.createRow(0)
        val headersTkb = listOf("Thứ", "Buổi", "Tiết", "Môn học")
        headersTkb.forEachIndexed { i, h ->
            val c = r0.createCell(i)
            c.setCellValue(h)
            c.cellStyle = styleHeader
        }

        // Sample TKB rows
        val sampleTkb = listOf(
            listOf("Thứ Hai", "Sáng", "1", "Tiếng Việt"),
            listOf("Thứ Hai", "Sáng", "2", "Tiếng Việt"),
            listOf("Thứ Hai", "Sáng", "3", "Toán"),
            listOf("Thứ Hai", "Sáng", "4", "Đạo đức"),
            listOf("Thứ Hai", "Chiều", "1", "HĐ Trải nghiệm"),
            listOf("Thứ Hai", "Chiều", "2", "TC Tiếng Việt"),
            listOf("Thứ Ba", "Sáng", "1", "Tiếng Việt"),
            listOf("Thứ Ba", "Sáng", "2", "Tiếng Việt"),
            listOf("Thứ Ba", "Sáng", "3", "Toán"),
            listOf("Thứ Ba", "Sáng", "4", "TNXH"),
        )

        sampleTkb.forEachIndexed { rIdx, row ->
            val r = sheetTkb.createRow(rIdx + 1)
            row.forEachIndexed { cIdx, valStr ->
                val cell = r.createCell(cIdx)
                if (cIdx == 2) cell.setCellValue(valStr.toDouble()) else cell.setCellValue(valStr)
            }
        }

        sheetTkb.setColumnWidth(0, 16 * 256)
        sheetTkb.setColumnWidth(1, 12 * 256)
        sheetTkb.setColumnWidth(2, 10 * 256)
        sheetTkb.setColumnWidth(3, 22 * 256)

        // --- Sheet 2: PPCT ---
        val sheetPpct = wb.createSheet("PPCT")
        val r1 = sheetPpct.createRow(0)
        val headersPpct = listOf("Môn học", "Tiết", "Tên bài dạy", "Ghi chú / Tích hợp")
        headersPpct.forEachIndexed { i, h ->
            val c = r1.createCell(i)
            c.setCellValue(h)
            c.cellStyle = styleHeader
        }

        // Sample PPCT rows
        val samplePpct = listOf(
            listOf("Tiếng Việt", "1", "Bài 1: Cậu học sinh mới (Tiết 1)", "QCN"),
            listOf("Tiếng Việt", "2", "Bài 1: Cậu học sinh mới (Tiết 2)", "ATGT"),
            listOf("Tiếng Việt", "3", "Bài 1: Viết: Ôn chữ hoa A, Ă, Â", ""),
            listOf("Toán", "1", "Bài 1: Ôn tập các số đến 1000 (Tiết 1)", "STEM"),
            listOf("Toán", "2", "Bài 1: Ôn tập các số đến 1000 (Tiết 2)", ""),
            listOf("Đạo đức", "1", "Bài 1: Em yêu quê hương (Tiết 1)", "ĐĐLS"),
            listOf("TNXH", "1", "Bài 1: Họ hàng nội, ngoại (Tiết 1)", "KNS"),
            listOf("HĐ Trải nghiệm", "1", "Chủ đề 1: Lớp học thân yêu", ""),
        )

        samplePpct.forEachIndexed { rIdx, row ->
            val r = sheetPpct.createRow(rIdx + 1)
            row.forEachIndexed { cIdx, valStr ->
                val cell = r.createCell(cIdx)
                if (cIdx == 1) cell.setCellValue(valStr.toDouble()) else cell.setCellValue(valStr)
            }
        }

        sheetPpct.setColumnWidth(0, 20 * 256)
        sheetPpct.setColumnWidth(1, 10 * 256)
        sheetPpct.setColumnWidth(2, 45 * 256)
        sheetPpct.setColumnWidth(3, 25 * 256)

        val out = ByteArrayOutputStream()
        wb.write(out)
        wb.close()
        return out.toByteArray()
    }
}
