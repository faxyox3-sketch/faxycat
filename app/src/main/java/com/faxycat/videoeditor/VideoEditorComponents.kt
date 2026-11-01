package com.faxycat.videoeditor
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.MediaMetadataRetriever
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.netcomposit.ffmpeg.FFmpeg // Or standard FFmpegKit wrapper
import java.io.File
import java.io.FileOutputStream
/
==========================================
VIDEO PROCESSING UTILS (Reverse & Freeze)
==========================================
*/
object VideoProcessor {
/
Freeze Frame: Extract a single frame at [positionMs] and save it as an Image or
create a short video clip from it.
*/
fun extractFreezeFrame(videoPath: String, positionMs: Long, outputPath: String): Boolean {
val retriever = MediaMetadataRetriever()
return try {
retriever.setDataSource(videoPath)
// Extract frame at specified microsecond position
val bitmap = retriever.getFrameAtTime(positionMs * 1000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
if (bitmap != null) {
val file = File(outputPath)
val out = FileOutputStream(file)
bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
out.flush()
out.close()
true
} else {
false
}
} catch (e: Exception) {
e.printStackTrace()
false
} finally {
retriever.release()
}
}
/
Reverse Video Command Generator for FFmpeg
Command: ffmpeg -i input.mp4 -vf reverse -af areverse output.mp4
*/
fun getReverseCommand(inputPath: String, outputPath: String): Array<String> {
return arrayOf(
"-y",
"-i", inputPath,
"-vf", "reverse",
"-af", "areverse",
outputPath
)
}
/
Split Video Command Generator for FFmpeg
*/
fun getSplitCommand(inputPath: String, splitTimeSec: Double, part1Path: String, part2Path: String): Array<Array<String>> {
val cmd1 = arrayOf("-y", "-ss", "0", "-i", inputPath, "-t", "$splitTimeSec", "-c", "copy", part1Path)
val cmd2 = arrayOf("-y", "-ss", "$splitTimeSec", "-i", inputPath, "-c", "copy", part2Path)
return arrayOf(cmd1, cmd2)
}
}
/
==========================================
CAPCUT-STYLE TIMELINE CUSTOM VIEW
==========================================
*/
class CapCutTimelineView @JvmOverloads constructor(
context: Context,
attrs: AttributeSet? = null,
defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
// Properties
private var videoDurationMs: Long = 10000 // Default 10 seconds
private var currentPositionMs: Long = 0
private var isDragging = false
private var lastTouchX = 0f
// Listener for UI changes
var onSeekListener: ((Long) -> Unit)? = null
// Paint options
private val backgroundPaint = Paint().apply {
color = Color.parseColor("#121212")
}
private val trackPaint = Paint().apply {
color = Color.parseColor("#2A2A2A")
style = Paint.Style.FILL
}
private val playheadPaint = Paint().apply {
color = Color.WHITE
strokeWidth = 6f
isAntiAlias = true
}
private val rulerPaint = Paint().apply {
color = Color.GRAY
strokeWidth = 2f
textSize = 28f
isAntiAlias = true
}
fun setVideoDuration(durationMs: Long) {
this.videoDurationMs = durationMs
invalidate()
}
fun setSeekPosition(positionMs: Long) {
if (!isDragging) {
this.currentPositionMs = positionMs.coerceIn(0, videoDurationMs)
invalidate()
}
}
override fun onDraw(canvas: Canvas) {
super.onDraw(canvas)
val width = width.toFloat()
val height = height.toFloat()
val centerX = width / 2f
// Draw timeline background
canvas.drawRect(0f, 0f, width, height, backgroundPaint)
// Draw track area
val trackTop = height * 0.3f
val trackBottom = height * 0.8f
val trackRect = RectF(0f, trackTop, width, trackBottom)
canvas.drawRoundRect(trackRect, 16f, 16f, trackPaint)
// Calculate offset based on current position
val pxPerMs = (width * 0.5f) / 5000f // 5 seconds visible per half screen width
val currentOffset = currentPositionMs * pxPerMs
// Draw Ruler Ticks & Time Markers
val stepMs = 1000 // 1 second intervals
var t = 0L
while (t <= videoDurationMs) {
val x = centerX + (t * pxPerMs) - currentOffset
if (x in 0f..width) {
canvas.drawLine(x, 0f, x, height * 0.15f, rulerPaint)
if (t % 2000L == 0L) { // Show text every 2 seconds
val sec = t / 1000
canvas.drawText("${sec}s", x + 5, height * 0.25f, rulerPaint)
}
}
t += stepMs
}
// Draw Center Playhead (CapCut Style White Indicator Bar)
canvas.drawLine(centerX, 0f, centerX, height, playheadPaint)
canvas.drawCircle(centerX, 15f, 10f, playheadPaint)
}
override fun onTouchEvent(event: MotionEvent): Boolean {
val centerX = width / 2f
val pxPerMs = (width * 0.5f) / 5000f
when (event.action) {
MotionEvent.ACTION_DOWN -> {
isDragging = true
lastTouchX = event.x
return true
}
MotionEvent.ACTION_MOVE -> {
val dx = event.x - lastTouchX
lastTouchX = event.x
// Move position based on scroll direction
val deltaMs = (dx / pxPerMs).toLong()
currentPositionMs = (currentPositionMs - deltaMs).coerceIn(0, videoDurationMs)
onSeekListener?.invoke(currentPositionMs)
invalidate()
return true
}
MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
isDragging = false
return true
}
}
return super.onTouchEvent(event)
}
}
