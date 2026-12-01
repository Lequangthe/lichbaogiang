package vn.lequangthe.lichbaogiang.export

import android.content.Context
import org.apache.poi.ss.usermodel.FillPatternType
import org.apache.poi.ss.usermodel.HorizontalAlignment
import org.apache.poi.ss.usermodel.IndexedColors
import org.apache.poi.ss.usermodel.VerticalAlignment
import org.apache.poi.ss.util.CellRangeAddress
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import vn.lequangthe.lichbaogiang.core.LbgGenerator
import vn.lequangthe.lichbaogiang.core.LopSnapshot
import vn.lequangthe.lichbaogiang.core.TuanLbg
import java.io.ByteArrayOutputStream
import java.io.File

object XlsxExporter {

    fun xuatFile(
        context: Context,
        snapshot: LopSnapshot,
        weeks: List<TuanLbg>,
        tenFile: String,
    ): File {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val f = File(dir, tenFile)
        f.writeBytes(build(snapshot, weeks))
        return f
    }

    fun build(snapshot: LopSnapshot, weeks: List<TuanLbg>): ByteArray {
        val wb = XSSFWorkbook()
        val sheet = wb.createSheet("LichBaoGiang")

        // Styles
        val fontTitle = wb.createFont().apply {
            fontName = "Times New Roman"
            bold = true
            fontHeightInPoints = 14
        }
        val fontHeader = wb.createFont().apply {
            fontName = "Times New Roman"
            bold = true
            fontHeightInPoints = 11
        }
        val fontData = wb.createFont().apply {
            fontName = "Times New Roman"
            fontHeightInPoints = 11
        }

        val styleTitle = wb.createCellStyle().apply {
            setFont(fontTitle)
            setAlignment(HorizontalAlignment.CENTER)
            setVerticalAlignment(VerticalAlignment.CENTER)
        }
        val styleHeader = wb.createCellStyle().apply {
            setFont(fontHeader)
            setAlignment(HorizontalAlignment.CENTER)
            setVerticalAlignment(VerticalAlignment.CENTER)
            fillForegroundColor = IndexedColors.GREY_25_PERCENT.index
            fillPattern = FillPatternType.SOLID_FOREGROUND
        }
        val styleCell = wb.createCellStyle().apply {
            setFont(fontData)
            setVerticalAlignment(VerticalAlignment.CENTER)
        }
        val styleCellCenter = wb.createCellStyle().apply {
            setFont(fontData)
            setAlignment(HorizontalAlignment.CENTER)
            setVerticalAlignment(VerticalAlignment.CENTER)
        }

        var rowIdx = 0

        // Title
        val r0 = sheet.createRow(rowIdx++)
        val c0 = r0.createCell(0)
        c0.setCellValue("LỊCH BÁO GIẢNG - LỚP ${snapshot.lop.ten.uppercase()}")
        c0.cellStyle = styleTitle
        sheet.addMergedRegion(CellRangeAddress(0, 0, 0, 6))

        val r1 = sheet.createRow(rowIdx++)
        val c1 = r1.createCell(0)
        c1.setCellValue("${snapshot.caiDat.tenTruong} • Năm học ${snapshot.caiDat.namHoc}")
        c1.cellStyle = styleCellCenter
        sheet.addMergedRegion(CellRangeAddress(1, 1, 0, 6))

        rowIdx++ // blank row

        for (tuan in weeks) {
            // Week Header
            val rwHeader = sheet.createRow(rowIdx++)
            val cw = rwHeader.createCell(0)
            cw.setCellValue("TUẦN ${tuan.soTuan} (${LbgGenerator.khoangThoiGian(tuan.batDau, tuan.ketThuc)})")
            cw.cellStyle = styleHeader
            sheet.addMergedRegion(CellRangeAddress(rowIdx - 1, rowIdx - 1, 0, 6))

            // Column Titles
            val rCols = sheet.createRow(rowIdx++)
            val headers = listOf("Thứ", "Buổi", "Tiết", "Môn học", "PPCT", "Tên bài dạy", "Ghi chú")
            headers.forEachIndexed { i, h ->
                val cell = rCols.createCell(i)
                cell.setCellValue(h)
                cell.cellStyle = styleHeader
            }

            if (tuan.nghi) {
                val rNghi = sheet.createRow(rowIdx++)
                val cNghi = rNghi.createCell(0)
                cNghi.setCellValue("TUẦN NGHĨ (TẾT, LỄ)")
                cNghi.cellStyle = styleCellCenter
                sheet.addMergedRegion(CellRangeAddress(rowIdx - 1, rowIdx - 1, 0, 6))
            } else {
                for (d in tuan.dong) {
                    val rData = sheet.createRow(rowIdx++)

                    val cThu = rData.createCell(0)
                    cThu.setCellValue(LbgGenerator.TEN_THU.getOrElse(d.thu) { "" })
                    cThu.cellStyle = styleCellCenter

                    val cBuoi = rData.createCell(1)
                    cBuoi.setCellValue(LbgGenerator.TEN_BUOI.getOrElse(d.buoi) { "" })
                    cBuoi.cellStyle = styleCellCenter

                    val cTiet = rData.createCell(2)
                    cTiet.setCellValue(if (d.tiet > 0) d.tiet.toDouble() else 0.0)
                    cTiet.cellStyle = styleCellCenter

                    val cMon = rData.createCell(3)
                    cMon.setCellValue(d.tenMon)
                    cMon.cellStyle = styleCell

                    val cPpct = rData.createCell(4)
                    cPpct.setCellValue(if (d.ppct > 0) d.ppct.toDouble() else 0.0)
                    cPpct.cellStyle = styleCellCenter

                    val cBai = rData.createCell(5)
                    cBai.setCellValue(d.tenBai)
                    cBai.cellStyle = styleCell

                    val cGhiChu = rData.createCell(6)
                    cGhiChu.setCellValue(d.ghiChu)
                    cGhiChu.cellStyle = styleCell
                }
            }
            rowIdx++ // spacing between weeks
        }

        // Set column widths (avoiding java.awt.font.FontRenderContext on Android)
        sheet.setColumnWidth(0, 16 * 256)
        sheet.setColumnWidth(1, 10 * 256)
        sheet.setColumnWidth(2, 8 * 256)
        sheet.setColumnWidth(3, 18 * 256)
        sheet.setColumnWidth(4, 8 * 256)
        sheet.setColumnWidth(5, 40 * 256)
        sheet.setColumnWidth(6, 22 * 256)

        val out = ByteArrayOutputStream()
        wb.write(out)
        wb.close()
        return out.toByteArray()
    }
}
