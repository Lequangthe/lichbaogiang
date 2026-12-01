package vn.lequangthe.lichbaogiang.export

import android.content.Context
import vn.lequangthe.lichbaogiang.core.DongLbg
import vn.lequangthe.lichbaogiang.core.LbgGenerator
import vn.lequangthe.lichbaogiang.core.LopSnapshot
import vn.lequangthe.lichbaogiang.core.TuanLbg
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node

/**
 * Xuất Word bằng cách điền vào template 1 tuần (assets/template_lbg_tuan.docx).
 *
 * Template giữ nguyên 100% XML của bảng tuần 12 trong file vàng: khổ A4, lề,
 * font Times New Roman, 37 dòng, ô gộp Thứ/ngày + Buổi, cột rộng 10313 twips.
 * App chỉ thay chữ trong ô nên bản xuất ra giống hệt file mẫu của trường.
 */
object DocxExporter {

    private const val W = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
    private const val XML_NS = "http://www.w3.org/XML/1998/namespace"
    private const val TEMPLATE = "template_lbg_tuan.docx"

    /** Ghi file vào filesDir/exports và trả về File để chia sẻ/in. */
    fun xuatFile(
        context: Context,
        snapshot: LopSnapshot,
        weeks: List<TuanLbg>,
        tenFile: String,
        ngayKy: LocalDate? = null,
    ): File {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val f = File(dir, tenFile)
        f.writeBytes(build(context, snapshot, weeks, ngayKy))
        return f
    }

    /**
     * @param ngayKy ngày ghi ở dòng "..., ngày ... tháng ... năm ..." của bảng ký.
     *  null = để trống (ký tay). Mặc định = thứ Hai của tuần liền trước tuần đầu tiên.
     */
    fun build(
        context: Context,
        snapshot: LopSnapshot,
        weeks: List<TuanLbg>,
        ngayKy: LocalDate? = null,
    ): ByteArray = build(context.assets.open(TEMPLATE).readBytes(), snapshot, weeks, ngayKy)

    /** Bản thuần JVM (dùng cho unit test): nhận thẳng nội dung `template_lbg_tuan.docx`. */
    fun build(
        template: ByteArray,
        snapshot: LopSnapshot,
        weeks: List<TuanLbg>,
        ngayKy: LocalDate? = null,
    ): ByteArray {
        require(weeks.isNotEmpty()) { "Chưa chọn tuần nào để xuất" }
        val entries = readZip(template)
        val docXml = entries["word/document.xml"]
            ?: error("Template thiếu word/document.xml")

        val dom = parse(docXml)
        val body = dom.getElementsByTagNameNS(W, "body").item(0) as Element

        // 2 bảng gốc: bảng tuần (đầu) và bảng ký (cuối)
        val tables = childElems(body, "tbl")
        require(tables.size >= 2) { "Template phải có bảng tuần + bảng ký" }
        val mauTuan = tables.first()
        val mauKy = tables.last()
        val paraMau = childElems(body, "p").firstOrNull()

        // xoá hết nội dung cũ, giữ sectPr
        val sectPr = childElems(body, "sectPr").firstOrNull()
        val con = ArrayList<Node>()
        var n = body.firstChild
        while (n != null) {
            con += n
            n = n.nextSibling
        }
        con.forEach { if (it !== sectPr) body.removeChild(it) }

        fun chenTruoc(node: Node) {
            if (sectPr != null) body.insertBefore(node, sectPr) else body.appendChild(node)
        }

        weeks.forEachIndexed { i, tuan ->
            if (i > 0) {
                chenTruoc(taoNgotTrang(dom, paraMau))
            }
            val tbl = mauTuan.cloneNode(true) as Element
            dienBangTuan(dom, tbl, tuan)
            chenTruoc(tbl)
        }

        // 1 dòng đệm + bảng ký
        if (paraMau != null) {
            val p = paraMau.cloneNode(true) as Element
            xoaChu(p)
            chenTruoc(p)
        }
        val ky = mauKy.cloneNode(true) as Element
        dienBangKy(dom, ky, snapshot, ngayKy)
        chenTruoc(ky)

        entries["word/document.xml"] = serialize(dom)
        return writeZip(entries)
    }

    // ------------------------------------------------------------------ điền

    private fun dienBangTuan(dom: Document, tbl: Element, tuan: TuanLbg) {
        val rows = childElems(tbl, "tr")
        if (rows.size < 6) return

        // r1 = TUẦN n ; r2 = Thời gian thực hiện
        rows.getOrNull(1)?.let { datOC(dom, it, 0, listOf("TUẦN ${tuan.soTuan}")) }
        rows.getOrNull(2)?.let {
            datOC(
                dom, it, 0,
                listOf("Thời gian thực hiện: " + LbgGenerator.khoangThoiGian(tuan.batDau, tuan.ketThuc)),
            )
        }

        val dong = tuan.dong
        val batDauDong = 5
        for (k in dong.indices) {
            val r = rows.getOrNull(batDauDong + k) ?: break
            val d = dong[k]
            val truoc = if (k > 0) dong[k - 1] else null
            val moiNgay = truoc == null || truoc.thu != d.thu
            val moiBuoi = moiNgay || truoc?.buoi != d.buoi
            val giaTri = listOf(
                if (moiNgay) LbgGenerator.dongThuNgay(d.thu, d.ngay) else emptyList(),
                if (moiBuoi) listOf(LbgGenerator.TEN_BUOI.getOrElse(d.buoi) { "" }) else emptyList(),
                listOf(if (d.tiet > 0) d.tiet.toString() else ""),
                listOf(d.tenMon),
                listOf(if (d.ppct > 0) d.ppct.toString() else ""),
                listOf(d.tenBai),
                listOf(d.ghiChu),
            )
            giaTri.forEachIndexed { cot, lines ->
                if (lines.isNotEmpty()) {
                    datOC(dom, r, cot, lines, chiKhiKhongGop = true, coChu = if (cot == 0) 24 else 28)
                }
            }
        }
    }

    private fun dienBangKy(dom: Document, tbl: Element, s: LopSnapshot, ngayKy: LocalDate?) {
        val rows = childElems(tbl, "tr")
        val cd = s.caiDat
        rows.getOrNull(0)?.let { r ->
            val tcs = childElems(r, "tc")
            tcs.getOrNull(1)?.let {
                val dong = if (ngayKy != null) {
                    LbgGenerator.dongNgayKy(cd.diaDanh, ngayKy)
                } else {
                    LbgGenerator.dongNgayKyTrong(cd.diaDanh)
                }
                datChuTrongO(dom, it, listOf(dong))
            }
        }
        rows.getOrNull(1)?.let { r ->
            val tcs = childElems(r, "tc")
            tcs.getOrNull(0)?.let { datTenCuoi(dom, it, cd.toTruong, "TỔ TRƯỞNG") }
            tcs.getOrNull(1)?.let { datTenCuoi(dom, it, cd.nguoiSoan, "NGƯỜI SOẠN") }
        }
        rows.getOrNull(2)?.let { r ->
            val tcs = childElems(r, "tc")
            tcs.getOrNull(0)?.let { datTenCuoi(dom, it, cd.hieuTruong, "HIỆU TRƯỞNG") }
        }
    }

    /** Ghi tên vào paragraph cuối của ô (ô có sẵn các dòng DUYỆT / chức danh / trống). */
    private fun datTenCuoi(dom: Document, tc: Element, ten: String, macDinh: String) {
        val ps = childElems(tc, "p")
        val p = ps.lastOrNull() ?: return
        datChu(dom, p, listOf(ten.ifBlank { " " }))
        if (ten.isBlank() && ps.size >= 2) {
            // không có tên: vẫn giữ 1 dòng trống để ký tay
            return
        }
    }

    /** Ghi chữ vào ô thứ [cot] của dòng; bỏ qua ô gộp dọc (vMerge continue). */
    private fun datOC(
        dom: Document,
        tr: Element,
        cot: Int,
        lines: List<String>,
        chiKhiKhongGop: Boolean = false,
        coChu: Int = 28,
    ) {
        val tcs = childElems(tr, "tc")
        val tc = tcs.getOrNull(cot) ?: return
        if (chiKhiKhongGop && laOMergeTiep(tc)) return
        datChuTrongO(dom, tc, lines, coChu)
    }

    private fun datChuTrongO(dom: Document, tc: Element, lines: List<String>, coChu: Int = 28) {
        val ps = childElems(tc, "p")
        val p = ps.firstOrNull() ?: return
        ps.drop(1).forEach { tc.removeChild(it) }
        datChu(dom, p, lines, coChu)
    }

    /** Thay toàn bộ run của paragraph bằng [lines], giữ pPr (căn lề) + font Times New Roman. */
    private fun datChu(dom: Document, p: Element, lines: List<String>, coChu: Int = 28) {
        val pPr = childElems(p, "pPr").firstOrNull()
        val rPr = childElems(p, "r").firstNotNullOfOrNull { childElems(it, "rPr").firstOrNull() }
            ?: taoRPr(dom, coChu)
        val con = ArrayList<Node>()
        var n = p.firstChild
        while (n != null) {
            con += n
            n = n.nextSibling
        }
        con.forEach { if (it !== pPr) p.removeChild(it) }

        val sach = lines.filter { it.isNotEmpty() }
        if (sach.isEmpty()) return
        sach.forEachIndexed { i, line ->
            if (i > 0) {
                val rBr = dom.createElementNS(W, "w:r")
                rBr.appendChild(dom.createElementNS(W, "w:br"))
                p.appendChild(rBr)
            }
            val r = dom.createElementNS(W, "w:r")
            r.appendChild(rPr.cloneNode(true))
            val t = dom.createElementNS(W, "w:t")
            t.setAttributeNS(XML_NS, "xml:space", "preserve")
            t.textContent = line
            r.appendChild(t)
            p.appendChild(r)
        }
    }

    /**
     * Template đã xoá run của các ô dữ liệu (chỉ còn pPr) nên phải tự tạo rPr.
     * Dùng đúng font của trường: Times New Roman, 12pt cho ô Thứ/ngày, 14pt cho phần còn lại.
     */
    private fun taoRPr(dom: Document, coChu: Int): Element {
        val rPr = dom.createElementNS(W, "w:rPr")
        val fonts = dom.createElementNS(W, "w:rFonts")
        fonts.setAttributeNS(W, "w:ascii", "Times New Roman")
        fonts.setAttributeNS(W, "w:hAnsi", "Times New Roman")
        fonts.setAttributeNS(W, "w:cs", "Times New Roman")
        rPr.appendChild(fonts)
        val sz = dom.createElementNS(W, "w:sz")
        sz.setAttributeNS(W, "w:val", coChu.toString())
        rPr.appendChild(sz)
        val szCs = dom.createElementNS(W, "w:szCs")
        szCs.setAttributeNS(W, "w:val", coChu.toString())
        rPr.appendChild(szCs)
        return rPr
    }

    private fun laOMergeTiep(tc: Element): Boolean {
        val pr = childElems(tc, "tcPr").firstOrNull() ?: return false
        val vm = childElems(pr, "vMerge").firstOrNull() ?: return false
        val v = vm.getAttributeNS(W, "val")
        return v.isEmpty() || v == "continue"
    }

    private fun xoaChu(p: Element) {
        val pPr = childElems(p, "pPr").firstOrNull()
        val con = ArrayList<Node>()
        var n = p.firstChild
        while (n != null) {
            con += n
            n = n.nextSibling
        }
        con.forEach { if (it !== pPr) p.removeChild(it) }
    }

    private fun taoNgotTrang(dom: Document, mau: Element?): Element {
        val p = (mau?.cloneNode(true) as? Element) ?: dom.createElementNS(W, "w:p")
        xoaChu(p)
        val r = dom.createElementNS(W, "w:r")
        val br = dom.createElementNS(W, "w:br")
        br.setAttributeNS(W, "w:type", "page")
        r.appendChild(br)
        p.appendChild(r)
        return p
    }

    // ------------------------------------------------------------------ zip/xml

    private fun childElems(parent: Element, local: String): List<Element> {
        val out = ArrayList<Element>()
        var n = parent.firstChild
        while (n != null) {
            if (n is Element && n.localName == local) out += n
            n = n.nextSibling
        }
        return out
    }

    private fun parse(bytes: ByteArray): Document {
        val f = DocumentBuilderFactory.newInstance()
        f.isNamespaceAware = true
        runCatching { f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        return f.newDocumentBuilder().parse(ByteArrayInputStream(bytes))
    }

    private fun serialize(dom: Document): ByteArray {
        val t = TransformerFactory.newInstance().newTransformer()
        t.setOutputProperty(OutputKeys.ENCODING, "UTF-8")
        t.setOutputProperty(OutputKeys.INDENT, "no")
        t.setOutputProperty(OutputKeys.STANDALONE, "yes")
        val out = ByteArrayOutputStream()
        t.transform(DOMSource(dom), StreamResult(out))
        return out.toByteArray()
    }

    private fun readZip(bytes: ByteArray): LinkedHashMap<String, ByteArray> {
        val map = LinkedHashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zin ->
            var e: ZipEntry? = zin.nextEntry
            while (e != null) {
                if (!e.isDirectory) map[e.name] = zin.readBytes()
                zin.closeEntry()
                e = zin.nextEntry
            }
        }
        return map
    }

    private fun writeZip(entries: Map<String, ByteArray>): ByteArray {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { zout ->
            entries.forEach { (name, data) ->
                zout.putNextEntry(ZipEntry(name))
                zout.write(data)
                zout.closeEntry()
            }
        }
        return bos.toByteArray()
    }
}
