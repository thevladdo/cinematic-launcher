package cinematic.launcher.data

import java.io.File

class Art(private val dir: File) {
    fun file(scene: String) = File(dir, scene.substringAfterLast('/') + ".jpg")
    fun download(scene: String) = saveImage("https://static.tvmaze.com/uploads/images/original_untouched/$scene.jpg", file(scene), 1000)
}
