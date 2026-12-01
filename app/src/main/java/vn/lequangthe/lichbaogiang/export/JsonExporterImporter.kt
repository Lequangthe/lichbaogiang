package vn.lequangthe.lichbaogiang.export

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import vn.lequangthe.lichbaogiang.core.LopSnapshot
import vn.lequangthe.lichbaogiang.data.CaiDat
import vn.lequangthe.lichbaogiang.data.Khoi
import vn.lequangthe.lichbaogiang.data.LbgDao
import vn.lequangthe.lichbaogiang.data.Lop
import vn.lequangthe.lichbaogiang.data.Mon
import vn.lequangthe.lichbaogiang.data.PpctTiet
import vn.lequangthe.lichbaogiang.data.TkbSlot
import java.io.File

object JsonExporterImporter {

    fun xuatFileJson(context: Context, snapshot: LopSnapshot, tenFile: String): File {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val f = File(dir, tenFile)
        val jsonString = xuatJson(snapshot)
        f.writeText(jsonString, Charsets.UTF_8)
        return f
    }

    fun xuatJson(snapshot: LopSnapshot): String {
        val root = JSONObject()

        val meta = JSONObject().apply {
            put("app", "lbg-android")
            put("truong", snapshot.caiDat.tenTruong)
            put("nam_hoc", snapshot.caiDat.namHoc)
            put("ngay_bat_dau", snapshot.caiDat.ngayBatDau)
            put("so_tuan", snapshot.caiDat.soTuan)
            put("khoi", snapshot.khoi.ten)
            put("lop", snapshot.lop.ten)
            put("gvcn", snapshot.lop.gvcn)
        }
        root.put("meta", meta)

        // Mon & PPCT
        val ppctObj = JSONObject()
        for (m in snapshot.mon) {
            val arr = JSONArray()
            val list = snapshot.ppct[m.id].orEmpty()
            for (p in list) {
                val item = JSONObject().apply {
                    put("tiet", p.tiet)
                    put("ten_bai", p.tenBai)
                    put("ghi_chu", p.ghiChu)
                }
                arr.put(item)
            }
            ppctObj.put(m.ten, arr)
        }
        root.put("ppct", ppctObj)

        // TKB
        val tkbArr = JSONArray()
        val thuMap = mapOf(2 to "Thứ Hai", 3 to "Thứ Ba", 4 to "Thứ Tư", 5 to "Thứ Năm", 6 to "Thứ Sáu", 7 to "Thứ Bảy")
        for (s in snapshot.tkb) {
            val item = JSONObject().apply {
                put("thu", thuMap[s.thu] ?: "Thứ Hai")
                put("buoi", if (s.buoi == 1) "Chiều" else "Sáng")
                put("tiet", s.tiet)
                put("mon", snapshot.monById[s.monId]?.ten ?: "")
            }
            tkbArr.put(item)
        }
        root.put("tkb", tkbArr)

        return root.toString(2)
    }

    suspend fun nhapJson(jsonText: String, dao: LbgDao): Long {
        val root = JSONObject(jsonText)
        val meta = root.optJSONObject("meta") ?: JSONObject()

        val tenKhoi = meta.optString("khoi", "Khối 3")
        val tenLop = meta.optString("lop", "Lớp Mới")
        val gvcn = meta.optString("gvcn", "")

        val dsKhoi = dao.khoi()
        var khoi = dsKhoi.firstOrNull { it.ten.equals(tenKhoi, ignoreCase = true) }
        if (khoi == null) {
            val kId = dao.themKhoi(Khoi(ten = tenKhoi, thuTu = 3))
            khoi = Khoi(id = kId, ten = tenKhoi, thuTu = 3)
        }

        val lopMoi = Lop(khoiId = khoi.id, ten = tenLop, gvcn = gvcn)
        val lopId = dao.themLop(lopMoi)

        // PPCT
        val ppctObj = root.optJSONObject("ppct") ?: JSONObject()
        val tenMonList = buildList {
            val it = ppctObj.keys()
            while (it.hasNext()) add(it.next())
        }

        val dsMonMoi = tenMonList.mapIndexed { idx, m -> Mon(lopId = lopId, ten = m, thuTu = idx) }
        val ids = dao.themMon(dsMonMoi)
        val monIdMap = tenMonList.mapIndexed { idx, m -> m to ids[idx] }.toMap()

        val ppctRows = ArrayList<PpctTiet>()
        for (m in tenMonList) {
            val arr = ppctObj.optJSONArray(m) ?: continue
            val mId = monIdMap[m] ?: continue
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                ppctRows += PpctTiet(
                    monId = mId,
                    tiet = item.optInt("tiet", i + 1),
                    tenBai = item.optString("ten_bai", item.optString("bai", "")),
                    ghiChu = item.optString("ghi_chu", ""),
                )
            }
        }
        ppctRows.chunked(300).forEach { dao.themPpct(it) }

        // TKB
        val tkbArr = root.optJSONArray("tkb")
        val thuReverseMap = mapOf("Thứ Hai" to 2, "Thứ Ba" to 3, "Thứ Tư" to 4, "Thứ Năm" to 5, "Thứ Sáu" to 6, "Thứ Bảy" to 7)
        if (tkbArr != null) {
            val slots = ArrayList<TkbSlot>()
            for (i in 0 until tkbArr.length()) {
                val item = tkbArr.getJSONObject(i)
                val tenMon = item.optString("mon")
                val mId = monIdMap[tenMon] ?: continue
                val thu = thuReverseMap[item.optString("thu")] ?: 2
                val buoi = if (item.optString("buoi") == "Chiều") 1 else 0
                val tiet = item.optInt("tiet", 1)
                slots += TkbSlot(lopId = lopId, thu = thu, buoi = buoi, tiet = tiet, monId = mId)
            }
            slots.chunked(300).forEach { dao.themTkb(it) }
        }

        return lopId
    }
}
