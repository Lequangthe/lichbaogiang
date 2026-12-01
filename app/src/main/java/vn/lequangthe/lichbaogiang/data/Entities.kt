package vn.lequangthe.lichbaogiang.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Thông tin chung của trường/năm học + người ký (1 dòng duy nhất). */
@Entity(tableName = "cai_dat")
data class CaiDat(
    @PrimaryKey val id: Int = 1,
    val tenTruong: String = "Trường Tiểu học Phú Thuận",
    val namHoc: String = "2026-2027",
    val ngayBatDau: String = "2026-09-07",
    val soTuan: Int = 35,
    val diaDanh: String = "Long Phú Thuận",
    val toTruong: String = "Đặng Thị Thắm",
    val nguoiSoan: String = "Lê Quang Thế",
    val hieuTruong: String = "Lê Hữu Quí",
    /** auto = thứ Hai tuần liền trước; trong = để trống cho ký tay; coDinh = dùng [ngayKyCoDinh] */
    val kieuNgayKy: String = "auto",
    /** yyyy-MM-dd, chỉ dùng khi kieuNgayKy = coDinh */
    val ngayKyCoDinh: String = "",
)

@Entity(tableName = "khoi")
data class Khoi(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ten: String,
    val thuTu: Int,
)

@Entity(
    tableName = "lop",
    foreignKeys = [
        ForeignKey(
            entity = Khoi::class, parentColumns = ["id"], childColumns = ["khoiId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("khoiId")],
)
data class Lop(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val khoiId: Long,
    val ten: String,
    val gvcn: String = "",
)

@Entity(
    tableName = "mon",
    foreignKeys = [
        ForeignKey(
            entity = Lop::class, parentColumns = ["id"], childColumns = ["lopId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["lopId", "ten"], unique = true)],
)
data class Mon(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lopId: Long,
    val ten: String,
    val laBoMon: Boolean = false,
    val thuTu: Int = 0,
)

@Entity(
    tableName = "ppct",
    foreignKeys = [
        ForeignKey(
            entity = Mon::class, parentColumns = ["id"], childColumns = ["monId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["monId", "tiet"], unique = true)],
)
data class PpctTiet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val monId: Long,
    val tiet: Int,
    val tenBai: String,
    val ghiChu: String = "",
)

@Entity(
    tableName = "tkb",
    foreignKeys = [
        ForeignKey(
            entity = Lop::class, parentColumns = ["id"], childColumns = ["lopId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = Mon::class, parentColumns = ["id"], childColumns = ["monId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["lopId", "thu", "buoi", "tiet"], unique = true), Index("monId")],
)
data class TkbSlot(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lopId: Long,
    /** 2 = Thứ Hai … 7 = Thứ Bảy */
    val thu: Int,
    /** 0 = sáng, 1 = chiều */
    val buoi: Int,
    /** 1..4 */
    val tiet: Int,
    val monId: Long,
)

/** Ghi đè theo tuần: tuần nghỉ (Tết, lễ) hoặc đổi ngày bắt đầu. */
@Entity(
    tableName = "tuan",
    foreignKeys = [
        ForeignKey(
            entity = Lop::class, parentColumns = ["id"], childColumns = ["lopId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["lopId", "soTuan"], unique = true)],
)
data class TuanInfo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lopId: Long,
    val soTuan: Int,
    val nghi: Boolean = false,
    /** yyyy-MM-dd, null = tự tính theo tuần trước */
    val ngayBatDau: String? = null,
)
