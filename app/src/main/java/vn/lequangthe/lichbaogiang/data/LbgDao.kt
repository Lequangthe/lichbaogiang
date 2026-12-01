package vn.lequangthe.lichbaogiang.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert

@Dao
interface LbgDao {

    // ---------- cài đặt ----------
    @Query("SELECT * FROM cai_dat WHERE id = 1")
    suspend fun caiDat(): CaiDat?

    @Upsert
    suspend fun luuCaiDat(c: CaiDat)

    // ---------- khối / lớp ----------
    @Query("SELECT * FROM khoi ORDER BY thuTu")
    suspend fun khoi(): List<Khoi>

    @Insert
    suspend fun themKhoi(k: Khoi): Long

    @Query("SELECT * FROM lop ORDER BY ten")
    suspend fun lop(): List<Lop>

    @Query("SELECT * FROM lop WHERE id = :id")
    suspend fun lopTheoId(id: Long): Lop?

    @Insert
    suspend fun themLop(l: Lop): Long

    @Update
    suspend fun suaLop(l: Lop)

    @Query("DELETE FROM lop WHERE id = :id")
    suspend fun xoaLop(id: Long)

    // ---------- môn ----------
    @Query("SELECT * FROM mon WHERE lopId = :lopId ORDER BY thuTu, ten")
    suspend fun mon(lopId: Long): List<Mon>

    @Insert
    suspend fun themMon(list: List<Mon>): List<Long>

    @Query("SELECT * FROM mon WHERE id = :id")
    suspend fun monTheoId(id: Long): Mon?

    // ---------- PPCT ----------
    @Query("SELECT * FROM ppct WHERE monId = :monId ORDER BY tiet")
    suspend fun ppctCuaMon(monId: Long): List<PpctTiet>

    @Query(
        "SELECT p.* FROM ppct p INNER JOIN mon m ON m.id = p.monId " +
            "WHERE m.lopId = :lopId ORDER BY m.thuTu, p.tiet"
    )
    suspend fun ppctCuaLop(lopId: Long): List<PpctTiet>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun themPpct(list: List<PpctTiet>)

    @Update
    suspend fun suaPpct(p: PpctTiet)

    @Query("DELETE FROM ppct WHERE monId = :monId AND tiet >= :tuTiet")
    suspend fun xoaPpctTu(monId: Long, tuTiet: Int)

    // ---------- TKB ----------
    @Query("SELECT * FROM tkb WHERE lopId = :lopId ORDER BY thu, buoi, tiet")
    suspend fun tkb(lopId: Long): List<TkbSlot>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun themTkb(list: List<TkbSlot>)

    @Update
    suspend fun suaTkb(t: TkbSlot)

    @Query("DELETE FROM tkb WHERE id = :id")
    suspend fun xoaTkb(id: Long)

    // ---------- tuần ----------
    @Query("SELECT * FROM tuan WHERE lopId = :lopId ORDER BY soTuan")
    suspend fun tuanInfo(lopId: Long): List<TuanInfo>

    @Query("SELECT * FROM tuan WHERE lopId = :lopId AND soTuan = :soTuan LIMIT 1")
    suspend fun tuanInfoTheoSoTuan(lopId: Long, soTuan: Int): TuanInfo?

    @Upsert
    suspend fun luuTuanInfo(t: TuanInfo)

    // ---------- kiểm tra seed ----------
    @Query("SELECT COUNT(*) FROM mon")
    suspend fun soMon(): Int
}
