package vn.lequangthe.lichbaogiang.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CaiDat::class, Khoi::class, Lop::class, Mon::class,
        PpctTiet::class, TkbSlot::class, TuanInfo::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): LbgDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "lbg.db",
                ).build().also { INSTANCE = it }
            }
    }
}

/**
 * Nạp dữ liệu lần đầu: đọc `assets/lbg_3a6_model.json` (35 tuần lớp 3A6 đã kiểm chứng
 * khớp file vàng) rồi tách thành Khối → Lớp → Môn → PPCT → TKB.
 */
object Seeder {

    suspend fun seedIfEmpty(context: Context, dao: LbgDao) {
        if (dao.soMon() > 0) return
        seedLopFromAsset(context, dao, khoiNum = 3, tenLop = "3A6", gvcn = "Lê Quang Thế")
    }

    suspend fun seedLopFromAsset(
        context: Context,
        dao: LbgDao,
        khoiNum: Int,
        tenLop: String,
        gvcn: String = "",
    ): Long {
        val assetName = "lbg_k${khoiNum}_model.json"
        val text = runCatching {
            context.assets.open(assetName).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrElse {
            context.assets.open("lbg_3a6_model.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        }

        val seed = SeedParser.parse(text)

        val caiDatHienTai = dao.caiDat()
        if (caiDatHienTai == null) {
            val caiDat = CaiDat(
                tenTruong = "Trường Tiểu học Phú Thuận",
                namHoc = seed.namHoc,
                ngayBatDau = seed.ngayBatDau,
                soTuan = seed.soTuan,
            )
            dao.luuCaiDat(caiDat)
        }

        val dsKhoi = dao.khoi()
        val tenKhoi = "Khối $khoiNum"
        val khoiId = dsKhoi.firstOrNull { it.ten.equals(tenKhoi, ignoreCase = true) }?.id
            ?: dao.themKhoi(Khoi(ten = tenKhoi, thuTu = khoiNum))

        val lopId = dao.themLop(Lop(khoiId = khoiId, ten = tenLop, gvcn = gvcn))

        val ids = dao.themMon(
            seed.mon.map { Mon(lopId = lopId, ten = it.ten, laBoMon = it.laBoMon, thuTu = it.thuTu) },
        )
        val monId = seed.mon.mapIndexed { i, m -> m.ten to ids[i] }.toMap()

        // ---- PPCT ----
        val rows = ArrayList<PpctTiet>()
        for (r in seed.ppct) {
            val id = monId[r.mon] ?: continue
            rows += PpctTiet(monId = id, tiet = r.tiet, tenBai = r.tenBai, ghiChu = r.ghiChu)
        }
        rows.chunked(300).forEach { dao.themPpct(it) }

        // ---- TKB ----
        val slots = ArrayList<TkbSlot>()
        for (r in seed.tkb) {
            val id = monId[r.mon] ?: continue
            slots += TkbSlot(lopId = lopId, thu = r.thu, buoi = r.buoi, tiet = r.tiet, monId = id)
        }
        slots.chunked(300).forEach { dao.themTkb(it) }

        return lopId
    }
}
