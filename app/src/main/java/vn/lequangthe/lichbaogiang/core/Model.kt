package vn.lequangthe.lichbaogiang.core

import vn.lequangthe.lichbaogiang.data.CaiDat
import vn.lequangthe.lichbaogiang.data.Khoi
import vn.lequangthe.lichbaogiang.data.Lop
import vn.lequangthe.lichbaogiang.data.Mon
import vn.lequangthe.lichbaogiang.data.PpctTiet
import vn.lequangthe.lichbaogiang.data.TkbSlot
import vn.lequangthe.lichbaogiang.data.TuanInfo
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Ảnh chụp dữ liệu 1 lớp, đủ để sinh toàn bộ lịch (không đụng DB). */
data class LopSnapshot(
    val caiDat: CaiDat,
    val khoi: Khoi,
    val lop: Lop,
    val mon: List<Mon>,
    val ppct: Map<Long, List<PpctTiet>>,
    val tkb: List<TkbSlot>,
    val tuanInfo: Map<Int, TuanInfo> = emptyMap(),
) {
    val monById: Map<Long, Mon> = mon.associateBy { it.id }
}

/** 1 dòng (tiết) trong bảng lịch báo giảng. */
data class DongLbg(
    val thu: Int,
    val ngay: LocalDate,
    val buoi: Int,
    val tiet: Int,
    val monId: Long,
    val tenMon: String,
    val ppct: Int,
    val tenBai: String,
    val ghiChu: String,
    val laBoMon: Boolean,
)

data class TuanLbg(
    val soTuan: Int,
    val batDau: LocalDate,
    val ketThuc: LocalDate,
    val nghi: Boolean,
    val dong: List<DongLbg>,
) {
    val soTiet: Int get() = dong.size
}

object LbgGenerator {

    val TEN_THU = listOf("", "", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")
    val TEN_BUOI = listOf("Sáng", "Chiều")

    /**
     * Sinh toàn bộ tuần 1..soTuan từ PPCT + TKB.
     * Mỗi tuần: duyệt thứ (2→7), buổi (sáng→chiều), tiết 1..4; mỗi slot lấy
     * tiết PPCT kế tiếp của môn được phân. Tuần nghỉ không tiêu PPCT.
     */
    fun sinhTatCa(s: LopSnapshot): List<TuanLbg> {
        val tkb = s.tkb.sortedWith(compareBy({ it.thu }, { it.buoi }, { it.tiet }))
        val conTiep = HashMap<Long, Int>()
        var ngay = runCatching { LocalDate.parse(s.caiDat.ngayBatDau) }
            .getOrDefault(LocalDate.of(2026, 9, 7))

        val ketQua = ArrayList<TuanLbg>(s.caiDat.soTuan)
        for (n in 1..s.caiDat.soTuan) {
            val info = s.tuanInfo[n]
            info?.ngayBatDau?.let { d ->
                runCatching { LocalDate.parse(d) }.getOrNull()?.let { ngay = it }
            }
            val nghi = info?.nghi == true
            val dong = ArrayList<DongLbg>(tkb.size)
            if (!nghi) {
                for (slot in tkb) {
                    val ds = s.ppct[slot.monId].orEmpty()
                    val i = conTiep[slot.monId] ?: 0
                    val p = ds.getOrNull(i)
                    conTiep[slot.monId] = i + 1
                    val mon = s.monById[slot.monId]
                    dong += DongLbg(
                        thu = slot.thu,
                        ngay = ngay.plusDays((slot.thu - 2).toLong()),
                        buoi = slot.buoi,
                        tiet = slot.tiet,
                        monId = slot.monId,
                        tenMon = mon?.ten ?: "",
                        ppct = p?.tiet ?: 0,
                        tenBai = p?.tenBai ?: "",
                        ghiChu = p?.ghiChu ?: "",
                        laBoMon = mon?.laBoMon == true,
                    )
                }
            }
            ketQua += TuanLbg(n, ngay, ngay.plusDays(4), nghi, dong)
            ngay = ngay.plusWeeks(1)
        }
        return ketQua
    }

    /** "Thứ Hai\nNgày 07/9/2026" — đúng kiểu file của trường. */
    fun dongThuNgay(thu: Int, ngay: LocalDate): List<String> = listOf(
        TEN_THU.getOrElse(thu) { "" },
        "Ngày %02d/%d/%d".format(ngay.dayOfMonth, ngay.monthValue, ngay.year),
    )

    /** "Từ ngày 07/9/2026 đến ngày 11/09/2026" (tháng cuối 2 chữ số như file gốc). */
    fun khoangThoiGian(batDau: LocalDate, ketThuc: LocalDate): String {
        val d1 = "%02d/%d/%d".format(batDau.dayOfMonth, batDau.monthValue, batDau.year)
        val d2 = "${ketThuc.dayOfMonth}/%02d/%d".format(ketThuc.monthValue, ketThuc.year)
        return "Từ ngày $d1 đến ngày $d2"
    }

    /** "Long Phú Thuận, ngày 07 tháng 9 năm 2026" */
    fun dongNgayKy(diaDanh: String, ngay: LocalDate): String =
        "$diaDanh, ngày %02d tháng %d năm %d".format(ngay.dayOfMonth, ngay.monthValue, ngay.year)

    /** Dòng ngày ký để trống cho ký tay (giữ đúng mẫu "phan ki ten.docx"). */
    fun dongNgayKyTrong(diaDanh: String): String = "$diaDanh, ngày .... tháng .... năm 20..."

    fun dinhDangNgay(d: LocalDate): String =
        d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
}

/**
 * Rút gọn cột Ghi chú thành `Tích hợp TAG,TAG` (giống hệt file mẫu của trường).
 * Port từ `gen_lbg_3a6_canam.py` — giữ nguyên thứ tự tag chuẩn.
 */
object NoteShortener {

    val TAG_ORDER = listOf(
        "QCN", "LTCM", "ĐĐLS", "GDĐP", "QPAN", "ATGT", "ATTP",
        "AI", "NLS", "KNS", "STEM", "GDBVMT", "Tài chính",
    )

    private val TAG_PATTERNS = listOf(
        "QCN" to Regex("\\bQCN\\b|quyền con người", RegexOption.IGNORE_CASE),
        "LTCM" to Regex("\\bLTCM\\b|liên chủ đề|lý tưởng cách mạng|lý tưởng CM", RegexOption.IGNORE_CASE),
        "ĐĐLS" to Regex("\\bĐĐLS\\b|đạo đức,?\\s*lối sống|GDĐĐLS|\\bDĐ\\b", RegexOption.IGNORE_CASE),
        "GDĐP" to Regex("giáo dục địa phương|\\bGDĐP\\b", RegexOption.IGNORE_CASE),
        "QPAN" to Regex("\\bQPAN\\b|quốc phòng", RegexOption.IGNORE_CASE),
        "ATGT" to Regex("\\bATGT\\b|an toàn giao thông", RegexOption.IGNORE_CASE),
        "ATTP" to Regex("an toàn thực phẩm", RegexOption.IGNORE_CASE),
        "AI" to Regex("\\bAI\\b|Khung 3439|trí tuệ nhân tạo", RegexOption.IGNORE_CASE),
        "NLS" to Regex("\\bNLS\\b|năng lực số|CB1[ab]|công cụ số", RegexOption.IGNORE_CASE),
        "KNS" to Regex("\\bKNS\\b|GDKNS|kĩ năng sống|kỹ năng sống", RegexOption.IGNORE_CASE),
        "STEM" to Regex("\\bSTEM\\b", RegexOption.IGNORE_CASE),
        "GDBVMT" to Regex("\\bGDBVMT\\b|\\bBVMT\\b|bảo vệ môi trường|tiết kiệm năng lượng|tiết kiệm nước|nguồn nước", RegexOption.IGNORE_CASE),
        "Tài chính" to Regex("giáo dục tài chính|tài chính", RegexOption.IGNORE_CASE),
    )

    fun shorten(note: String?): String {
        val t = note.orEmpty().trim()
        if (t.isEmpty() || t.contains("Gợi ý hoạt động")) return ""
        val found = TAG_PATTERNS.filter { it.second.containsMatchIn(t) }.map { it.first }
        if (found.isNotEmpty()) {
            val sapXep = TAG_ORDER.filter { it in found }
            return "Tích hợp " + sapXep.joinToString(",")
        }
        val head = t.split(Regex("[:(-]"), limit = 2).first().trim(' ', '-', '.', '/')
        return head.take(40).trimEnd()
    }
}
