package vn.lequangthe.lichbaogiang

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.lequangthe.lichbaogiang.data.SeedParser
import java.io.File

/**
 * Kiểm tra đúng file `assets/lbg_3a6_model.json` mà app nạp lần đầu:
 * 13 môn, 1120 tiết PPCT, 32 ô TKB, dữ liệu tiết then chốt khớp file vàng.
 */
class SeedDataTest {

    private fun seed() = SeedParser.parse(
        File("src/main/assets/lbg_3a6_model.json").readText(Charsets.UTF_8),
    )

    @Test
    fun docDungQuyMoDuLieu() {
        val s = seed()
        assertEquals("2026-2027", s.namHoc)
        assertEquals("2026-09-07", s.ngayBatDau)
        assertEquals(35, s.soTuan)
        assertEquals(13, s.mon.size)
        assertEquals(1120, s.ppct.size)
        assertEquals(32, s.tkb.size)
        assertEquals(SeedParser.MON_ORDER, s.mon.map { it.ten })
        assertEquals((0..12).toList(), s.mon.map { it.thuTu })
    }

    @Test
    fun tkbPhuKin32Tiet() {
        val s = seed()
        assertEquals(32, s.tkb.map { Triple(it.thu, it.buoi, it.tiet) }.toSet().size)
        // Thứ Hai..Thứ Năm: sáng 4 + chiều 3 = 7 tiết/ngày → 28; Thứ Sáu chỉ sáng 4 → 32
        assertEquals(28, s.tkb.count { it.thu in 2..5 })
        assertEquals(4, s.tkb.count { it.thu == 6 })
        assertTrue(s.tkb.filter { it.buoi == 1 }.all { it.tiet in 1..3 })
        assertTrue(s.tkb.filter { it.buoi == 0 }.all { it.tiet in 1..4 })
    }

    @Test
    fun tenBaiKhongBiGhiChuDeLen() {
        val s = seed()
        // Lỗi cũ: câu ghi chú dài hơn tên bài nên bị chọn làm tên bài (41 tiết).
        val sai = s.ppct.filter { SeedParser.laBaiBoMon(it.tenBai).not() && it.tenBai.startsWith("Tích hợp ") }
        assertEquals(emptyList<Any>(), sai)
        val tv = s.ppct.first { it.mon == "Tiếng Việt" && it.tiet == 22 }
        assertEquals("Đọc: Mùa hè lấp lánh", tv.tenBai)
        assertEquals("Tích hợp QCN,AI,GDBVMT", tv.ghiChu)
        val toan62 = s.ppct.first { it.mon == "Toán" && it.tiet == 62 }
        assertEquals("Bài 31. Gam", toan62.tenBai)
    }

    @Test
    fun monBoMonNhanDienDung() {
        val s = seed()
        val boMon = s.mon.filter { it.laBoMon }.map { it.ten }.toSet()
        assertEquals(setOf("GD Thể chất", "Mĩ thuật", "Tin học", "Tiếng Anh", "Âm nhạc"), boMon)
        assertTrue(s.ppct.count { SeedParser.laBaiBoMon(it.tenBai) } > 0)
    }
}
