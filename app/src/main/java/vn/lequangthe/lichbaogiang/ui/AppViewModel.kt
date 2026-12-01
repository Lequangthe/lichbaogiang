package vn.lequangthe.lichbaogiang.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.lequangthe.lichbaogiang.core.LbgGenerator
import vn.lequangthe.lichbaogiang.core.LopSnapshot
import vn.lequangthe.lichbaogiang.core.TuanLbg
import vn.lequangthe.lichbaogiang.data.AppDatabase
import vn.lequangthe.lichbaogiang.data.CaiDat
import vn.lequangthe.lichbaogiang.data.Khoi
import vn.lequangthe.lichbaogiang.data.Lop
import vn.lequangthe.lichbaogiang.data.Mon
import vn.lequangthe.lichbaogiang.data.PpctTiet
import vn.lequangthe.lichbaogiang.data.Seeder
import vn.lequangthe.lichbaogiang.data.TkbSlot
import vn.lequangthe.lichbaogiang.data.TuanInfo
import vn.lequangthe.lichbaogiang.export.DocxExporter
import java.io.File
import java.time.LocalDate

data class UiState(
    val dangTai: Boolean = true,
    val caiDat: CaiDat = CaiDat(),
    val khoi: List<Khoi> = emptyList(),
    val dsLop: List<Lop> = emptyList(),
    val lop: Lop? = null,
    val dsMon: List<Mon> = emptyList(),
    val snapshot: LopSnapshot? = null,
    val tuan: List<TuanLbg> = emptyList(),
    val chiSoTuan: Int = 0,
    val thongBao: String? = null,
) {
    val tuanHienTai: TuanLbg? get() = tuan.getOrNull(chiSoTuan)
    val tenKhoi: String get() = khoi.firstOrNull { it.id == lop?.khoiId }?.ten ?: ""
}

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = AppDatabase.get(app).dao()
    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { Seeder.seedIfEmpty(getApplication(), dao) }
            taiLai()
        }
    }

    // ---------------------------------------------------------------- nạp dữ liệu

    fun taiLai(lopId: Long? = _ui.value.lop?.id) {
        viewModelScope.launch {
            val caiDat = dao.caiDat() ?: CaiDat().also { dao.luuCaiDat(it) }
            val khoi = dao.khoi()
            val dsLop = dao.lop()
            val lop = dsLop.firstOrNull { it.id == lopId } ?: dsLop.firstOrNull()
            if (lop == null) {
                _ui.update {
                    it.copy(dangTai = false, caiDat = caiDat, khoi = khoi, dsLop = dsLop, lop = null)
                }
                return@launch
            }
            val dsMon = dao.mon(lop.id)
            val ppct = dsMon.associate { m -> m.id to dao.ppctCuaMon(m.id) }
            val tkb = dao.tkb(lop.id)
            val tuanInfo = dao.tuanInfo(lop.id).associateBy { it.soTuan }
            val snap = LopSnapshot(
                caiDat = caiDat,
                khoi = khoi.firstOrNull { it.id == lop.khoiId } ?: Khoi(ten = "", thuTu = 3),
                lop = lop,
                mon = dsMon,
                ppct = ppct,
                tkb = tkb,
                tuanInfo = tuanInfo,
            )
            val tuan = LbgGenerator.sinhTatCa(snap)
            _ui.update {
                it.copy(
                    dangTai = false,
                    caiDat = caiDat,
                    khoi = khoi,
                    dsLop = dsLop,
                    lop = lop,
                    dsMon = dsMon,
                    snapshot = snap,
                    tuan = tuan,
                    chiSoTuan = it.chiSoTuan.coerceIn(0, (tuan.size - 1).coerceAtLeast(0)),
                )
            }
        }
    }

    fun chonLop(id: Long) {
        _ui.update { it.copy(chiSoTuan = 0) }
        taiLai(id)
    }

    fun chonTuan(chiSo: Int) {
        _ui.update { s -> s.copy(chiSoTuan = chiSo.coerceIn(0, (s.tuan.size - 1).coerceAtLeast(0))) }
    }

    fun chonTuanTheoSo(soTuan: Int) {
        val s = _ui.value
        val i = s.tuan.indexOfFirst { it.soTuan == soTuan }
        if (i >= 0) chonTuan(i)
    }

    fun baoThongBao(noiDung: String?) {
        _ui.update { it.copy(thongBao = noiDung) }
    }

    // ---------------------------------------------------------------- sửa dữ liệu

    /** Đánh dấu / bỏ đánh dấu tuần nghỉ (Tết, lễ). Tuần nghỉ không tiêu tiết PPCT. */
    fun datNghi(nghi: Boolean) {
        val s = _ui.value
        val lop = s.lop ?: return
        val tuan = s.tuanHienTai ?: return
        viewModelScope.launch {
            val tonTai = dao.tuanInfoTheoSoTuan(lop.id, tuan.soTuan)
            val info = tonTai?.copy(nghi = nghi)
                ?: TuanInfo(lopId = lop.id, soTuan = tuan.soTuan, nghi = nghi)
            dao.luuTuanInfo(info)
            taiLai(lop.id)
        }
    }

    fun suaPpct(p: PpctTiet, tenBai: String, ghiChu: String) {
        val lop = _ui.value.lop ?: return
        viewModelScope.launch {
            dao.suaPpct(p.copy(tenBai = tenBai.trim(), ghiChu = ghiChu.trim()))
            taiLai(lop.id)
        }
    }

    fun themPpct(mon: Mon) {
        val lop = _ui.value.lop ?: return
        viewModelScope.launch {
            val ds = dao.ppctCuaMon(mon.id)
            val tietMoi = (ds.maxOfOrNull { it.tiet } ?: 0) + 1
            dao.themPpct(listOf(PpctTiet(monId = mon.id, tiet = tietMoi, tenBai = "Bài mới")))
            taiLai(lop.id)
        }
    }

    fun xoaPpct(p: PpctTiet) {
        val lop = _ui.value.lop ?: return
        viewModelScope.launch {
            dao.xoaPpctTu(p.monId, p.tiet)
            taiLai(lop.id)
        }
    }

    fun doiMonSlot(slot: TkbSlot, monId: Long) {
        val lop = _ui.value.lop ?: return
        viewModelScope.launch {
            dao.suaTkb(slot.copy(monId = monId))
            taiLai(lop.id)
        }
    }

    fun luuCaiDat(c: CaiDat) {
        viewModelScope.launch {
            dao.luuCaiDat(c)
            taiLai()
        }
    }

    /** Nhân bản lớp hiện tại (PPCT + TKB) thành lớp mới trong cùng khối. */
    fun nhanBanLop(tenMoi: String) {
        val s = _ui.value
        val lop = s.lop ?: return
        val ten = tenMoi.trim()
        if (ten.isEmpty()) return
        viewModelScope.launch {
            val lopMoi = Lop(khoiId = lop.khoiId, ten = ten, gvcn = lop.gvcn)
            val lopId = dao.themLop(lopMoi)
            val monMoi = s.dsMon.map { it.copy(id = 0, lopId = lopId) }
            val ids = dao.themMon(monMoi)
            val rows = ArrayList<PpctTiet>()
            s.dsMon.forEachIndexed { i, m ->
                s.snapshot?.ppct?.get(m.id)?.forEach { p ->
                    rows += p.copy(id = 0, monId = ids[i])
                }
            }
            rows.chunked(300).forEach { dao.themPpct(it) }
            val slot = s.snapshot?.tkb.orEmpty().map { t ->
                val i = s.dsMon.indexOfFirst { it.id == t.monId }
                t.copy(id = 0, lopId = lopId, monId = if (i >= 0) ids[i] else t.monId)
            }
            slot.chunked(300).forEach { dao.themTkb(it) }
            _ui.update { it.copy(chiSoTuan = 0) }
            taiLai(lopId)
        }
    }

    /** Tạo lớp mới từ mẫu Khối (Khối 1, 2, 3, 4, 5). */
    fun taoLopTuMau(khoiNum: Int, tenLop: String, gvcn: String = "") {
        val ten = tenLop.trim().ifEmpty { "${khoiNum}A1" }
        viewModelScope.launch {
            val idMoi = Seeder.seedLopFromAsset(
                context = getApplication(),
                dao = dao,
                khoiNum = khoiNum,
                tenLop = ten,
                gvcn = gvcn.trim(),
            )
            _ui.update { it.copy(chiSoTuan = 0) }
            taiLai(idMoi)
        }
    }

    /** Sửa tên lớp và tên giáo viên chủ nhiệm. */
    fun suaLop(lopId: Long, tenMoi: String, gvcnMoi: String) {
        val ten = tenMoi.trim()
        if (ten.isEmpty()) return
        viewModelScope.launch {
            val lopCurrent = dao.lopTheoId(lopId) ?: return@launch
            dao.suaLop(lopCurrent.copy(ten = ten, gvcn = gvcnMoi.trim()))
            taiLai(lopId)
            baoThongBao("Đã đổi tên lớp thành công!")
        }
    }

    /** Xoá lớp khỏi cơ sở dữ liệu. */
    fun xoaLop(id: Long) {
        viewModelScope.launch {
            dao.xoaLop(id)
            val conLai = dao.lop()
            if (conLai.isEmpty()) {
                val idMoi = Seeder.seedLopFromAsset(getApplication(), dao, 3, "3A6", "Lê Quang Thế")
                _ui.update { it.copy(chiSoTuan = 0) }
                taiLai(idMoi)
            } else {
                _ui.update { it.copy(chiSoTuan = 0) }
                taiLai(conLai.first().id)
            }
            baoThongBao("Đã xoá lớp thành công!")
        }
    }

    /** Sửa bài dạy / ghi chú trực tiếp từ dòng LBG tuần. */
    fun suaDongLbg(monId: Long, ppctNum: Int, tenBai: String, ghiChu: String) {
        val lop = _ui.value.lop ?: return
        viewModelScope.launch {
            val list = dao.ppctCuaMon(monId)
            val p = list.firstOrNull { it.tiet == ppctNum }
            if (p != null) {
                dao.suaPpct(p.copy(tenBai = tenBai.trim(), ghiChu = ghiChu.trim()))
                taiLai(lop.id)
            }
        }
    }

    // ---------------------------------------------------------------- xuất/nhập file

    fun xuatExcel(weeks: List<TuanLbg>, tenFile: String, xong: (Result<File>) -> Unit) {
        val s = _ui.value
        val snap = s.snapshot
        if (snap == null || weeks.isEmpty()) {
            xong(Result.failure(IllegalStateException("Chưa có dữ liệu lớp")))
            return
        }
        viewModelScope.launch {
            val kq = withContext(Dispatchers.IO) {
                runCatching {
                    vn.lequangthe.lichbaogiang.export.XlsxExporter.xuatFile(
                        context = getApplication(),
                        snapshot = snap,
                        weeks = weeks,
                        tenFile = tenFile,
                    )
                }
            }
            xong(kq)
        }
    }

    fun xuatJson(tenFile: String, xong: (Result<File>) -> Unit) {
        val s = _ui.value
        val snap = s.snapshot
        if (snap == null) {
            xong(Result.failure(IllegalStateException("Chưa có dữ liệu lớp")))
            return
        }
        viewModelScope.launch {
            val kq = withContext(Dispatchers.IO) {
                runCatching {
                    vn.lequangthe.lichbaogiang.export.JsonExporterImporter.xuatFileJson(
                        context = getApplication(),
                        snapshot = snap,
                        tenFile = tenFile,
                    )
                }
            }
            xong(kq)
        }
    }

    fun nhapJsonText(jsonText: String) {
        viewModelScope.launch {
            runCatching {
                val lopId = vn.lequangthe.lichbaogiang.export.JsonExporterImporter.nhapJson(jsonText, dao)
                taiLai(lopId)
                baoThongBao("Đã nhập lớp từ JSON thành công!")
            }.onFailure {
                baoThongBao("Lỗi nhập JSON: ${it.message}")
            }
        }
    }

    fun taiMauExcel(xong: (Result<File>) -> Unit) {
        viewModelScope.launch {
            val kq = withContext(Dispatchers.IO) {
                runCatching {
                    vn.lequangthe.lichbaogiang.export.XlsxTemplateGenerator.taoMauFile(getApplication())
                }
            }
            xong(kq)
        }
    }

    fun nhapExcelStream(stream: java.io.InputStream, tenFile: String) {
        viewModelScope.launch {
            val kq = withContext(Dispatchers.IO) {
                runCatching {
                    vn.lequangthe.lichbaogiang.export.XlsxImporter.nhapExcel(stream, tenFile, dao)
                }
            }
            kq.onSuccess { lopId ->
                taiLai(lopId)
                baoThongBao("Đã nhập lớp mới từ file Excel thành công!")
            }.onFailure { err ->
                baoThongBao("Lỗi đọc file Excel: ${err.message}")
            }
        }
    }

    // ---------------------------------------------------------------- xuất Word

    fun xuatWord(weeks: List<TuanLbg>, tenFile: String, xong: (Result<File>) -> Unit) {
        val s = _ui.value
        val snap = s.snapshot
        if (snap == null || weeks.isEmpty()) {
            xong(Result.failure(IllegalStateException("Chưa có dữ liệu lớp")))
            return
        }
        viewModelScope.launch {
            val kq = withContext(Dispatchers.IO) {
                runCatching {
                    DocxExporter.xuatFile(
                        context = getApplication(),
                        snapshot = snap,
                        weeks = weeks,
                        tenFile = tenFile,
                        ngayKy = ngayKy(snap, weeks),
                    )
                }
            }
            kq.onFailure {
                android.util.Log.e("LbgApp", "Xuất Word lỗi", it)
            }
            xong(kq)
        }
    }

    /** Ngày ký: null = để trống cho ký tay; auto = thứ Hai tuần liền trước tuần đầu xuất. */
    private fun ngayKy(snap: LopSnapshot, weeks: List<TuanLbg>): LocalDate? =
        when (snap.caiDat.kieuNgayKy) {
            "trong" -> null
            "coDinh" -> runCatching { LocalDate.parse(snap.caiDat.ngayKyCoDinh) }.getOrNull()
            else -> weeks.firstOrNull()?.batDau?.minusWeeks(1)
        }

    fun tenFileXuat(tenLop: String, soTuan: Int?): String =
        if (soTuan == null) {
            "LBG_${tenLop}_CA_NAM.docx"
        } else {
            "LBG_${tenLop}_TUAN_%02d.docx".format(soTuan)
        }
}
