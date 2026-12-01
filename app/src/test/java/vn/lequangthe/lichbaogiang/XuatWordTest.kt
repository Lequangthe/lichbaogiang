package vn.lequangthe.lichbaogiang

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.lequangthe.lichbaogiang.core.LbgGenerator
import vn.lequangthe.lichbaogiang.core.LopSnapshot
import vn.lequangthe.lichbaogiang.core.NoteShortener
import vn.lequangthe.lichbaogiang.data.CaiDat
import vn.lequangthe.lichbaogiang.data.Khoi
import vn.lequangthe.lichbaogiang.data.Lop
import vn.lequangthe.lichbaogiang.data.Mon
import vn.lequangthe.lichbaogiang.data.PpctTiet
import vn.lequangthe.lichbaogiang.data.TkbSlot
import vn.lequangthe.lichbaogiang.export.DocxExporter
import java.io.File
import java.time.LocalDate

/**
 * Kiểm chứng lõi dữ liệu + xuất Word ngay trên JVM (không cần thiết bị).
 * Dữ liệu lấy từ `src/test/resources/` (các file .tsv sinh từ lbg_3a6_model.json đã đối chiếu file vàng).
 */
class XuatWordTest {

    private fun docTsv(ten: String): List<List<String>> =
        File("src/test/resources/$ten").readLines(Charsets.UTF_8)
            .drop(1)
            .filter { it.isNotBlank() }
            .map { it.split('\t') }

    private fun snapshot(): LopSnapshot {
        val mon = docTsv("mon.tsv").mapIndexed { i, c ->
            Mon(id = i + 1L, lopId = 1L, ten = c[0], laBoMon = c[1] == "1", thuTu = c[2].toInt())
        }
        val idTheoTen = mon.associate { it.ten to it.id }
        val ppct = HashMap<Long, MutableList<PpctTiet>>()
        docTsv("ppct.tsv").forEach { c ->
            val monId = idTheoTen.getValue(c[0])
            ppct.getOrPut(monId) { ArrayList() } += PpctTiet(
                monId = monId,
                tiet = c[1].toInt(),
                tenBai = c[2],
                ghiChu = c.getOrElse(3) { "" },
            )
        }
        val thu = mapOf(
            "Thứ Hai" to 2, "Thứ Ba" to 3, "Thứ Tư" to 4,
            "Thứ Năm" to 5, "Thứ Sáu" to 6, "Thứ Bảy" to 7,
        )
        val tkb = docTsv("tkb.tsv").map {
            TkbSlot(
                lopId = 1L,
                thu = thu.getValue(it[0]),
                buoi = if (it[1] == "Chiều") 1 else 0,
                tiet = it[2].toInt(),
                monId = idTheoTen.getValue(it[3]),
            )
        }
        return LopSnapshot(
            caiDat = CaiDat(ngayBatDau = "2026-09-07", soTuan = 35),
            khoi = Khoi(id = 1, ten = "Khối 3", thuTu = 3),
            lop = Lop(id = 1, khoiId = 1, ten = "3A6", gvcn = "Lê Quang Thế"),
            mon = mon,
            ppct = ppct,
            tkb = tkb,
        )
    }

    @Test
    fun sinhDu35Tuan32Tiet() {
        val tuan = LbgGenerator.sinhTatCa(snapshot())
        assertEquals(35, tuan.size)
        assertEquals(32, tuan[0].soTiet)
        assertEquals(35 * 32, tuan.sumOf { it.soTiet })
        assertEquals(LocalDate.of(2026, 9, 7), tuan.first().batDau)
        assertEquals(LocalDate.of(2027, 5, 3), tuan.last().batDau)
        // tiết PPCT chạy liên tục, không trùng
        val toan = tuan.flatMap { t -> t.dong.filter { it.tenMon == "Toán" }.map { it.ppct } }
        assertEquals((1..toan.size).toList(), toan)
    }

    @Test
    fun tuanNghiKhongTieuTiet() {
        val snap = snapshot()
        val coNghi = snap.copy(
            tuanInfo = mapOf(10 to vn.lequangthe.lichbaogiang.data.TuanInfo(lopId = 1, soTuan = 10, nghi = true)),
        )
        val tuan = LbgGenerator.sinhTatCa(coNghi)
        assertEquals(0, tuan[9].soTiet)
        assertTrue(tuan[9].nghi)
        // tuần sau vẫn đủ 32 tiết và dồn tiết đúng
        assertEquals(32, tuan[10].soTiet)
        assertEquals(35 * 32 - 32, tuan.sumOf { it.soTiet })
    }

    @Test
    fun dinhDangNgayVaGhiChu() {
        assertEquals("Ngày 07/9/2026", LbgGenerator.dongThuNgay(2, LocalDate.of(2026, 9, 7))[1])
        assertEquals(
            "Từ ngày 07/9/2026 đến ngày 11/09/2026",
            LbgGenerator.khoangThoiGian(LocalDate.of(2026, 9, 7), LocalDate.of(2026, 9, 11)),
        )
        assertEquals("Tích hợp QCN,NLS", NoteShortener.shorten("Tích hợp QCN, NLS"))
        assertEquals("Tích hợp ATGT,AI,NLS", NoteShortener.shorten("3.2. An toàn giao thông; AI; năng lực số"))
    }

    @Test
    fun xuatCaNamRaDocx() {
        val snap = snapshot()
        val tuan = LbgGenerator.sinhTatCa(snap)
        val bytes = DocxExporter.build(
            File("src/main/assets/template_lbg_tuan.docx").readBytes(),
            snap,
            tuan,
            LocalDate.of(2026, 8, 31),
        )
        val f = File("build/tmp/test-out/LBG_3A6_TEST.docx")
        f.parentFile?.mkdirs()
        f.writeBytes(bytes)
        assertTrue("File xuất quá nhỏ: ${f.length()}", f.length() > 50_000)
        assertTrue(f.readBytes().copyOfRange(0, 2).contentEquals(byteArrayOf(0x50, 0x4B)))
    }

    @Test
    fun xuatMotTuanVaTrongNgayKy() {
        val snap = snapshot()
        val tuan = LbgGenerator.sinhTatCa(snap)
        val bytes = DocxExporter.build(
            File("src/main/assets/template_lbg_tuan.docx").readBytes(),
            snap,
            listOf(tuan[11]),
            null,
        )
        val f = File("build/tmp/test-out/LBG_3A6_TUAN_12.docx")
        f.parentFile?.mkdirs()
        f.writeBytes(bytes)
        assertTrue(f.length() > 20_000)
    }
}
