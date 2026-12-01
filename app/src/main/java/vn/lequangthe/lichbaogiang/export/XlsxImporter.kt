package vn.lequangthe.lichbaogiang.export

import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.ss.usermodel.Sheet
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import vn.lequangthe.lichbaogiang.data.Khoi
import vn.lequangthe.lichbaogiang.data.LbgDao
import vn.lequangthe.lichbaogiang.data.Lop
import vn.lequangthe.lichbaogiang.data.Mon
import vn.lequangthe.lichbaogiang.data.PpctTiet
import vn.lequangthe.lichbaogiang.data.TkbSlot
import java.io.InputStream

object XlsxImporter {

    val THU_MAP = mapOf(
        "thứ hai" to 2, "2" to 2,
        "thứ ba" to 3, "3" to 3,
        "thứ tư" to 4, "4" to 4,
        "thứ năm" to 5, "5" to 5,
        "thứ sáu" to 6, "6" to 6,
        "thứ bảy" to 7, "7" to 7,
    )

    suspend fun nhapExcel(stream: InputStream, tenFile: String, dao: LbgDao): Long {
        val wb = XSSFWorkbook(stream)

        var sheetTkb: Sheet? = null
        var sheetPpct: Sheet? = null

        for (i in 0 until wb.numberOfSheets) {
            val name = wb.getSheetName(i).trim()
            if (name.equals("TKB", ignoreCase = true) || name.contains("thời khóa biểu", ignoreCase = true)) {
                sheetTkb = wb.getSheetAt(i)
            }
            if (name.equals("PPCT", ignoreCase = true) || name.contains("phân phối", ignoreCase = true)) {
                sheetPpct = wb.getSheetAt(i)
            }
        }

        if (sheetPpct == null && wb.numberOfSheets > 0) {
            sheetPpct = wb.getSheetAt(0)
        }
        if (sheetTkb == null && wb.numberOfSheets > 1) {
            sheetTkb = wb.getSheetAt(1)
        }

        // Tên lớp lấy từ tên file (VD: LBG_3A8.xlsx -> 3A8, Mau_3A5 -> 3A5)
        val tenLopCore = Regex("([1-5][A-Z]\\d*)", RegexOption.IGNORE_CASE).find(tenFile)?.value?.uppercase()
            ?: "Lớp ${tenFile.replace(".xlsx", "").take(10)}"

        val khoiNum = tenLopCore.firstOrNull { it.isDigit() }?.digitToInt() ?: 3
        val tenKhoi = "Khối $khoiNum"

        val dsKhoi = dao.khoi()
        var khoi = dsKhoi.firstOrNull { it.ten.equals(tenKhoi, ignoreCase = true) }
        if (khoi == null) {
            val kId = dao.themKhoi(Khoi(ten = tenKhoi, thuTu = khoiNum))
            khoi = Khoi(id = kId, ten = tenKhoi, thuTu = khoiNum)
        }

        val lopMoi = Lop(khoiId = khoi.id, ten = tenLopCore, gvcn = "")
        val lopId = dao.themLop(lopMoi)

        // Read PPCT
        val ppctMap = LinkedHashMap<String, ArrayList<PpctTiet>>()
        val listMonOrder = ArrayList<String>()

        if (sheetPpct != null) {
            for (rIdx in 1..sheetPpct.lastRowNum) {
                val row = sheetPpct.getRow(rIdx) ?: continue
                val monName = docCellStr(row.getCell(0)).trim()
                if (monName.isBlank() || monName.equals("Môn học", ignoreCase = true)) continue

                val tietNum = docCellInt(row.getCell(1))
                val tenBai = docCellStr(row.getCell(2)).trim()
                val ghiChu = docCellStr(row.getCell(3)).trim()

                if (!ppctMap.containsKey(monName)) {
                    ppctMap[monName] = ArrayList()
                    listMonOrder += monName
                }
                val ds = ppctMap.getValue(monName)
                val tVal = if (tietNum > 0) tietNum else ds.size + 1
                ds += PpctTiet(monId = 0, tiet = tVal, tenBai = tenBai, ghiChu = ghiChu)
            }
        }

        // Insert Mon & PPCT
        val dsMon = listMonOrder.mapIndexed { i, name ->
            Mon(lopId = lopId, ten = name, laBoMon = false, thuTu = i)
        }
        val idsMon = if (dsMon.isNotEmpty()) dao.themMon(dsMon) else emptyList()
        val monIdMap = listMonOrder.mapIndexed { i, name -> name to idsMon[i] }.toMap()

        val allPpct = ArrayList<PpctTiet>()
        for ((monName, rows) in ppctMap) {
            val mId = monIdMap[monName] ?: continue
            for (p in rows) {
                allPpct += p.copy(monId = mId)
            }
        }
        allPpct.chunked(300).forEach { dao.themPpct(it) }

        // Read TKB
        if (sheetTkb != null) {
            val slots = ArrayList<TkbSlot>()
            for (rIdx in 1..sheetTkb.lastRowNum) {
                val row = sheetTkb.getRow(rIdx) ?: continue
                val thuStr = docCellStr(row.getCell(0)).trim().lowercase()
                val thu = THU_MAP[thuStr] ?: continue
                val buoiStr = docCellStr(row.getCell(1)).trim()
                val buoi = if (buoiStr.contains("chiều", ignoreCase = true) || buoiStr == "1") 1 else 0
                val tiet = docCellInt(row.getCell(2)).coerceIn(1, 4)
                val monName = docCellStr(row.getCell(3)).trim()
                val mId = monIdMap[monName] ?: continue

                slots += TkbSlot(lopId = lopId, thu = thu, buoi = buoi, tiet = tiet, monId = mId)
            }
            slots.chunked(300).forEach { dao.themTkb(it) }
        }

        wb.close()
        return lopId
    }

    private fun docCellStr(cell: org.apache.poi.ss.usermodel.Cell?): String {
        if (cell == null) return ""
        return when (cell.cellType) {
            CellType.STRING -> cell.stringCellValue.orEmpty()
            CellType.NUMERIC -> {
                val d = cell.numericCellValue
                if (d == d.toLong().toDouble()) d.toLong().toString() else d.toString()
            }
            CellType.BOOLEAN -> cell.booleanCellValue.toString()
            CellType.FORMULA -> runCatching { cell.stringCellValue }.getOrElse { cell.numericCellValue.toString() }
            else -> ""
        }
    }

    private fun docCellInt(cell: org.apache.poi.ss.usermodel.Cell?): Int {
        if (cell == null) return 0
        return when (cell.cellType) {
            CellType.NUMERIC -> cell.numericCellValue.toInt()
            CellType.STRING -> cell.stringCellValue.trim().toIntOrNull() ?: 0
            else -> 0
        }
    }
}
