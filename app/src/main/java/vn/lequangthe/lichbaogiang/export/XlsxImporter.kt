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

object SubjectNormalizer {
    private val MAP = mapOf(
        "tiếngviệt" to "Tiếng Việt",
        "tiếng việt" to "Tiếng Việt",
        "tv" to "Tiếng Việt",
        "tc - tv" to "TC Tiếng Việt",
        "tc-tv" to "TC Tiếng Việt",
        "tc tiếng việt" to "TC Tiếng Việt",
        "tăng cường tiếng việt" to "TC Tiếng Việt",
        "toán" to "Toán",
        "tc - toán" to "TC Toán",
        "tc-toán" to "TC Toán",
        "tc toán" to "TC Toán",
        "tăng cường toán" to "TC Toán",
        "đạo đức" to "Đạo đức",
        "tnxh" to "TNXH",
        "tự nhiên và xã hội" to "TNXH",
        "hđtn" to "HĐ Trải nghiệm",
        "hoạt động trải nghiệm" to "HĐ Trải nghiệm",
        "mỹ thuật" to "Mĩ thuật",
        "mĩ thuật" to "Mĩ thuật",
        "âm nhạc" to "Âm nhạc",
        "gdtc" to "GD Thể chất",
        "giáo dục thể chất" to "GD Thể chất",
        "tiếng anh" to "Tiếng Anh",
        "tin học" to "Tin học",
        "công nghệ" to "Công nghệ",
        "khoa học" to "Khoa học",
        "lịch sử và địa lí" to "Lịch sử và Địa lí",
        "ls-đl" to "Lịch sử và Địa lí",
    )

    fun normalize(raw: String): String {
        val s = raw.trim()
        if (s.isEmpty()) return ""
        val key = s.lowercase().replace(Regex("\\s+"), " ")
        return MAP[key] ?: s
    }

    fun laBoMon(name: String): Boolean {
        val n = name.lowercase()
        return n.contains("tiếng anh") || n.contains("gdtc") || n.contains("thể chất") ||
            n.contains("âm nhạc") || n.contains("mĩ thuật") || n.contains("mỹ thuật") ||
            n.contains("tin học")
    }
}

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

        // Tên lớp lấy từ tên file (VD: 2a1.xlsx -> 2A1, LBG_3A8.xlsx -> 3A8)
        val tenLopCore = Regex("([1-5][A-Z]\\d*)", RegexOption.IGNORE_CASE).find(tenFile)?.value?.uppercase()
            ?: "Lớp ${tenFile.replace(".xlsx", "").take(10)}"

        val khoiNum = tenLopCore.firstOrNull { it.isDigit() }?.digitToInt() ?: 2
        val tenKhoi = "Khối $khoiNum"

        val dsKhoi = dao.khoi()
        var khoi = dsKhoi.firstOrNull { it.ten.equals(tenKhoi, ignoreCase = true) }
        if (khoi == null) {
            val kId = dao.themKhoi(Khoi(ten = tenKhoi, thuTu = khoiNum))
            khoi = Khoi(id = kId, ten = tenKhoi, thuTu = khoiNum)
        }

        val lopMoi = Lop(khoiId = khoi.id, ten = tenLopCore, gvcn = "")
        val lopId = dao.themLop(lopMoi)

        // 1. Read Sheet PPCT
        val ppctMap = LinkedHashMap<String, ArrayList<PpctTiet>>()
        val listMonOrder = ArrayList<String>()

        if (sheetPpct != null) {
            for (rIdx in 1..sheetPpct.lastRowNum) {
                val row = sheetPpct.getRow(rIdx) ?: continue
                val rawMon = docCellStr(row.getCell(0))
                val monName = SubjectNormalizer.normalize(rawMon)
                if (monName.isBlank() || monName.equals("Môn học", ignoreCase = true)) continue

                val tietNum = docCellInt(row.getCell(1))
                val tenBai = docCellStr(row.getCell(2)).trim()
                val ghiChu = docCellStr(row.getCell(3)).trim()

                if (!ppctMap.containsKey(monName)) {
                    ppctMap[monName] = ArrayList()
                    if (monName !in listMonOrder) listMonOrder += monName
                }
                val ds = ppctMap.getValue(monName)
                val tVal = if (tietNum > 0) tietNum else ds.size + 1
                ds += PpctTiet(monId = 0, tiet = tVal, tenBai = tenBai, ghiChu = ghiChu)
            }
        }

        // 2. Read Sheet TKB
        data class RawTkb(val thu: Int, val buoi: Int, val tiet: Int, val monName: String)
        val rawTkbList = ArrayList<RawTkb>()

        if (sheetTkb != null) {
            for (rIdx in 1..sheetTkb.lastRowNum) {
                val row = sheetTkb.getRow(rIdx) ?: continue
                val thuStr = docCellStr(row.getCell(0)).trim().lowercase()
                val thu = THU_MAP[thuStr] ?: continue
                val buoiStr = docCellStr(row.getCell(1)).trim()
                val buoi = if (buoiStr.contains("chiều", ignoreCase = true) || buoiStr == "1") 1 else 0
                val tiet = docCellInt(row.getCell(2)).coerceIn(1, 4)
                val rawMon = docCellStr(row.getCell(3))
                val monName = SubjectNormalizer.normalize(rawMon)
                if (monName.isBlank()) continue

                if (monName !in listMonOrder) {
                    listMonOrder += monName
                }
                rawTkbList += RawTkb(thu, buoi, tiet, monName)
            }
        }

        // 3. Create Mon entities in DB
        val dsMon = listMonOrder.mapIndexed { i, name ->
            Mon(lopId = lopId, ten = name, laBoMon = SubjectNormalizer.laBoMon(name), thuTu = i)
        }
        val idsMon = if (dsMon.isNotEmpty()) dao.themMon(dsMon) else emptyList()
        val monIdMap = listMonOrder.mapIndexed { i, name -> name to idsMon[i] }.toMap()

        // 4. Save PPCT to DB + Auto-fill missing PPCT for TKB subjects
        val allPpct = ArrayList<PpctTiet>()
        for (monName in listMonOrder) {
            val mId = monIdMap[monName] ?: continue
            val existingRows = ppctMap[monName]
            if (!existingRows.isNullOrEmpty()) {
                for (p in existingRows) {
                    allPpct += p.copy(monId = mId)
                }
            } else {
                // Auto-generate 105 lessons for subjects in TKB that lacked PPCT in Excel
                val boMon = SubjectNormalizer.laBoMon(monName)
                for (t in 1..105) {
                    val baiText = if (boMon) "GV bộ môn dạy" else "$monName - Ôn tập, rèn luyện"
                    allPpct += PpctTiet(monId = mId, tiet = t, tenBai = baiText, ghiChu = "")
                }
            }
        }
        allPpct.chunked(300).forEach { dao.themPpct(it) }

        // 5. Save TKB slots to DB (0 slots dropped!)
        val slots = ArrayList<TkbSlot>()
        for (t in rawTkbList) {
            val mId = monIdMap[t.monName] ?: continue
            slots += TkbSlot(lopId = lopId, thu = t.thu, buoi = t.buoi, tiet = t.tiet, monId = mId)
        }
        slots.chunked(300).forEach { dao.themTkb(it) }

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
