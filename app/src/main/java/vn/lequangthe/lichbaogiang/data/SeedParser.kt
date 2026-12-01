package vn.lequangthe.lichbaogiang.data

import org.json.JSONObject

/** Một môn trong dữ liệu nguồn (chưa có id Room). */
data class SeedMon(val ten: String, val laBoMon: Boolean, val thuTu: Int)

/** Một tiết PPCT của môn [mon]. */
data class SeedPpct(val mon: String, val tiet: Int, val tenBai: String, val ghiChu: String)

/** Một ô thời khoá biểu: [thu] 2..7, [buoi] 0 = sáng / 1 = chiều. */
data class SeedTkb(val thu: Int, val buoi: Int, val tiet: Int, val mon: String)

data class SeedData(
    val namHoc: String,
    val ngayBatDau: String,
    val soTuan: Int,
    val mon: List<SeedMon>,
    val ppct: List<SeedPpct>,
    val tkb: List<SeedTkb>,
) {
    fun laBoMon(ten: String): Boolean = mon.firstOrNull { it.ten == ten }?.laBoMon == true
}

/**
 * Đọc `assets/lbg_3a6_model.json` (meta + tkb + ppct) thành dữ liệu thuần Kotlin.
 *
 * Tách khỏi [Seeder] để unit test JVM kiểm chứng được đúng file asset mà app dùng,
 * không cần thiết bị hay Room.
 */
object SeedParser {

    /** Thứ tự hiển thị môn học của trường. */
    val MON_ORDER = listOf(
        "Tiếng Việt", "Toán", "Đạo đức", "TNXH", "HĐ Trải nghiệm",
        "TC Toán", "TC Tiếng Việt", "Tiếng Anh", "GD Thể chất",
        "Tin học", "Công nghệ", "Mĩ thuật", "Âm nhạc",
    )

    /** "Thứ Hai" -> 2 … "Thứ Bảy" -> 7 */
    val THU = mapOf(
        "Thứ Hai" to 2, "Thứ Ba" to 3, "Thứ Tư" to 4,
        "Thứ Năm" to 5, "Thứ Sáu" to 6, "Thứ Bảy" to 7,
    )

    fun parse(text: String): SeedData {
        val root = JSONObject(text)
        val meta = root.optJSONObject("meta") ?: JSONObject()

        val ppctObj = root.optJSONObject("ppct") ?: JSONObject()
        val tenMon = buildList {
            val it = ppctObj.keys()
            while (it.hasNext()) add(it.next())
        }.sortedBy { m -> MON_ORDER.indexOf(m).let { if (it < 0) MON_ORDER.size else it } }

        val dsMon = tenMon.mapIndexed { i, ten ->
            val ds = ppctObj.optJSONArray(ten)
            var boMon = ds != null && ds.length() > 0
            if (ds != null) {
                for (k in 0 until ds.length()) {
                    val bai = ds.getJSONObject(k).optString("ten_bai")
                    if (!laBaiBoMon(bai)) {
                        boMon = false
                        break
                    }
                }
            }
            SeedMon(ten = ten, laBoMon = boMon, thuTu = i)
        }

        val ppct = ArrayList<SeedPpct>()
        for (ten in tenMon) {
            val ds = ppctObj.optJSONArray(ten) ?: continue
            for (k in 0 until ds.length()) {
                val o = ds.getJSONObject(k)
                ppct += SeedPpct(
                    mon = ten,
                    tiet = o.optInt("tiet"),
                    tenBai = o.optString("ten_bai"),
                    ghiChu = o.optString("ghi_chu"),
                )
            }
        }

        val tkb = ArrayList<SeedTkb>()
        val tkbArr = root.optJSONArray("tkb")
        if (tkbArr != null) {
            for (k in 0 until tkbArr.length()) {
                val o = tkbArr.getJSONObject(k)
                val mon = o.optString("mon")
                if (mon.isBlank()) continue
                tkb += SeedTkb(
                    thu = THU[o.optString("thu")] ?: 2,
                    buoi = if (o.optString("buoi") == "Chiều") 1 else 0,
                    tiet = o.optInt("tiet"),
                    mon = mon,
                )
            }
        }

        return SeedData(
            namHoc = meta.optString("nam_hoc", "2026-2027"),
            ngayBatDau = docNgay(meta.optString("ngay_bat_dau", "07/9/2026")),
            soTuan = meta.optInt("so_tuan", 35),
            mon = dsMon,
            ppct = ppct,
            tkb = tkb,
        )
    }

    /** Bài do giáo viên bộ môn dạy (không phải GVCN soạn). */
    fun laBaiBoMon(tenBai: String): Boolean =
        tenBai.startsWith("GV ") && tenBai.endsWith("dạy")

    /** "07/9/2026" -> "2026-09-07" */
    private fun docNgay(s: String): String {
        val m = Regex("(\\d{1,2})/(\\d{1,2})/(\\d{4})").find(s) ?: return "2026-09-07"
        val (d, mo, y) = m.destructured
        return java.time.LocalDate.of(y.toInt(), mo.toInt(), d.toInt()).toString()
    }
}
