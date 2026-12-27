package cinematic.launcher.data

import java.io.File

class Art(private val dir: File) {
    fun file(scene: String) = File(dir, scene.substringAfterLast('/') + ".jpg")
    fun download(scene: String, width: Int = 1000) = saveImage("https://static.tvmaze.com/uploads/images/original_untouched/$scene.jpg", file(scene), width)

    fun prune(keep: List<String>) {
        val names = keep.map { file(it).name }
        dir.listFiles()?.filter { it.name !in names }?.forEach { it.delete() }
    }
}
