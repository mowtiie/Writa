package com.mowtiie.writa.desktop

import org.jetbrains.skia.Data
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Surface
import org.jetbrains.skia.svg.SVGDOM
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * The desktop's icons, drawn from the SVGs in `desktop/icons` (`./gradlew :desktop:generateIcons`): a PNG per size for the
 * window ([AppIcon] gives them to Windows, which picks one per place) and `writa.ico` for the installer. Up to
 * [AppIcon.NIB_UP_TO] pixels the nib alone; above, the nib on its rounded square, as on the phone.
 *
 * Arguments: the folder of the SVGs, the resources folder for the PNGs, and where the `.ico` goes.
 */
fun main(args: Array<String>) {
    val (svgs, resources, ico) = args.map(::File)
    val tile = File(svgs, "writa.svg").readBytes()
    val nib = File(svgs, "writa-nib.svg").readBytes()
    val pngs = AppIcon.SIZES.associateWith { size -> render(if (size <= AppIcon.NIB_UP_TO) nib else tile, size) }
    File(resources, AppIcon.FOLDER).apply { mkdirs() }.let { folder ->
        for ((size, png) in pngs) File(folder, AppIcon.fileName(size)).writeBytes(png)
        File(folder, AppIcon.TRAY_FILE).writeBytes(render(nib, AppIcon.TRAY_SIZE))
    }
    ico.parentFile.mkdirs()
    ico.writeBytes(icoOf(pngs))
    println("Wrote ${pngs.size} PNGs and ${ico.name}")
}

/** [svg] drawn at [size] × [size] pixels, as a PNG. */
internal fun render(
    svg: ByteArray,
    size: Int,
): ByteArray {
    val dom = SVGDOM(Data.makeFromBytes(svg))
    dom.setContainerSize(size.toFloat(), size.toFloat())
    val surface = Surface.makeRasterN32Premul(size, size)
    dom.render(surface.canvas)
    val data = surface.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG) ?: error("PNG encoding failed")
    return data.bytes
}

/** An `.ico` holding [pngs] by size (PNG entries, which Windows reads since Vista). */
internal fun icoOf(pngs: Map<Int, ByteArray>): ByteArray {
    val header = ByteBuffer.allocate(ICO_HEADER + ICO_ENTRY * pngs.size).order(ByteOrder.LITTLE_ENDIAN)
    header.putShort(0).putShort(1).putShort(pngs.size.toShort())
    var offset = header.capacity()
    for ((size, png) in pngs) {
        // 0 stands for 256.
        header
            .put((size % 256).toByte())
            .put((size % 256).toByte())
            .put(0)
            .put(0)
        header
            .putShort(1)
            .putShort(BITS_PER_PIXEL)
            .putInt(png.size)
            .putInt(offset)
        offset += png.size
    }
    return ByteArrayOutputStream()
        .apply {
            write(header.array())
            for (png in pngs.values) write(png)
        }.toByteArray()
}

private const val ICO_HEADER = 6
private const val ICO_ENTRY = 16
private const val BITS_PER_PIXEL: Short = 32
