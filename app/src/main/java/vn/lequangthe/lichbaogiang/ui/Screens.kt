package vn.lequangthe.lichbaogiang.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import vn.lequangthe.lichbaogiang.core.DongLbg
import vn.lequangthe.lichbaogiang.core.LbgGenerator
import vn.lequangthe.lichbaogiang.core.NoteShortener
import vn.lequangthe.lichbaogiang.core.TuanLbg
import vn.lequangthe.lichbaogiang.data.CaiDat
import vn.lequangthe.lichbaogiang.data.Lop
import vn.lequangthe.lichbaogiang.data.Mon
import vn.lequangthe.lichbaogiang.data.PpctTiet
import java.io.File
import java.time.LocalDate

object MonColors {
    fun colorFor(monName: String): Color {
        val name = monName.lowercase()
        return when {
            name.contains("tiếng việt") || name == "tv" -> Color(0xFFD32F2F)
            name.contains("toán") -> Color(0xFF1976D2)
            name.contains("đạo đức") -> Color(0xFF388E3C)
            name.contains("tnxh") || name.contains("khoa học") -> Color(0xFF00796B)
            name.contains("lịch sử") || name.contains("địa lí") -> Color(0xFFC2185B)
            name.contains("trải nghiệm") || name.contains("hđtn") -> Color(0xFFF57C00)
            name.contains("công nghệ") || name.contains("tin học") -> Color(0xFF303F9F)
            name.contains("tiếng anh") -> Color(0xFF7B1FA2)
            name.contains("thể chất") || name.contains("gdtc") -> Color(0xFFE65100)
            name.contains("mĩ thuật") || name.contains("âm nhạc") -> Color(0xFFE91E63)
            else -> Color(0xFF616161)
        }
    }
}

val QUICK_TAGS = listOf("QCN", "LTCM", "ĐĐLS", "GDĐP", "QPAN", "ATGT", "AI", "NLS", "KNS", "STEM", "GDBVMT", "Tài chính")

sealed interface ManHinh {
    data object Home : ManHinh
    data object Tuan : ManHinh
    data object Ppct : ManHinh
    data class MonPpct(val monId: Long) : ManHinh
    data object Tkb : ManHinh
    data object CaiDat : ManHinh
}

@Composable
fun AppRoot(vm: AppViewModel = viewModel()) {
    val state by vm.ui.collectAsStateWithLifecycle()
    var manHinh by remember { mutableStateOf<ManHinh>(ManHinh.Home) }
    var fileXuat by remember { mutableStateOf<File?>(null) }
    var loaiXuat by remember { mutableStateOf("Word") }
    var dangXuat by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    val launcherImportJson = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        uri?.let {
            runCatching {
                val jsonText = context.contentResolver.openInputStream(it)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                }
                if (!jsonText.isNullOrBlank()) {
                    vm.nhapJsonText(jsonText)
                }
            }.onFailure { err ->
                vm.baoThongBao("Lỗi đọc file JSON: ${err.message}")
            }
        }
    }

    val launcherImportExcel = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        uri?.let {
            runCatching {
                val stream = context.contentResolver.openInputStream(it)
                val tenFile = context.contentResolver.query(it, null, null, null, null)?.use { cursor ->
                    val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else "Import_Excel.xlsx"
                } ?: "Import_Excel.xlsx"

                if (stream != null) {
                    vm.nhapExcelStream(stream, tenFile)
                }
            }.onFailure { err ->
                vm.baoThongBao("Lỗi mở file Excel: ${err.message}")
            }
        }
    }

    LaunchedEffect(state.thongBao) {
        state.thongBao?.let {
            snackbar.showSnackbar(it)
            vm.baoThongBao(null)
        }
    }

    BackHandler(enabled = manHinh != ManHinh.Home) {
        manHinh = when (manHinh) {
            is ManHinh.MonPpct -> ManHinh.Ppct
            else -> ManHinh.Home
        }
    }

    fun xuat(weeks: List<TuanLbg>, tenFileWithoutExt: String, kieu: String = "Word") {
        dangXuat = true
        loaiXuat = kieu
        when (kieu) {
            "Excel" -> {
                vm.xuatExcel(weeks, "$tenFileWithoutExt.xlsx") { kq ->
                    dangXuat = false
                    kq.onSuccess { fileXuat = it }
                        .onFailure { vm.baoThongBao("Xuất Excel lỗi: ${it.message}") }
                }
            }
            "JSON" -> {
                vm.xuatJson("$tenFileWithoutExt.json") { kq ->
                    dangXuat = false
                    kq.onSuccess { fileXuat = it }
                        .onFailure { vm.baoThongBao("Xuất JSON lỗi: ${it.message}") }
                }
            }
            else -> {
                vm.xuatWord(weeks, "$tenFileWithoutExt.docx") { kq ->
                    dangXuat = false
                    kq.onSuccess { fileXuat = it }
                        .onFailure { vm.baoThongBao("Xuất Word lỗi: ${it.message}") }
                }
            }
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val m = manHinh) {
                ManHinh.Home -> HomeScreen(
                    state = state,
                    onXemTuan = { manHinh = ManHinh.Tuan },
                    onChonLop = vm::chonLop,
                    onNhanBan = vm::nhanBanLop,
                    onTaoLopTuMau = vm::taoLopTuMau,
                    onSuaLop = vm::suaLop,
                    onXoaLop = vm::xoaLop,
                    onNhapJson = { launcherImportJson.launch("*/*") },
                    onNhapExcel = { launcherImportExcel.launch("*/*") },
                    onTaiMauExcel = {
                        vm.taiMauExcel { kq ->
                            kq.onSuccess { f -> fileXuat = f; loaiXuat = "Mẫu Excel" }
                                .onFailure { vm.baoThongBao("Lỗi tạo mẫu Excel: ${it.message}") }
                        }
                    },
                    onPpct = { manHinh = ManHinh.Ppct },
                    onTkb = { manHinh = ManHinh.Tkb },
                    onCaiDat = { manHinh = ManHinh.CaiDat },
                    onXuatRange = { weeks, baseName, kieu -> xuat(weeks, baseName, kieu) },
                )

                ManHinh.Tuan -> WeekScreen(
                    state = state,
                    onBack = { manHinh = ManHinh.Home },
                    onChonTuan = vm::chonTuan,
                    onChonTuanTheoSo = vm::chonTuanTheoSo,
                    onDatNghi = vm::datNghi,
                    onSuaDongLbg = vm::suaDongLbg,
                    onXuatRange = { weeks, baseName, kieu -> xuat(weeks, baseName, kieu) },
                )

                ManHinh.Ppct -> PpctScreen(
                    state = state,
                    onBack = { manHinh = ManHinh.Home },
                    onMoMon = { manHinh = ManHinh.MonPpct(it) },
                )

                is ManHinh.MonPpct -> PpctMonScreen(
                    state = state,
                    monId = m.monId,
                    onBack = { manHinh = ManHinh.Ppct },
                    onSua = vm::suaPpct,
                    onThem = vm::themPpct,
                    onXoa = vm::xoaPpct,
                )

                ManHinh.Tkb -> TkbScreen(
                    state = state,
                    onBack = { manHinh = ManHinh.Home },
                    onDoiMon = vm::doiMonSlot,
                )

                ManHinh.CaiDat -> CaiDatScreen(
                    state = state,
                    onBack = { manHinh = ManHinh.Home },
                    onLuu = vm::luuCaiDat,
                )
            }

            if (dangXuat) {
                Box(
                    Modifier.fillMaxSize().background(Color(0x66000000)),
                    contentAlignment = Alignment.Center,
                ) {
                    Card {
                        Row(
                            Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                            Spacer(Modifier.width(16.dp))
                            Text("Đang tạo file $loaiXuat…")
                        }
                    }
                }
            }
        }
    }

    fileXuat?.let { f ->
        val ctx = LocalContext.current
        AlertDialog(
            onDismissRequest = { fileXuat = null },
            title = { Text("Đã xuất file $loaiXuat") },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 300.dp).verticalScroll(rememberScrollState()),
                ) {
                    Text(f.name, fontWeight = FontWeight.SemiBold)
                    Text("${f.length() / 1024} KB")
                    Text(
                        "Lưu vào máy hoặc mở bằng ứng dụng tương ứng.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
            confirmButton = {
                Button(onClick = { chiaSe(ctx, f) }) {
                    Icon(Icons.Default.Share, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Chia sẻ / Mở")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        val ok = luuVaoDownloads(ctx, f)
                        vm.baoThongBao(
                            if (ok) "Đã lưu vào Download/LichBaoGiang" else "Dùng nút Chia sẻ để lưu file",
                        )
                        fileXuat = null
                    }) { Text("Lưu Downloads") }
                    TextButton(onClick = { fileXuat = null }) { Text("Đóng") }
                }
            },
        )
    }
}

// ------------------------------------------------------------------ thanh tiêu đề (Canh Giữa)

@Composable
private fun ThanhTieuDe(tieuDe: String, phu: String? = null, onBack: (() -> Unit)? = null) {
    Surface(color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    tieuDe,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                if (!phu.isNullOrBlank()) {
                    Text(
                        phu,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            if (onBack != null) {
                Spacer(Modifier.width(48.dp))
            } else {
                Spacer(Modifier.width(12.dp))
            }
        }
    }
}

// ------------------------------------------------------------------ màn hình chính

@Composable
private fun HomeScreen(
    state: UiState,
    onXemTuan: () -> Unit,
    onChonLop: (Long) -> Unit,
    onNhanBan: (String) -> Unit,
    onTaoLopTuMau: (Int, String, String) -> Unit,
    onSuaLop: (Long, String, String) -> Unit,
    onXoaLop: (Long) -> Unit,
    onNhapJson: () -> Unit,
    onNhapExcel: () -> Unit,
    onTaiMauExcel: () -> Unit,
    onPpct: () -> Unit,
    onTkb: () -> Unit,
    onCaiDat: () -> Unit,
    onXuatRange: (List<TuanLbg>, String, String) -> Unit,
) {
    var hoiThemLop by remember { mutableStateOf(false) }
    var hoiXuat by remember { mutableStateOf(false) }
    var hoiXoaLop by remember { mutableStateOf<Lop?>(null) }
    var hoiSuaLop by remember { mutableStateOf<Lop?>(null) }
    var kieuTao by remember { mutableStateOf("mau") }
    var khoiChon by remember { mutableStateOf(3) }
    var tenMoi by remember { mutableStateOf("") }
    var gvcnMoi by remember { mutableStateOf("") }

    val today = LocalDate.now()
    // Finding today's lessons across ALL 35 weeks for the selected class (Instant update when switching class!)
    val todayMatchWeek = state.tuan.firstOrNull { !today.isBefore(it.batDau) && !today.isAfter(it.ketThuc) }
    val todayRows = state.tuan.flatMap { it.dong }.filter { it.ngay == today }

    Column(Modifier.fillMaxSize()) {
        ThanhTieuDe(state.caiDat.tenTruong, "Năm học ${state.caiDat.namHoc}")
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Dashboard Header Card: Lịch dạy hôm nay
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Today, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Lịch dạy hôm nay (${LbgGenerator.dinhDangNgay(today)})",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                        if (state.lop != null) {
                            Text(
                                "Tuần ${todayMatchWeek?.soTuan ?: 1} • Lớp ${state.lop.ten}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Spacer(Modifier.height(6.dp))
                            if (todayRows.isNotEmpty()) {
                                todayRows.forEach { d ->
                                    Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            Modifier.size(8.dp).clip(RoundedCornerShape(4.dp))
                                                .background(MonColors.colorFor(d.tenMon)),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "${LbgGenerator.TEN_BUOI[d.buoi]} T${d.tiet}: ${d.tenMon} - ${d.tenBai}",
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            } else {
                                Text("Hôm nay không có lịch dạy.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Danh sách Lớp", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = onTaiMauExcel) {
                        Text("Tải mẫu Excel")
                    }
                }
            }
            items(state.dsLop) { lop ->
                val dangChon = lop.id == state.lop?.id
                Card(
                    Modifier.fillMaxWidth().clickable { onChonLop(lop.id) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (dangChon) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface,
                    ),
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Class, null, Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(lop.ten, fontWeight = FontWeight.SemiBold)
                            val khoi = state.khoi.firstOrNull { it.id == lop.khoiId }?.ten.orEmpty()
                            Text(
                                listOf(khoi, lop.gvcn).filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (dangChon) {
                            Text("Đang chọn", style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.width(4.dp))
                        }
                        IconButton(onClick = { hoiSuaLop = lop }) {
                            Icon(Icons.Default.Edit, "Đổi tên lớp", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { hoiXoaLop = lop }) {
                            Icon(Icons.Default.Delete, "Xoá lớp", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { hoiThemLop = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Thêm lớp mới (mẫu Khối 1..5)")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = onNhapExcel, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.FileUpload, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Nhập Excel (.xlsx)")
                        }
                        OutlinedButton(onClick = onNhapJson, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.FileUpload, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Nhập JSON")
                        }
                    }
                }
            }

            item { HorizontalDivider(Modifier.padding(vertical = 6.dp)) }
            item { Text("Soạn & Quản lý Lịch", style = MaterialTheme.typography.labelLarge) }

            item {
                TheChucNang(
                    icon = Icons.Default.CalendarMonth,
                    tieuDe = "Lịch báo giảng theo tuần",
                    moTa = "${state.tuan.size} tuần • ${state.tuanHienTai?.soTiet ?: 0} tiết/tuần",
                    onClick = onXemTuan,
                )
            }
            item {
                TheChucNang(
                    icon = Icons.Default.Description,
                    tieuDe = "Phân phối chương trình",
                    moTa = "${state.dsMon.size} môn • ${state.dsMon.sumOf { state.snapshot?.ppct?.get(it.id)?.size ?: 0 }} tiết",
                    onClick = onPpct,
                )
            }
            item {
                TheChucNang(
                    icon = Icons.Default.TableChart,
                    tieuDe = "Thời khoá biểu",
                    moTa = "${state.snapshot?.tkb?.size ?: 0} tiết cố định / tuần",
                    onClick = onTkb,
                )
            }
            item {
                TheChucNang(
                    icon = Icons.Default.Settings,
                    tieuDe = "Cài đặt trường, năm học, chữ ký",
                    moTa = "Ngày bắt đầu • số tuần • người ký",
                    onClick = onCaiDat,
                )
            }

            item { HorizontalDivider(Modifier.padding(vertical = 6.dp)) }
            item { Text("Xuất file báo cáo", style = MaterialTheme.typography.labelLarge) }
            item {
                Button(
                    onClick = { hoiXuat = true },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.lop != null && state.tuan.isNotEmpty(),
                ) {
                    Icon(Icons.Default.FileDownload, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Tùy chọn Xuất File (Word / Excel / JSON)")
                }
            }
        }
    }

    if (hoiThemLop) {
        AlertDialog(
            onDismissRequest = { hoiThemLop = false },
            title = { Text("Thêm lớp mới") },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = kieuTao == "mau",
                            onClick = { kieuTao = "mau" },
                            label = { Text("Tạo từ Khối mẫu") },
                        )
                        FilterChip(
                            selected = kieuTao == "nhanban",
                            onClick = { kieuTao = "nhanban" },
                            label = { Text("Sao chép lớp ${state.lop?.ten.orEmpty()}") },
                        )
                    }

                    if (kieuTao == "mau") {
                        Text("Chọn Khối mẫu:", style = MaterialTheme.typography.bodySmall)
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            (1..5).forEach { k ->
                                FilterChip(
                                    selected = khoiChon == k,
                                    onClick = {
                                        khoiChon = k
                                        if (tenMoi.isBlank()) tenMoi = "${k}A1"
                                    },
                                    label = { Text("Khối $k") },
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = tenMoi,
                        onValueChange = { tenMoi = it },
                        label = { Text("Tên lớp (VD: 1A1, 3A7, 5A2)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = gvcnMoi,
                        onValueChange = { gvcnMoi = it },
                        label = { Text("Giáo viên chủ nhiệm (tuỳ chọn)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (kieuTao == "mau") {
                            onTaoLopTuMau(khoiChon, tenMoi, gvcnMoi)
                        } else {
                            onNhanBan(tenMoi)
                        }
                        tenMoi = ""
                        gvcnMoi = ""
                        hoiThemLop = false
                    },
                    enabled = tenMoi.isNotBlank(),
                ) { Text("Tạo lớp") }
            },
            dismissButton = { TextButton(onClick = { hoiThemLop = false }) { Text("Huỷ") } },
        )
    }

    hoiSuaLop?.let { lopSua ->
        var tenMoiSua by remember(lopSua.id) { mutableStateOf(lopSua.ten) }
        var gvcnMoiSua by remember(lopSua.id) { mutableStateOf(lopSua.gvcn) }
        AlertDialog(
            onDismissRequest = { hoiSuaLop = null },
            title = { Text("Đổi tên lớp ${lopSua.ten}") },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = tenMoiSua,
                        onValueChange = { tenMoiSua = it },
                        label = { Text("Tên lớp (VD: 3A6, 3A6 - Chuyên)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = gvcnMoiSua,
                        onValueChange = { gvcnMoiSua = it },
                        label = { Text("Giáo viên chủ nhiệm") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSuaLop(lopSua.id, tenMoiSua, gvcnMoiSua)
                        hoiSuaLop = null
                    },
                    enabled = tenMoiSua.isNotBlank(),
                ) { Text("Lưu thay đổi") }
            },
            dismissButton = {
                TextButton(onClick = { hoiSuaLop = null }) { Text("Huỷ") }
            },
        )
    }

    hoiXoaLop?.let { lopXoa ->
        AlertDialog(
            onDismissRequest = { hoiXoaLop = null },
            title = { Text("Xoá lớp ${lopXoa.ten}?") },
            text = {
                Text("Toàn bộ Phân phối chương trình và Thời khoá biểu của lớp ${lopXoa.ten} sẽ bị xoá khỏi thiết bị.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onXoaLop(lopXoa.id)
                        hoiXoaLop = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Xoá lớp") }
            },
            dismissButton = {
                TextButton(onClick = { hoiXoaLop = null }) { Text("Huỷ") }
            },
        )
    }

    if (hoiXuat) {
        DialogXuatFileRange(
            state = state,
            onDismiss = { hoiXuat = false },
            onXuat = { weeks, baseName, kieu ->
                onXuatRange(weeks, baseName, kieu)
                hoiXuat = false
            },
        )
    }
}

@Composable
private fun DialogXuatFileRange(
    state: UiState,
    onDismiss: () -> Unit,
    onXuat: (List<TuanLbg>, String, String) -> Unit,
) {
    var kieuFile by remember { mutableStateOf("Word") }
    var giaiDoan by remember { mutableStateOf("caNam") }
    var tuTuanStr by remember { mutableStateOf("1") }
    var denTuanStr by remember { mutableStateOf("${state.tuan.size}") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tùy chọn Xuất Báo Cáo") },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Định dạng file:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(selected = kieuFile == "Word", onClick = { kieuFile = "Word" }, label = { Text("Word (.docx)") })
                    FilterChip(selected = kieuFile == "Excel", onClick = { kieuFile = "Excel" }, label = { Text("Excel (.xlsx)") })
                    FilterChip(selected = kieuFile == "JSON", onClick = { kieuFile = "JSON" }, label = { Text("JSON Data") })
                }

                Text("Khoảng thời gian xuất:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                Column {
                    listOf(
                        "tuanHienTai" to "Tuần hiện tại (Tuần ${state.tuanHienTai?.soTuan ?: 1})",
                        "giuaKy1" to "Giữa Kỳ 1 (Tuần 1 ➔ 9)",
                        "hocKy1" to "Học Kỳ 1 (Tuần 1 ➔ 18)",
                        "giuaKy2" to "Giữa Kỳ 2 (Tuần 19 ➔ 27)",
                        "hocKy2" to "Học Kỳ 2 (Tuần 19 ➔ 35)",
                        "caNam" to "Toàn bộ Cả năm (35 tuần)",
                        "tuyChon" to "Tùy chọn khoảng tuần",
                    ).forEach { (id, label) ->
                        Row(Modifier.fillMaxWidth().clickable { giaiDoan = id }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = giaiDoan == id, onClick = { giaiDoan = id })
                            Text(label, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (giaiDoan == "tuyChon") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = tuTuanStr,
                            onValueChange = { tuTuanStr = it },
                            label = { Text("Từ tuần") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = denTuanStr,
                            onValueChange = { denTuanStr = it },
                            label = { Text("Đến tuần") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val lopTen = state.lop?.ten.orEmpty()
                val targetWeeks = when (giaiDoan) {
                    "tuanHienTai" -> listOfNotNull(state.tuanHienTai)
                    "giuaKy1" -> state.tuan.filter { it.soTuan in 1..9 }
                    "hocKy1" -> state.tuan.filter { it.soTuan in 1..18 }
                    "giuaKy2" -> state.tuan.filter { it.soTuan in 19..27 }
                    "hocKy2" -> state.tuan.filter { it.soTuan in 19..35 }
                    "tuyChon" -> {
                        val tu = tuTuanStr.toIntOrNull() ?: 1
                        val den = denTuanStr.toIntOrNull() ?: state.tuan.size
                        state.tuan.filter { it.soTuan in tu..den }
                    }
                    else -> state.tuan
                }
                val baseName = "LBG_${lopTen}_${giaiDoan.uppercase()}"
                onXuat(targetWeeks, baseName, kieuFile)
            }) { Text("Xuất File") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Huỷ") } },
    )
}

@Composable
private fun TheChucNang(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tieuDe: String,
    moTa: String,
    onClick: () -> Unit,
) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(tieuDe, fontWeight = FontWeight.SemiBold)
                Text(moTa, style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.Default.ChevronRight, null)
        }
    }
}

// ------------------------------------------------------------------ xem tuần (3 Chế Độ Xem + Tăng/Giảm Font + Cấu hình Cột)

@Composable
private fun WeekScreen(
    state: UiState,
    onBack: () -> Unit,
    onChonTuan: (Int) -> Unit,
    onChonTuanTheoSo: (Int) -> Unit,
    onDatNghi: (Boolean) -> Unit,
    onSuaDongLbg: (Long, Int, String, String) -> Unit,
    onXuatRange: (List<TuanLbg>, String, String) -> Unit,
) {
    val tuan = state.tuanHienTai
    var cheDoXem by remember { mutableIntStateOf(0) } // 0 = Danh sách, 1 = Bảng A4, 2 = Lịch Theo Ngày
    var fontSizePt by remember { mutableIntStateOf(14) }
    var selectedThu by remember { mutableIntStateOf(2) } // 2 = Thứ Hai .. 6 = Thứ Sáu
    var hoiCauHinhCot by remember { mutableStateOf(false) }

    var hienBuoi by remember { mutableStateOf(true) }
    var hienPpct by remember { mutableStateOf(true) }
    var hienGhiChu by remember { mutableStateOf(true) }

    var dangSuaDong by remember { mutableStateOf<DongLbg?>(null) }
    var hoiXuat by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        ThanhTieuDe(
            tieuDe = if (tuan != null) "Tuần ${tuan.soTuan} • Lớp ${state.lop?.ten.orEmpty()}" else "Lịch báo giảng",
            phu = if (tuan != null) LbgGenerator.khoangThoiGian(tuan.batDau, tuan.ketThuc) else null,
            onBack = onBack,
        )

        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { onChonTuan(state.chiSoTuan - 1) }) {
                        Icon(Icons.Default.ChevronLeft, "Tuần trước")
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Tuần ${tuan?.soTuan ?: 0}/${state.tuan.size}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        if (tuan != null) {
                            Text(
                                "Từ ${LbgGenerator.dinhDangNgay(tuan.batDau)} đến ${LbgGenerator.dinhDangNgay(tuan.ketThuc)}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    IconButton(onClick = { onChonTuan(state.chiSoTuan + 1) }) {
                        Icon(Icons.Default.ChevronRight, "Tuần sau")
                    }
                }

                // 3 Chế Độ Xem (0: Danh sách, 1: Bảng A4, 2: Lịch Ngày) & Control Bar
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        FilterChip(
                            selected = cheDoXem == 0,
                            onClick = { cheDoXem = 0 },
                            label = { Text("Danh sách", style = MaterialTheme.typography.labelSmall) },
                        )
                        FilterChip(
                            selected = cheDoXem == 1,
                            onClick = { cheDoXem = 1 },
                            label = { Text("Bảng A4", style = MaterialTheme.typography.labelSmall) },
                        )
                        FilterChip(
                            selected = cheDoXem == 2,
                            onClick = { cheDoXem = 2 },
                            label = { Text("Theo Ngày", style = MaterialTheme.typography.labelSmall) },
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    // Font Size Controls (A- / A+)
                    TextButton(onClick = { fontSizePt = (fontSizePt - 1).coerceAtLeast(11) }) {
                        Text("A-", fontWeight = FontWeight.Bold)
                    }
                    Text("${fontSizePt}pt", style = MaterialTheme.typography.labelSmall)
                    TextButton(onClick = { fontSizePt = (fontSizePt + 1).coerceAtMost(22) }) {
                        Text("A+", fontWeight = FontWeight.Bold)
                    }

                    // Column Configuration Button
                    IconButton(onClick = { hoiCauHinhCot = true }) {
                        Icon(Icons.Default.ViewColumn, "Cấu hình cột", Modifier.size(20.dp))
                    }
                }

                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AssistChip(
                        onClick = {
                            val today = LocalDate.now()
                            val matchIndex = state.tuan.indexOfFirst {
                                !today.isBefore(it.batDau) && !today.isAfter(it.ketThuc)
                            }
                            if (matchIndex >= 0) onChonTuan(matchIndex)
                        },
                        leadingIcon = { Icon(Icons.Default.Today, null, Modifier.size(16.dp)) },
                        label = { Text("Hôm nay") },
                    )
                    Spacer(Modifier.weight(1f))
                    Text("Nghỉ lễ", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(4.dp))
                    Switch(checked = tuan?.nghi == true, onCheckedChange = onDatNghi)
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(state.tuan) { t ->
                        FilterChip(
                            selected = t.soTuan == tuan?.soTuan,
                            onClick = { onChonTuan(state.tuan.indexOf(t)) },
                            label = { Text("${t.soTuan}") },
                        )
                    }
                }
            }
        }

        if (tuan == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Chưa có dữ liệu tuần") }
        } else when (cheDoXem) {
            1 -> {
                // Chế độ 1: Preview dạng Bảng chuẩn LBG A4
                BangPreviewLbg(
                    tuan = tuan,
                    fontSizePt = fontSizePt,
                    hienBuoi = hienBuoi,
                    hienPpct = hienPpct,
                    hienGhiChu = hienGhiChu,
                    modifier = Modifier.weight(1f),
                )
            }
            2 -> {
                // Chế độ 2: Lịch Theo Ngày (Day Focus Mode)
                LichTheoNgayScreen(
                    tuan = tuan,
                    selectedThu = selectedThu,
                    fontSizePt = fontSizePt,
                    onChonThu = { selectedThu = it },
                    onSuaDong = { dangSuaDong = it },
                    modifier = Modifier.weight(1f),
                )
            }
            else -> {
                // Chế độ 0: Dạng Danh sách Thẻ Card xuôi
                LazyColumn(
                    Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    if (tuan.nghi) {
                        item {
                            Card(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                ),
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("Tuần nghỉ", fontWeight = FontWeight.Bold)
                                    Text(
                                        "Không sinh tiết cho tuần này. Tiết PPCT được dồn sang tuần kế tiếp nên " +
                                            "vẫn đủ ${state.tuan.size} tuần trong năm học.",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                    val theoThu = tuan.dong.groupBy { it.thu }
                    items(theoThu.keys.sorted()) { thu ->
                        val ds = theoThu.getValue(thu)
                        Card(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        LbgGenerator.TEN_THU.getOrElse(thu) { "" },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = (fontSizePt + 2).sp,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        LbgGenerator.dinhDangNgay(ds.first().ngay),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Text("${ds.size} tiết", style = MaterialTheme.typography.labelSmall)
                                }
                                ds.groupBy { it.buoi }.forEach { (buoi, rows) ->
                                    if (hienBuoi) {
                                        Text(
                                            LbgGenerator.TEN_BUOI.getOrElse(buoi) { "" },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                                        )
                                    }
                                    rows.forEach { d ->
                                        DongTiet(
                                            d = d,
                                            fontSizePt = fontSizePt,
                                            hienPpct = hienPpct,
                                            hienGhiChu = hienGhiChu,
                                            onClick = { dangSuaDong = d },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(tonalElevation = 3.dp) {
            Row(Modifier.fillMaxWidth().padding(10.dp)) {
                Button(onClick = { hoiXuat = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.FileDownload, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Xuất File Báo Cáo (Word / Excel / JSON)")
                }
            }
        }
    }

    if (hoiCauHinhCot) {
        AlertDialog(
            onDismissRequest = { hoiCauHinhCot = false },
            title = { Text("Cấu hình Cột Bảng LBG") },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 300.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = hienBuoi, onCheckedChange = { hienBuoi = it })
                        Text("Hiển thị cột Buổi (Sáng/Chiều)")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = hienPpct, onCheckedChange = { hienPpct = it })
                        Text("Hiển thị cột Tiết PPCT")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = hienGhiChu, onCheckedChange = { hienGhiChu = it })
                        Text("Hiển thị cột Ghi chú / Tích hợp")
                    }
                }
            },
            confirmButton = {
                Button(onClick = { hoiCauHinhCot = false }) { Text("Xong") }
            },
        )
    }

    // Dialog sửa bài dạy/ghi chú trực tiếp từ dòng tuần với Tag Tích hợp Nhanh
    dangSuaDong?.let { d ->
        var tenBai by remember(d) { mutableStateOf(d.tenBai) }
        var ghiChu by remember(d) { mutableStateOf(d.ghiChu) }
        AlertDialog(
            onDismissRequest = { dangSuaDong = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(MonColors.colorFor(d.tenMon)))
                    Spacer(Modifier.width(8.dp))
                    Text("${LbgGenerator.TEN_THU[d.thu]} • ${d.tenMon} (PPCT ${d.ppct})")
                }
            },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = tenBai,
                        onValueChange = { tenBai = it },
                        label = { Text("Tên bài dạy") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = ghiChu,
                        onValueChange = { ghiChu = it },
                        label = { Text("Ghi chú / Tích hợp") },
                        supportingText = {
                            val ngan = NoteShortener.shorten(ghiChu)
                            Text(if (ngan.isBlank()) "VD: QCN, ATGT, AI…" else "Xuất Word: $ngan")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text("Chèn nhanh Tag Tích hợp:", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(QUICK_TAGS) { tag ->
                            AssistChip(
                                onClick = {
                                    if (!ghiChu.contains(tag, ignoreCase = true)) {
                                        ghiChu = if (ghiChu.isBlank()) tag else "$ghiChu, $tag"
                                    }
                                },
                                label = { Text("+ $tag", style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSuaDongLbg(d.monId, d.ppct, tenBai, ghiChu)
                    dangSuaDong = null
                }) { Text("Lưu thay đổi") }
            },
            dismissButton = {
                TextButton(onClick = { dangSuaDong = null }) { Text("Huỷ") }
            },
        )
    }

    if (hoiXuat) {
        DialogXuatFileRange(
            state = state,
            onDismiss = { hoiXuat = false },
            onXuat = { weeks, baseName, kieu ->
                onXuatRange(weeks, baseName, kieu)
                hoiXuat = false
            },
        )
    }
}

// ------------------------------------------------------------------ Chế độ 2: Lịch Theo Ngày (Day Focus Mode)

@Composable
private fun LichTheoNgayScreen(
    tuan: TuanLbg,
    selectedThu: Int,
    onChonThu: (Int) -> Unit,
    onSuaDong: (DongLbg) -> Unit,
    modifier: Modifier = Modifier,
    fontSizePt: Int = 14,
) {
    val dayRows = tuan.dong.filter { it.thu == selectedThu }

    Column(modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp)) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            (2..6).forEach { thuNum ->
                val thuName = LbgGenerator.TEN_THU.getOrElse(thuNum) { "" }
                FilterChip(
                    selected = selectedThu == thuNum,
                    onClick = { onChonThu(thuNum) },
                    label = { Text(thuName, fontWeight = FontWeight.Bold) },
                )
            }
        }

        if (dayRows.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Không có lịch dạy trong ngày này.", style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(dayRows) { d ->
                    val color = MonColors.colorFor(d.tenMon)
                    var daDay by remember(d) { mutableStateOf(false) }

                    Card(
                        Modifier.fillMaxWidth().clickable { onSuaDong(d) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (daDay) MaterialTheme.colorScheme.surfaceVariant
                            else MaterialTheme.colorScheme.surface,
                        ),
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.width(6.dp).height(50.dp).clip(RoundedCornerShape(3.dp)).background(color))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "${LbgGenerator.TEN_BUOI[d.buoi]} - Tiết ${d.tiet}: ${d.tenMon}",
                                        fontWeight = FontWeight.Bold,
                                        color = color,
                                        fontSize = (fontSizePt + 2).sp,
                                    )
                                    if (d.ppct > 0) {
                                        Text(
                                            " (PPCT ${d.ppct})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (d.tenBai.isNotBlank()) {
                                    Text(
                                        d.tenBai,
                                        fontSize = fontSizePt.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                                if (d.ghiChu.isNotBlank()) {
                                    Text(
                                        d.ghiChu,
                                        fontSize = (fontSizePt - 2).sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                            }
                            IconButton(onClick = { daDay = !daDay }) {
                                Icon(
                                    Icons.Default.Check,
                                    "Đã dạy",
                                    tint = if (daDay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DongTiet(
    d: DongLbg,
    fontSizePt: Int = 14,
    hienPpct: Boolean = true,
    hienGhiChu: Boolean = true,
    onClick: () -> Unit,
) {
    val color = MonColors.colorFor(d.tenMon)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(4.dp).height(38.dp).clip(RoundedCornerShape(2.dp)).background(color),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            if (d.tiet > 0) d.tiet.toString() else "",
            Modifier.width(22.dp),
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
            fontSize = fontSizePt.sp,
        )
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    d.tenMon,
                    fontWeight = FontWeight.SemiBold,
                    color = color,
                    fontSize = fontSizePt.sp,
                )
                if (hienPpct && d.ppct > 0) {
                    Text(
                        "  •  PPCT ${d.ppct}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.weight(1f))
                Icon(Icons.Default.Edit, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.outline)
            }
            if (d.tenBai.isNotBlank()) {
                Text(
                    d.tenBai,
                    fontSize = (fontSizePt - 1).sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (hienGhiChu && d.ghiChu.isNotBlank()) {
                Text(
                    d.ghiChu,
                    fontSize = (fontSizePt - 3).sp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun BangPreviewLbg(
    tuan: TuanLbg,
    fontSizePt: Int = 14,
    hienBuoi: Boolean = true,
    hienPpct: Boolean = true,
    hienGhiChu: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val stateNgang = rememberScrollState()
    val stateDoc = rememberScrollState()

    Column(
        modifier
            .fillMaxSize()
            .padding(8.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
            .horizontalScroll(stateNgang)
            .verticalScroll(stateDoc),
    ) {
        // Table Header
        Row(Modifier.background(MaterialTheme.colorScheme.primaryContainer).padding(6.dp)) {
            Text("Thứ / Ngày", Modifier.width(90.dp), fontWeight = FontWeight.Bold, fontSize = fontSizePt.sp)
            if (hienBuoi) Text("Buổi", Modifier.width(50.dp), fontWeight = FontWeight.Bold, fontSize = fontSizePt.sp)
            Text("Tiết", Modifier.width(40.dp), fontWeight = FontWeight.Bold, fontSize = fontSizePt.sp)
            Text("Môn học", Modifier.width(110.dp), fontWeight = FontWeight.Bold, fontSize = fontSizePt.sp)
            if (hienPpct) Text("PPCT", Modifier.width(50.dp), fontWeight = FontWeight.Bold, fontSize = fontSizePt.sp)
            Text("Tên bài dạy", Modifier.width(220.dp), fontWeight = FontWeight.Bold, fontSize = fontSizePt.sp)
            if (hienGhiChu) Text("Ghi chú", Modifier.width(140.dp), fontWeight = FontWeight.Bold, fontSize = fontSizePt.sp)
        }
        HorizontalDivider()

        if (tuan.nghi) {
            Text("TUẦN NGHĨ", Modifier.padding(16.dp), fontWeight = FontWeight.Bold)
        } else {
            tuan.dong.forEach { d ->
                Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(LbgGenerator.TEN_THU.getOrElse(d.thu) { "" }, Modifier.width(90.dp), fontSize = (fontSizePt - 2).sp)
                    if (hienBuoi) Text(LbgGenerator.TEN_BUOI.getOrElse(d.buoi) { "" }, Modifier.width(50.dp), fontSize = (fontSizePt - 2).sp)
                    Text("${d.tiet}", Modifier.width(40.dp), fontSize = (fontSizePt - 2).sp)
                    Text(
                        d.tenMon,
                        Modifier.width(110.dp),
                        fontWeight = FontWeight.SemiBold,
                        color = MonColors.colorFor(d.tenMon),
                        fontSize = (fontSizePt - 2).sp,
                    )
                    if (hienPpct) Text("${d.ppct}", Modifier.width(50.dp), fontSize = (fontSizePt - 2).sp)
                    Text(d.tenBai, Modifier.width(220.dp), fontSize = (fontSizePt - 2).sp, maxLines = 2)
                    if (hienGhiChu) Text(d.ghiChu, Modifier.width(140.dp), fontSize = (fontSizePt - 4).sp)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

// ------------------------------------------------------------------ PPCT

@Composable
private fun PpctScreen(
    state: UiState,
    onBack: () -> Unit,
    onMoMon: (Long) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        ThanhTieuDe("Phân phối chương trình", "Lớp ${state.lop?.ten.orEmpty()}", onBack)
        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.dsMon) { mon ->
                val ds = state.snapshot?.ppct?.get(mon.id).orEmpty()
                val color = MonColors.colorFor(mon.ten)
                Card(Modifier.fillMaxWidth().clickable { onMoMon(mon.id) }) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(5.dp).height(40.dp).clip(RoundedCornerShape(3.dp)).background(color))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(mon.ten, fontWeight = FontWeight.SemiBold, color = color)
                            Text("${ds.size} tiết", style = MaterialTheme.typography.bodySmall)
                        }
                        if (mon.laBoMon) {
                            AssistChip(onClick = {}, label = { Text("Bộ môn") })
                        }
                        Icon(Icons.Default.ChevronRight, null)
                    }
                }
            }
        }
    }
}

@Composable
private fun PpctMonScreen(
    state: UiState,
    monId: Long,
    onBack: () -> Unit,
    onSua: (PpctTiet, String, String) -> Unit,
    onThem: (Mon) -> Unit,
    onXoa: (PpctTiet) -> Unit,
) {
    val mon = state.dsMon.firstOrNull { it.id == monId }
    val ds = state.snapshot?.ppct?.get(monId).orEmpty()
    var dangSua by remember { mutableStateOf<PpctTiet?>(null) }
    val color = MonColors.colorFor(mon?.ten.orEmpty())

    Column(Modifier.fillMaxSize()) {
        ThanhTieuDe(mon?.ten ?: "Môn học", "${ds.size} tiết", onBack)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ds, key = { it.id }) { p ->
                Card(Modifier.fillMaxWidth().clickable { dangSua = p }) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${p.tiet}",
                            Modifier.width(34.dp),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            color = color,
                        )
                        Column(Modifier.weight(1f)) {
                            Text(p.tenBai, style = MaterialTheme.typography.bodyMedium)
                            if (p.ghiChu.isNotBlank()) {
                                Text(p.ghiChu, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Icon(Icons.Default.Edit, null, Modifier.size(16.dp))
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = { mon?.let(onThem) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Thêm tiết tiếp theo")
                }
            }
        }
    }

    dangSua?.let { p ->
        var tenBai by remember(p.id) { mutableStateOf(p.tenBai) }
        var ghiChu by remember(p.id) { mutableStateOf(p.ghiChu) }
        AlertDialog(
            onDismissRequest = { dangSua = null },
            title = { Text("Tiết ${p.tiet} - ${mon?.ten.orEmpty()}") },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = tenBai,
                        onValueChange = { tenBai = it },
                        label = { Text("Tên bài dạy") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = ghiChu,
                        onValueChange = { ghiChu = it },
                        label = { Text("Ghi chú / Tích hợp") },
                        supportingText = {
                            val ngan = NoteShortener.shorten(ghiChu)
                            Text(if (ngan.isBlank()) "VD: QCN, ATGT, AI…" else "Xuất Word: $ngan")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Chèn nhanh Tag Tích hợp:", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(QUICK_TAGS) { tag ->
                            AssistChip(
                                onClick = {
                                    if (!ghiChu.contains(tag, ignoreCase = true)) {
                                        ghiChu = if (ghiChu.isBlank()) tag else "$ghiChu, $tag"
                                    }
                                },
                                label = { Text("+ $tag", style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSua(p, tenBai, ghiChu)
                    dangSua = null
                }) { Text("Lưu") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        onXoa(p)
                        dangSua = null
                    }) { Text("Xoá từ tiết này") }
                    TextButton(onClick = { dangSua = null }) { Text("Huỷ") }
                }
            },
        )
    }
}

// ------------------------------------------------------------------ TKB

@Composable
private fun TkbScreen(
    state: UiState,
    onBack: () -> Unit,
    onDoiMon: (vn.lequangthe.lichbaogiang.data.TkbSlot, Long) -> Unit,
) {
    val tkb = state.snapshot?.tkb.orEmpty()
    val dsThu = tkb.map { it.thu }.distinct().sorted()
    var suaSlot by remember { mutableStateOf<vn.lequangthe.lichbaogiang.data.TkbSlot?>(null) }

    Column(Modifier.fillMaxSize()) {
        ThanhTieuDe("Thời khoá biểu", "${tkb.size} tiết / tuần • Lớp ${state.lop?.ten.orEmpty()}", onBack)
        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(dsThu) { thu ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            LbgGenerator.TEN_THU.getOrElse(thu) { "" },
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        listOf(0, 1).forEach { buoi ->
                            val slots = tkb.filter { it.thu == thu && it.buoi == buoi }.sortedBy { it.tiet }
                            if (slots.isNotEmpty()) {
                                Text(
                                    LbgGenerator.TEN_BUOI[buoi],
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                                slots.forEach { s ->
                                    val ten = state.dsMon.firstOrNull { it.id == s.monId }?.ten.orEmpty()
                                    val color = MonColors.colorFor(ten)
                                    Row(
                                        Modifier.fillMaxWidth().clickable { suaSlot = s }.padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(color))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Tiết ${s.tiet}", Modifier.width(55.dp), style = MaterialTheme.typography.bodySmall)
                                        Text(ten, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = color)
                                        Icon(Icons.Default.Edit, null, Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    suaSlot?.let { s ->
        AlertDialog(
            onDismissRequest = { suaSlot = null },
            title = { Text("${LbgGenerator.TEN_THU[s.thu]} • ${LbgGenerator.TEN_BUOI[s.buoi]} • Tiết ${s.tiet}") },
            text = {
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    items(state.dsMon) { m ->
                        val color = MonColors.colorFor(m.ten)
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable {
                                    onDoiMon(s, m.id)
                                    suaSlot = null
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(color))
                            Spacer(Modifier.width(10.dp))
                            Text(m.ten, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = color)
                            if (m.id == s.monId) Text("✓", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { suaSlot = null }) { Text("Đóng") } },
        )
    }
}

// ------------------------------------------------------------------ cài đặt

@Composable
private fun CaiDatScreen(
    state: UiState,
    onBack: () -> Unit,
    onLuu: (CaiDat) -> Unit,
) {
    val cd = state.caiDat
    var tenTruong by remember(cd.id) { mutableStateOf(cd.tenTruong) }
    var namHoc by remember(cd.id) { mutableStateOf(cd.namHoc) }
    var ngayBatDau by remember(cd.id) { mutableStateOf(cd.ngayBatDau) }
    var soTuan by remember(cd.id) { mutableStateOf(cd.soTuan.toString()) }
    var diaDanh by remember(cd.id) { mutableStateOf(cd.diaDanh) }
    var toTruong by remember(cd.id) { mutableStateOf(cd.toTruong) }
    var nguoiSoan by remember(cd.id) { mutableStateOf(cd.nguoiSoan) }
    var hieuTruong by remember(cd.id) { mutableStateOf(cd.hieuTruong) }
    var kieuNgayKy by remember(cd.id) { mutableStateOf(cd.kieuNgayKy) }
    var ngayKyCoDinh by remember(cd.id) { mutableStateOf(cd.ngayKyCoDinh) }

    Column(Modifier.fillMaxSize()) {
        ThanhTieuDe("Cài đặt", "Thông tin trường, năm học và chữ ký", onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(tenTruong, { tenTruong = it }, label = { Text("Tên trường") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(namHoc, { namHoc = it }, label = { Text("Năm học") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(
                    ngayBatDau,
                    { ngayBatDau = it },
                    label = { Text("Ngày bắt đầu") },
                    supportingText = { Text("yyyy-MM-dd") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
            }
            OutlinedTextField(
                soTuan,
                { soTuan = it.filter { c -> c.isDigit() } },
                label = { Text("Số tuần của năm học") },
                supportingText = { Text("Mặc định 35, cho phép 30–40") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Text("Chữ ký cuối file", style = MaterialTheme.typography.labelLarge)
            OutlinedTextField(diaDanh, { diaDanh = it }, label = { Text("Địa danh trong dòng ngày ký") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(toTruong, { toTruong = it }, label = { Text("Tổ trưởng") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(nguoiSoan, { nguoiSoan = it }, label = { Text("Người soạn (GVCN)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(hieuTruong, { hieuTruong = it }, label = { Text("Hiệu trưởng / Phó hiệu trưởng") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

            Text("Ngày ký", style = MaterialTheme.typography.labelLarge)
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = kieuNgayKy == "auto",
                    onClick = { kieuNgayKy = "auto" },
                    label = { Text("Tự động") },
                )
                FilterChip(
                    selected = kieuNgayKy == "coDinh",
                    onClick = { kieuNgayKy = "coDinh" },
                    label = { Text("Chọn ngày") },
                )
                FilterChip(
                    selected = kieuNgayKy == "trong",
                    onClick = { kieuNgayKy = "trong" },
                    label = { Text("Để trống") },
                )
            }
            Text(
                when (kieuNgayKy) {
                    "trong" -> "Dòng ngày ký in ra \"…, ngày .... tháng .... năm 20...\" để ký tay."
                    "coDinh" -> "Dùng đúng ngày bên dưới cho mọi lần xuất (yyyy-MM-dd)."
                    else -> "Tự điền thứ Hai của tuần liền trước tuần đầu tiên được xuất."
                },
                style = MaterialTheme.typography.bodySmall,
            )
            if (kieuNgayKy == "coDinh") {
                OutlinedTextField(
                    ngayKyCoDinh,
                    { ngayKyCoDinh = it },
                    label = { Text("Ngày ký (yyyy-MM-dd)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val so = soTuan.toIntOrNull()?.coerceIn(30, 40) ?: 35
                    onLuu(
                        cd.copy(
                            tenTruong = tenTruong.trim(),
                            namHoc = namHoc.trim(),
                            ngayBatDau = ngayBatDau.trim(),
                            soTuan = so,
                            diaDanh = diaDanh.trim(),
                            toTruong = toTruong.trim(),
                            nguoiSoan = nguoiSoan.trim(),
                            hieuTruong = hieuTruong.trim(),
                            kieuNgayKy = kieuNgayKy,
                            ngayKyCoDinh = ngayKyCoDinh.trim(),
                        ),
                    )
                    onBack()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Lưu cài đặt") }
            Spacer(Modifier.height(16.dp))
        }
    }
}

// ------------------------------------------------------------------ chia sẻ file

private fun chiaSe(context: Context, f: File) {
    val mime = when {
        f.name.endsWith(".xlsx") -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        f.name.endsWith(".json") -> "application/json"
        else -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TITLE, f.name)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Mở hoặc chia sẻ ${f.name}"))
}

private fun luuVaoDownloads(context: Context, f: File): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
    return runCatching {
        val mime = when {
            f.name.endsWith(".xlsx") -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            f.name.endsWith(".json") -> "application/json"
            else -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, f.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                Environment.DIRECTORY_DOWNLOADS + "/LichBaoGiang",
            )
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: return false
        context.contentResolver.openOutputStream(uri)?.use { out ->
            f.inputStream().use { it.copyTo(out) }
        }
        true
    }.getOrDefault(false)
}
